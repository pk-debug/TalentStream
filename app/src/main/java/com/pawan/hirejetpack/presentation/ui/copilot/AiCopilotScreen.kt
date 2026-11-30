package com.pawan.hirejetpack.presentation.ui.copilot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import com.pawan.hirejetpack.data.remote.LlmProvider
import com.pawan.hirejetpack.presentation.state.AiCopilotViewModel
import com.pawan.hirejetpack.presentation.state.CopilotMessage

/**
 * Displays the Copilot conversation, prompt input, progress, and provider settings.
 *
 * New response text is observed to scroll the conversation to its latest
 * message. Input and dialog visibility are local UI state; conversation data
 * remains owned by the ViewModel.
 *
 * @param viewModel Supplies conversation and provider state and handles user actions.
 */
@OptIn(FlowPreview::class)
@Composable
fun AiCopilotScreen(
    viewModel: AiCopilotViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val latestUiState by rememberUpdatedState(uiState)

    LaunchedEffect(listState) {
        snapshotFlow {
            latestUiState.messages.lastOrNull()?.let { it.id to it.text.length }
        }
            .distinctUntilChanged()
            .debounce(100)
            .collect {
                val lastIndex = latestUiState.messages.lastIndex
                if (lastIndex >= 0) listState.scrollToItem(lastIndex)
            }
    }

    val submitPrompt: () -> Unit = {
        if (!uiState.isRunning && inputText.isNotBlank()) {
            val toSend = inputText
            inputText = ""
            viewModel.sendPrompt(toSend)
        }
    }

    val quickPrompts = remember {
        listOf(
            "Analyze my fit for Nagarro",
            "Search MCP & GenAI jobs",
            "Show my saved jobs",
            "Check my application status"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Provider status bar
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Column {
                        Text(
                            text = uiState.llmConfig.provider.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (uiState.statusText != null) {
                            Text(
                                text = uiState.statusText!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Configure LLM Provider"
                    )
                }
            }
        }

        // Chat message list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.messages, key = { it.id }) { msg ->
                CopilotMessageBubble(message = msg)
            }
        }

        // Quick Prompt Suggestions
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                SuggestionChip(
                    onClick = { viewModel.sendPrompt(prompt) },
                    enabled = !uiState.isRunning,
                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        // Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask MCP + RAG Copilot...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submitPrompt() })
            )
            FilledIconButton(
                onClick = {
                    if (uiState.isRunning) viewModel.cancelPrompt() else submitPrompt()
                },
                enabled = uiState.isRunning || inputText.isNotBlank()
            ) {
                if (uiState.isRunning) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop response")
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }

    if (showSettingsDialog) {
        LlmSettingsDialog(
            currentProvider = uiState.llmConfig.provider,
            currentApiKey = uiState.llmConfig.apiKey,
            currentModel = uiState.llmConfig.model,
            onDismiss = { showSettingsDialog = false },
            onSave = { provider, apiKey, model ->
                viewModel.updateLlmConfig(provider, apiKey, model)
                showSettingsDialog = false
            }
        )
    }
}

/**
 * Draws a user or assistant message with any related tool calls and sources.
 *
 * @param message Message content and agent metadata to display.
 */
@Composable
private fun CopilotMessageBubble(message: CopilotMessage) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val containerColor = if (message.isUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(containerColor)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (message.mcpToolCalls.isNotEmpty()) {
                    message.mcpToolCalls.forEach { trace ->
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Build,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "MCP: $trace",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Text(
                    text = message.text.ifBlank { if (message.isStreaming) "..." else "" },
                    style = MaterialTheme.typography.bodyMedium
                )

                if (message.ragSources.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                    Text(
                        text = "RAG Sources: ${message.ragSources.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Lets the user choose a model provider and edit its request settings.
 *
 * Changes remain local until Save is selected; Cancel or outside dismissal
 * invokes `onDismiss` without saving them.
 *
 * @param currentProvider Provider currently in use.
 * @param currentApiKey Current provider key, if required.
 * @param currentModel Current model name.
 * @param onDismiss Called when the dialog is dismissed without saving.
 * @param onSave Called with the selected provider, key, and model on Save.
 */
@Composable
private fun LlmSettingsDialog(
    currentProvider: LlmProvider,
    currentApiKey: String,
    currentModel: String,
    onDismiss: () -> Unit,
    onSave: (LlmProvider, String, String) -> Unit
) {
    var selectedProvider by remember { mutableStateOf(currentProvider) }
    var apiKey by remember { mutableStateOf(currentApiKey) }
    var model by remember { mutableStateOf(currentModel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("LLM Streaming Provider") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LlmProvider.entries.forEach { provider ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = selectedProvider == provider,
                            onClick = {
                                selectedProvider = provider
                                model = when (provider) {
                                    LlmProvider.GEMINI -> "gemini-2.5-flash"
                                    LlmProvider.OPENAI -> "gpt-4o-mini"
                                    LlmProvider.LOCAL_AGENT -> "local-mcp-rag"
                                }
                            }
                        )
                        Text(
                            text = provider.displayName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (selectedProvider != LlmProvider.LOCAL_AGENT) {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedProvider, apiKey, model) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
