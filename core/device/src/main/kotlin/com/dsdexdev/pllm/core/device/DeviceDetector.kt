package com.dsdexdev.pllm.core.device

import kotlin.math.min
import kotlin.math.max
import kotlinx.coroutines.channels.awaitClose
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.WindowManager
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import com.dsdexdev.pllm.core.common.DeviceInfo
import com.dsdexdev.pllm.core.common.FoldableType
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Device detection and hardware analysis.
 * Provides comprehensive device information for model compatibility.
 */
class DeviceDetector(private val context: Context) {

    /**
     * Get comprehensive device information.
     */
    suspend fun getDeviceInfo(): Result<DeviceInfo> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)

            val totalRam = memoryInfo.totalMem
            val availableRam = memoryInfo.availMem
            val storage = getStorageInfo()
            val isFoldable = isFoldableDevice()
            val foldableType = detectFoldableType()
            val hasGpu = hasGpuSupport()
            val gpuInfo = getGpuInfo()
            val npuInfo = getNpuInfo()
            val batteryCapacity = getBatteryCapacity()
            val screenMetrics = getScreenMetrics()

            DeviceInfo(
                model = Build.MODEL,
                manufacturer = Build.MANUFACTURER,
                brand = Build.BRAND,
                device = Build.DEVICE,
                hardware = Build.HARDWARE,
                cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
                cpuAbis = Build.SUPPORTED_ABIS.toList(),
                androidVersion = Build.VERSION.RELEASE,
                apiLevel = Build.VERSION.SDK_INT,
                totalRamBytes = totalRam,
                availableRamBytes = availableRam,
                totalStorageBytes = storage.total,
                availableStorageBytes = storage.available,
                isFoldable = isFoldable,
                foldableType = foldableType,
                hasGpu = hasGpu,
                gpuInfo = gpuInfo,
                npuInfo = npuInfo,
                thermalThrottlingSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                batteryCapacityMah = batteryCapacity,
                screenDensity = screenMetrics.density,
                screenWidth = screenMetrics.widthPixels,
                screenHeight = screenMetrics.heightPixels
            )
        }
    }

    /**
     * Get device performance tier classification.
     */
    suspend fun getPerformanceTier(): Result<PerformanceTier> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val deviceInfo = getDeviceInfo().getOrThrow()
            classifyPerformanceTier(deviceInfo)
        }
    }

    /**
     * Get recommended inference settings for this device.
     */
    suspend fun getRecommendedInferenceSettings(): Result<InferenceRecommendation> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val deviceInfo = getDeviceInfo().getOrThrow()
            val tier = getPerformanceTier().getOrThrow()

            InferenceRecommendation(
                deviceTier = tier,
                recommendedThreadCount = calculateThreadCount(deviceInfo),
                recommendedContextLength = calculateContextLength(deviceInfo, tier),
                recommendedGpuLayers = if (deviceInfo.hasGpu) 99 else 0,
                recommendedBatchSize = calculateBatchSize(deviceInfo, tier),
                useMlock = deviceInfo.totalRamBytes > 6L * 1024 * 1024 * 1024, // > 6GB
                useMmap = true,
                maxConcurrentRequests = calculateMaxConcurrent(tier),
                memoryLimitMB = calculateMemoryLimit(deviceInfo),
                warnings = generateWarnings(deviceInfo, tier)
            )
        }
    }

    /**
     * Observe fold state changes using Jetpack WindowManager.
     */
    fun observeFoldState(): Flow<FoldState> = callbackFlow {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowInfoTracker = WindowInfoTracker.getOrCreate(context)
            val subscription = launch { windowInfoTracker.windowLayoutInfo(context).collect { windowLayoutInfo ->
                val foldState = parseFoldState(windowLayoutInfo)
                trySend(foldState)
            }
            }
            awaitClose { subscription.cancel() }
        } else {
            // Fallback for older API levels
            trySend(FoldState.UNKNOWN)
            awaitClose {}
        }
    }

    private fun getTotalRam(): Long {
        val memInfo = android.os.Debug.MemoryInfo()
        android.os.Debug.getMemoryInfo(memInfo)
        return memInfo.totalPss.toLong() * 1024
    }

    private fun getStorageInfo(): StorageInfo {
        val dataDir = Environment.getDataDirectory()
        val stat = StatFs(dataDir.absolutePath)
        val total = stat.blockSizeLong * stat.blockCountLong
        val available = stat.blockSizeLong * stat.availableBlocksLong
        return StorageInfo(total, available)
    }

    private fun isFoldableDevice(): Boolean {
        return context.packageManager.hasSystemFeature("android.hardware.type.foldable") ||
               isSamsungFoldable() ||
               isGoogleFoldable()
    }

    private fun isSamsungFoldable(): Boolean {
        return Build.MANUFACTURER.equals("samsung", ignoreCase = true) &&
               (Build.MODEL.contains("Fold", ignoreCase = true) ||
                Build.MODEL.contains("Flip", ignoreCase = true) ||
                Build.MODEL.contains("Z Fold", ignoreCase = true) ||
                Build.MODEL.contains("Z Flip", ignoreCase = true))
    }

    private fun isGoogleFoldable(): Boolean {
        return Build.MANUFACTURER.equals("google", ignoreCase = true) &&
               Build.MODEL.contains("Fold", ignoreCase = true)
    }

    private fun detectFoldableType(): FoldableType {
        if (!isFoldableDevice()) return FoldableType.NONE

        return when {
            Build.MODEL.contains("Flip", ignoreCase = true) -> FoldableType.FLIP
            Build.MODEL.contains("Fold", ignoreCase = true) -> FoldableType.FOLD
            context.packageManager.hasSystemFeature("android.hardware.type.dual_screen") -> FoldableType.DUAL_SCREEN
            else -> FoldableType.FOLD
        }
    }

    private fun hasGpuSupport(): Boolean {
        // Check for Vulkan support
        val hasVulkan = context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0)
        // Check for OpenGL ES 3.0+
        val hasGles3 = context.packageManager.hasSystemFeature("android.hardware.opengles.aep")
        return hasVulkan || hasGles3
    }

    private fun getGpuInfo(): String {
        return try {
            val egl = javax.microedition.khronos.egl.EGLContext.getEGL() as javax.microedition.khronos.egl.EGL10
            val display = egl.eglGetDisplay(javax.microedition.khronos.egl.EGL10.EGL_DEFAULT_DISPLAY)
            val vendor = egl.eglQueryString(display, android.opengl.EGL14.EGL_VENDOR)
            val renderer = android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_RENDERER)
            val glVersion = android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_VERSION)
            "$vendor | $renderer | GL: $glVersion"
        } catch (e: Exception) {
            "Unknown GPU"
        }
    }

    private fun getNpuInfo(): String {
        val nnapiSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        val mlSupported = context.packageManager.hasSystemFeature("android.hardware.ml")

        return when {
            mlSupported -> "ML Accelerator Available"
            nnapiSupported -> "NNAPI Supported"
            else -> "No NPU/ML Acceleration"
        }
    }

    private fun getBatteryCapacity(): Int {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            batteryManager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        } else {
            0 // Unknown
        }
    }

    private fun getScreenMetrics(): android.util.DisplayMetrics {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = android.util.DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return metrics
    }

    private fun parseFoldState(windowLayoutInfo: WindowLayoutInfo): FoldState {
        val displayFeatures = windowLayoutInfo.displayFeatures
        if (displayFeatures.isEmpty()) {
            return FoldState.FLAT
        }

        for (feature in displayFeatures) {
            if (feature is androidx.window.layout.FoldingFeature) {
                return when (feature.state) {
                    androidx.window.layout.FoldingFeature.State.FLAT -> FoldState.FLAT
                    androidx.window.layout.FoldingFeature.State.HALF_OPENED -> FoldState.HALF_OPENED
                    else -> FoldState.UNKNOWN
                }
            }
        }
        return FoldState.UNKNOWN
    }

    private fun classifyPerformanceTier(deviceInfo: DeviceInfo): PerformanceTier {
        val ramGb = deviceInfo.totalRamBytes / (1024 * 1024 * 1024)
        val storageGb = deviceInfo.totalStorageBytes / (1024 * 1024 * 1024)
        val apiLevel = deviceInfo.apiLevel
        val hasGpu = deviceInfo.hasGpu

        // High-memory flagship (16GB+ RAM)
        if (ramGb >= 16) return PerformanceTier.HIGH_MEMORY_FLAGSHIP

        // Flagship (12GB+ RAM, modern API, GPU)
        if (ramGb >= 12 && apiLevel >= 33 && hasGpu) return PerformanceTier.FLAGSHIP

        // Upper mid-range (8GB+ RAM, modern API)
        if (ramGb >= 8 && apiLevel >= 31) return PerformanceTier.UPPER_MID_RANGE

        // Mid-range (6GB+ RAM)
        if (ramGb >= 6) return PerformanceTier.MID_RANGE

        // Basic (4GB+ RAM)
        if (ramGb >= 4) return PerformanceTier.BASIC

        // Entry-level (< 4GB RAM)
        return PerformanceTier.ENTRY_LEVEL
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
        // Leave 1.5GB for system, use up to 70% of available
        return max(512, (availableGb * 1024 * 0.7).toInt())
    }

    private fun generateWarnings(deviceInfo: DeviceInfo, tier: PerformanceTier): List<String> {
        val warnings = mutableListOf<String>()
        val ramGb = deviceInfo.totalRamBytes / (1024 * 1024 * 1024)

        if (ramGb < 4) {
            warnings.add("Low RAM (${ramGb}GB): Only small models (≤3B) will fit")
        }
        if (!deviceInfo.hasGpu) {
            warnings.add("No GPU acceleration: Inference will be CPU-only (slower)")
        }
        if (deviceInfo.apiLevel < 30) {
            warnings.add("Older Android version (API ${deviceInfo.apiLevel}): Some features may be limited")
        }
        if (deviceInfo.availableStorageBytes < 2L * 1024 * 1024 * 1024) {
            warnings.add("Low storage: May not have space for model downloads")
        }

        return warnings
    }

    private data class StorageInfo(val total: Long, val available: Long)
}

/**
 * Device performance tier classification.
 */
enum class PerformanceTier(val displayName: String, val description: String) {
    ENTRY_LEVEL("Entry Level", "Basic inference only, very small models"),
    BASIC("Basic", "Small models (1-3B), limited context"),
    MID_RANGE("Mid Range", "Medium models (3-7B), decent context"),
    UPPER_MID_RANGE("Upper Mid Range", "Medium-large models (7-13B), good context"),
    FLAGSHIP("Flagship", "Large models (13B+), full context"),
    HIGH_MEMORY_FLAGSHIP("High-Memory Flagship", "Very large models (30B+), extended context");

}

/**
 * Fold state from WindowManager.
 */
enum class FoldState {
    FLAT,
    HALF_OPENED,
    UNKNOWN
}

/**
 * Inference configuration recommendations.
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