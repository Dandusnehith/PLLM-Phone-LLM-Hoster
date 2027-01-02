package com.dsdexdev.pllm.modelmanager

import kotlin.math.min
import android.content.Context
import com.dsdexdev.pllm.core.common.DownloadStatus
import com.dsdexdev.pllm.core.common.ModelCompatibility
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import com.dsdexdev.pllm.core.database.DatabaseRepository
import com.dsdexdev.pllm.core.database.ModelEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * Model Manager - Handles model discovery, download, import, and management
 */
class ModelManager(
    private val context: Context,
    private val databaseRepository: DatabaseRepository
) {

    private val downloadExecutor = Executors.newFixedThreadPool(2)
    private val activeDownloads = mutableMapOf<String, DownloadTask>()

    /**
     * Search Hugging Face for models
     */
    suspend fun searchModels(query: String, limit: Int = 20): Result<List<ModelInfo>> = withContext(Dispatchers.IO) {
        Result.runCatching {
            // In production, this would call Hugging Face API
            // For now return mock data
            generateMockSearchResults(query, limit)
        }
    }

    /**
     * Get model details from Hugging Face
     */
    suspend fun getModelDetails(modelId: String): Result<ModelInfo> = withContext(Dispatchers.IO) {
        Result.runCatching {
            // In production, fetch from Hugging Face API
            generateMockModelInfo(modelId)
        }
    }

    /**
     * Download a model
     */
    suspend fun downloadModel(model: ModelInfo): Result<ModelInfo> = withContext(Dispatchers.IO) {
        Result.runCatching {
            var entity = databaseRepository.getModel(model.id) ?: ModelEntity.fromModelInfo(model)
            entity = entity.copy(downloadStatus = DownloadStatus.DOWNLOADING)
            entity = entity.copy(downloadProgress = 0f)
            databaseRepository.updateModel(entity)

            val downloadUrl = model.repoUrl + "/resolve/main/" + model.fileName
            val destinationDir = getModelsDir()
            destinationDir.mkdirs()
            val destinationFile = File(destinationDir, model.fileName)

            val downloadTask = DownloadTask(model.id, downloadUrl, destinationFile) { progress ->
                entity = entity.copy(downloadProgress = progress)
                databaseRepository.updateModel(entity)
            }

            activeDownloads[model.id] = downloadTask

            try {
                downloadTask.execute()

                // Verify download
                if (model.sha256 != null) {
                    val actualHash = calculateSHA256(destinationFile)
                    if (actualHash != model.sha256) {
                        throw IOException("SHA256 mismatch: expected ${model.sha256}, got $actualHash")
                    }
                }

                entity = entity.copy(isDownloaded = true)
                entity = entity.copy(localPath = destinationFile.absolutePath)
                entity = entity.copy(downloadStatus = DownloadStatus.COMPLETED)
                entity = entity.copy(downloadProgress = 1f)
                databaseRepository.updateModel(entity)

                model.copy(isDownloaded = true, localPath = destinationFile.absolutePath, downloadStatus = DownloadStatus.COMPLETED)
            } catch (e: Exception) {
                entity = entity.copy(downloadStatus = DownloadStatus.FAILED)
                databaseRepository.updateModel(entity)
                throw e
            } finally {
                activeDownloads.remove(model.id)
            }
        }
    }

    /**
     * Pause an active download
     */
    suspend fun pauseDownload(modelId: String): Result<Unit> = withContext(Dispatchers.IO) {
        Result.runCatching {
            activeDownloads[modelId]?.pause()
            Unit
        }
    }

    /**
     * Resume a paused download
     */
    suspend fun resumeDownload(modelId: String): Result<Unit> = withContext(Dispatchers.IO) {
        Result.runCatching {
            activeDownloads[modelId]?.resume()
            Unit
        }
    }

    /**
     * Cancel a download
     */
    suspend fun cancelDownload(modelId: String): Result<Unit> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val task = activeDownloads.remove(modelId)
            task?.cancel()

            databaseRepository.getModel(modelId)?.let { original ->
                var entity = original
                entity = entity.copy(downloadStatus = DownloadStatus.NOT_STARTED)
                entity = entity.copy(downloadProgress = 0f)
                databaseRepository.updateModel(entity)
            }
            Unit
        }
    }

    /**
     * Import a local GGUF file
     */
    suspend fun importModel(file: File): Result<ModelInfo> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val destinationDir = getModelsDir()
            destinationDir.mkdirs()
            val destinationFile = File(destinationDir, file.name)

            file.copyTo(destinationFile, overwrite = true)

            val modelInfo = ModelInfo(
                id = "imported-${file.name}",
                name = file.name.removeSuffix(".gguf"),
                author = "Local Import",
                description = "Imported from ${file.absolutePath}",
                architecture = com.dsdexdev.pllm.core.common.ModelArchitecture.OTHER,
                quantization = com.dsdexdev.pllm.core.common.QuantizationType.UNKNOWN,
                parameterCount = 0,
                contextLength = 4096,
                fileSize = file.length(),
                sha256 = calculateSHA256(file),
                license = "Unknown",
                tags = listOf("imported"),
                repoUrl = "",
                fileName = file.name,
                localPath = destinationFile.absolutePath,
                isDownloaded = true,
                compatibility = ModelCompatibility.UNKNOWN
            )

            val entity = ModelEntity.fromModelInfo(modelInfo)
            databaseRepository.insertModel(entity)
            modelInfo
        }
    }

    /**
     * Delete a model
     */
    suspend fun deleteModel(modelId: String): Result<Unit> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val entity = databaseRepository.getModel(modelId)
            entity?.localPath?.let { File(it).delete() }
            databaseRepository.deleteModel(modelId)
            Unit
        }
    }

    /**
     * Get all downloaded models
     */
    fun getDownloadedModels(): Flow<List<ModelInfo>> = databaseRepository.downloadedModels.map { entities ->
        entities.map { it.toModelInfo() }
    }

    /**
     * Get all models (including not downloaded)
     */
    fun getAllModels(): Flow<List<ModelInfo>> = databaseRepository.models.map { entities ->
        entities.map { it.toModelInfo() }
    }

    /**
     * Get download progress for a model
     */
    suspend fun getDownloadProgress(modelId: String): Float {
        return databaseRepository.getModel(modelId)?.downloadProgress ?: 0f
    }

    /**
     * Get download status
     */
    suspend fun getDownloadStatus(modelId: String): DownloadStatus {
        return databaseRepository.getModel(modelId)?.downloadStatus ?: DownloadStatus.NOT_STARTED
    }

    private fun getModelsDir(): File {
        return File(context.getExternalFilesDir(null), "models")
    }

    private fun generateMockSearchResults(query: String, limit: Int): List<ModelInfo> {
        val results = mutableListOf<ModelInfo>()
        val architectures = listOf(
            com.dsdexdev.pllm.core.common.ModelArchitecture.LLAMA3,
            com.dsdexdev.pllm.core.common.ModelArchitecture.MISTRAL,
            com.dsdexdev.pllm.core.common.ModelArchitecture.GEMMA,
            com.dsdexdev.pllm.core.common.ModelArchitecture.PHI,
            com.dsdexdev.pllm.core.common.ModelArchitecture.QWEN
        )
        val quantizations = listOf(
            com.dsdexdev.pllm.core.common.QuantizationType.Q4_K_M,
            com.dsdexdev.pllm.core.common.QuantizationType.Q5_K_M,
            com.dsdexdev.pllm.core.common.QuantizationType.Q6_K,
            com.dsdexdev.pllm.core.common.QuantizationType.Q8_0
        )

        for (i in 0 until min(limit, 20)) {
            val arch = architectures[i % architectures.size]
            val quant = quantizations[i % quantizations.size]
            val params = when (arch) {
                com.dsdexdev.pllm.core.common.ModelArchitecture.LLAMA3 -> 8_000_000_000L
                com.dsdexdev.pllm.core.common.ModelArchitecture.MISTRAL -> 7_000_000_000L
                com.dsdexdev.pllm.core.common.ModelArchitecture.GEMMA -> 9_000_000_000L
                com.dsdexdev.pllm.core.common.ModelArchitecture.PHI -> 3_800_000_000L
                com.dsdexdev.pllm.core.common.ModelArchitecture.QWEN -> 7_000_000_000L
                else -> 7_000_000_000L
            }

            results.add(ModelInfo(
                id = "$arch-${quant.name.toLowerCase()}-$i",
                name = "${arch.name}-${quant.name}",
                author = "Author",
                description = "Mock model for testing",
                architecture = arch,
                quantization = quant,
                parameterCount = params,
                contextLength = 8192,
                fileSize = (params / 2 * 1.2).toLong(), // Rough estimate
                sha256 = "mock_hash_$i",
                license = "MIT",
                tags = listOf("chat", "coding"),
                repoUrl = "https://huggingface.co/mock/$arch",
                fileName = "${arch.name}-${quant.name}.gguf",
                compatibility = com.dsdexdev.pllm.core.common.ModelCompatibility.COMPATIBLE
            ))
        }
        return results
    }

    private fun generateMockModelInfo(modelId: String): ModelInfo {
        return ModelInfo(
            id = modelId,
            name = modelId,
            author = "Test Author",
            description = "Detailed model info",
            architecture = com.dsdexdev.pllm.core.common.ModelArchitecture.LLAMA3,
            quantization = com.dsdexdev.pllm.core.common.QuantizationType.Q4_K_M,
            parameterCount = 7_000_000_000L,
            contextLength = 8192,
            fileSize = 4_500_000_000L,
            sha256 = "mock_hash",
            license = "MIT",
            tags = listOf("chat"),
            repoUrl = "https://huggingface.co/test/$modelId",
            fileName = "$modelId.gguf",
            compatibility = com.dsdexdev.pllm.core.common.ModelCompatibility.COMPATIBLE
        )
    }

    private fun calculateSHA256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        file.inputStream().use { input ->
            var bytesRead = input.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

/**
 * Download task with pause/resume/cancel support
 */
class DownloadTask(
    private val modelId: String,
    private val url: String,
    private val destination: File,
    private val progressCallback: suspend (Float) -> Unit
) {
    private var cancelled = false
    private var paused = false
    private var connection: java.net.HttpURLConnection? = null

    suspend fun execute() {
        val url = URL(url)
        val connection = (url.openConnection() as java.net.HttpURLConnection).also { this.connection = it }
        connection.requestMethod = "GET"
        connection.connectTimeout = 30000
        connection.readTimeout = 30000

        if (destination.exists()) {
            val downloaded = destination.length()
            if (downloaded > 0) {
                connection.setRequestProperty("Range", "bytes=$downloaded-")
            }
        }

        val fileSize = connection.contentLengthLong
        val input = connection.getInputStream()
        val output = FileOutputStream(destination, destination.exists())

        val buffer = ByteArray(8192)
        var totalRead = if (destination.exists()) destination.length() else 0L
        var bytesRead = input.read(buffer)

        while (bytesRead != -1 && !cancelled) {
            while (paused && !cancelled) {
                Thread.sleep(100)
            }
            if (cancelled) break

            output.write(buffer, 0, bytesRead)
            totalRead += bytesRead

            if (fileSize > 0) {
                progressCallback((totalRead.toFloat() / fileSize).coerceAtMost(1f))
            }

            bytesRead = input.read(buffer)
        }

        output.close()
        input.close()

        if (cancelled) {
            destination.delete()
        }
    }

    fun pause() { paused = true }
    fun resume() { paused = false }
    fun cancel() {
        cancelled = true
        connection?.disconnect()
    }
}