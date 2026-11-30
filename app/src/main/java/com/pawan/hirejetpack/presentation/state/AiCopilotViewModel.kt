package com.pawan.hirejetpack.presentation.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pawan.hirejetpack.ai.agent.AgentEvent
import com.pawan.hirejetpack.ai.agent.AgentOrchestrator
import com.pawan.hirejetpack.data.remote.LlmConfig
import com.pawan.hirejetpack.data.remote.LlmConversationMessage
import com.pawan.hirejetpack.data.remote.LlmMessageRole
import com.pawan.hirejetpack.data.remote.LlmProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CopilotMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val discoveredTools: List<String> = emptyList(),
    val mcpToolCalls: List<String> = emptyList(),
    val ragSources: List<String> = emptyList(),
    val isStreaming: Boolean = false
)

data class AiCopilotUiState(
    val messages: List<CopilotMessage> = listOf(
        CopilotMessage(
            id = "welcome",
            isUser = false,
            text = "Hi! I'm the TalentStream **Agentic Career Copilot** powered by **MCP (Model Context Protocol)** and **on-device RAG Vector Search**.\n\nAsk me to search jobs, analyze your skill gap for Nagarro's Staff Android role, or inspect your Room-persisted bookmarks & applications."
        )
    ),
    val statusText: String? = null,
    val isRunning: Boolean = false,
    val llmConfig: LlmConfig = LlmConfig()
)

class AiCopilotViewModel(
    private val agentOrchestrator: AgentOrchestrator
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiCopilotUiState())
    val uiState: StateFlow<AiCopilotUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun updateLlmConfig(provider: LlmProvider, apiKey: String, model: String) {
        _uiState.update {
            it.copy(
                llmConfig = LlmConfig(
                    provider = provider,
                    apiKey = apiKey.trim(),
                    model = model.trim()
                )
            )
        }
    }

    fun cancelPrompt() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { state ->
            val lastMessage = state.messages.lastOrNull()
            state.copy(
                isRunning = false,
                statusText = null,
                messages = if (lastMessage?.isStreaming == true) {
                    state.messages.dropLast(1) + lastMessage.copy(isStreaming = false)
                } else {
                    state.messages
                }
            )
        }
    }

    fun sendPrompt(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _uiState.value.isRunning) return

        val userMsg = CopilotMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = trimmed
        )
        val assistantId = "a_${System.currentTimeMillis()}"
        val assistantMsg = CopilotMessage(
            id = assistantId,
            isUser = false,
            text = "",
            isStreaming = true
        )
        val conversationHistory = _uiState.value.messages
            .filter { !it.isStreaming && it.text.isNotBlank() && it.id != "welcome" }
            .takeLast(12)
            .map { message ->
                LlmConversationMessage(
                    role = if (message.isUser) LlmMessageRole.USER else LlmMessageRole.ASSISTANT,
                    content = message.text
                )
            }

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg + assistantMsg,
                isRunning = true,
                statusText = "Starting agent..."
            )
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            agentOrchestrator.run(
                userQuery = trimmed,
                config = _uiState.value.llmConfig,
                conversationHistory = conversationHistory
            ).collect { event ->
                when (event) {
                    is AgentEvent.Status -> {
                        _uiState.update { it.copy(statusText = event.message) }
                    }
                    is AgentEvent.ToolsDiscovered -> {
                        updateAssistantMessage(assistantId) {
                            it.copy(discoveredTools = event.toolNames)
                        }
                    }
                    is AgentEvent.RagRetrieved -> {
                        val citations = event.hits.map { hit ->
                            "${hit.chunk.title} (${(hit.score * 100).toInt()}%)"
                        }
                        updateAssistantMessage(assistantId) {
                            it.copy(ragSources = citations)
                        }
                    }
                    is AgentEvent.ToolInvoked -> {
                        val trace = "${event.toolName}(${event.argumentsSummary})"
                        updateAssistantMessage(assistantId) {
                            it.copy(mcpToolCalls = it.mcpToolCalls + trace)
                        }
                    }
                    is AgentEvent.TokenDelta -> {
                        updateAssistantMessage(assistantId) {
                            it.copy(text = it.text + event.text)
                        }
                    }
                    is AgentEvent.Completed -> {
                        updateAssistantMessage(assistantId) { it.copy(isStreaming = false) }
                        _uiState.update { it.copy(isRunning = false, statusText = null) }
                    }
                    is AgentEvent.Error -> {
                        updateAssistantMessage(assistantId) {
                            it.copy(
                                text = it.text.ifBlank { "Error: ${event.message}" },
                                isStreaming = false
                            )
                        }
                        _uiState.update { it.copy(isRunning = false, statusText = null) }
                    }
                }
            }
        }
    }

    private fun updateAssistantMessage(
        id: String,
        transform: (CopilotMessage) -> CopilotMessage
    ) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == id) transform(msg) else msg
                }
            )
        }
    }
}
