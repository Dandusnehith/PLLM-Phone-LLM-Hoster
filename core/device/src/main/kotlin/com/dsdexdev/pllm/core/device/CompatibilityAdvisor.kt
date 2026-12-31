package com.dsdexdev.pllm.core.device

import com.dsdexdev.pllm.core.common.DeviceInfo
import com.dsdexdev.pllm.core.common.ModelCompatibility
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.QuantizationType
import com.dsdexdev.pllm.core.common.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Model Compatibility Advisor
 * Analyzes model requirements against device capabilities
 */
class CompatibilityAdvisor(private val deviceDetector: DeviceDetector) {

    /**
     * Analyze model compatibility with current device
     */
    suspend fun analyzeCompatibility(model: ModelInfo): Result<CompatibilityAnalysis> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val deviceInfo = deviceDetector.getDeviceInfo().getOrThrow()
            val performanceTier = deviceDetector.getPerformanceTier().getOrThrow()

            val requiredRam = estimateModelRam(model)
            val requiredStorage = model.fileSize
            val availableRam = deviceInfo.availableRamBytes
            val availableStorage = deviceInfo.availableStorageBytes

            // Calculate memory pressure
            val ramPressure = (requiredRam.toDouble() / availableRam * 100).toInt()
            val storagePressure = (requiredStorage.toDouble() / availableStorage * 100).toInt()

            // Determine compatibility
            val compatibility = when {
                ramPressure > 90 || storagePressure > 90 -> ModelCompatibility.INCOMPATIBLE
                ramPressure > 70 || storagePressure > 70 -> ModelCompatibility.MARGINAL
                requiredRam > availableRam -> ModelCompatibility.REQUIRES_OFFLOAD
                else -> ModelCompatibility.COMPATIBLE
            }

            // Generate warnings
            val warnings = mutableListOf<String>()
            if (ramPressure > 70) {
                warnings.add("High RAM usage expected (${ramPressure}% of available)")
            }
            if (storagePressure > 70) {
                warnings.add("High storage usage expected (${storagePressure}% of available)")
            }
            if (!deviceInfo.hasGpu && model.parameterCount > 7_000_000_000L) {
                warnings.add("Large model on CPU-only device: expect slow inference")
            }
            if (model.contextLength > 8192 && deviceInfo.totalRamBytes < 8L * 1024 * 1024 * 1024) {
                warnings.add("Long context may exceed available memory")
            }

            // Recommended settings
            val recommendedSettings = InferenceRecommendation(
                deviceTier = performanceTier,
                recommendedThreadCount = calculateThreadCount(deviceInfo),
                recommendedContextLength = min(model.contextLength, calculateContextLength(deviceInfo, performanceTier)),
                recommendedGpuLayers = if (deviceInfo.hasGpu) 99 else 0,
                recommendedBatchSize = calculateBatchSize(deviceInfo, performanceTier),
                useMlock = deviceInfo.totalRamBytes > 6L * 1024 * 1024 * 1024,
                useMmap = true,
                maxConcurrentRequests = calculateMaxConcurrent(performanceTier),
                memoryLimitMB = calculateMemoryLimit(deviceInfo),
                warnings = warnings
            )

            CompatibilityAnalysis(
                compatibility = compatibility,
                requiredRamBytes = requiredRam,
                requiredStorageBytes = requiredStorage,
                ramPressurePercent = ramPressure,
                storagePressurePercent = storagePressure,
                warnings = warnings,
                recommendedSettings = recommendedSettings,
                estimatedTokensPerSecond = estimateTokensPerSecond(model, deviceInfo, performanceTier),
                estimatedLoadTimeMs = estimateLoadTime(model, deviceInfo)
            )
        }
    }

    /**
     * Get recommended models for this device
     */
    suspend fun getRecommendedModels(): Result<List<ModelRecommendation>> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val deviceInfo = deviceDetector.getDeviceInfo().getOrThrow()
            val performanceTier = deviceDetector.getPerformanceTier().getOrThrow()

            val recommendations = mutableListOf<ModelRecommendation>()

            // Add recommendations based on tier
            when (performanceTier) {
                PerformanceTier.HIGH_MEMORY_FLAGSHIP -> {
                    addRecommendation(recommendations, "Llama-3-70B-Instruct", "meta-llama", "LLaMA 3 70B", "Q4_K_M", 70_000_000_000L, 8192)
                    addRecommendation(recommendations, "Mixtral-8x22B-Instruct", "mistralai", "Mixtral 8x22B", "Q4_K_M", 141_000_000_000L, 65536)
                    addRecommendation(recommendations, "Nemotron-3-Ultra", "nvidia", "Nemotron 3 Ultra", "Q4_K_M", 53_000_000_000L, 8192)
                }
                PerformanceTier.FLAGSHIP -> {
                    addRecommendation(recommendations, "Llama-3-70B-Instruct", "meta-llama", "LLaMA 3 70B", "Q4_K_M", 70_000_000_000L, 8192)
                    addRecommendation(recommendations, "Mixtral-8x22B-Instruct", "mistralai", "Mixtral 8x22B", "Q5_K_M", 141_000_000_000L, 65536)
                    addRecommendation(recommendations, "Qwen-2.5-72B-Instruct", "qwen", "Qwen 2.5 72B", "Q4_K_M", 72_000_000_000L, 32768)
                    addRecommendation(recommendations, "DeepSeek-Coder-V2", "deepseek-ai", "DeepSeek Coder V2", "Q4_K_M", 236_000_000_000L, 16384)
                }
                PerformanceTier.UPPER_MID_RANGE -> {
                    addRecommendation(recommendations, "Llama-3-8B-Instruct", "meta-llama", "LLaMA 3 8B", "Q4_K_M", 8_000_000_000L, 8192)
                    addRecommendation(recommendations, "Mistral-7B-Instruct-v0.3", "mistralai", "Mistral 7B", "Q4_K_M", 7_000_000_000L, 32768)
                    addRecommendation(recommendations, "Gemma-2-9B-It", "google", "Gemma 2 9B", "Q4_K_M", 9_000_000_000L, 8192)
                    addRecommendation(recommendations, "Phi-3.5-mini-instruct", "microsoft", "Phi 3.5 Mini", "Q4_K_M", 3_800_000_000L, 131072)
                    addRecommendation(recommendations, "Qwen-2.5-7B-Instruct", "qwen", "Qwen 2.5 7B", "Q4_K_M", 7_000_000_000L, 32768)
                }
                PerformanceTier.MID_RANGE -> {
                    addRecommendation(recommendations, "Llama-3-8B-Instruct", "meta-llama", "LLaMA 3 8B", "Q4_K_M", 8_000_000_000L, 8192)
                    addRecommendation(recommendations, "Phi-3.5-mini-instruct", "microsoft", "Phi 3.5 Mini", "Q4_K_M", 3_800_000_000L, 131072)
                    addRecommendation(recommendations, "Gemma-2-2B-It", "google", "Gemma 2 2B", "Q4_K_M", 2_000_000_000L, 8192)
                    addRecommendation(recommendations, "Qwen-2.5-3B-Instruct", "qwen", "Qwen 2.5 3B", "Q4_K_M", 3_000_000_000L, 32768)
                }
                PerformanceTier.BASIC -> {
                    addRecommendation(recommendations, "Phi-3.5-mini-instruct", "microsoft", "Phi 3.5 Mini", "Q4_K_M", 3_800_000_000L, 4096)
                    addRecommendation(recommendations, "Gemma-2-2B-It", "google", "Gemma 2 2B", "Q4_K_M", 2_000_000_000L, 4096)
                    addRecommendation(recommendations, "Qwen-2.5-1.5B-Instruct", "qwen", "Qwen 2.5 1.5B", "Q4_K_M", 1_500_000_000L, 8192)
                    addRecommendation(recommendations, "SmolLM-1.7B-Instruct", "HuggingFaceTB", "SmolLM 1.7B", "Q4_K_M", 1_700_000_000L, 8192)
                }
                PerformanceTier.ENTRY_LEVEL -> {
                    addRecommendation(recommendations, "SmolLM-1.7B-Instruct", "HuggingFaceTB", "SmolLM 1.7B", "Q4_K_M", 1_700_000_000L, 2048)
                    addRecommendation(recommendations, "Phi-3-mini-4k-instruct", "microsoft", "Phi 3 Mini", "Q4_K_M", 3_800_000_000L, 2048)
                    addRecommendation(recommendations, "Qwen-2.5-0.5B-Instruct", "qwen", "Qwen 2.5 0.5B", "Q4_K_M", 500_000_000L, 32768)
                }
            }

            recommendations
        }
    }

    private fun addRecommendation(
        list: MutableList<ModelRecommendation>,
        modelId: String,
        author: String,
        name: String,
        quantization: String,
        parameters: Long,
        context: Int
    ) {
        list.add(ModelRecommendation(
            modelId = modelId,
            name = name,
            author = author,
            quantization = quantization,
            parameterCount = parameters,
            contextLength = context,
            reason = "Optimized for your device tier",
            estimatedRamMB = estimateModelRam(parameters, quantization).toInt() / (1024 * 1024),
            priority = list.size + 1
        ))
    }

    private fun estimateModelRam(model: ModelInfo): Long {
        return estimateModelRam(model.parameterCount, model.quantization.name)
    }

    private fun estimateModelRam(parameters: Long, quantization: String): Long {
        // Estimate based on parameter count and quantization
        val bytesPerParam = when (quantization) {
            "Q2_K" -> 0.25
            "Q3_K_S", "Q3_K_M", "Q3_K_L" -> 0.375
            "Q4_0", "Q4_1", "Q4_K_S", "Q4_K_M" -> 0.5
            "Q5_0", "Q5_1", "Q5_K_S", "Q5_K_M" -> 0.625
            "Q6_K" -> 0.75
            "Q8_0" -> 1.0
            "F16", "BF16" -> 2.0
            "F32" -> 4.0
            else -> 0.5 // Default to Q4
        }
        val modelSize = (parameters * bytesPerParam).toLong()
        val kvCacheOverhead = (parameters / 1000 * 1024 * 1024).toLong() // Rough estimate
        return modelSize + kvCacheOverhead + (512 * 1024 * 1024) // 512MB for context/runtime
    }

    private fun estimateTokensPerSecond(model: ModelInfo, deviceInfo: DeviceInfo, tier: PerformanceTier): Float {
        val baseSpeed = when (tier) {
            PerformanceTier.HIGH_MEMORY_FLAGSHIP -> 25f
            PerformanceTier.FLAGSHIP -> 20f
            PerformanceTier.UPPER_MID_RANGE -> 15f
            PerformanceTier.MID_RANGE -> 10f
            PerformanceTier.BASIC -> 6f
            PerformanceTier.ENTRY_LEVEL -> 3f
        }

        // Adjust for model size
        val sizeFactor = when {
            model.parameterCount > 70_000_000_000L -> 0.3f
            model.parameterCount > 30_000_000_000L -> 0.5f
            model.parameterCount > 13_000_000_000L -> 0.7f
            model.parameterCount > 7_000_000_000L -> 0.9f
            else -> 1.0f
        }

        // Adjust for quantization
        val quantFactor = when (model.quantization) {
            QuantizationType.Q2_K, QuantizationType.Q3_K_S, QuantizationType.Q3_K_M -> 1.3f
            QuantizationType.Q4_0, QuantizationType.Q4_1, QuantizationType.Q4_K_S, QuantizationType.Q4_K_M -> 1.0f
            QuantizationType.Q5_0, QuantizationType.Q5_1, QuantizationType.Q5_K_S, QuantizationType.Q5_K_M -> 0.9f
            QuantizationType.Q6_K, QuantizationType.Q8_0 -> 0.8f
            QuantizationType.F16, QuantizationType.F32, QuantizationType.BF16 -> 0.6f
            else -> 1.0f
        }

        return baseSpeed * sizeFactor * quantFactor
    }

    private fun estimateLoadTime(model: ModelInfo, deviceInfo: DeviceInfo): Long {
        val modelSizeMB = model.fileSize / (1024 * 1024)
        val storageSpeedMBps = when {
            deviceInfo.totalStorageBytes > 100L * 1024 * 1024 * 1024 -> 500L // UFS 3.0+
            deviceInfo.totalStorageBytes > 50L * 1024 * 1024 * 1024 -> 300L // UFS 2.1
            else -> 150L // eMMC
        }
        val baseTime = (modelSizeMB / storageSpeedMBps * 1000).toLong()
        return (baseTime * 1.5).toLong() // Add overhead
    }

    private fun calculateThreadCount(deviceInfo: DeviceInfo): Int {
        val cpuCount = Runtime.getRuntime().availableProcessors()
        return min(cpuCount, 8)
    }

    private fun calculateContextLength(deviceInfo: DeviceInfo, tier: PerformanceTier): Int {
        val ramGb = deviceInfo.totalRamBytes / (1024 * 1024 * 1024)
        return when (tier) {
            PerformanceTier.HIGH_MEMORY_FLAGSHIP -> 16384
            PerformanceTier.FLAGSHIP -> 8192
            PerformanceTier.UPPER_MID_RANGE -> 8192
            PerformanceTier.MID_RANGE -> 4096
            PerformanceTier.BASIC -> 2048
            PerformanceTier.ENTRY_LEVEL -> 1024
        }
    }

    private fun calculateBatchSize(deviceInfo: DeviceInfo, tier: PerformanceTier): Int {
        val ramGb = deviceInfo.totalRamBytes / (1024 * 1024 * 1024)
        return when {
            ramGb >= 16 -> 1024
            ramGb >= 8 -> 512
            ramGb >= 4 -> 256
            else -> 128
        }
    }

    private fun calculateMaxConcurrent(tier: PerformanceTier): Int {
        return when (tier) {
            PerformanceTier.HIGH_MEMORY_FLAGSHIP -> 4
            PerformanceTier.FLAGSHIP -> 3
            PerformanceTier.UPPER_MID_RANGE -> 2
            PerformanceTier.MID_RANGE -> 2
            PerformanceTier.BASIC -> 1
            PerformanceTier.ENTRY_LEVEL -> 1
        }
    }

    private fun calculateMemoryLimit(deviceInfo: DeviceInfo): Int {
        val availableGb = deviceInfo.availableRamBytes / (1024 * 1024 * 1024)
        return max(512, (availableGb * 1024 * 0.7).toInt())
    }
}

/**
 * Detailed compatibility analysis result
 */
data class CompatibilityAnalysis(
    val compatibility: ModelCompatibility,
    val requiredRamBytes: Long,
    val requiredStorageBytes: Long,
    val ramPressurePercent: Int,
    val storagePressurePercent: Int,
    val warnings: List<String>,
    val recommendedSettings: InferenceRecommendation,
    val estimatedTokensPerSecond: Float,
    val estimatedLoadTimeMs: Long
)

/**
 * Model recommendation for device
 */
data class ModelRecommendation(
    val modelId: String,
    val name: String,
    val author: String,
    val quantization: String,
    val parameterCount: Long,
    val contextLength: Int,
    val reason: String,
    val estimatedRamMB: Int,
    val priority: Int
)

/**
 * Inference settings recommendation
 */
data class InferenceRecommendation(
    val deviceTier: PerformanceTier,
    val recommendedThreadCount: Int,
    val recommendedContextLength: Int,
    val recommendedGpuLayers: Int,
    val recommendedBatchSize: Int,
    val useMlock: Boolean,
    val useMmap: Boolean,
    val maxConcurrentRequests: Int,
    val memoryLimitMB: Int,
    val warnings: List<String>
)