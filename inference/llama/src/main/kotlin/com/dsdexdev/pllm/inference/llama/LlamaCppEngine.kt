package com.dsdexdev.pllm.inference.llama

import android.content.Context
import com.dsdexdev.pllm.core.common.GenerationConfig
import com.dsdexdev.pllm.core.common.GenerationResult
import com.dsdexdev.pllm.core.common.InferenceBackend
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import com.dsdexdev.pllm.inference.api.InferenceEngine
import com.dsdexdev.pllm.inference.api.InferenceError
import com.dsdexdev.pllm.inference.api.InferenceSettings
import com.dsdexdev.pllm.inference.api.MemoryUsage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LlamaCppEngine(private val context: Context) : InferenceEngine {

    companion object {
        private var libraryLoaded = false
        fun loadLibrary() {
            if (!libraryLoaded) {
                try {
                    System.loadLibrary("pllm_inference")
                    libraryLoaded = true
                } catch (e: UnsatisfiedLinkError) {
                    // Library not found - will be handled gracefully
                    libraryLoaded = false
                }
            }
        }
    }

    external fun nativeInit(): Int
    external fun nativeLoadModel(
        path: String, contextLength: Int, threadCount: Int, gpuLayers: Int,
        useMlock: Boolean, useMmap: Boolean, batchSize: Int,
        ropeFreqBase: Float, ropeFreqScale: Float
    ): Int
    external fun nativeUnloadModel(): Int
    external fun nativeGenerate(
        prompt: String, maxTokens: Int, temperature: Float, topP: Float,
        topK: Int, repeatPenalty: Float, seed: Long, stopSequences: Array<String>
    ): String
    external fun nativeGenerateStream(
        prompt: String, maxTokens: Int, temperature: Float, topP: Float,
        topK: Int, repeatPenalty: Float, seed: Long, stopSequences: Array<String>,
        callback: StreamCallback
    ): Int
    external fun nativeCancelGeneration(): Int
    external fun nativeTokenize(text: String): IntArray
    external fun nativeDetokenize(tokens: IntArray): String
    external fun nativeGetMemoryUsage(): LongArray
    external fun nativeGetModelInfo(): String // JSON
    external fun nativeWarmUp(): Int
    external fun nativeShutdown(): Int

    private val _state = MutableStateFlow(InferenceState())
    override val stateFlow = _state.asStateFlow()
    override val state: InferenceState get() = _state.value

    private var currentModel: ModelInfo? = null
    private var currentSettings: InferenceSettings? = null
    private val generationJob = Job()
    private val scope = CoroutineScope(Dispatchers.IO + generationJob)
    private var isInitialized = false
    private var initializationError: String? = null

    interface StreamCallback {
        fun onToken(token: String)
        fun onComplete(result: String)
        fun onError(error: String)
    }

    init {
        // Load library but defer native initialization to when actually needed
        LlamaCppEngine.loadLibrary()
        // Don't call initialize() here - do it lazily when needed
    }

    private fun ensureInitialized(): Result<Unit> {
        if (isInitialized) return Result.Success(Unit)

        if (initializationError != null) {
            return Result.Failure(InferenceError.InitializationFailed(initializationError!!))
        }

        if (!libraryLoaded) {
            initializationError = "Native library not loaded"
            _state.value = _state.value.copy(lastError = initializationError)
            return Result.Failure(InferenceError.InitializationFailed(initializationError!!))
        }

        return try {
            val result = nativeInit()
            if (result == 0) {
                isInitialized = true
                Result.Success(Unit)
            } else {
                initializationError = "Failed to initialize llama.cpp (code: $result)"
                _state.value = _state.value.copy(lastError = initializationError)
                Result.Failure(InferenceError.InitializationFailed(initializationError!!))
            }
        } catch (e: Exception) {
            initializationError = "Native initialization crashed: ${e.message}"
            _state.value = _state.value.copy(lastError = initializationError)
            Result.Failure(InferenceError.InitializationFailed(initializationError!!))
        }
    }

    override suspend fun loadModel(model: ModelInfo, settings: InferenceSettings): Result<Unit> = Result.runCatching {
        // Initialize native backend on first model load
        ensureInitialized().getOrThrow()

        if (state.isModelLoaded) throw InferenceError.AlreadyLoaded("Model already loaded: ${currentModel?.name}")

        val modelPath = model.localPath ?: throw InferenceError.ModelNotFound("Model path not available: ${model.id}")

        _state.value = _state.value.copy(isModelLoaded = false, lastError = null)

        val result = withContext(Dispatchers.IO) {
            nativeLoadModel(
                path = modelPath,
                contextLength = settings.contextLength,
                threadCount = settings.threadCount,
                gpuLayers = 0,
                useMlock = settings.useMlock,
                useMmap = settings.useMmap,
                batchSize = settings.batchSize,
                ropeFreqBase = settings.ropeFreqBase,
                ropeFreqScale = settings.ropeFreqScale
            )
        }

        if (result != 0) {
            throw InferenceError.ModelLoadFailed("Failed to load model (native code: $result)")
        }

        currentModel = model
        currentSettings = settings

        _state.value = _state.value.copy(
            isModelLoaded = true,
            currentModelId = model.id,
            loadedModelPath = modelPath,
            contextLength = settings.contextLength,
            threadCount = settings.threadCount,
            gpuLayers = 0,
            backend = InferenceBackend.CPU,
            lastError = null
        )

        warmUp().getOrThrow()
    }

    override suspend fun unloadModel(): Result<Unit> = Result.runCatching {
        if (!state.isModelLoaded) return@runCatching Unit

        cancelGeneration()

        val result = withContext(Dispatchers.IO) {
            nativeUnloadModel()
        }

        if (result != 0) {
            throw InferenceError.GenerationFailed("Failed to unload model (native code: $result)")
        }

        currentModel = null
        currentSettings = null

        _state.value = InferenceState()
    }

    override suspend fun generate(prompt: String, config: GenerationConfig): Result<GenerationResult> = Result.runCatching {
        if (!state.isModelLoaded) throw InferenceError.NotLoaded("No model loaded")
        if (prompt.isBlank()) throw InferenceError.InvalidConfiguration("Prompt cannot be empty")

        val startTime = System.currentTimeMillis()

        _state.value = _state.value.copy(isGenerating = true)

        val result = try { withContext(Dispatchers.IO) {
            nativeGenerate(
                prompt = prompt,
                maxTokens = config.maxTokens,
                temperature = config.temperature,
                topP = config.topP,
                topK = config.topK,
                repeatPenalty = config.repeatPenalty,
                seed = config.seed,
                stopSequences = config.stopSequences.toTypedArray()
            )
        } } finally {
            _state.value = _state.value.copy(isGenerating = false)
        }

        val generationTime = System.currentTimeMillis() - startTime

        _state.value = _state.value.copy(
            isGenerating = false,
            tokensGenerated = _state.value.tokensGenerated + result.length,
            generationSpeed = if (generationTime > 0) (result.length.toFloat() / generationTime * 1000) else 0f
        )

        GenerationResult(
            text = result,
            tokensGenerated = result.length,
            generationTimeMs = generationTime,
            promptTokens = estimateTokens(prompt),
            tokensPerSecond = if (generationTime > 0) (result.length.toFloat() / generationTime * 1000) else 0f,
            finishReason = com.dsdexdev.pllm.core.common.FinishReason.STOP
        )
    }

    override suspend fun generateStream(
        prompt: String, config: GenerationConfig, onToken: (String) -> Unit
    ): Result<GenerationResult> = Result.runCatching {
        if (!state.isModelLoaded) throw InferenceError.NotLoaded("No model loaded")
        if (prompt.isBlank()) throw InferenceError.InvalidConfiguration("Prompt cannot be empty")

        val startTime = System.currentTimeMillis()
        var fullText = ""
        var tokenCount = 0

        _state.value = _state.value.copy(isGenerating = true)

        val result = try { withContext(Dispatchers.IO) {
            nativeGenerateStream(
                prompt = prompt,
                maxTokens = config.maxTokens,
                temperature = config.temperature,
                topP = config.topP,
                topK = config.topK,
                repeatPenalty = config.repeatPenalty,
                seed = config.seed,
                stopSequences = config.stopSequences.toTypedArray(),
                callback = object : StreamCallback {
                    override fun onToken(token: String) {
                        fullText += token
                        tokenCount++
                        onToken(token)
                    }
                    override fun onComplete(result: String) { fullText = result }
                    override fun onError(error: String) { throw InferenceError.GenerationFailed(error) }
                }
            )
        } } finally {
            _state.value = _state.value.copy(isGenerating = false)
        }

        val generationTime = System.currentTimeMillis() - startTime

        _state.value = _state.value.copy(
            isGenerating = false,
            tokensGenerated = _state.value.tokensGenerated + tokenCount,
            generationSpeed = if (generationTime > 0) (tokenCount.toFloat() / generationTime * 1000) else 0f
        )

        if (result != 0) {
            throw InferenceError.GenerationFailed("Stream generation failed (native code: $result)")
        }

        GenerationResult(
            text = fullText,
            tokensGenerated = tokenCount,
            generationTimeMs = generationTime,
            promptTokens = estimateTokens(prompt),
            tokensPerSecond = if (generationTime > 0) (tokenCount.toFloat() / generationTime * 1000) else 0f,
            finishReason = com.dsdexdev.pllm.core.common.FinishReason.STOP
        )
    }

    override fun cancelGeneration(): Result<Unit> = Result.runCatching {
        if (!state.isGenerating) return@runCatching Unit

        val result = nativeCancelGeneration()
        if (result != 0) {
            throw InferenceError.GenerationFailed("Failed to cancel generation (native code: $result)")
        }

        _state.value = _state.value.copy(isGenerating = false)
    }

    override suspend fun tokenize(text: String): Result<List<Int>> = Result.runCatching {
        if (!isInitialized) throw InferenceError.TokenizationFailed("Engine not initialized")

        val tokens = withContext(Dispatchers.IO) { nativeTokenize(text) }
        tokens.toList()
    }

    override suspend fun detokenize(tokens: List<Int>): Result<String> = Result.runCatching {
        if (!isInitialized) throw InferenceError.TokenizationFailed("Engine not initialized")

        withContext(Dispatchers.IO) { nativeDetokenize(tokens.toIntArray()) }
    }

    override suspend fun getModelInfo(): Result<ModelInfo?> = Result.runCatching {
        if (!state.isModelLoaded) return@runCatching null

        val json = withContext(Dispatchers.IO) { nativeGetModelInfo() }
        currentModel // For now return currentModel
    }

    override fun isModelLoaded(): Boolean = state.isModelLoaded

    override suspend fun getMemoryUsage(): Result<MemoryUsage> = Result.runCatching {
        val usage = withContext(Dispatchers.IO) { nativeGetMemoryUsage() }
        MemoryUsage(
            modelSizeBytes = usage.getOrElse(0) { 0L },
            kvCacheSizeBytes = usage.getOrElse(1) { 0L },
            contextSizeBytes = usage.getOrElse(2) { 0L },
            totalAllocatedBytes = usage.getOrElse(3) { 0L },
            availableBytes = usage.getOrElse(4) { 0L },
            peakUsageBytes = usage.getOrElse(5) { 0L }
        )
    }

    override suspend fun warmUp(): Result<Unit> = Result.runCatching {
        if (!state.isModelLoaded) return@runCatching Unit

        val result = withContext(Dispatchers.IO) { nativeWarmUp() }
        if (result != 0) {
            throw InferenceError.GenerationFailed("Warm up failed (native code: $result)")
        }
    }

    override fun getSupportedBackends(): List<InferenceBackend> {
        return listOf(InferenceBackend.CPU)
    }

    override suspend fun setBackend(backend: InferenceBackend): Result<Unit> = Result.runCatching {
        if (state.isModelLoaded) {
            throw InferenceError.InvalidConfiguration("Cannot change backend while model is loaded")
        }
        if (backend != InferenceBackend.CPU) throw InferenceError.BackendNotSupported("Only CPU is built")
    }

    override fun shutdown() {
        generationJob.cancel()
        nativeCancelGeneration()
        nativeShutdown()
        isInitialized = false
        currentModel = null
        currentSettings = null
        _state.value = InferenceState()
    }

    private fun estimateTokens(text: String): Int {
        return (text.length / 4).coerceAtLeast(1)
    }
}

class LlamaCppEngineFactory : com.dsdexdev.pllm.inference.api.InferenceEngineFactory {
    override fun createEngine(context: Context): InferenceEngine {
        return LlamaCppEngine(context)
    }

    override fun getSupportedBackends(): List<InferenceBackend> {
        return listOf(InferenceBackend.CPU)
    }
}