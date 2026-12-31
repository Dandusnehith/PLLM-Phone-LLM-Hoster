package com.dsdexdev.pllm.core.common

import kotlinx.serialization.Serializable

/**
 * Inference engine state and performance metrics.
 */
@Serializable
data class InferenceState(
    val isModelLoaded: Boolean = false,
    val currentModelId: String? = null,
    val loadedModelPath: String? = null,
    val contextLength: Int = 0,
    val memoryUsedBytes: Long = 0,
    val kvCacheSizeBytes: Long = 0,
    val isGenerating: Boolean = false,
    val tokensGenerated: Long = 0,
    val generationSpeed: Float = 0f, // tokens per second
    val promptProcessingSpeed: Float = 0f, // tokens per second
    val lastError: String? = null,
    val backend: InferenceBackend = InferenceBackend.CPU,
    val threadCount: Int = 4,
    val gpuLayers: Int = 0
) {
    val memoryUsedMB: Double get() = memoryUsedBytes / (1024.0 * 1024.0)
    val kvCacheSizeMB: Double get() = kvCacheSizeBytes / (1024.0 * 1024.0)
}

@Serializable
enum class InferenceBackend {
    CPU,
    VULKAN,
    METAL,
    CUDA,
    NNAPI,
    QUALCOMM_QNN,
    UNKNOWN
}

@Serializable
data class GenerationConfig(
    val maxTokens: Int = 2048,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val topK: Int = 40,
    val repeatPenalty: Float = 1.1f,
    val seed: Long = -1,
    val stopSequences: List<String> = emptyList(),
    val stream: Boolean = true,
    val grammar: String? = null
)

@Serializable
data class GenerationResult(
    val text: String,
    val tokensGenerated: Int,
    val generationTimeMs: Long,
    val promptTokens: Int,
    val tokensPerSecond: Float,
    val finishReason: FinishReason = FinishReason.STOP
)

@Serializable
enum class FinishReason {
    STOP,
    LENGTH,
    ERROR,
    CANCELLED
}

@Serializable
data class TokenProbability(
    val token: String,
    val probability: Float,
    val logProb: Float
)