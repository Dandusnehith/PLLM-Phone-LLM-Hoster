package com.dsdexdev.pllm.server.api

import com.dsdexdev.pllm.core.common.*
import com.dsdexdev.pllm.core.common.GenerationConfig
import com.dsdexdev.pllm.core.common.InferenceBackend
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import com.dsdexdev.pllm.inference.api.InferenceEngine
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.channels.consumeEach
import kotlinx.serialization.encodeToString
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID

/**
 * PLLM Server API Routes
 * OpenAI-compatible REST API
 */
class ApiRoutes(
    private val inferenceEngine: InferenceEngine,
    private val serverConfig: ServerConfigProvider,
    private val modelProvider: ModelProvider
) {

    fun Route.apiRoutes() {
        // Health check
        get("/health") {
            val state = inferenceEngine.state
            call.respond(HealthResponse(
                status = if (state.isModelLoaded) "ok" else "no_model",
                model_loaded = state.isModelLoaded,
                model_name = state.currentModelId,
                uptime_ms = System.currentTimeMillis() - serverConfig.startTime
            ))
        }

        // Models list
        get("/v1/models") {
            val models = modelProvider.getAvailableModels()
            val modelData = models.map { model ->
                ModelData(
                    id = model.id,
                    created = 0L,
                    owned_by = model.author
                )
            }
            call.respond(ModelListResponse(data = modelData))
        }

        // Model detail
        get("/v1/models/{model_id}") {
            val modelId = call.parameters["model_id"] ?: return@get call.respondError(404, "Model not found")
            modelProvider.getModel(modelId)?.let { model ->
                call.respond(ModelData(
                    id = model.id,
                    created = 0L,
                    owned_by = model.author
                ))
            } ?: call.respondError(404, "Model not found")
        }

        // Chat completions
        post("/v1/chat/completions") {
            val request = call.receive<ChatCompletionRequest>()
            handleChatCompletion(request)
        }

        // Completions
        post("/v1/completions") {
            val request = call.receive<CompletionRequest>()
            handleCompletion(request)
        }

        // Embeddings
        post("/v1/embeddings") {
            val request = call.receive<EmbeddingRequest>()
            call.respondError(501, "Embeddings not implemented")
        }
    }

    private suspend fun RoutingContext.handleChatCompletion(request: ChatCompletionRequest) {
        // Validate model
        val model = modelProvider.getModel(request.model) ?: run {
            call.respondError(404, ErrorResponse(ApiError("Model not found: ${request.model}", "model_not_found")))
            return@handleChatCompletion
        }

        // Check if model is loaded
        if (!inferenceEngine.isModelLoaded() || inferenceEngine.state.currentModelId != request.model) {
            call.respondError(400, ErrorResponse(ApiError("Model not loaded: ${request.model}", "model_not_loaded")))
            return@handleChatCompletion
        }

        // Convert messages to prompt
        val prompt = convertMessagesToPrompt(request.messages)

        val config = GenerationConfig(
            maxTokens = request.max_tokens ?: 2048,
            temperature = request.temperature ?: 0.7f,
            topP = request.top_p ?: 0.9f,
            topK = request.top_k ?: 40,
            repeatPenalty = 1.1f,
            seed = request.seed ?: -1,
            stopSequences = request.stop ?: emptyList(),
            stream = request.stream ?: false
        )

        if (config.stream) {
            handleStreamingChatCompletion(request, prompt, config)
        } else {
            handleNonStreamingChatCompletion(request, prompt, config)
        }
    }

    private suspend fun RoutingContext.handleNonStreamingChatCompletion(
        request: ChatCompletionRequest,
        prompt: String,
        config: GenerationConfig
    ) {
        val result = inferenceEngine.generate(prompt, config)
        result.onSuccess { generationResult ->
            val response = ChatCompletionResponse(
                model = request.model,
                choices = listOf(ChatChoice(
                    index = 0,
                    message = ChatMessage(role = "assistant", content = generationResult.text),
                    finish_reason = generationResult.finishReason.name.lowercase()
                )),
                usage = Usage(
                    prompt_tokens = generationResult.promptTokens,
                    completion_tokens = generationResult.tokensGenerated,
                    total_tokens = generationResult.promptTokens + generationResult.tokensGenerated
                )
            )
            call.respond(response)
        }.onFailure { error ->
            call.respondError(500, ErrorResponse(ApiError("Generation failed: ${error.message}", "generation_failed")))
        }
    }

    private suspend fun RoutingContext.handleStreamingChatCompletion(
        request: ChatCompletionRequest,
        prompt: String,
        config: GenerationConfig
    ) {
        // Set SSE headers
        call.response.headers.append("Content-Type", "text/event-stream")
        call.response.headers.append("Cache-Control", "no-cache")
        call.response.headers.append("Connection", "keep-alive")

        val channel = Channel<String>(100)
        val completionId = "chatcmpl-${UUID.randomUUID()}"
        val created = Instant.now().epochSecond

        // Send initial chunk
        val initialChunk = ChatCompletionChunk(
            id = completionId,
            model = request.model,
            choices = listOf(ChatChunkChoice(
                index = 0,
                delta = ChatDelta(role = "assistant")
            ))
        )
        channel.send("data: ${Json.encodeToString(initialChunk)}\n\n")

        // Start generation
        val job = kotlinx.coroutines.GlobalScope.launch {
            val result = inferenceEngine.generateStream(prompt, config) { token ->
                val chunk = ChatCompletionChunk(
                    id = completionId,
                    model = request.model,
                    choices = listOf(ChatChunkChoice(
                        index = 0,
                        delta = ChatDelta(content = token)
                    ))
                )
                channel.trySendBlocking("data: ${Json.encodeToString(chunk)}\n\n").getOrThrow()
            }

            result.onSuccess { generationResult ->
                val finalChunk = ChatCompletionChunk(
                    id = completionId,
                    model = request.model,
                    choices = listOf(ChatChunkChoice(
                        index = 0,
                        delta = ChatDelta(),
                        finish_reason = generationResult.finishReason.name.lowercase()
                    ))
                )
                channel.send("data: ${Json.encodeToString(finalChunk)}\n\n")
                channel.send("data: [DONE]\n\n")
                channel.close()
            }.onFailure { error ->
                val errorChunk = ChatCompletionChunk(
                    id = completionId,
                    model = request.model,
                    choices = listOf(ChatChunkChoice(
                        index = 0,
                        delta = ChatDelta(),
                        finish_reason = "error"
                    ))
                )
                channel.send("data: ${Json.encodeToString(errorChunk)}\n\n")
                channel.send("data: [DONE]\n\n")
                channel.close()
            }
        }

        // Stream response
        call.respondTextWriter(contentType = ContentType.Text.EventStream) {
            channel.consumeEach { line ->
                write(line)
                flush()
            }
        }
        job.cancel()
    }

    private suspend fun RoutingContext.handleCompletion(request: CompletionRequest) {
        val model = modelProvider.getModel(request.model) ?: run {
            call.respondError(404, ErrorResponse(ApiError("Model not found: ${request.model}", "model_not_found")))
            return@handleCompletion
        }

        if (!inferenceEngine.isModelLoaded() || inferenceEngine.state.currentModelId != request.model) {
            call.respondError(400, ErrorResponse(ApiError("Model not loaded: ${request.model}", "model_not_loaded")))
            return@handleCompletion
        }

        val config = GenerationConfig(
            maxTokens = request.max_tokens ?: 2048,
            temperature = request.temperature ?: 0.7f,
            topP = request.top_p ?: 0.9f,
            topK = 40,
            repeatPenalty = 1.1f,
            seed = request.seed ?: -1,
            stopSequences = request.stop ?: emptyList(),
            stream = request.stream ?: false
        )

        if (config.stream) {
            // Streaming completion
            call.response.headers.append("Content-Type", "text/event-stream")
            call.response.headers.append("Cache-Control", "no-cache")
            call.response.headers.append("Connection", "keep-alive")

            val channel = Channel<String>(100)
            val completionId = "cmpl-${UUID.randomUUID()}"
            val created = Instant.now().epochSecond

            val job = kotlinx.coroutines.GlobalScope.launch {
                val result = inferenceEngine.generateStream(request.prompt, config) { token ->
                    val chunk = CompletionResponse(
                        id = completionId,
                        model = request.model,
                        choices = listOf(CompletionChoice(
                            text = token,
                            index = 0,
                            finish_reason = null
                        )),
                        usage = Usage(0, 0, 0)
                    )
                    channel.trySendBlocking("data: ${Json.encodeToString(chunk)}\n\n").getOrThrow()
                }

                result.onSuccess { generationResult ->
                    val finalChunk = CompletionResponse(
                        id = completionId,
                        model = request.model,
                        choices = listOf(CompletionChoice(
                            text = "",
                            index = 0,
                            finish_reason = generationResult.finishReason.name.lowercase()
                        )),
                        usage = Usage(
                            prompt_tokens = generationResult.promptTokens,
                            completion_tokens = generationResult.tokensGenerated,
                            total_tokens = generationResult.promptTokens + generationResult.tokensGenerated
                        )
                    )
                    channel.send("data: ${Json.encodeToString(finalChunk)}\n\n")
                    channel.send("data: [DONE]\n\n")
                    channel.close()
                }.onFailure { error ->
                    channel.send("data: [DONE]\n\n")
                    channel.close()
                }
            }

            call.respondTextWriter(contentType = ContentType.Text.EventStream) {
                channel.consumeEach { line ->
                    write(line)
                    flush()
                }
            }
            job.cancel()
        } else {
            val result = inferenceEngine.generate(request.prompt, config)
            result.onSuccess { generationResult ->
                val response = CompletionResponse(
                    model = request.model,
                    choices = listOf(CompletionChoice(
                        text = generationResult.text,
                        index = 0,
                        finish_reason = generationResult.finishReason.name.lowercase()
                    )),
                    usage = Usage(
                        prompt_tokens = generationResult.promptTokens,
                        completion_tokens = generationResult.tokensGenerated,
                        total_tokens = generationResult.promptTokens + generationResult.tokensGenerated
                    )
                )
                call.respond(response)
            }.onFailure { error ->
                call.respondError(500, ErrorResponse(ApiError("Generation failed: ${error.message}", "generation_failed")))
            }
        }
    }

    private fun convertMessagesToPrompt(messages: List<ChatMessage>): String {
        val sb = StringBuilder()
        for (msg in messages) {
            when (msg.role) {
                "system" -> sb.append("<|system|>\n${msg.content}\n")
                "user" -> sb.append("<|user|>\n${msg.content}\n")
                "assistant" -> sb.append("<|assistant|>\n${msg.content}\n")
                else -> sb.append("<|${msg.role}|>\n${msg.content}\n")
            }
        }
        sb.append("<|assistant|>\n")
        return sb.toString()
    }
}

/**
 * Server configuration provider
 */
interface ServerConfigProvider {
    val startTime: Long
    val port: Int
    val bindAddress: String
    val apiKey: String
    val requireAuth: Boolean
    val maxConcurrentRequests: Int
    val requestTimeoutMs: Int
}

/**
 * Model provider interface
 */
interface ModelProvider {
    suspend fun getAvailableModels(): List<ModelInfo>
    suspend fun getModel(id: String): ModelInfo?
}

/**
 * Authentication plugin for Ktor
 */
fun Application.configureAuth(configProvider: ServerConfigProvider) {
    if (!configProvider.requireAuth) return
    install(Authentication) {
        bearer("api-key") {
            authenticate { credential ->
                if (configProvider.apiKey.isNotEmpty() && java.security.MessageDigest.isEqual(
                    credential.token.toByteArray(), configProvider.apiKey.toByteArray()))
                    UserIdPrincipal("api-client") else null
            }
        }
    }
}

private suspend fun ApplicationCall.respondError(status: Int, message: String) =
    respond(HttpStatusCode.fromValue(status), ErrorResponse(ApiError(message, "request_error")))
private suspend fun ApplicationCall.respondError(status: Int, error: ErrorResponse) =
    respond(HttpStatusCode.fromValue(status), error)
