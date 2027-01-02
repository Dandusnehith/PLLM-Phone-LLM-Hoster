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
    val availableRamBytes: Long = readMemInfo("MemAvailable"),
    val totalStorageBytes: Long = getTotalStorageBytes(),
    val availableStorageBytes: Long = getAvailableStorageBytes(),
    val isFoldable: Boolean = Build.MODEL.contains("fold", true) || Build.MODEL.contains("flip", true),
    val foldableType: FoldableType = when { Build.MODEL.contains("flip", true) -> FoldableType.FLIP; Build.MODEL.contains("fold", true) -> FoldableType.FOLD; else -> FoldableType.NONE },
    val hasGpu: Boolean = hasGpuSupport(),
    val gpuInfo: String = getGpuInfo(),
    val npuInfo: String = getNpuInfo(),
    val thermalThrottlingSupported: Boolean = isThermalThrottlingSupported(),
    val batteryCapacityMah: Int = 0,
    val screenDensity: Float = android.content.res.Resources.getSystem().displayMetrics.density,
    val screenWidth: Int = android.content.res.Resources.getSystem().displayMetrics.widthPixels,
    val screenHeight: Int = android.content.res.Resources.getSystem().displayMetrics.heightPixels
) {
    companion object {
        // Kernel values are in KiB. DeviceDetector supplies ActivityManager readings for live use.
        private fun readMemInfo(key: String): Long = runCatching {
            java.io.File("/proc/meminfo").useLines { lines ->
                lines.firstOrNull { it.startsWith("$key:") }
                    ?.substringAfter(':')?.trim()?.substringBefore(' ')?.toLong()?.times(1024) ?: 0L
            }
        }.getOrDefault(0L)

        private fun getTotalRamBytes(): Long = readMemInfo("MemTotal")

        private fun getTotalStorageBytes(): Long {
            val stat = android.os.StatFs(android.os.Environment.getDataDirectory().absolutePath)
            return stat.blockSizeLong * stat.blockCountLong
        }

        private fun getAvailableStorageBytes(): Long {
            val stat = android.os.StatFs(android.os.Environment.getDataDirectory().absolutePath)
            return stat.blockSizeLong * stat.availableBlocksLong
        }

        private fun hasGpuSupport(): Boolean {
            return android.opengl.GLES30.glGetString(android.opengl.GLES30.GL_VERSION) != null ||
                   android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_VERSION) != null
        }

        private fun getGpuInfo(): String {
            return android.opengl.GLES30.glGetString(android.opengl.GLES30.GL_RENDERER)?.toString() ?:
                   android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_RENDERER)?.toString() ?:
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

    }
}

@Serializable
enum class FoldableType {
    NONE, FOLD, FLIP, DUAL_SCREEN
}
