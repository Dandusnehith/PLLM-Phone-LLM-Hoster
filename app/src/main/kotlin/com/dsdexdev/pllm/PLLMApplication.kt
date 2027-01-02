package com.dsdexdev.pllm

import kotlinx.coroutines.launch
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import android.app.Application
import android.content.Context
import com.dsdexdev.pllm.core.database.DatabaseRepository
import com.dsdexdev.pllm.core.database.PLLMDatabase
import com.dsdexdev.pllm.core.device.DeviceDetector
import com.dsdexdev.pllm.core.device.PerformanceTier
import com.dsdexdev.pllm.inference.api.InferenceEngine
import com.dsdexdev.pllm.inference.llama.LlamaCppEngine
import com.dsdexdev.pllm.inference.llama.LlamaCppEngineFactory
import com.dsdexdev.pllm.server.runtime.PLLMServer

/**
 * PLLM Main Application Class
 * Initializes all core components and provides dependency injection
 */
class PLLMApplication : Application(), com.dsdexdev.pllm.data.AppDependencies {

    // Core components
    lateinit var database: PLLMDatabase
    override lateinit var databaseRepository: DatabaseRepository
    override lateinit var deviceDetector: DeviceDetector
    override lateinit var inferenceEngine: InferenceEngine
    override lateinit var server: PLLMServer

    // State
    private var _deviceInfo = com.dsdexdev.pllm.core.common.DeviceInfo()
    private var _performanceTier: PerformanceTier? = null

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun get(context: Context): PLLMApplication = context.applicationContext as PLLMApplication
    }

    override fun onCreate() {
        super.onCreate()

        // Initialize database
        database = PLLMDatabase.getInstance(this)
        databaseRepository = DatabaseRepository(database)

        // Initialize device detector
        deviceDetector = DeviceDetector(this)

        // Initialize inference engine
        val factory = LlamaCppEngineFactory()
        inferenceEngine = factory.createEngine(this)

        // Initialize server
        server = PLLMServer(this, inferenceEngine, database, databaseRepository)

        // Start device analysis
        analyzeDevice()

        // Initialize server config if needed
        initializeServerConfig()

        // Observe inference engine state
        observeInferenceState()
    }

    private fun analyzeDevice() {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val deviceResult = deviceDetector.getDeviceInfo()
            deviceResult.onSuccess { info ->
                _deviceInfo = info
            }.onFailure { error ->
                android.util.Log.e("PLLM", "Failed to get device info", error)
            }

            val tierResult = deviceDetector.getPerformanceTier()
            tierResult.onSuccess { tier ->
                _performanceTier = tier
            }.onFailure { error ->
                android.util.Log.e("PLLM", "Failed to get performance tier", error)
            }
        }
    }

    private fun initializeServerConfig() {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val config = database.serverConfigDao().getConfig()
            if (config == null) {
                val newConfig = com.dsdexdev.pllm.core.database.ServerConfigEntity(
                    apiKey = "pllm_${java.util.UUID.randomUUID().toString().replace("-", "")}"
                )
                database.serverConfigDao().insert(newConfig)
            }
        }
    }

    private fun observeInferenceState() {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
            inferenceEngine.stateFlow.collect { state ->
                // Update server model info
                server.updateModelInfo()

                // Update uptime
                if (server.serverState.value.isRunning) {
                    server.startUptimeUpdater()
                }
            }
        }
    }

    override fun getDeviceInfo(): com.dsdexdev.pllm.core.common.DeviceInfo = _deviceInfo
    override fun getPerformanceTier(): PerformanceTier? = _performanceTier

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            // Handle low memory
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                inferenceEngine.unloadModel()
            }
        }
    }
}

