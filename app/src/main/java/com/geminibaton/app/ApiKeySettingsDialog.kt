package com.geminibaton.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun ApiKeySettingsDialog(
    hasSavedKey: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onSave: (String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var apiKey by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect Gemini") },
        text = {
            Column {
                Text(
                    if (hasSavedKey) {
                        "A key is saved encrypted on this device. Enter a new key to replace it."
                    } else {
                        "Add your Gemini API key to send prompts to Google Gemini."
                    }
                )
                TextButton(
                    onClick = { uriHandler.openUri("https://aistudio.google.com/apikey") },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("Get a Gemini API key")
                }
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    label = { Text("Gemini API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Text(
                    text = "API usage is billed to your Google account. Keep your key private.",
                    modifier = Modifier.padding(top = 10.dp),
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        modifier = Modifier.padding(top = 8.dp),
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(apiKey.trim()) },
                enabled = apiKey.isNotBlank() && !isSaving
            ) {
                Text(if (isSaving) "Saving…" else "Save key")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasSavedKey) {
                    TextButton(onClick = onRemove, enabled = !isSaving) {
                        Text("Remove key")
                    }
                }
                TextButton(onClick = onDismiss, enabled = !isSaving) {
                    Text("Cancel")
                }
            }
        }
    )
}
