package com.pawan.hirejetpack.ai.agent

import com.pawan.hirejetpack.ai.mcp.McpClient
import com.pawan.hirejetpack.ai.rag.SearchHit
import com.pawan.hirejetpack.ai.rag.VectorSearchEngine
import com.pawan.hirejetpack.data.remote.LlmConfig
import com.pawan.hirejetpack.data.remote.LlmConversationMessage
import com.pawan.hirejetpack.data.remote.LlmProvider
import com.pawan.hirejetpack.data.remote.LlmStreamingClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds

/**
 * [AgentEvent] — structured events emitted by [AgentOrchestrator] during an
 * agentic workflow execution (MCP Discovery -> RAG Retrieval -> Tool Execution -> Streaming).
 */
sealed interface AgentEvent {
    data class Status(val message: String) : AgentEvent
    data class ToolsDiscovered(val toolNames: List<String>) : AgentEvent
    data class RagRetrieved(val hits: List<SearchHit>) : AgentEvent
    data class ToolInvoked(
        val toolName: String,
        val argumentsSummary: String,
        val resultText: String,
        val isError: Boolean = false
    ) : AgentEvent
    data class TokenDelta(val text: String) : AgentEvent
    data object Completed : AgentEvent
    data class Error(val message: String) : AgentEvent
}

/**
 * [AgentOrchestrator] — coordinates the full Agentic AI loop:
 * 1. **MCP Tool Discovery**: Queries [McpClient.listTools] over JSON-RPC 2.0.
 * 2. **RAG Vector Retrieval**: Searches [VectorSearchEngine] for semantically relevant jobs & docs.
 * 3. **Tool Invocation**: Routes intent to MCP tools (`search_jobs`, `analyze_skill_gap`, `get_saved_jobs`, etc.).
 * 4. **Streaming Generation**: Streams tokens either from live Gemini/OpenAI SSE or the deterministic local agent.
 */
class AgentOrchestrator(
    private val mcpClient: McpClient,
    private val vectorSearchEngine: VectorSearchEngine,
    private val llmStreamingClient: LlmStreamingClient = LlmStreamingClient()
) {

    fun run(
        userQuery: String,
        config: LlmConfig,
        conversationHistory: List<LlmConversationMessage> = emptyList()
    ): Flow<AgentEvent> = flow {
        emit(AgentEvent.Status("Initializing MCP session & discovering tools..."))
        val tools = mcpClient.listTools()
        emit(AgentEvent.ToolsDiscovered(tools.map { it.name }))

        emit(AgentEvent.Status("Running on-device RAG vector search..."))
        val ragHits = vectorSearchEngine.search(userQuery, topK = 3)
        if (ragHits.isNotEmpty()) {
            emit(AgentEvent.RagRetrieved(ragHits))
        }

        // Step 3: Agentic tool planning & MCP invocation
        emit(AgentEvent.Status("Executing MCP tools..."))
        val toolResults = mutableListOf<Pair<String, String>>()
        val lower = userQuery.lowercase()

        when {
            "saved" in lower || "bookmark" in lower -> {
                val res = mcpClient.callTool("get_saved_jobs")
                emit(AgentEvent.ToolInvoked("get_saved_jobs", "{}", res.text, res.isError))
                toolResults.add("get_saved_jobs" to res.text)
            }
            "applied" in lower || "application" in lower || "status" in lower -> {
                val res = mcpClient.callTool("get_applied_jobs")
                emit(AgentEvent.ToolInvoked("get_applied_jobs", "{}", res.text, res.isError))
                toolResults.add("get_applied_jobs" to res.text)
            }
            "gap" in lower || "match" in lower || "fit" in lower || "nagarro" in lower || "prep" in lower -> {
                val targetJobId = if ("nagarro" in lower || "staff" in lower) "6" else "1"
                val gapRes = mcpClient.callTool("analyze_skill_gap", mapOf("jobId" to targetJobId))
                emit(AgentEvent.ToolInvoked("analyze_skill_gap", "{jobId=$targetJobId}", gapRes.text, gapRes.isError))
                toolResults.add("analyze_skill_gap" to gapRes.text)
            }
            else -> {
                val keyword = extractSearchKeyword(lower)
                val searchRes = mcpClient.callTool("search_jobs", mapOf("query" to keyword))
                emit(AgentEvent.ToolInvoked("search_jobs", "{query=\"$keyword\"}", searchRes.text, searchRes.isError))
                toolResults.add("search_jobs" to searchRes.text)
            }
        }

        // Step 4: Grounded Streaming Generation
        emit(AgentEvent.Status("Streaming grounded response..."))
        val useLiveLlm = config.provider != LlmProvider.LOCAL_AGENT && config.apiKey.isNotBlank()

        if (useLiveLlm) {
            val systemPrompt = buildGroundedSystemPrompt(toolResults, ragHits)
            llmStreamingClient.streamCompletion(
                config = config,
                systemPrompt = systemPrompt,
                userPrompt = userQuery,
                conversationHistory = conversationHistory
            ).collect { delta ->
                emit(AgentEvent.TokenDelta(delta))
            }
        } else {
            val responseText = buildLocalAgentResponse(userQuery, toolResults, ragHits)
            // Stream word-by-word to demonstrate real-time reactive Flow rendering
            val tokens = responseText.split(Regex("(?<=\\s)"))
            for (token in tokens) {
                emit(AgentEvent.TokenDelta(token))
                delay(16.milliseconds)
            }
        }

        emit(AgentEvent.Completed)
    }.catch { e ->
        emit(AgentEvent.Error(e.message ?: "Agent execution failed"))
    }

    private fun extractSearchKeyword(lowerQuery: String): String {
        val knownKeywords = listOf("nagarro", "mcp", "genai", "generative", "bfsi", "kotlin", "compose", "kmp", "bengaluru", "remote")
        return knownKeywords.firstOrNull { it in lowerQuery } ?: ""
    }

    private fun buildGroundedSystemPrompt(
        toolResults: List<Pair<String, String>>,
        ragHits: List<SearchHit>
    ): String = buildString {
        appendLine("You are TalentStream AI Career Copilot for Senior/Staff Android Engineers.")
        appendLine("Ground your answer strictly in the live MCP tool outputs and RAG context below.")
        appendLine()
        appendLine("=== MCP TOOL OUTPUTS ===")
        toolResults.forEach { (name, output) ->
            appendLine("[$name]:\n$output\n")
        }
        if (ragHits.isNotEmpty()) {
            appendLine("=== RAG VECTOR SEARCH CONTEXT ===")
            ragHits.forEach { hit ->
                appendLine("- (${hit.chunk.sourceType}, score=${"%.2f".format(hit.score)}) ${hit.chunk.title}: ${hit.chunk.content}")
            }
        }
    }

    private fun buildLocalAgentResponse(
        query: String,
        toolResults: List<Pair<String, String>>,
        ragHits: List<SearchHit>
    ): String = buildString {
        appendLine("### 🤖 Agentic Analysis (MCP + RAG)")
        appendLine()
        toolResults.forEach { (toolName, output) ->
            appendLine("**MCP Tool `$toolName` Result:**")
            appendLine(output)
            appendLine()
        }
        if (ragHits.isNotEmpty()) {
            appendLine("**Grounded Knowledge & Semantic Matches (Cosine Similarity):**")
            ragHits.forEach { hit ->
                val pct = (hit.score * 100).toInt()
                appendLine("• **${hit.chunk.title}** _(${hit.chunk.sourceType} • $pct% relevance)_")
                appendLine("  ${hit.chunk.content}")
            }
            appendLine()
        }
        appendLine("_Tip: You can switch to live **Gemini** or **OpenAI** SSE streaming in the Copilot settings icon above._")
    }
}
