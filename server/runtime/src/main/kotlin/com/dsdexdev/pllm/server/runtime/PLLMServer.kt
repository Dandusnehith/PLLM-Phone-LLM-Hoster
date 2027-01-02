package com.dsdexdev.pllm.server.runtime

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.dsdexdev.pllm.core.common.InferenceBackend
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import com.dsdexdev.pllm.core.database.DatabaseRepository
import com.dsdexdev.pllm.core.database.PLLMDatabase
import com.dsdexdev.pllm.core.database.ServerConfigEntity
import com.dsdexdev.pllm.inference.api.InferenceEngine
import com.dsdexdev.pllm.server.api.ApiRoutes
import com.dsdexdev.pllm.server.api.ModelProvider
import com.dsdexdev.pllm.server.api.ServerConfigProvider
import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.application.install
import io.ktor.server.auth.authenticate
import com.dsdexdev.pllm.server.api.configureAuth
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.SupervisorJob
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap

/**
 * PLLM Server Runtime
 * Manages the embedded HTTP server lifecycle
 */

// Server state
data class ServerState(
    val isRunning: Boolean = false,
    val port: Int = 8080,
    val bindAddress: String = "0.0.0.0",
    val localUrl: String = "",
    val lanUrl: String = "",
    val uptimeMs: Long = 0,
    val activeConnections: Int = 0,
    val totalRequests: Long = 0,
    val successfulRequests: Long = 0,
    val failedRequests: Long = 0,
    val currentModel: String? = null,
    val lastError: String? = null,
    val apiKey: String = "",
    val maxConcurrentRequests: Int = 2,
    val requestTimeoutMs: Int = 120000
)

class PLLMServer(
    private val context: Context,
    private val inferenceEngine: InferenceEngine,
    private val database: PLLMDatabase,
    private val databaseRepository: DatabaseRepository
) : ServerConfigProvider, ModelProvider {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var config = ServerConfigEntity(apiKey = "")
    private var uptimeJob: Job? = null

    private val _serverState = MutableStateFlow(ServerState())
    val serverState = _serverState.asStateFlow()

    private var server: EmbeddedServer<*, *>? = null
    private var serverJob: Job? = null
    override var startTime = 0L
        private set
    private val activeRequests = ConcurrentHashMap<String, Long>()
    private var wakeLock: PowerManager.WakeLock? = null

    // Notification
    private val NOTIFICATION_ID = 1001
    private val CHANNEL_ID = "pllm_server_channel"

    override val port: Int get() = config.port
    override val bindAddress: String get() = config.bindAddress
    override val apiKey: String get() = config.apiKey
    override val requireAuth: Boolean get() = config.requireAuth
    override val maxConcurrentRequests: Int get() = config.maxConcurrentRequests
    override val requestTimeoutMs: Int get() = config.requestTimeoutMs

    /**
     * Start the server
     */
    suspend fun startServer(): Result<Unit> = coroutineScope {
        if (_serverState.value.isRunning) {
            return@coroutineScope Result.Success(Unit)
        }

        _serverState.value = _serverState.value.copy(lastError = null)

        config = database.serverConfigDao().getConfig() ?: ServerConfigEntity(apiKey = generateApiKey()).also { database.serverConfigDao().insert(it) }
        val port = config.port
        val bindAddress = config.bindAddress

        try {
            server = embeddedServer(Netty, port = port, host = bindAddress) {
                install(ContentNegotiation) {
                    json()
                }
                install(StatusPages) {
                    exception<Throwable> { call, cause ->
                        call.respond(com.dsdexdev.pllm.core.common.ErrorResponse(
                            com.dsdexdev.pllm.core.common.ApiError(
                                "Internal server error: ${cause.message}",
                                "internal_error"
                            )
                        ))
                    }
                }
                configureAuth(this@PLLMServer)
                routing {
                    val routes = ApiRoutes(inferenceEngine, this@PLLMServer, this@PLLMServer)
                    if (config.requireAuth) authenticate("api-key") { with(routes) { apiRoutes() } }
                    else with(routes) { apiRoutes() }
                }
            }

            withContext(Dispatchers.IO) { server?.start(wait = false) }
            createNotificationChannel()
            acquireWakeLock()

            startTime = System.currentTimeMillis()
            val localUrl = "http://127.0.0.1:$port"
            val lanUrl = getLanUrl(port)

            _serverState.value = ServerState(
                isRunning = true,
                port = port,
                bindAddress = bindAddress,
                localUrl = localUrl,
                lanUrl = lanUrl,
                uptimeMs = 0,
                currentModel = inferenceEngine.state.currentModelId, apiKey = config.apiKey,
                maxConcurrentRequests = config.maxConcurrentRequests, requestTimeoutMs = config.requestTimeoutMs
            )

            startUptimeUpdater()
            updateNotification("Running on $localUrl")
            logActivity("server_started", "Server started on port $port")

            Result.Success(Unit)
        } catch (e: Exception) {
            _serverState.value = _serverState.value.copy(lastError = e.message)
            logActivity("server_error", "Failed to start server: ${e.message}")
            Result.Failure(e)
        }
    }

    /**
     * Stop the server
     */
    suspend fun stopServer(): Result<Unit> = coroutineScope {
        if (!_serverState.value.isRunning) {
            return@coroutineScope Result.Success(Unit)
        }

        try {
            serverJob?.cancel()
            withContext(Dispatchers.IO) { server?.stop(500, 2000) }
            server = null
            serverJob = null

            _serverState.value = ServerState()

            uptimeJob?.cancel()
            releaseWakeLock()
            context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
            logActivity("server_stopped", "Server stopped")

            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    /**
     * Restart the server
     */
    suspend fun restartServer(): Result<Unit> = coroutineScope {
        stopServer()
        startServer()
    }

    // ModelProvider implementation
    override suspend fun getAvailableModels(): List<ModelInfo> {
        return database.modelDao().getDownloaded().map { it.toModelInfo() }
    }

    override suspend fun getModel(id: String): ModelInfo? {
        return database.modelDao().getById(id)?.toModelInfo()
    }

    private fun generateApiKey(): String {
        return "pllm_${java.util.UUID.randomUUID().toString().replace("-", "")}"
    }

    private fun getLanUrl(port: Int): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isUp && !iface.isLoopback) {
                    val addresses = iface.inetAddresses
                    while (addresses.hasMoreElements()) {
                        val addr = addresses.nextElement()
                        if (addr is java.net.Inet4Address) {
                            return "http://${addr.hostAddress}:$port"
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
        return ""
    }

    // Wake lock for background operation
    private fun acquireWakeLock() {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PLLM::ServerWakeLock")
        wakeLock?.acquire()
    }

    private fun releaseWakeLock() {
        wakeLock?.release()
        wakeLock = null
    }

    // Notification
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PLLM Server",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Local AI inference server status"
                setShowBadge(false)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("PLLM Server")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    // Request tracking
    fun recordRequestStart(requestId: String) {
        activeRequests[requestId] = System.currentTimeMillis()
        val state = _serverState.value
        _serverState.value = state.copy(
            activeConnections = activeRequests.size,
            totalRequests = state.totalRequests + 1
        )
    }

    fun recordRequestEnd(requestId: String, success: Boolean) {
        activeRequests.remove(requestId)
        val state = _serverState.value
        _serverState.value = state.copy(
            activeConnections = activeRequests.size,
            successfulRequests = state.successfulRequests + (if (success) 1 else 0),
            failedRequests = state.failedRequests + (if (success) 0 else 1)
        )
    }

    // Update uptime periodically
    fun startUptimeUpdater() {
        if (uptimeJob?.isActive == true) return
        uptimeJob = scope.launch {
            while (_serverState.value.isRunning) {
                val state = _serverState.value
                _serverState.value = state.copy(uptimeMs = System.currentTimeMillis() - startTime)
                kotlinx.coroutines.delay(1000)
            }
        }
    }

    // Activity logging
    private fun logActivity(type: String, message: String) {
        val log = com.dsdexdev.pllm.core.database.ActivityLogEntity(
            type = type,
            modelId = inferenceEngine.state.currentModelId,
            message = message,
            severity = "info", details = "{}"
        )
        scope.launch { databaseRepository.logActivity(log) }
    }

    // Update model info when model changes
    fun updateModelInfo() {
        val state = _serverState.value
        _serverState.value = state.copy(currentModel = inferenceEngine.state.currentModelId)
    }
}

/**
 * Server configuration data class for persistence
 */
data class ServerConfig(
    val port: Int = 8080,
    val bindAddress: String = "0.0.0.0",
    val apiKey: String = "",
    val requireAuth: Boolean = true,
    val maxConcurrentRequests: Int = 2,
    val requestTimeoutMs: Int = 120000,
    val enableLogging: Boolean = true,
    val logLevel: String = "INFO",
    val allowedOrigins: String = "*",
    val rateLimitPerMinute: Int = 60,
    val maxRequestSizeMb: Int = 10
)