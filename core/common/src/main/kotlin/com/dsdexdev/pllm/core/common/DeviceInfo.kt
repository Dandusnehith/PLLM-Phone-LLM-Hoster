package com.dsdexdev.pllm.core.common

import android.os.Build
import kotlinx.serialization.Serializable

/**
 * Device information and hardware capabilities.
 * Used for model compatibility analysis and inference configuration.
 */
@Serializable
data class DeviceInfo(
    val model: String = Build.MODEL,
    val manufacturer: String = Build.MANUFACTURER,
    val brand: String = Build.BRAND,
    val device: String = Build.DEVICE,
    val hardware: String = Build.HARDWARE,
    val cpuAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
    val cpuAbis: List<String> = Build.SUPPORTED_ABIS.toList(),
    val androidVersion: String = Build.VERSION.RELEASE,
    val apiLevel: Int = Build.VERSION.SDK_INT,
    val totalRamBytes: Long = getTotalRamBytes(),
    val availableRamBytes: Long = getAvailableRamBytes(),
    val totalStorageBytes: Long = getTotalStorageBytes(),
    val availableStorageBytes: Long = getAvailableStorageBytes(),
    val isFoldable: Boolean = isFoldableDevice(),
    val foldableType: FoldableType = detectFoldableType(),
    val hasGpu: Boolean = hasGpuSupport(),
    val gpuInfo: String = getGpuInfo(),
    val npuInfo: String = getNpuInfo(),
    val thermalThrottlingSupported: Boolean = isThermalThrottlingSupported(),
    val batteryCapacityMah: Int = getBatteryCapacityMah(),
    val screenDensity: Float = getScreenDensity(),
    val screenWidth: Int = getScreenWidth(),
    val screenHeight: Int = getScreenHeight()
) {
    companion object {
        private fun getTotalRamBytes(): Long {
            val memInfo = android.os.Debug.MemoryInfo()
            android.os.Debug.getMemoryInfo(memInfo)
            return memInfo.totalPss.toLong() * 1024
        }

        private fun getAvailableRamBytes(): Long {
            val memInfo = android.app.ActivityManager.MemoryInfo()
            val am = android.app.Application.getProcess().getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            am.getMemoryInfo(memInfo)
            return memInfo.availMem
        }

        private fun getTotalStorageBytes(): Long {
            val stat = android.os.StatFs(android.os.Environment.getDataDirectory().absolutePath)
            return stat.blockSizeLong * stat.blockCountLong
        }

        private fun getAvailableStorageBytes(): Long {
            val stat = android.os.StatFs(android.os.Environment.getDataDirectory().absolutePath)
            return stat.blockSizeLong * stat.availableBlocksLong
        }

        private fun isFoldableDevice(): Boolean {
            val context = android.app.Application.getProcess().getApplicationContext()
            val windowManager = context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager
            val display = windowManager.defaultDisplay
            return display.displayId != android.view.Display.DEFAULT_DISPLAY || context.packageManager.hasSystemFeature("android.hardware.type.foldable")
        }

        private fun detectFoldableType(): FoldableType {
            return if (isFoldableDevice()) {
                val context = android.app.Application.getProcess().getApplicationContext()
                val windowManager = context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager
                val display = windowManager.defaultDisplay
                val displayInfo = android.view.DisplayInfo()
                display.getDisplayInfo(displayInfo)
                if (displayInfo.name.contains("fold", true) || displayInfo.name.contains("flip", true)) {
                    FoldableType.FLIP
                } else {
                    FoldableType.FOLD
                }
            } else {
                FoldableType.NONE
            }
        }

        private fun hasGpuSupport(): Boolean {
            return android.opengl.GLES30.glGetString(android.opengl.GLES30.GL_VERSION) != null ||
                   android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_VERSION) != null
        }

        private fun getGpuInfo(): String {
            return android.opengl.GLES30.glGetString(android.opengl.GLES30.GL_RENDERER)?.toString() ??
                   android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_RENDERER)?.toString() ??
                   "Unknown"
        }

        private fun getNpuInfo(): String {
            // Check for NNAPI support
            val nnapi = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P
            return if (nnapi) "NNAPI Supported" else "NNAPI Not Supported"
        }

        private fun isThermalThrottlingSupported(): Boolean {
            return android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q
        }

        private fun getBatteryCapacityMah(): Int {
            // This is an approximation - actual capacity requires device-specific info
            val context = android.app.Application.getProcess().getApplicationContext()
            val batteryManager = context.getSystemService(android.content.Context.BATTERY_SERVICE) as android.os.BatteryManager
            return batteryManager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }

        private fun getScreenDensity(): Float {
            val context = android.app.Application.getProcess().getApplicationContext()
            return context.resources.displayMetrics.density
        }

        private fun getScreenWidth(): Int {
            val context = android.app.Application.getProcess().getApplicationContext()
            return context.resources.displayMetrics.widthPixels
        }

        private fun getScreenHeight(): Int {
            val context = android.app.Application.getProcess().getApplicationContext()
            return context.resources.displayMetrics.heightPixels
        }
    }
}

@Serializable
enum class FoldableType {
    NONE,
    FOLD,
    FLIP,
    DUAL_SCREEN
}