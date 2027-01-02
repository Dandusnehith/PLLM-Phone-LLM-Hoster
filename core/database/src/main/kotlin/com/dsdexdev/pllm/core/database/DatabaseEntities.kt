package com.dsdexdev.pllm.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.dsdexdev.pllm.core.common.DownloadStatus
import com.dsdexdev.pllm.core.common.InferenceBackend
import com.dsdexdev.pllm.core.common.ModelArchitecture
import com.dsdexdev.pllm.core.common.ModelCompatibility
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.QuantizationType
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Room Database Entities for PLLM
 */

// Type Converters
class Converters {
    @androidx.room.TypeConverter
    fun modelArchitectureToString(arch: ModelArchitecture): String = arch.name

    @androidx.room.TypeConverter
    fun stringToModelArchitecture(str: String): ModelArchitecture = ModelArchitecture.valueOf(str)

    @androidx.room.TypeConverter
    fun quantizationToString(q: QuantizationType): String = q.name

    @androidx.room.TypeConverter
    fun stringToQuantization(str: String): QuantizationType = QuantizationType.valueOf(str)

    @androidx.room.TypeConverter
    fun downloadStatusToString(status: DownloadStatus): String = status.name

    @androidx.room.TypeConverter
    fun stringToDownloadStatus(str: String): DownloadStatus = DownloadStatus.valueOf(str)

    @androidx.room.TypeConverter
    fun modelCompatibilityToString(comp: ModelCompatibility): String = comp.name

    @androidx.room.TypeConverter
    fun stringToModelCompatibility(str: String): ModelCompatibility = ModelCompatibility.valueOf(str)

    @androidx.room.TypeConverter
    fun inferenceBackendToString(backend: InferenceBackend): String = backend.name

    @androidx.room.TypeConverter
    fun stringToInferenceBackend(str: String): InferenceBackend = InferenceBackend.valueOf(str)

    @androidx.room.TypeConverter
    fun listToString(list: List<String>): String = Json.Default.encodeToString(list)

    @androidx.room.TypeConverter
    fun stringToList(str: String): List<String> = Json.Default.decodeFromString(str)

    @androidx.room.TypeConverter
    fun inferenceSettingsToString(settings: com.dsdexdev.pllm.core.common.InferenceSettings): String = Json.Default.encodeToString(settings)

    @androidx.room.TypeConverter
    fun stringToInferenceSettings(str: String): com.dsdexdev.pllm.core.common.InferenceSettings = Json.Default.decodeFromString(str)
}

/**
 * Model entity - stores downloaded/installed models
 */
@Entity(
    tableName = "models",
    indices = [
        Index("author"),
        Index("architecture"),
        Index("isDownloaded"),
        Index("isFavorite")
    ]
)
@TypeConverters(Converters::class)
data class ModelEntity(
    val isLoaded: Boolean = false,
    @PrimaryKey val id: String,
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
    val localPath: String?,
    val isDownloaded: Boolean = false,
    val isFavorite: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadStatus: DownloadStatus = DownloadStatus.NOT_STARTED,
    val compatibility: ModelCompatibility = ModelCompatibility.UNKNOWN,
    val recommendedSettings: com.dsdexdev.pllm.core.common.InferenceSettings,
    val dateAdded: Long = System.currentTimeMillis(),
    val lastUsed: Long = 0,
    val downloadUrl: String? = null
) {
    companion object {
        fun fromModelInfo(info: ModelInfo): ModelEntity = ModelEntity(
            id = info.id,
            name = info.name,
            author = info.author,
            description = info.description,
            architecture = info.architecture,
            quantization = info.quantization,
            parameterCount = info.parameterCount,
            contextLength = info.contextLength,
            fileSize = info.fileSize,
            sha256 = info.sha256,
            license = info.license,
            tags = info.tags,
            repoUrl = info.repoUrl,
            fileName = info.fileName,
            localPath = info.localPath,
            isDownloaded = info.isDownloaded,
            downloadProgress = info.downloadProgress,
            downloadStatus = info.downloadStatus,
            compatibility = info.compatibility,
            recommendedSettings = info.recommendedSettings
        )
    }

    fun toModelInfo(): ModelInfo = ModelInfo(
        id = id,
        name = name,
        author = author,
        description = description,
        architecture = architecture,
        quantization = quantization,
        parameterCount = parameterCount,
        contextLength = contextLength,
        fileSize = fileSize,
        sha256 = sha256,
        license = license,
        tags = tags,
        repoUrl = repoUrl,
        fileName = fileName,
        localPath = localPath,
        isDownloaded = isDownloaded,
        downloadProgress = downloadProgress,
        downloadStatus = downloadStatus,
        compatibility = compatibility,
        recommendedSettings = recommendedSettings
    )
}

/**
 * Conversation entity - stores chat conversations
 */
@Entity(
    tableName = "conversations",
    indices = [Index("modelId"), Index("updatedAt")]
)
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modelId: String,
    val systemPrompt: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val messageCount: Int = 0,
    val totalTokens: Long = 0,
    val isPinned: Boolean = false
)

/**
 * Message entity - stores individual messages in conversations
 */
@Entity(
    tableName = "messages",
    indices = [Index("conversationId"), Index("timestamp")],
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val tokensUsed: Int = 0,
    val generationTimeMs: Long = 0,
    val finishReason: String? = null,
    val modelSettings: String? = null // JSON serialized
)

/**
 * Server configuration entity
 */
@Entity(tableName = "server_config")
data class ServerConfigEntity(
    @PrimaryKey val id: String = "default",
    val port: Int = 8080,
    val bindAddress: String = "0.0.0.0",
    val apiKey: String,
    val requireAuth: Boolean = true,
    val maxConcurrentRequests: Int = 2,
    val requestTimeoutMs: Int = 120000,
    val enableLogging: Boolean = true,
    val logLevel: String = "INFO",
    val allowedOrigins: String = "*",
    val rateLimitPerMinute: Int = 60,
    val maxRequestSizeMb: Int = 10,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Client connection entity
 */
@Entity(
    tableName = "client_connections",
    indices = [Index("clientId"), Index("lastSeen")]
)
data class ClientConnectionEntity(
    @PrimaryKey val id: String,
    val clientId: String,
    val clientName: String,
    val clientType: String, // "opencode", "python", "vscode", "custom"
    val ipAddress: String,
    val userAgent: String?,
    val connectedAt: Long = System.currentTimeMillis(),
    val lastSeen: Long = System.currentTimeMillis(),
    val totalRequests: Long = 0,
    val successfulRequests: Long = 0,
    val failedRequests: Long = 0,
    val isActive: Boolean = true,
    val apiKeyHash: String? = null
)

/**
 * Benchmark result entity
 */
@Entity(
    tableName = "benchmarks",
    indices = [Index("modelId"), Index("timestamp")]
)
data class BenchmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modelId: String,
    val benchmarkType: String, // "load", "short_prompt", "long_prompt", "generation", "context", "sustained", "server"
    val configuration: String, // JSON serialized settings
    val deviceTier: String,
    val thermalState: String,
    val batteryLevel: Int,
    val metrics: String, // JSON serialized metrics
    val timestamp: Long = System.currentTimeMillis(),
    val durationMs: Long,
    val success: Boolean = true,
    val errorMessage: String? = null
)

/**
 * Download history entity
 */
@Entity(
    tableName = "download_history",
    indices = [Index("modelId"), Index("startedAt")]
)
data class DownloadHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modelId: String,
    val modelName: String,
    val fileName: String,
    val fileSize: Long,
    val downloadUrl: String,
    val localPath: String?,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0,
    val status: DownloadStatus = DownloadStatus.NOT_STARTED,
    val errorMessage: String? = null,
    val averageSpeedBps: Long = 0,
    val retries: Int = 0
)

/**
 * Automation rule entity
 */
@Entity(
    tableName = "automation_rules",
    indices = [Index("isEnabled")]
)
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val triggerType: String, // "model_downloaded", "server_stopped", "low_storage", "thermal_throttle", "schedule", "memory_pressure"
    val triggerConfig: String, // JSON serialized
    val actionType: String, // "notify", "unload_model", "limit_requests", "apply_profile", "custom"
    val actionConfig: String, // JSON serialized
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastTriggered: Long = 0,
    val triggerCount: Long = 0
)

/**
 * Activity log entity
 */
@Entity(
    tableName = "activity_log",
    indices = [Index("timestamp"), Index("type"), Index("modelId")]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "inference", "download", "server_request", "error", "model_loaded", "model_unloaded"
    val modelId: String?,
    val message: String,
    val details: String?, // JSON serialized
    val severity: String, // "debug", "info", "warning", "error"
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * User preferences entity
 */
@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)