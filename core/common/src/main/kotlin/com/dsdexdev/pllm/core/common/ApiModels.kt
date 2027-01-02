package com.dsdexdev.pllm.core.common

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * OpenAI-compatible API models.
 */
@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Float? = null,
    val top_p: Float? = null,
    val top_k: Int? = null,
    val max_tokens: Int? = null,
    val stream: Boolean? = null,
    val stop: List<String>? = null,
    val presence_penalty: Float? = null,
    val frequency_penalty: Float? = null,
    val seed: Long? = null,
    val response_format: ResponseFormat? = null,
    val tools: List<Tool>? = null,
    val tool_choice: JsonElement? = null
)

@Serializable
data class ChatMessage(
    val role: String,
    val content: String?,
    val name: String? = null,
    val tool_calls: List<ToolCall>? = null,
    val tool_call_id: String? = null
)

@Serializable
data class ToolCall(
    val id: String,
    val type: String = "function",
    val function: FunctionCall
)

@Serializable
data class FunctionCall(
    val name: String,
    val arguments: String
)

@Serializable
data class ResponseFormat(
    val type: String = "text"
)

@Serializable
data class Tool(
    val type: String = "function",
    val function: FunctionDefinition
)

@Serializable
data class FunctionDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, JsonElement>
)

@Serializable
data class ChatCompletionResponse(
    val id: String = "chatcmpl-${java.util.UUID.randomUUID()}",
    val `object`: String = "chat.completion",
    val created: Long = System.currentTimeMillis() / 1000,
    val model: String,
    val choices: List<ChatChoice>,
    val usage: Usage
)

@Serializable
data class ChatChoice(
    val index: Int,
    val message: ChatMessage,
    val finish_reason: String? = null,
    val logprobs: LogProbs? = null
)

@Serializable
data class LogProbs(
    val content: List<TokenLogProb>? = null
)

@Serializable
data class TokenLogProb(
    val token: String,
    val logprob: Float,
    val bytes: List<Int>? = null
)

@Serializable
data class Usage(
    val prompt_tokens: Int,
    val completion_tokens: Int,
    val total_tokens: Int
)

@Serializable
data class ChatCompletionChunk(
    val id: String = "chatcmpl-${java.util.UUID.randomUUID()}",
    val `object`: String = "chat.completion.chunk",
    val created: Long = System.currentTimeMillis() / 1000,
    val model: String,
    val choices: List<ChatChunkChoice>
)

@Serializable
data class ChatChunkChoice(
    val index: Int,
    val delta: ChatDelta,
    val finish_reason: String? = null,
    val logprobs: LogProbs? = null
)

@Serializable
data class ChatDelta(
    val role: String? = null,
    val content: String? = null,
    val tool_calls: List<ToolCall>? = null
)

@Serializable
data class CompletionRequest(
    val model: String,
    val prompt: String,
    val temperature: Float? = null,
    val top_p: Float? = null,
    val max_tokens: Int? = null,
    val stream: Boolean? = null,
    val stop: List<String>? = null,
    val seed: Long? = null
)

@Serializable
data class CompletionResponse(
    val id: String = "cmpl-${java.util.UUID.randomUUID()}",
    val `object`: String = "text_completion",
    val created: Long = System.currentTimeMillis() / 1000,
    val model: String,
    val choices: List<CompletionChoice>,
    val usage: Usage
)

@Serializable
data class CompletionChoice(
    val text: String,
    val index: Int,
    val finish_reason: String? = null,
    val logprobs: LogProbs? = null
)

@Serializable
data class EmbeddingRequest(
    val model: String,
    val input: List<String>,
    val encoding_format: String? = null
)

@Serializable
data class EmbeddingResponse(
    val `object`: String = "list",
    val data: List<EmbeddingData>,
    val model: String,
    val usage: Usage
)

@Serializable
data class EmbeddingData(
    val `object`: String = "embedding",
    val embedding: List<Float>,
    val index: Int
)

@Serializable
data class ModelListResponse(
    val `object`: String = "list",
    val data: List<ModelData>
)

@Serializable
data class ModelData(
    val id: String,
    val `object`: String = "model",
    val created: Long = System.currentTimeMillis() / 1000,
    val owned_by: String = "pllm"
)

@Serializable
data class HealthResponse(
    val status: String = "ok",
    val version: String = "1.0.0",
    val model_loaded: Boolean = false,
    val model_name: String? = null,
    val uptime_ms: Long = 0
)

@Serializable
data class ErrorResponse(
    val error: ApiError
)

@Serializable
data class ApiError(
    val message: String,
    val type: String = "error",
    val code: String? = null,
    val param: String? = null
)