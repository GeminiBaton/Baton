package com.geminibaton.app

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object GeminiApi {
    private const val MODEL = "gemini-2.5-flash"
    private const val ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    fun generateReply(apiKey: String, messages: List<ChatMessage>): String {
        val contents = JSONArray()
        messages.forEach { message ->
            contents.put(
                JSONObject()
                    .put("role", if (message.isUser) "user" else "model")
                    .put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", message.text))
                    )
            )
        }

        val payload = JSONObject().put("contents", contents)
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("X-goog-api-key", apiKey)
        }

        try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val statusCode = connection.responseCode
            val responseBody = (if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            })?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (statusCode !in 200..299) {
                val message = try {
                    JSONObject(responseBody)
                        .optJSONObject("error")
                        ?.optString("message")
                        ?.takeIf(String::isNotBlank)
                } catch (_: JSONException) {
                    null
                }
                throw GeminiApiException(
                    message ?: "Gemini returned HTTP $statusCode."
                )
            }

            return try {
                val candidates = JSONObject(responseBody).optJSONArray("candidates")
                    ?: throw GeminiApiException("Gemini returned no response.")
                val parts = candidates.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: throw GeminiApiException("Gemini returned no response text.")
                val text = buildString {
                    for (index in 0 until parts.length()) {
                        parts.optJSONObject(index)?.optString("text")
                            ?.takeIf(String::isNotBlank)
                            ?.let { part ->
                                if (isNotEmpty()) append('\n')
                                append(part)
                            }
                    }
                }
                text.ifBlank { throw GeminiApiException("Gemini returned an empty response.") }
            } catch (error: JSONException) {
                throw GeminiApiException("Gemini returned an unreadable response.", error)
            }
        } finally {
            connection.disconnect()
        }
    }
}

class GeminiApiException(message: String, cause: Throwable? = null) : IOException(message, cause)
