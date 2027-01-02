package com.dsdexdev.pllm.inference.api

import com.dsdexdev.pllm.core.common.GenerationConfig
import com.dsdexdev.pllm.core.common.GenerationResult
import com.dsdexdev.pllm.core.common.InferenceBackend
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import kotlinx.coroutines.flow.Flow

/**
 * Inference Engine Interface
 * Abstracts the underlying inference implementation (llama.cpp, etc.)
 */
interface InferenceEngine {

    /**
     * Current state of the inference engine
     */
    val state: InferenceState

    /**
     * State as a Flow for reactive UI updates
     */
    val stateFlow: Flow<InferenceState>

    /**
     * Load a model from the given path
     */
    suspend fun loadModel(model: ModelInfo, settings: InferenceSettings): Result<Unit>

    /**
     * Unload the currently loaded model
     */
    suspend fun unloadModel(): Result<Unit>

    /**
     * Generate text from a prompt
     */
    suspend fun generate(prompt: String, config: GenerationConfig): Result<GenerationResult>

    /**
     * Generate text with streaming callbacks
     */
    suspend fun generateStream(
        prompt: String,
        config: GenerationConfig,
        onToken: (String) -> Unit
    ): Result<GenerationResult>

    /**
     * Cancel any ongoing generation
     */
    fun cancelGeneration(): Result<Unit>

    /**
     * Tokenize text
     */
    suspend fun tokenize(text: String): Result<List<Int>>

    /**
     * Detokenize tokens
     */
    suspend fun detokenize(tokens: List<Int>): Result<String>

    /**
     * Get model info for currently loaded model
     */
    suspend fun getModelInfo(): Result<ModelInfo?>

    /**
     * Check if model is loaded
     */
    fun isModelLoaded(): Boolean

    /**
     * Get current memory usage
     */
    suspend fun getMemoryUsage(): Result<MemoryUsage>

    /**
     * Warm up the model (pre-fill KV cache if needed)
     */
    suspend fun warmUp(): Result<Unit>

    /**
     * Get supported backends for this device
     */
    fun getSupportedBackends(): List<InferenceBackend>

    /**
     * Set active backend
     */
    suspend fun setBackend(backend: InferenceBackend): Result<Unit>

    /**
     * Shutdown the engine
     */
    fun shutdown()
}

/**
 * Inference settings for model loading
 */
data class InferenceSettings(
    val contextLength: Int = 4096,
    val maxTokens: Int = 2048,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val topK: Int = 40,
    val repeatPenalty: Float = 1.1f,
    val threadCount: Int = 4,
    val seed: Long = -1,
    val batchSize: Int = 512,
    val useMlock: Boolean = true,
    val useMmap: Boolean = true,
    val numa: Boolean = false,
    val gpuLayers: Int = 0,
    val splitMode: SplitMode = SplitMode.NONE,
    val mainGpu: Int = 0,
    val tensorSplit: List<Float> = emptyList(),
    val backend: InferenceBackend = InferenceBackend.CPU,
    val ropeFreqBase: Float = 10000.0f,
    val ropeFreqScale: Float = 1.0f
) {
    companion object {
        fun default(): InferenceSettings = InferenceSettings()
    }
}

enum class SplitMode {
    NONE, LAYER, ROW
}

/**
 * Memory usage information
 */
data class MemoryUsage(
    val modelSizeBytes: Long,
    val kvCacheSizeBytes: Long,
    val contextSizeBytes: Long,
    val totalAllocatedBytes: Long,
    val availableBytes: Long,
    val peakUsageBytes: Long
) {
    val modelSizeMB: Double get() = modelSizeBytes / (1024.0 * 1024.0)
    val kvCacheSizeMB: Double get() = kvCacheSizeBytes / (1024.0 * 1024.0)
    val totalAllocatedMB: Double get() = totalAllocatedBytes / (1024.0 * 1024.0)
}

/**
 * Inference Engine Factory
 */
interface InferenceEngineFactory {
    fun createEngine(context: android.content.Context): InferenceEngine
    fun getSupportedBackends(): List<InferenceBackend>
}

/**
 * Inference errors
 */
sealed class InferenceError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    data class ModelLoadFailed(override val message: String, override val cause: Throwable? = null) : InferenceError(message, cause)
    data class ModelNotFound(override val message: String) : InferenceError(message)
    data class OutOfMemory(override val message: String, val requiredBytes: Long, val availableBytes: Long) : InferenceError(message)
    data class GenerationFailed(override val message: String, override val cause: Throwable? = null) : InferenceError(message, cause)
    data class BackendNotSupported(override val message: String) : InferenceError(message)
    data class InvalidConfiguration(override val message: String) : InferenceError(message)
    data class AlreadyLoaded(override val message: String) : InferenceError(message)
    data class NotLoaded(override val message: String) : InferenceError(message)
    data class Cancelled(override val message: String) : InferenceError(message)
    data class TokenizationFailed(override val message: String, override val cause: Throwable? = null) : InferenceError(message, cause)
    data class InitializationFailed(override val message: String, override val cause: Throwable? = null) : InferenceError(message, cause)
}

/**
 * Extension functions for Result with InferenceError
 */
fun <T> Result<T>.mapInferenceError(): Result<T> = this