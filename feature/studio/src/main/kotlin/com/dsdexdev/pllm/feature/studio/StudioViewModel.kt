package com.dsdexdev.pllm.feature.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsdexdev.pllm.core.common.GenerationConfig
import com.dsdexdev.pllm.core.common.GenerationResult
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.database.ConversationEntity
import com.dsdexdev.pllm.core.database.MessageEntity
import com.dsdexdev.pllm.core.database.PLLMDatabase
import com.dsdexdev.pllm.inference.api.InferenceEngine
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class StudioViewModel @Inject constructor(
    private val database: PLLMDatabase,
    private val inferenceEngine: InferenceEngine
) : ViewModel() {

    // Chat state
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    private val _currentConversationId = MutableStateFlow<String?>(null)
    val currentConversationId = _currentConversationId.asStateFlow()

    private val _generationSpeed = MutableStateFlow(0f)
    val generationSpeed = _generationSpeed.asStateFlow()

    // Inference state observation
    private val _inferenceState = MutableStateFlow<InferenceState>(InferenceState())
    val inferenceState = _inferenceState.asStateFlow()

    // System prompt
    private val _systemPrompt = MutableStateFlow("")
    val systemPrompt = _systemPrompt.asStateFlow()

    // Generation parameters
    private val _temperature = MutableStateFlow(0.7f)
    val temperature = _temperature.asStateFlow()

    private val _topP = MutableStateFlow(0.9f)
    val topP = _topP.asStateFlow()

    private val _topK = MutableStateFlow(40)
    val topK = _topK.asStateFlow()

    private val _maxTokens = MutableStateFlow(2048)
    val maxTokens = _maxTokens.asStateFlow()

    init {
        observeInferenceState()
    }

    private fun observeInferenceState() {
        viewModelScope.launch {
            inferenceEngine.stateFlow.collect { state ->
                _inferenceState.value = state
                _generationSpeed.value = state.generationSpeed
                if (!state.isGenerating && _isGenerating.value) {
                    _isGenerating.value = false
                }
            }
        }
    }

    // Start a new conversation
    fun newConversation(modelId: String? = null) {
        val conversationId = java.util.UUID.randomUUID().toString()
        _currentConversationId.value = conversationId
        _messages.value = emptyList()

        // Create conversation in database
        viewModelScope.launch {
            val entity = ConversationEntity(
                id = conversationId,
                title = "New Chat",
                modelId = modelId ?: inferenceEngine.state.currentModelId ?: "unknown",
                systemPrompt = _systemPrompt.value.ifBlank { null }
            )
            database.conversationDao().insert(entity)
        }
    }

    // Load existing conversation
    fun loadConversation(conversationId: String) {
        _currentConversationId.value = conversationId
        viewModelScope.launch {
            val msgs = database.messageDao().getByConversationId(conversationId)
            _messages.value = msgs.map { entity ->
                ChatMessage(
                    role = entity.role,
                    content = entity.content,
                    timestamp = entity.timestamp,
                    tokensUsed = entity.tokensUsed
                )
            }
        }
    }

    // Send message
    fun sendMessage(text: String) {
        if (text.isBlank() || _isGenerating.value) return

        val userMessage = ChatMessage(
            role = "user",
            content = text,
            timestamp = System.currentTimeMillis()
        )

        _messages.value = _messages.value + userMessage
        _isGenerating.value = true

        // Save user message
        _currentConversationId.value?.let { conversationId ->
            viewModelScope.launch {
                val entity = MessageEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    role = "user",
                    content = text,
                    timestamp = System.currentTimeMillis()
                )
                database.messageDao().insert(entity)
                updateConversationStats(conversationId)
            }
        }

        // Generate response
        viewModelScope.launch {
            generateResponse()
        }
    }

    private fun generateResponse() {
        val config = GenerationConfig(
            maxTokens = _maxTokens.value,
            temperature = _temperature.value,
            topP = _topP.value,
            topK = _topK.value,
            repeatPenalty = 1.1f,
            seed = -1,
            stopSequences = emptyList(),
            stream = true
        )

        val prompt = buildPrompt()

        inferenceEngine.generateStream(prompt, config) { token ->
            // This needs to be handled on the UI thread
            val currentMessages = _messages.value
            val lastIndex = currentMessages.lastIndex
            if (lastIndex >= 0 && currentMessages[lastIndex].role == "assistant") {
                val updated = currentMessages[lastIndex].copy(content = currentMessages[lastIndex].content + token)
                val newList = currentMessages.toMutableList()
                newList[lastIndex] = updated
                _messages.value = newList
            } else {
                val assistantMessage = ChatMessage(
                    role = "assistant",
                    content = token,
                    timestamp = System.currentTimeMillis()
                )
                _messages.value = _messages.value + assistantMessage
            }
        }.onSuccess { result ->
            _isGenerating.value = false
            saveAssistantMessage(result.text, result.tokensGenerated, result.generationTimeMs)
        }.onFailure { error ->
            _isGenerating.value = false
            // Handle error - could add error message to chat
        }
    }

    private fun buildPrompt(): String {
        val sb = StringBuilder()
        if (_systemPrompt.value.isNotBlank()) {
            sb.append("<|system|>\n${_systemPrompt.value}\n")
        }
        for (msg in _messages.value) {
            sb.append("<|${msg.role}|>\n${msg.content}\n")
        }
        sb.append("<|assistant|>\n")
        return sb.toString()
    }

    private fun saveAssistantMessage(text: String, tokens: Int, genTimeMs: Long) {
        _currentConversationId.value?.let { conversationId ->
            viewModelScope.launch {
                val entity = MessageEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    role = "assistant",
                    content = text,
                    timestamp = System.currentTimeMillis(),
                    tokensUsed = tokens,
                    generationTimeMs = genTimeMs
                )
                database.messageDao().insert(entity)
                updateConversationStats(conversationId)
            }
        }
    }

    private fun updateConversationStats(conversationId: String) {
        viewModelScope.launch {
            val msgs = database.messageDao().getByConversationId(conversationId)
            val messageCount = msgs.size
            val totalTokens = msgs.sumOf { it.tokensUsed.toLong() }
            database.conversationDao().updateStats(conversationId, messageCount, totalTokens, System.currentTimeMillis())
        }
    }

    // Update conversation title from first user message
    fun updateConversationTitle(title: String) {
        _currentConversationId.value?.let { conversationId ->
            viewModelScope.launch {
                database.conversationDao().updateTitle(conversationId, title, System.currentTimeMillis())
            }
        }
    }

    // Stop generation
    fun stopGeneration() {
        inferenceEngine.cancelGeneration()
        _isGenerating.value = false
    }

    // Setters for generation parameters
    fun setSystemPrompt(prompt: String) { _systemPrompt.value = prompt }
    fun setTemperature(temp: Float) { _temperature.value = temp.coerceIn(0f, 2f) }
    fun setTopP(p: Float) { _topP.value = p.coerceIn(0f, 1f) }
    fun setTopK(k: Int) { _topK.value = k.coerceIn(1, 100) }
    fun setMaxTokens(tokens: Int) { _maxTokens.value = tokens.coerceIn(1, 8192) }
}

/**
 * Chat message with metadata
 */
data class ChatMessage(
    val role: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val tokensUsed: Int = 0,
    val generationTimeMs: Long = 0
) {
    fun copy(role: String = this.role,
             content: String = this.content,
             timestamp: Long = this.timestamp,
             tokensUsed: Int = this.tokensUsed,
             generationTimeMs: Long = this.generationTimeMs): ChatMessage {
        return ChatMessage(role, content, timestamp, tokensUsed, generationTimeMs)
    }
}