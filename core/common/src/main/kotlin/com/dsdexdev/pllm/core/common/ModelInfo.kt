package com.dsdexdev.pllm.core.common

import kotlinx.serialization.Serializable
import kotlin.math.min

/**
 * Model metadata and configuration information.
 */
@Serializable
data class ModelInfo(
    val id: String,
    val name: String,
    val author: String,
    val description: String,
    val architecture: ModelArchitecture,
    val quantization: QuantizationType,
    val parameterCount: Long,
    val contextLength: Int,
    val fileSize: Long,
    val sha256: String?,
    val license: String,
    val tags: List<String>,
    val repoUrl: String,
    val fileName: String,
    val localPath: String? = null,
    val isDownloaded: Boolean = false,
    val isLoaded: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadStatus: DownloadStatus = DownloadStatus.NOT_STARTED,
    val compatibility: ModelCompatibility = ModelCompatibility.UNKNOWN,
    val recommendedSettings: InferenceSettings = InferenceSettings.default()
) {
    val displaySize: String
        get() = when {
            fileSize >= 1_000_000_000 -> "${fileSize / 1_000_000_000} GB"
            fileSize >= 1_000_000 -> "${fileSize / 1_000_000} MB"
            fileSize >= 1_000 -> "${fileSize / 1_000} KB"
            else -> "${fileSize} B"
        }
}

@Serializable
enum class ModelArchitecture {
    LLAMA,
    LLAMA2,
    LLAMA3,
    MISTRAL,
    MIXTRAL,
    GEMMA,
    PHI,
    QWEN,
    DEEPSEEK,
    YI,
    BAICHUAN,
    CHATGLM,
    INTERNLM,
    OTHER
}

@Serializable
enum class QuantizationType {
    Q2_K,
    Q3_K_S,
    Q3_K_M,
    Q3_K_L,
    Q4_0,
    Q4_1,
    Q4_K_S,
    Q4_K_M,
    Q5_0,
    Q5_1,
    Q5_K_S,
    Q5_K_M,
    Q6_K,
    Q8_0,
    F16,
    F32,
    BF16,
    UNKNOWN
}

@Serializable
enum class DownloadStatus {
    NOT_STARTED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    VERIFYING,
    VERIFIED
}

@Serializable
enum class ModelCompatibility {
    UNKNOWN,
    COMPATIBLE,
    MARGINAL,
    INCOMPATIBLE,
    REQUIRES_OFFLOAD
}

@Serializable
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
    val tensorSplit: List<Float> = emptyList()
) {
    companion object {
        fun default(): InferenceSettings = InferenceSettings()

        fun forDevice(deviceInfo: DeviceInfo): InferenceSettings {
            val ramGb = deviceInfo.totalRamBytes / (1024 * 1024 * 1024)
            val threadCount = min(deviceInfo.cpuAbis.size * 2, 8)

            return InferenceSettings(
                contextLength = when {
                    ramGb >= 16 -> 8192
                    ramGb >= 8 -> 4096
                    ramGb >= 4 -> 2048
                    else -> 1024
                },
                threadCount = threadCount,
                gpuLayers = if (deviceInfo.hasGpu) 99 else 0
            )
        }
    }
}

@Serializable
enum class SplitMode {
    NONE,
    LAYER,
    ROW
}