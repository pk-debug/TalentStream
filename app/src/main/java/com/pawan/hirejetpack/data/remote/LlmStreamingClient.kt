package com.pawan.hirejetpack.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/**
 * AI response providers that can be selected in the app.
 *
 * @property displayName Label suitable for displaying the provider in the UI.
 */
enum class LlmProvider(val displayName: String) {
    LOCAL_AGENT("On-Device Demo Agent (Offline)"),
    GEMINI("Google Gemini (SSE Streaming)"),
    OPENAI("OpenAI Chat Completions (SSE Streaming)")
}

/**
 * Identifies who sent one message in a conversation with an AI provider.
 */
enum class LlmMessageRole {
    USER,
    ASSISTANT
}

/**
 * One earlier user or assistant message supplied as conversation context.
 *
 * @property role Who sent the message.
 * @property content Text of the message.
 */
data class LlmConversationMessage(
    val role: LlmMessageRole,
    val content: String
)

/**
 * Settings needed to request an AI response.
 *
 * @property provider Service to use, defaulting to the offline local agent.
 * @property apiKey Credential required by live providers.
 * @property model Provider-specific model name.
 */
data class LlmConfig(
    val provider: LlmProvider = LlmProvider.LOCAL_AGENT,
    val apiKey: String = "",
    val model: String = "gemini-2.5-flash"
)

/**
 * Streams responses from supported AI services as a cold [Flow] of text chunks.
 *
 * Supports:
 * - Google Gemini `streamGenerateContent?alt=sse` with its API key sent in a header
 * - OpenAI `/v1/chat/completions` with `stream = true`
 *
 * @param okHttpClient HTTP client used to make requests and read streaming responses.
 */
class LlmStreamingClient(
    private val okHttpClient: OkHttpClient = NetworkClient.okHttpClient
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Requests a streamed response from the configured live provider.
     *
     * The returned flow performs work when collected and runs its request work
     * on the IO dispatcher. Local-agent responses are generated elsewhere.
     *
     * @param config Provider, API key, and model settings.
     * @param systemPrompt Instructions that guide the AI response.
     * @param userPrompt Current user request.
     * @param conversationHistory Earlier messages to include as context.
     * @return A flow that emits response text chunks as they arrive.
     */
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

    /**
     * Builds a Gemini streaming request and associates it with the Gemini parser.
     *
     * @param config Gemini model and API key settings.
     * @param systemPrompt Instructions for the model.
     * @param userPrompt Current user request.
     * @param conversationHistory Earlier conversation messages.
     * @return A flow of text chunks parsed from Gemini's server-sent events.
     */
    private fun streamGeminiSse(
        config: LlmConfig,
        systemPrompt: String,
        userPrompt: String,
        conversationHistory: List<LlmConversationMessage>
    ): Flow<String> {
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

        return streamSse(request, "Gemini", ::parseGeminiChunk)
    }

    /**
     * Builds an OpenAI streaming request and associates it with the OpenAI parser.
     *
     * @param config OpenAI model and API key settings.
     * @param systemPrompt Instructions for the model.
     * @param userPrompt Current user request.
     * @param conversationHistory Earlier conversation messages.
     * @return A flow of text chunks parsed from OpenAI's server-sent events.
     */
    private fun streamOpenAiSse(
        config: LlmConfig,
        systemPrompt: String,
        userPrompt: String,
        conversationHistory: List<LlmConversationMessage>
    ): Flow<String> {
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

        return streamSse(request, "OpenAI", ::parseOpenAiChunk)
    }

    /**
     * Reads an HTTP response line-by-line and emits parsed SSE data chunks.
     *
     * The request is cancelled when collection ends; HTTP errors and read
     * failures close the flow with an exception.
     *
     * @param request HTTP request to execute.
     * @param providerName Name included in error messages.
     * @param parseChunk Converts one event's JSON data into response text.
     * @return A flow of non-empty text chunks from the response.
     */
    private fun streamSse(
        request: Request,
        providerName: String,
        parseChunk: (String) -> String
    ): Flow<String> = callbackFlow {
        val call = okHttpClient.newCall(request)
        call.enqueue(object : Callback {
            /**
             * Closes the response flow when OkHttp cannot complete the request.
             *
             * @param call Failed HTTP call.
             * @param e Cause reported by OkHttp.
             */
            override fun onFailure(call: Call, e: IOException) {
                close(e)
            }

            /**
             * Reads and parses server-sent events from a successful HTTP response.
             *
             * @param call HTTP call that received the response.
             * @param response Response whose body contains streaming event lines.
             */
            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use {
                        if (!it.isSuccessful) {
                            close(IllegalStateException("$providerName API error: HTTP ${it.code}"))
                            return@use
                        }
                        val source = it.body?.source()
                        if (source == null) {
                            close(IllegalStateException("$providerName API returned an empty response."))
                            return@use
                        }
                        while (!call.isCanceled()) {
                            val line = source.readUtf8Line() ?: break
                            if (!line.startsWith("data: ")) continue
                            val data = line.removePrefix("data: ").trim()
                            if (data.isEmpty()) continue
                            if (data == "[DONE]") break

                            val chunk = parseChunk(data)
                            if (chunk.isNotEmpty() && trySendBlocking(chunk).isFailure) {
                                return@use
                            }
                        }
                        close()
                    }
                } catch (e: IOException) {
                    close(e)
                }
            }
        })
        awaitClose { call.cancel() }
    }

    /**
     * Extracts generated text from one Gemini streaming JSON event.
     *
     * Missing or malformed content is treated as an empty chunk.
     *
     * @param jsonStr Event data in JSON form.
     * @return Text from the first candidate's first part, or an empty string.
     */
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

    /**
     * Extracts generated text from one OpenAI streaming JSON event.
     *
     * Missing or malformed content is treated as an empty chunk.
     *
     * @param jsonStr Event data in JSON form.
     * @return Text from the first choice's delta, or an empty string.
     */
    internal fun parseOpenAiChunk(jsonStr: String): String {
        return runCatching {
            val root = JSONObject(jsonStr)
            val choices = root.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val delta = choices.getJSONObject(0).optJSONObject("delta") ?: return ""
            delta.optString("content", "")
        }.getOrDefault("")
    }

    /**
     * Builds Gemini's contents array from earlier messages and the current prompt.
     *
     * Gemini calls assistant messages `model` messages in its request format.
     *
     * @param conversationHistory Earlier conversation messages.
     * @param userPrompt Current user message, appended last.
     * @return JSON array in Gemini's expected content format.
     */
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

    /**
     * Builds OpenAI's messages array, including the system prompt and conversation.
     *
     * @param systemPrompt Instructions sent as the system message.
     * @param conversationHistory Earlier user and assistant messages.
     * @param userPrompt Current user message, appended last.
     * @return JSON array in OpenAI's expected messages format.
     */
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
