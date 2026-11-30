package com.pawan.hirejetpack

import com.pawan.hirejetpack.data.remote.LlmStreamingClient
import com.pawan.hirejetpack.data.remote.LlmConversationMessage
import com.pawan.hirejetpack.data.remote.LlmMessageRole
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Checks how [LlmStreamingClient] reads provider responses and prepares
 * conversation history for requests.
 */
class LlmStreamingClientTest {
    private val client = LlmStreamingClient()

    /** Reads the text delta from an OpenAI streaming response event. */
    @Test
    fun parsesOpenAiContentDelta() {
        val text = client.parseOpenAiChunk(
            """{"choices":[{"delta":{"content":"Hello"}}]}"""
        )

        assertEquals("Hello", text)
    }

    /** Reads the generated text from a Gemini streaming response event. */
    @Test
    fun parsesGeminiTextDelta() {
        val text = client.parseGeminiChunk(
            """{"candidates":[{"content":{"parts":[{"text":"Hello"}]}}]}"""
        )

        assertEquals("Hello", text)
    }

    /** Keeps earlier OpenAI conversation turns in their original order. */
    @Test
    fun serializesConversationHistoryForOpenAiInTurnOrder() {
        val messages = client.buildOpenAiMessages(
            systemPrompt = "Career coach",
            conversationHistory = listOf(
                LlmConversationMessage(LlmMessageRole.USER, "Previous question"),
                LlmConversationMessage(LlmMessageRole.ASSISTANT, "Previous answer")
            ),
            userPrompt = "Follow-up"
        )

        assertEquals("system", messages.getJSONObject(0).getString("role"))
        assertEquals("user", messages.getJSONObject(1).getString("role"))
        assertEquals("assistant", messages.getJSONObject(2).getString("role"))
        assertEquals("Follow-up", messages.getJSONObject(3).getString("content"))
    }

    /** Uses Gemini's `model` role for messages written by the assistant. */
    @Test
    fun mapsAssistantTurnsToGeminiModelRole() {
        val contents = client.buildGeminiContents(
            conversationHistory = listOf(
                LlmConversationMessage(LlmMessageRole.ASSISTANT, "Previous answer")
            ),
            userPrompt = "Follow-up"
        )

        assertEquals("model", contents.getJSONObject(0).getString("role"))
        assertEquals("user", contents.getJSONObject(1).getString("role"))
    }
}
