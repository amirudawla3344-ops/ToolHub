package com.toolhub.ai

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dagger.hilt.android.scopes.ViewModelScoped
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class ChatTurn(val role: String, val content: String)

@ViewModelScoped
class AiChatService @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun sendChat(
        provider: ApiProvider,
        model: String,
        keys: List<String>,
        systemPrompt: String,
        history: List<ChatTurn>,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) throw IllegalStateException("${provider.label} API key missing. Settings me key add karo.")
        if (model.isBlank()) throw IllegalStateException("Pehle model select karo.")

        val payload = buildPayload(model, systemPrompt, history, userPrompt)
        var lastError = "Unknown error"

        for (key in keys) {
            try {
                val builder = Request.Builder()
                    .url(provider.endpoint)
                    .addHeader("Authorization", "Bearer $key")
                    .addHeader("Content-Type", "application/json")
                if (provider == ApiProvider.OPENROUTER) {
                    builder.addHeader("HTTP-Referer", "https://toolhub.app")
                    builder.addHeader("X-Title", "ToolHub")
                }
                val request = builder.post(payload.toRequestBody(jsonMedia)).build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string() ?: ""
                    if (!response.isSuccessful) {
                        lastError = "${provider.label} error ${response.code}: ${body.take(300)}"
                    } else {
                        val text = parseResponse(body)
                        if (text.isNotBlank()) return@withContext text
                        lastError = "Empty response from ${provider.label}"
                    }
                }
            } catch (e: Exception) {
                lastError = "${provider.label} failed: ${e.message}"
            }
        }
        throw IllegalStateException(lastError)
    }

    private fun buildPayload(
        model: String,
        systemPrompt: String,
        history: List<ChatTurn>,
        userPrompt: String
    ): String {
        val root = JsonObject()
        root.addProperty("model", model)
        root.addProperty("temperature", 0.7)
        val messages = JsonArray()
        fun addMessage(role: String, content: String) {
            val obj = JsonObject()
            obj.addProperty("role", role)
            obj.addProperty("content", content)
            messages.add(obj)
        }
        if (systemPrompt.isNotBlank()) addMessage("system", systemPrompt)
        history.forEach { addMessage(it.role, it.content) }
        addMessage("user", userPrompt)
        root.add("messages", messages)
        return gson.toJson(root)
    }

    private fun parseResponse(body: String): String {
        return try {
            val root = JsonParser.parseString(body).asJsonObject
            val choices = root.getAsJsonArray("choices")
            if (choices != null && choices.size() > 0) {
                val message = choices.get(0).asJsonObject.getAsJsonObject("message")
                val content = message?.get("content")
                if (content != null && !content.isJsonNull) content.asString else ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }
}
