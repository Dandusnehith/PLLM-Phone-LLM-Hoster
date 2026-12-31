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
import androidx.lifecycle.LifecycleService
import com.dsdexdev.pllm.core.common.ApiModels
import com.dsdexdev.pllm.core.common.InferenceBackend
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.ModelInfo
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.database.DatabaseRepository
import com.dsdexdev.pllm.core.database.PLLMDatabase
import com.dsdexdev.pllm.core.database.ServerConfigEntity
import com.dsdexdev.pllm.inference.api.InferenceEngine
import com.dsdexdev.pllm.server.api.ApiRoutes
import com.dsdexdev.pllm.server.api.ModelProvider
import com.dsdexdev.pllm.server.api.ServerConfigProvider
import io.ktor.server.application.Application
import io.ktor.server.application.embeddedServer
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.serialization.json
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.plugins.statuspages.status
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MutableStateFlow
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
    val lastError: String? = null
)

class PLLMServer(
    private val context: Context,
    private val inferenceEngine: InferenceEngine,
    private val database: PLLMDatabase,
    private val databaseRepository: DatabaseRepository
) : LifecycleService(), ServerConfigProvider, ModelProvider {

    private val _serverState = MutableStateFlow(ServerState())
    val serverState = _serverState.asStateFlow()

    private var server: EmbeddedServer? = null
    private var serverJob: Job? = null
    private var startTime = 0L
    private val activeRequests = ConcurrentHashMap<String, Long>()
    private var wakeLock: PowerManager.WakeLock? = null

    // Notification
    private val NOTIFICATION_ID = 1001
    private val CHANNEL_ID = "pllm_server_channel"

    override val startTime: Long
        get() = startTime

    override val port: Int
        get() = getPort()

    override val bindAddress: String
        get() = getBindAddress()

    override val apiKey: String
        get() = getApiKey()

    override val requireAuth: Boolean
        get() = getRequireAuth()

    override val maxConcurrentRequests: Int
        get() = getMaxConcurrentRequests()

    override val requestTimeoutMs: Int
        get() = getRequestTimeoutMs()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification("Starting..."))
        return START_STICKY
    }

    override fun onDestroy() {
        stopServer()
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Start the server
     */
    suspend fun startServer(): Result<Unit> = coroutineScope {
        if (_serverState.value.isRunning) {
            return@coroutineScope Result.Success(Unit)
        }

        _serverState.value = _serverState.value.copy(lastError = null)

        val config = database.serverConfigDao().getConfig() ?: ServerConfigEntity()
        val port = config.port
        val bindAddress = config.bindAddress

        try {
            server = embeddedServer(Netty, port = port, host = bindAddress) {
                install(ContentNegotiation) {
                    json()
                }
                install(StatusPages) {
                    status<Throwable> { call, cause ->
                        call.respond(com.dsdexdev.pllm.core.common.ApiModels.ErrorResponse(
                            com.dsdexdev.pllm.core.common.ApiModels.ApiError(
                                "Internal server error: ${cause.message}",
                                "internal_error"
                            )
                        ))
                    }
                }
                routing {
                    ApiRoutes(inferenceEngine, this@PLLMServer, this@PLLMServer).apiRoutes()
                }
            }

            serverJob = launch(Dispatchers.IO) {
                server?.start(wait = true)
            }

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
                currentModel = inferenceEngine.state.currentModelId
            )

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
            server?.stop(0, 0, null)
            server = null
            serverJob = null

            _serverState.value = ServerState()

            stopForeground(true)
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
    override fun getAvailableModels(): List<ModelInfo> {
        return database.modelDao().getDownloaded().map { it.toModelInfo() }
    }

    override fun getModel(id: String): ModelInfo? {
        return database.modelDao().getById(id)?.toModelInfo()
    }

    // Configuration getters
    private fun getPort(): Int {
        return database.serverConfigDao().getConfig()?.port ?: 8080
    }

    private fun getBindAddress(): String {
        return database.serverConfigDao().getConfig()?.bindAddress ?: "0.0.0.0"
    }

    private fun getApiKey(): String {
        return database.serverConfigDao().getConfig()?.apiKey ?: generateApiKey()
    }

    private fun getRequireAuth(): Boolean {
        return database.serverConfigDao().getConfig()?.requireAuth ?: true
    }

    private fun getMaxConcurrentRequests(): Int {
        return database.serverConfigDao().getConfig()?.maxConcurrentRequests ?: 2
    }

    private fun getRequestTimeoutMs(): Int {
        return database.serverConfigDao().getConfig()?.requestTimeoutMs ?: 120000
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
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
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
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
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
        val manager = getSystemService(NotificationManager::class.java)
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
        launch(Dispatchers.Main) {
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
            severity = "info"
        )
        databaseRepository.logActivity(log)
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