package com.geminibaton.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.geminibaton.app.ui.theme.BatonTheme
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BatonTheme {
                BatonApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatonApp() {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val apiKeyStore = remember(context) { SecureApiKeyStore(context.applicationContext) }
    val chatHistoryStore = remember(context) { ChatHistoryStore(context.applicationContext) }
    var prompt by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val listState = rememberLazyListState()
    var hasSavedKey by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var isSavingKey by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isHistoryLoading by remember { mutableStateOf(true) }
    var historyRevision by remember { mutableStateOf(0) }
    var conversationId by remember { mutableStateOf(0) }
    var settingsError by remember { mutableStateOf<String?>(null) }
    var responseError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(apiKeyStore) {
        try {
            hasSavedKey = withContext(Dispatchers.IO) { apiKeyStore.get() != null }
        } catch (error: GeneralSecurityException) {
            settingsError = "The saved API key cannot be decrypted. Add it again in Settings."
        }
    }

    LaunchedEffect(chatHistoryStore) {
        val savedMessages = withContext(Dispatchers.IO) { chatHistoryStore.load() }
        if (messages.isEmpty()) {
            messages.addAll(savedMessages)
        }
        isHistoryLoading = false
    }

    LaunchedEffect(messages.size, isHistoryLoading) {
        if (isHistoryLoading) return@LaunchedEffect
        historyRevision += 1
        val revision = historyRevision
        if (messages.isEmpty()) {
            withContext(Dispatchers.IO) { chatHistoryStore.clear(revision) }
        } else {
            withContext(Dispatchers.IO) { chatHistoryStore.save(messages.toList(), revision) }
        }
    }

    fun sendPrompt(text: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        if (isHistoryLoading) return
        if (isLoading) return
        if (!hasSavedKey) {
            settingsError = "Add a Gemini API key to start chatting."
            showSettings = true
            return
        }

        messages += ChatMessage(cleanText, true)
        prompt = ""
        responseError = null
        isLoading = true
        val requestConversationId = conversationId
        val requestMessages = messages.toList()
        scope.launch {
            try {
                val apiKey = withContext(Dispatchers.IO) { apiKeyStore.get() }
                if (apiKey == null) {
                    if (conversationId == requestConversationId) {
                        hasSavedKey = false
                        settingsError = "Add a Gemini API key to start chatting."
                        showSettings = true
                    }
                    return@launch
                }
                val response = withContext(Dispatchers.IO) {
                    GeminiApi.generateReply(apiKey, requestMessages)
                }
                if (conversationId == requestConversationId) {
                    messages += ChatMessage(response, false)
                }
            } catch (error: IOException) {
                if (conversationId == requestConversationId) {
                    responseError = error.message
                        ?: "Could not connect to Gemini. Check your connection and try again."
                }
            } catch (error: GeneralSecurityException) {
                if (conversationId == requestConversationId) {
                    hasSavedKey = false
                    settingsError = "The saved API key cannot be decrypted. Add it again in Settings."
                    showSettings = true
                }
            } finally {
                if (conversationId == requestConversationId) {
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gemini Baton",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { scope.launch { drawerState.close() } }) {
                        Icon(Icons.AutoMirrored.Filled.MenuOpen, contentDescription = "Close menu")
                    }
                }
                Spacer(Modifier.height(12.dp))
                NavigationDrawerItem(
                    label = { Text("New chat") },
                    selected = false,
                    enabled = !isHistoryLoading,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    onClick = {
                        conversationId += 1
                        messages.clear()
                        responseError = null
                        isLoading = false
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    label = { Text("Settings") },
                    selected = false,
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    onClick = {
                        settingsError = null
                        showSettings = true
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(12.dp))
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Gemini Baton",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Open menu")
                        }
                    },
                    actions = {
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(36.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "Profile",
                                modifier = Modifier.padding(8.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (messages.isEmpty()) {
                    EmptyState(
                        modifier = Modifier.weight(1f),
                        onSuggestion = ::sendPrompt
                    )
                } else {
                    ChatList(
                        messages = messages,
                        listState = listState,
                        isLoading = isLoading,
                        errorMessage = responseError,
                        modifier = Modifier.weight(1f)
                    )
                }

                PromptComposer(
                    prompt = prompt,
                    onPromptChange = { prompt = it },
                    onSend = { sendPrompt(prompt) },
                    isLoading = isLoading,
                    isHistoryLoading = isHistoryLoading,
                    modifier = Modifier
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        if (showSettings) {
            ApiKeySettingsDialog(
                hasSavedKey = hasSavedKey,
                isSaving = isSavingKey,
                errorMessage = settingsError,
                onSave = { apiKey ->
                    scope.launch {
                        isSavingKey = true
                        settingsError = null
                        try {
                            withContext(Dispatchers.IO) { apiKeyStore.save(apiKey) }
                            hasSavedKey = true
                            showSettings = false
                        } catch (error: GeneralSecurityException) {
                            settingsError = error.message ?: "Could not securely save the API key."
                        } catch (error: IllegalStateException) {
                            settingsError = error.message ?: "Could not save the API key."
                        } finally {
                            isSavingKey = false
                        }
                    }
                },
                onRemove = {
                    scope.launch {
                        isSavingKey = true
                        settingsError = null
                        try {
                            withContext(Dispatchers.IO) { apiKeyStore.clear() }
                            hasSavedKey = false
                            showSettings = false
                        } catch (error: IllegalStateException) {
                            settingsError = error.message ?: "Could not remove the saved API key."
                        } finally {
                            isSavingKey = false
                        }
                    }
                },
                onDismiss = {
                    showSettings = false
                    settingsError = null
                }
            )
        }
    }
}

@Composable
private fun EmptyState(
    modifier: Modifier = Modifier,
    onSuggestion: (String) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.8f))
        Text(
            text = "Hello. What should",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Text(
            text = "we solve today?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SuggestionCard(
                title = "Create",
                subtitle = "a presentation",
                icon = Icons.Default.AutoAwesome,
                onClick = { onSuggestion("Help me create a presentation") },
                modifier = Modifier.weight(1f)
            )
            SuggestionCard(
                title = "Find",
                subtitle = "photo ideas",
                icon = Icons.Default.Search,
                onClick = { onSuggestion("Find photo ideas for my project") },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.weight(1.2f))
    }
}

@Composable
private fun SuggestionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(112.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChatList(
    messages: List<ChatMessage>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    isLoading: Boolean,
    errorMessage: String?,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(messages) { message ->
            MessageBubble(message)
        }
        if (isLoading) {
            item { LoadingBubble() }
        }
        if (errorMessage != null) {
            item { ErrorBubble(errorMessage) }
        }
    }
}

@Composable
private fun LoadingBubble() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .padding(14.dp)
                .size(20.dp),
            strokeWidth = 2.dp
        )
    }
}

@Composable
private fun ErrorBubble(message: String) {
    Text(
        text = message,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.84f),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun PromptComposer(
    prompt: String,
    onPromptChange: (String) -> Unit,
    onSend: () -> Unit,
    isLoading: Boolean,
    isHistoryLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = prompt,
                onValueChange = onPromptChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (prompt.isNotBlank() && !isLoading && !isHistoryLoading) {
                            onSend()
                        }
                    }
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (prompt.isEmpty()) {
                            Text(
                                "Ask Gemini Baton",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )
            IconButton(
                onClick = onSend,
                enabled = prompt.isNotBlank() && !isLoading && !isHistoryLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Send")
                }
            }
        }
    }
}
