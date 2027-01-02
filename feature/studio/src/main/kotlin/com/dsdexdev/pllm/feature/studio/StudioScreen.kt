package com.dsdexdev.pllm.feature.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.database.ModelEntity
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.components.StatusType
import com.dsdexdev.pllm.core.designsystem.theme.*
import com.dsdexdev.pllm.data.AppDependencies
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Studio Screen - AI Chat Interface
 */

@Composable
fun StudioScreen(
    viewModel: AppDependencies,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = pllmColors()
    val scope = rememberCoroutineScope()

    val studioViewModel: StudioViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = modelClass.cast(
            StudioViewModel(com.dsdexdev.pllm.core.database.PLLMDatabase.getInstance(context), viewModel.inferenceEngine)
        )!!
    })

    val inferenceState by viewModel.inferenceEngine.stateFlow.collectAsStateWithLifecycle(initialValue = InferenceState())
    val messages by studioViewModel.messages.collectAsStateWithLifecycle(initialValue = emptyList())
    val isGenerating by studioViewModel.isGenerating.collectAsStateWithLifecycle(initialValue = false)
    val messageText = remember { mutableStateOf("") }

    val showModelPicker = remember { mutableStateOf(false) }
    val showSettings = remember { mutableStateOf(false) }

    val downloadedModels by viewModel.databaseRepository.downloadedModels
        .map { entities -> entities.map { it.toModelInfo() } }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val systemPrompt by studioViewModel.systemPrompt.collectAsStateWithLifecycle(initialValue = "")
    val temperature by studioViewModel.temperature.collectAsStateWithLifecycle(initialValue = 0.7f)
    val topP by studioViewModel.topP.collectAsStateWithLifecycle(initialValue = 0.9f)
    val topK by studioViewModel.topK.collectAsStateWithLifecycle(initialValue = 40)
    val maxTokens by studioViewModel.maxTokens.collectAsStateWithLifecycle(initialValue = 2048)

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        StudioHeader(
            inferenceState = inferenceState,
            selectedModel = inferenceState.currentModelId,
            onModelClick = { showModelPicker.value = true },
            onSettingsClick = { showSettings.value = true },
            onNewChatClick = { studioViewModel.newConversation() }
        )

        Box(modifier = Modifier.fillMaxSize().weight(1f).padding(16.dp)) {
            if (messages.isEmpty()) {
                EmptyChatState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    reverseLayout = true
                ) {
                    items(messages.reversed()) { message ->
                        ChatMessageBubble(message = message)
                    }
                }
            }
        }

        StudioInput(
            messageText = messageText,
            onSend = { text -> studioViewModel.sendMessage(text) },
            onStop = { studioViewModel.stopGeneration() },
            isGenerating = isGenerating,
            inferenceState = inferenceState
        )
    }

    if (showModelPicker.value) {
        ModelPickerDialog(
            models = downloadedModels,
            selectedModel = inferenceState.currentModelId,
            onModelSelect = { model ->
                studioViewModel.newConversation(model.id)
                showModelPicker.value = false
            },
            onDismiss = { showModelPicker.value = false }
        )
    }

    if (showSettings.value) {
        StudioSettingsDialog(
            systemPrompt = systemPrompt,
            temperature = temperature,
            topP = topP,
            topK = topK,
            maxTokens = maxTokens,
            onSystemPromptChange = { studioViewModel.setSystemPrompt(it) },
            onTemperatureChange = { studioViewModel.setTemperature(it) },
            onTopPChange = { studioViewModel.setTopP(it) },
            onTopKChange = { studioViewModel.setTopK(it) },
            onMaxTokensChange = { studioViewModel.setMaxTokens(it) },
            onDismiss = { showSettings.value = false }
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("AI Studio", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
            Text(
                text = selectedModel ?: "No model loaded",
                style = MaterialTheme.typography.bodySmall,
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
            IconButton(onClick = onModelClick) {
                Icon(Icons.Default.Psychology, contentDescription = "Select Model", tint = colors.textSecondary)
            }
            IconButton(onClick = onNewChatClick) {
                Icon(Icons.Default.Add, contentDescription = "New Chat", tint = colors.textSecondary)
            }
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = colors.textSecondary)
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
            Icon(Icons.Default.Assistant, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(80.dp))
            Text("Start a conversation", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text("Select a model and type a message to begin", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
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
                val roleText: String = message.role.replaceFirstChar { it.uppercase() }
                val contentText: String = message.content
                androidx.compose.material3.Text(
                    text = roleText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isUser) colors.onPrimary.copy(alpha = 0.7f) else colors.textTertiary
                    )
                )
                androidx.compose.material3.Text(
                    text = contentText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (isUser) colors.onPrimary else colors.textPrimary
                    )
                )
            }
        }
    }
}

@Composable
fun StudioInput(
    messageText: MutableState<String>,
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
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = colors.purple500,
                    strokeWidth = 3.dp
                )
                Text(
                    text = "Generating… ${String.format("%.1f", inferenceState.generationSpeed)} tok/s",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                TextButton(onClick = onStop) {
                    Text("Stop", style = MaterialTheme.typography.labelMedium, color = colors.error)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = messageText.value,
                    onValueChange = { messageText.value = it },
                    placeholder = { Text("Message…", color = colors.textTertiary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = TextFieldDefaults.colors(
                        unfocusedContainerColor = colors.surfaceCard,
                        focusedContainerColor = colors.surfaceElevated,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.purple500,
                        focusedPlaceholderColor = colors.textTertiary,
                        unfocusedPlaceholderColor = colors.textTertiary
                    ),
                    shape = MaterialTheme.shapes.small,
                    singleLine = false,
                    maxLines = 5
                )
                IconButton(
                    onClick = { onSend(messageText.value) },
                    enabled = messageText.value.isNotBlank()
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = colors.purple500)
                }
            }
        }
    }
}

@Composable
fun ModelPickerDialog(
    models: List<ModelInfo>,
    selectedModel: String?,
    onModelSelect: (ModelInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = pllmColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Model", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = {
            if (models.isEmpty()) {
                Text("No models downloaded. Go to Models tab to download models.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            } else {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    models.forEach { model ->
                        val isSelected = model.id == selectedModel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .background(if (isSelected) colors.purple500.copy(alpha = 0.1f) else Color.Transparent)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onModelSelect(model) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.purple500)
                            ) {
                                Icon(Icons.Default.Psychology, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp).align(Alignment.Center))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(model.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("${model.architecture.name} • ${model.quantization.name}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = colors.purple500, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun StudioSettingsDialog(
    systemPrompt: String,
    temperature: Float,
    topP: Float,
    topK: Int,
    maxTokens: Int,
    onSystemPromptChange: (String) -> Unit,
    onTemperatureChange: (Float) -> Unit,
    onTopPChange: (Float) -> Unit,
    onTopKChange: (Int) -> Unit,
    onMaxTokensChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = pllmColors()
    val systemPromptText = remember { mutableStateOf(systemPrompt) }
    val temperatureValue = remember { mutableStateOf(temperature) }
    val topPValue = remember { mutableStateOf(topP) }
    val topKValue = remember { mutableStateOf(topK) }
    val maxTokensValue = remember { mutableStateOf(maxTokens) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generation Settings", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("System Prompt", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    TextField(
                        value = systemPromptText.value,
                        onValueChange = { systemPromptText.value = it; onSystemPromptChange(it) },
                        placeholder = { Text("Optional system prompt…", color = colors.textTertiary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            unfocusedContainerColor = colors.surfaceCard,
                            focusedContainerColor = colors.surfaceElevated,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.purple500
                        ),
                        shape = MaterialTheme.shapes.small,
                        singleLine = false,
                        maxLines = 3
                    )
                }

                SettingSlider(
                    label = "Temperature",
                    value = temperatureValue.value,
                    min = 0f,
                    max = 2f,
                    step = 0.1f,
                    onValueChange = { temperatureValue.value = it; onTemperatureChange(it) },
                    valueFormat = "%.1f"
                )

                SettingSlider(
                    label = "Top P",
                    value = topPValue.value,
                    min = 0f,
                    max = 1f,
                    step = 0.05f,
                    onValueChange = { topPValue.value = it; onTopPChange(it) },
                    valueFormat = "%.2f"
                )

                SettingSlider(
                    label = "Top K",
                    value = topKValue.value.toFloat(),
                    min = 1f,
                    max = 100f,
                    step = 1f,
                    onValueChange = { topKValue.value = it.toInt(); onTopKChange(it.toInt()) },
                    valueFormat = "%.0f"
                )

                SettingSlider(
                    label = "Max Tokens",
                    value = maxTokensValue.value.toFloat(),
                    min = 1f,
                    max = 8192f,
                    step = 128f,
                    onValueChange = { maxTokensValue.value = it.toInt(); onMaxTokensChange(it.toInt()) },
                    valueFormat = "%.0f"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun SettingSlider(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    step: Float,
    onValueChange: (Float) -> Unit,
    valueFormat: String
) {
    val colors = pllmColors()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text(String.format(valueFormat, value), style = MaterialTheme.typography.bodyMedium, color = colors.purple500)
        }
        Slider(
            modifier = Modifier.fillMaxWidth(),
            value = value,
            onValueChange = onValueChange,
            valueRange = min..max,
            steps = ((max - min) / step).toInt(),
            colors = SliderDefaults.colors(
                thumbColor = colors.purple500,
                activeTrackColor = colors.purple500,
                inactiveTrackColor = colors.surfaceBorder
            )
        )
    }
}