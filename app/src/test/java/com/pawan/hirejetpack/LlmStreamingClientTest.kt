package com.pawan.hirejetpack

import com.pawan.hirejetpack.data.remote.LlmStreamingClient
import com.pawan.hirejetpack.data.remote.LlmConversationMessage
import com.pawan.hirejetpack.data.remote.LlmMessageRole
import org.junit.Assert.assertEquals
import org.junit.Test

class LlmStreamingClientTest {
    private val client = LlmStreamingClient()

    @Test
    fun parsesOpenAiContentDelta() {
        val text = client.parseOpenAiChunk(
            """{"choices":[{"delta":{"content":"Hello"}}]}"""
        )

        assertEquals("Hello", text)
    }

    @Test
    fun parsesGeminiTextDelta() {
        val text = client.parseGeminiChunk(
            """{"candidates":[{"content":{"parts":[{"text":"Hello"}]}}]}"""
        )

        assertEquals("Hello", text)
    }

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
