package com.dsdexdev.pllm.feature.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.common.FinishReason
import com.dsdexdev.pllm.core.common.GenerationConfig
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.components.StatusType
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.BrandIcons
import com.dsdexdev.pllm.inference.api.InferenceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Studio Screen - AI Chat Interface
 */

@Composable
fun StudioScreen(
    viewModel: com.dsdexdev.pllm.MainViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = pllmColors()

    val inferenceState by viewModel.inferenceEngine.stateFlow.collectAsStateWithLifecycle()
    val messageText = remember { mutableStateOf("") }
    val messages = remember { mutableStateOf<List<ChatMessage>>(listOf()) }
    val isGenerating = remember { mutableStateOf(false) }
    val selectedModel = remember { mutableStateOf<String?>(inferenceState.currentModelId) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Header
        StudioHeader(
            inferenceState = inferenceState,
            selectedModel = selectedModel.value,
            onModelClick = { /* show model picker */ },
            onSettingsClick = { /* show settings */ },
            onNewChatClick = { messages.value = emptyList() }
        )

        // Chat Messages
        Box(modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp)) {
            if (messages.value.isEmpty()) {
                EmptyChatState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    reverseLayout = true
                ) {
                    items(messages.value.reversed()) { message ->
                        ChatMessageBubble(message = message)
                    }
                }
            }
        }

        // Input Area
        StudioInput(
            messageText = messageText,
            onSend = { text ->
                sendMessage(text, messages, inferenceState, viewModel.inferenceEngine, isGenerating)
            },
            onStop = {
                viewModel.inferenceEngine.cancelGeneration()
                isGenerating.value = false
            },
            isGenerating = isGenerating.value,
            inferenceState = inferenceState
        )
    }
}

@Composable
fun StudioHeader(
    inferenceState: InferenceState,
    selectedModel: String?,
    onModelClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNewChatClick: () -> Unit
) {
    val colors = pllmColors()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI Studio", style = androidx.compose.material3.MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = selectedModel ?: "No model loaded",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusIndicator(
                    status = if (inferenceState.isGenerating) StatusType.ACTIVE else StatusType.IDLE,
                    size = 8
                )
                androidx.compose.material3.IconButton(onClick = onModelClick) {
                    Icon(BrandIcons.Model, contentDescription = "Select Model", tint = colors.textSecondary)
                }
                androidx.compose.material3.IconButton(onClick = onNewChatClick) {
                    Icon(BrandIcons.Add, contentDescription = "New Chat", tint = colors.textSecondary)
                }
                androidx.compose.material3.IconButton(onClick = onSettingsClick) {
                    Icon(BrandIcons.Settings, contentDescription = "Settings", tint = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
fun EmptyChatState() {
    val colors = pllmColors()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(BrandIcons.Assistant, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(80.dp))
            Text("Start a conversation", style = androidx.compose.material3.MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text("Select a model and type a message to begin", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
    }
}

@Composable
fun ChatMessageBubble(message: ChatMessage) {
    val colors = pllmColors()
    val isUser = message.role == "user"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 0.dp, max = 320.dp)
                .padding(16.dp)
                .background(if (isUser) colors.purple500 else colors.surfaceCard)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = message.role.capitalize(),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                        color = if (isUser) colors.onPrimary.copy(alpha = 0.7f) else colors.textTertiary
                    )
                )
                Text(
                    text = message.content,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                        color = if (isUser) colors.onPrimary else colors.textPrimary
                    )
                )
            }
        }
    }
}

@Composable
fun StudioInput(
    messageText: androidx.compose.runtime.MutableState<String>,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    isGenerating: Boolean,
    inferenceState: InferenceState
) {
    val colors = pllmColors()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        if (isGenerating) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = colors.purple500,
                    strokeWidth = 3.dp
                )
                Text(
                    text = "Generating… ${String.format("%.1f", inferenceState.generationSpeed)} tok/s",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                androidx.compose.material3.TextButton(onClick = onStop) {
                    Text("Stop", style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = colors.error)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.TextField(
                    value = messageText.value,
                    onValueChange = { messageText.value = it },
                    placeholder = { Text("Message…", color = colors.textTertiary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = TextFieldDefaults.textFieldColors(
                        containerColor = colors.surfaceCard,
                        focusedContainerColor = colors.surfaceElevated,
                        textColor = colors.textPrimary,
                        placeholderColor = colors.textTertiary,
                        focusedIndicatorColor = colors.purple500,
                        unfocusedIndicatorColor = colors.surfaceBorder
                    ),
                    shape = MaterialTheme.shapes.small,
                    singleLine = false,
                    maxLines = 5
                )
                androidx.compose.material3.IconButton(
                    onClick = { onSend(messageText.value) },
                    enabled = messageText.value.isNotBlank()
                ) {
                    Icon(BrandIcons.Send, contentDescription = "Send", tint = colors.purple500)
                }
            }
        }
    }
}

data class ChatMessage(
    val role: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

private fun sendMessage(
    text: String,
    messages: androidx.compose.runtime.MutableState<List<ChatMessage>>,
    inferenceState: InferenceState,
    inferenceEngine: com.dsdexdev.pllm.inference.api.InferenceEngine,
    isGenerating: androidx.compose.runtime.MutableState<Boolean>
) {
    if (text.isBlank() || isGenerating.value) return

    val userMessage = ChatMessage(role = "user", content = text)
    messages.value = messages.value + userMessage
    isGenerating.value = true

    // Generate response
    CoroutineScope(Dispatchers.IO).launch {
        val config = GenerationConfig(
            maxTokens = 2048,
            temperature = 0.7f,
            topP = 0.9f,
            stream = true
        )

        val prompt = buildPrompt(messages.value + userMessage)

        inferenceEngine.generateStream(prompt, config) { token ->
            // This would need to be handled on UI thread
        }.onSuccess { result ->
            val assistantMessage = ChatMessage(role = "assistant", content = result.text)
            messages.value = messages.value + assistantMessage
            isGenerating.value = false
        }.onFailure { error ->
            isGenerating.value = false
        }
    }
}

private fun buildPrompt(messages: List<ChatMessage>): String {
    val sb = StringBuilder()
    for (msg in messages) {
        sb.append("<|${msg.role}|>\n${msg.content}\n")
    }
    sb.append("<|assistant|>\n")
    return sb.toString()
}