package com.pawan.hirejetpack.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * [LlmProvider] — supported Generative AI backends.
 */
enum class LlmProvider(val displayName: String) {
    LOCAL_AGENT("On-Device Demo Agent (Offline)"),
    GEMINI("Google Gemini (SSE Streaming)"),
    OPENAI("OpenAI Chat Completions (SSE Streaming)")
}

enum class LlmMessageRole {
    USER,
    ASSISTANT
}

data class LlmConversationMessage(
    val role: LlmMessageRole,
    val content: String
)

/**
 * [LlmConfig] — runtime configuration for the AI Copilot.
 */
data class LlmConfig(
    val provider: LlmProvider = LlmProvider.LOCAL_AGENT,
    val apiKey: String = "",
    val model: String = "gemini-2.5-flash"
)

/**
 * [LlmStreamingClient] — streams Generative AI responses token-by-token as a
 * cold Kotlin [Flow<String>] using OkHttp Server-Sent Events (SSE).
 *
 * Supports:
 * - Google Gemini `streamGenerateContent?alt=sse` with its API key sent in a header
 * - OpenAI `/v1/chat/completions` with `stream = true`
 */
class LlmStreamingClient(
    private val okHttpClient: OkHttpClient = NetworkClient.okHttpClient
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun streamCompletion(
        config: LlmConfig,
        systemPrompt: String,
        userPrompt: String,
        conversationHistory: List<LlmConversationMessage> = emptyList()
    ): Flow<String> = flow {
        when (config.provider) {
            LlmProvider.GEMINI -> {
                require(config.apiKey.isNotBlank()) { "Gemini API key is required for live streaming." }
                streamGeminiSse(config, systemPrompt, userPrompt, conversationHistory).collect { emit(it) }
            }
            LlmProvider.OPENAI -> {
                require(config.apiKey.isNotBlank()) { "OpenAI API key is required for live streaming." }
                streamOpenAiSse(config, systemPrompt, userPrompt, conversationHistory).collect { emit(it) }
            }
            LlmProvider.LOCAL_AGENT -> {
                // Handled by AgentOrchestrator's deterministic local engine
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun streamGeminiSse(
        config: LlmConfig,
        systemPrompt: String,
        userPrompt: String,
        conversationHistory: List<LlmConversationMessage>
    ): Flow<String> = flow {
        val model = config.model.ifBlank { "gemini-2.5-flash" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:streamGenerateContent?alt=sse"

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            })
            put("contents", buildGeminiContents(conversationHistory, userPrompt))
        }

        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", config.apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Gemini API error: HTTP ${response.code}")
            }
            val source = response.body?.source() ?: return@use
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (line.startsWith("data: ")) {
                    val jsonStr = line.removePrefix("data: ").trim()
                    if (jsonStr.isEmpty() || jsonStr == "[DONE]") continue
                    val chunk = parseGeminiChunk(jsonStr)
                    if (chunk.isNotEmpty()) emit(chunk)
                }
            }
        }
    }

    private fun streamOpenAiSse(
        config: LlmConfig,
        systemPrompt: String,
        userPrompt: String,
        conversationHistory: List<LlmConversationMessage>
    ): Flow<String> = flow {
        val model = config.model.ifBlank { "gpt-4o-mini" }
        val payload = JSONObject().apply {
            put("model", model)
            put("stream", true)
            put("messages", buildOpenAiMessages(systemPrompt, conversationHistory, userPrompt))
        }

        val request = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .header("Authorization", "Bearer ${config.apiKey}")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAI API error: HTTP ${response.code}")
            }
            val source = response.body?.source() ?: return@use
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (line.startsWith("data: ")) {
                    val jsonStr = line.removePrefix("data: ").trim()
                    if (jsonStr == "[DONE]") break
                    if (jsonStr.isEmpty()) continue
                    val chunk = parseOpenAiChunk(jsonStr)
                    if (chunk.isNotEmpty()) emit(chunk)
                }
            }
        }
    }

    internal fun parseGeminiChunk(jsonStr: String): String {
        return runCatching {
            val root = JSONObject(jsonStr)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            if (parts.length() == 0) return ""
            parts.getJSONObject(0).optString("text", "")
        }.getOrDefault("")
    }

    internal fun parseOpenAiChunk(jsonStr: String): String {
        return runCatching {
            val root = JSONObject(jsonStr)
            val choices = root.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val delta = choices.getJSONObject(0).optJSONObject("delta") ?: return ""
            delta.optString("content", "")
        }.getOrDefault("")
    }

    internal fun buildGeminiContents(
        conversationHistory: List<LlmConversationMessage>,
        userPrompt: String
    ): JSONArray = JSONArray().apply {
        conversationHistory.forEach { message ->
            put(
                JSONObject()
                    .put("role", if (message.role == LlmMessageRole.USER) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", message.content)))
            )
        }
        put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
        )
    }

    internal fun buildOpenAiMessages(
        systemPrompt: String,
        conversationHistory: List<LlmConversationMessage>,
        userPrompt: String
    ): JSONArray = JSONArray().apply {
        put(JSONObject().put("role", "system").put("content", systemPrompt))
        conversationHistory.forEach { message ->
            put(
                JSONObject()
                    .put(
                        "role",
                        if (message.role == LlmMessageRole.USER) "user" else "assistant"
                    )
                    .put("content", message.content)
            )
        }
        put(JSONObject().put("role", "user").put("content", userPrompt))
    }
}
