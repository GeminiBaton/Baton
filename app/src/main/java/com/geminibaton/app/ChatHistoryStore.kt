package com.geminibaton.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class ChatHistoryStore(context: Context) {
    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private var latestRevision = 0

    fun load(): List<ChatMessage> {
        return try {
            val raw = preferences.getString(KEY_MESSAGES, null) ?: return emptyList()
            val messages = JSONArray(raw)
            buildList {
                for (index in 0 until messages.length()) {
                    val message = messages.optJSONObject(index) ?: continue
                    val text = message.optString(KEY_TEXT)
                    if (text.isNotBlank()) {
                        add(ChatMessage(text, message.optBoolean(KEY_IS_USER)))
                    }
                }
            }
        } catch (_: JSONException) {
            removeStoredMessages()
            emptyList()
        } catch (_: RuntimeException) {
            removeStoredMessages()
            emptyList()
        }
    }

    @Synchronized
    fun save(messages: List<ChatMessage>, revision: Int) {
        if (revision < latestRevision) return
        latestRevision = revision
        val storedMessages = JSONArray()
        messages.forEach { message ->
            storedMessages.put(
                JSONObject()
                    .put(KEY_TEXT, message.text)
                    .put(KEY_IS_USER, message.isUser)
            )
        }
        try {
            preferences.edit()
                .putString(KEY_MESSAGES, storedMessages.toString())
                .commit()
        } catch (_: RuntimeException) {
            // SharedPreferences can fail while storage is unavailable.
        }
    }

    @Synchronized
    fun clear(revision: Int) {
        if (revision < latestRevision) return
        latestRevision = revision
        removeStoredMessages()
    }

    private fun removeStoredMessages() {
        try {
            preferences.edit().remove(KEY_MESSAGES).commit()
        } catch (_: RuntimeException) {
            // Ignore storage failures; the in-memory conversation remains usable.
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "chat_history"
        const val KEY_MESSAGES = "messages"
        const val KEY_TEXT = "text"
        const val KEY_IS_USER = "is_user"
    }
}
