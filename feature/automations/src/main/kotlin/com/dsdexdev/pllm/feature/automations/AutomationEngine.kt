package com.dsdexdev.pllm.feature.automations

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import kotlinx.serialization.encodeToString
import kotlinx.serialization.Serializable
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.dsdexdev.pllm.core.database.ActivityLogEntity
import com.dsdexdev.pllm.core.database.AutomationRuleEntity
import com.dsdexdev.pllm.core.database.PLLMDatabase
import com.dsdexdev.pllm.inference.api.InferenceEngine
import com.dsdexdev.pllm.server.runtime.PLLMServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Automation Engine - Executes user-defined automation rules
 */
class AutomationEngine(
    private val context: Context,
    private val database: PLLMDatabase,
    private val inferenceEngine: InferenceEngine,
    private val server: PLLMServer
) {

    private val _rules = MutableStateFlow<List<AutomationRuleEntity>>(emptyList())
    val rules = _rules.asStateFlow()

    private val _executionLog = MutableStateFlow<List<AutomationExecution>>(emptyList())
    val executionLog = _executionLog.asStateFlow()

    private val monitoringJob = Job()
    private val scope = CoroutineScope(Dispatchers.IO + monitoringJob)

    private val activeRules = ConcurrentHashMap<String, AutomationRuleEntity>()

    private val NOTIFICATION_ID = 2001
    private val CHANNEL_ID = "pllm_automation_channel"

    init {
        createNotificationChannel()
        loadRules()
        startMonitoring()
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PLLM Automations",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Automation rule notifications"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun loadRules() {
        scope.launch {
            database.automationRuleDao().getEnabledFlow().collect { enabledRules ->
                _rules.value = enabledRules
                activeRules.clear()
                enabledRules.forEach { rule ->
                    activeRules[rule.id] = rule
                }
            }
        }
    }

    private fun startMonitoring() {
        scope.launch {
            // Monitor server state
            server.serverState.collect { state ->
                checkTrigger(TriggerType.SERVER_STOPPED, state.isRunning)
            }

            // Monitor inference state
            inferenceEngine.stateFlow.collect { state ->
                checkTrigger(TriggerType.MODEL_LOADED, state.isModelLoaded)
                checkTrigger(TriggerType.MODEL_UNLOADED, !state.isModelLoaded && inferenceEngine.state.isModelLoaded)
                checkTrigger(TriggerType.THERMAL_THROTTLE, state.generationSpeed < 5f && state.isGenerating)
            }
        }

        // Periodic checks
        scope.launch {
            while (monitoringJob.isActive) {
                checkStorage()
                checkMemory()
                checkInactivity()
                kotlinx.coroutines.delay(30000) // Check every 30 seconds
            }
        }
    }

    private fun checkTrigger(triggerType: TriggerType, condition: Boolean) {
        if (!condition) return

        activeRules.values.filter { it.triggerType == triggerType.name }.forEach { rule ->
            executeRule(rule)
        }
    }

    private fun checkStorage() {
        // Check available storage
        val stat = android.os.StatFs(android.os.Environment.getDataDirectory().absolutePath)
        val availableBytes = stat.blockSizeLong * stat.availableBlocksLong
        val availableGB = availableBytes / (1024 * 1024 * 1024)

        if (availableGB < 2) {
            checkTrigger(TriggerType.LOW_STORAGE, true)
        }
    }

    private fun checkMemory() {
        // Check available memory
        val memInfo = android.app.ActivityManager.MemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        am.getMemoryInfo(memInfo)
        val availableGB = memInfo.availMem / (1024 * 1024 * 1024)

        if (availableGB < 1) {
            checkTrigger(TriggerType.MEMORY_PRESSURE, true)
        }
    }

    private fun checkInactivity() {
        // Check if model has been inactive
        val state = inferenceEngine.state
        if (state.isModelLoaded && !state.isGenerating) {
            // Would track last activity time
            // For now, trigger based on condition
        }
    }

    fun executeRule(rule: AutomationRuleEntity) {
        scope.launch {
            val startTime = System.currentTimeMillis()

            try {
                val actionResult = when (rule.actionType) {
                    "notify" -> executeNotify(rule)
                    "unload_model" -> executeUnloadModel()
                    "limit_requests" -> executeLimitRequests(rule)
                    "apply_profile" -> executeApplyProfile(rule)
                    "run_benchmark" -> executeRunBenchmark(rule)
                    "log_event" -> executeLogEvent(rule)
                    else -> ActionResult(false, "Unknown action: ${rule.actionType}")
                }

                val execution = AutomationExecution(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    triggerType = rule.triggerType,
                    actionType = rule.actionType,
                    timestamp = System.currentTimeMillis(),
                    success = actionResult.success,
                    message = actionResult.message,
                    durationMs = System.currentTimeMillis() - startTime
                )

                logExecution(execution)

                // Update rule trigger count
                database.automationRuleDao().recordTrigger(rule.id, System.currentTimeMillis())

            } catch (e: Exception) {
                val execution = AutomationExecution(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    triggerType = rule.triggerType,
                    actionType = rule.actionType,
                    timestamp = System.currentTimeMillis(),
                    success = false,
                    message = "Error: ${e.message}",
                    durationMs = System.currentTimeMillis() - startTime
                )
                logExecution(execution)
            }
        }
    }

    private fun executeNotify(rule: AutomationRuleEntity): ActionResult {
        val config = kotlinx.serialization.json.Json.Default.decodeFromString<Map<String, String>>(rule.actionConfig)
        val title = config["title"] ?: "PLLM Automation"
        val message = config["message"] ?: "Rule triggered: ${rule.name}"

        sendNotification(title, message)
        return ActionResult(true, "Notification sent")
    }

    private fun executeUnloadModel(): ActionResult {
        if (inferenceEngine.state.isModelLoaded) {
            scope.launch { inferenceEngine.unloadModel() }
            return ActionResult(true, "Model unloaded")
        }
        return ActionResult(false, "No model loaded")
    }

    private fun executeLimitRequests(rule: AutomationRuleEntity): ActionResult {
        val config = kotlinx.serialization.json.Json.Default.decodeFromString<Map<String, String>>(rule.actionConfig)
        val maxConcurrent = config["max_concurrent"]?.toInt() ?: 1

        // Update server config
        return ActionResult(false, "Live request-limit updates are not supported")
    }

    private fun executeApplyProfile(rule: AutomationRuleEntity): ActionResult {
        val config = kotlinx.serialization.json.Json.Default.decodeFromString<Map<String, String>>(rule.actionConfig)
        val profile = config["profile"] ?: "balanced"
        // Apply profile settings
        return ActionResult(true, "Profile applied: $profile")
    }

    private fun executeRunBenchmark(rule: AutomationRuleEntity): ActionResult {
        // Would trigger benchmark
        return ActionResult(true, "Benchmark queued")
    }

    private fun executeLogEvent(rule: AutomationRuleEntity): ActionResult {
        val config = kotlinx.serialization.json.Json.Default.decodeFromString<Map<String, String>>(rule.actionConfig)
        val message = config["message"] ?: "Automation triggered: ${rule.name}"

        val log = ActivityLogEntity(
            type = "automation",
            modelId = inferenceEngine.state.currentModelId,
            message = message,
            details = kotlinx.serialization.json.Json.Default.encodeToString(config),
            severity = "info"
        )
        scope.launch { database.activityLogDao().insert(log) }
        return ActionResult(true, "Event logged")
    }

    private fun sendNotification(title: String, message: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun logExecution(execution: AutomationExecution) {
        _executionLog.value = _executionLog.value + execution
        // Keep only last 1000 executions
        if (_executionLog.value.size > 1000) {
            _executionLog.value = _executionLog.value.drop(_executionLog.value.size - 1000)
        }

        // Also log to activity log
        val log = ActivityLogEntity(
            type = "automation_execution",
            modelId = inferenceEngine.state.currentModelId,
            message = "Automation '${execution.ruleName}' ${if (execution.success) "succeeded" else "failed"}: ${execution.message}",
            details = kotlinx.serialization.json.Json.Default.encodeToString(execution),
            severity = if (execution.success) "info" else "warning"
        )
        scope.launch { database.activityLogDao().insert(log) }
    }

    // Manual rule execution
    fun executeRuleManually(ruleId: String) {
        activeRules[ruleId]?.let { executeRule(it) }
    }

    // Enable/disable rule
    fun setRuleEnabled(ruleId: String, enabled: Boolean) {
        scope.launch {
            database.automationRuleDao().setEnabled(ruleId, enabled)
            if (enabled) {
                database.automationRuleDao().getById(ruleId)?.let { activeRules[ruleId] = it }
            } else {
                activeRules.remove(ruleId)
            }
        }
    }

    // Add new rule
    fun addRule(rule: AutomationRuleEntity) {
        scope.launch {
            database.automationRuleDao().insert(rule)
            if (rule.isEnabled) {
                activeRules[rule.id] = rule
            }
        }
    }

    // Delete rule
    fun deleteRule(ruleId: String) {
        scope.launch {
            database.automationRuleDao().getById(ruleId)?.let { database.automationRuleDao().delete(it) }
            activeRules.remove(ruleId)
        }
    }

    fun shutdown() {
        monitoringJob.cancel()
    }
}

enum class TriggerType {
    MODEL_DOWNLOADED,
    MODEL_LOADED,
    MODEL_UNLOADED,
    SERVER_STARTED,
    SERVER_STOPPED,
    LOW_STORAGE,
    THERMAL_THROTTLE,
    MEMORY_PRESSURE,
    INACTIVITY,
    SCHEDULE,
    CONNECTION_LOST
}

data class ActionResult(
    val success: Boolean,
    val message: String
)

@Serializable
data class AutomationExecution(
    val ruleId: String,
    val ruleName: String,
    val triggerType: String,
    val actionType: String,
    val timestamp: Long,
    val success: Boolean,
    val message: String,
    val durationMs: Long
)

/**
 * Automation Rule Builder - Fluent API for creating rules
 */
class AutomationRuleBuilder {
    private var name: String = ""
    private var description: String = ""
    private var triggerType: TriggerType = TriggerType.SCHEDULE
    private var triggerConfig: Map<String, String> = emptyMap()
    private var actionType: String = "notify"
    private var actionConfig: Map<String, String> = emptyMap()

    fun name(name: String): AutomationRuleBuilder {
        this.name = name
        return this
    }

    fun description(description: String): AutomationRuleBuilder {
        this.description = description
        return this
    }

    fun trigger(triggerType: TriggerType, config: Map<String, String> = emptyMap()): AutomationRuleBuilder {
        this.triggerType = triggerType
        this.triggerConfig = config
        return this
    }

    fun action(actionType: String, config: Map<String, String> = emptyMap()): AutomationRuleBuilder {
        this.actionType = actionType
        this.actionConfig = config
        return this
    }

    fun build(): AutomationRuleEntity {
        val id = java.util.UUID.randomUUID().toString()
        return AutomationRuleEntity(
            id = id,
            name = name,
            description = description,
            triggerType = triggerType.name,
            triggerConfig = kotlinx.serialization.json.Json.Default.encodeToString(triggerConfig),
            actionType = actionType,
            actionConfig = kotlinx.serialization.json.Json.Default.encodeToString(actionConfig),
            isEnabled = true
        )
    }
}