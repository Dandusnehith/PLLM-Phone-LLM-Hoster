package com.dsdexdev.pllm.core.device

import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.first
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.dsdexdev.pllm.core.common.FoldableType
import com.dsdexdev.pllm.core.common.InferenceState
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
 * Samsung Z Flip / Fold specific experience
 * Implements cover screen widgets, Flex Mode, Flex Window integration
 */
class ZFlipExperience(private val context: Context) {

    /**
     * Get Z Flip model name
     */
    fun getDeviceModel(): String {
        return Build.MODEL
    }

    /**
     * Get One UI version
     */
    fun getOneUIVersion(): String = runCatching {
        ProcessBuilder("getprop", "ro.build.version.oneui").start().inputStream.bufferedReader().use { it.readText().trim().ifEmpty { "Unknown" } }
    }.getOrDefault("Unknown")

    /**
     * Get Foldable type
     */
    fun getFoldableType(): FoldableType {
        val isFoldable = Build.MODEL.contains("Fold", true) || Build.MODEL.contains("Flip", true) ||
                         context.packageManager.hasSystemFeature("android.hardware.type.foldable")

        if (!isFoldable) return FoldableType.NONE

        val model = Build.MODEL
        return when {
            model.contains("Z Flip") || model.contains("Flip") -> FoldableType.FLIP
            model.contains("Z Fold") || model.contains("Fold") -> FoldableType.FOLD
            context.packageManager.hasSystemFeature("android.hardware.type.dual_screen") -> FoldableType.DUAL_SCREEN
            else -> FoldableType.FOLD
        }
    }

    /**
     * Get cover display dimensions (Samsung Z Flip specific)
     */
    suspend fun getCoverDisplayDimensions(): Result<CoverDisplayInfo> = withContext(Dispatchers.IO) {
        Result.runCatching {
            // Samsung Z Flip cover screen: ~260 × 512 at density 2.5
            val isSamsungFlip = Build.MANUFACTURER.equals("samsung", ignoreCase = true) &&
                    (Build.MODEL.contains("Z Flip") || Build.MODEL.contains("Flip"))

            if (isSamsungFlip) {
                CoverDisplayInfo(
                    foldableType = FoldableType.FLIP,
                    coverWidthPx = 260,
                    coverHeightPx = 512,
                    coverDensity = 2.5f,
                    mainDisplayWidthPx = 1080,
                    mainDisplayHeightPx = 2640,
                    mainDensity = 2.0f,
                    // Cover screen supported actions
                    coverActions = listOf(
                        "SERVER_STATUS",
                        "MODEL_NAME",
                        "CONNECTION_STATUS",
                        "BATTERY",
                        "THERMAL"
                    )
                )
            } else {
                CoverDisplayInfo(
                    foldableType = FoldableType.FOLD,
                    coverWidthPx = 0,
                    coverHeightPx = 0,
                    coverDensity = 1.0f,
                    mainDisplayWidthPx = 0,
                    mainDisplayHeightPx = 0,
                    mainDensity = 1.0f,
                    coverActions = emptyList()
                )
            }
        }
    }

    /**
     * Get fold state via WindowManager
     */
    suspend fun getFoldState(): Result<FoldStateInfo> = Result.runCatching {
        val info = WindowInfoTracker.getOrCreate(context).windowLayoutInfo(context).first()
        val feature = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
        val state = when (feature?.state) {
            FoldingFeature.State.FLAT -> FoldState.FLAT
            FoldingFeature.State.HALF_OPENED -> FoldState.HALF_OPENED
            else -> FoldState.UNKNOWN
        }
        val metrics = context.resources.displayMetrics
        FoldStateInfo(state, metrics.widthPixels / metrics.density < 600, metrics.widthPixels, metrics.heightPixels)
    }

    fun sendToCoverScreen(action: String, data: Map<String, String>): Result<Unit> =
        Result.Failure(UnsupportedOperationException("Samsung cover-screen integration is not installed"))

    suspend fun getAdaptiveUiConfig(): AdaptiveUiConfig {
        val type = getFoldableType()
        val state = getFoldState().getOrNull()
        return AdaptiveUiConfig(type, state?.foldState == FoldState.HALF_OPENED,
            getCoverDisplayDimensions(), false, getMainDisplayAdapter(type), getCoverWidgetAdapter(type))
    }

    private fun getMainDisplayAdapter(foldType: FoldableType): MainDisplayAdapter {
        return when (foldType) {
            FoldableType.FLIP -> MainDisplayAdapter(
                showBottomNav = true,
                showCoverWidgets = true,
                splitLayoutForFlexMode = true,
                coverScreenAccess = true
            )
            FoldableType.FOLD -> MainDisplayAdapter(
                showBottomNav = true,
                showCoverWidgets = false,
                splitLayoutForFlexMode = true,
                coverScreenAccess = false
            )
            FoldableType.DUAL_SCREEN -> MainDisplayAdapter(
                showBottomNav = true,
                showCoverWidgets = true,
                splitLayoutForFlexMode = false,
                coverScreenAccess = true
            )
            else -> MainDisplayAdapter(
                showBottomNav = true,
                showCoverWidgets = false,
                splitLayoutForFlexMode = false,
                coverScreenAccess = false
            )
        }
    }

    private fun getCoverWidgetAdapter(foldType: FoldableType): CoverWidgetAdapter {
        return when (foldType) {
            FoldableType.FLIP -> CoverWidgetAdapter(
                showServerStatus = true,
                showModelInfo = true,
                showConnectionStatus = true,
                showBatteryLevel = true,
                showThermalStatus = true
            )
            FoldableType.FOLD -> CoverWidgetAdapter(
                showServerStatus = false,
                showModelInfo = true,
                showConnectionStatus = false,
                showBatteryLevel = false,
                showThermalStatus = false
            )
            else -> CoverWidgetAdapter(
                showServerStatus = false,
                showModelInfo = false,
                showConnectionStatus = false,
                showBatteryLevel = false,
                showThermalStatus = false
            )
        }
    }
}

/**
 * Adaptive UI Configuration
 */
data class AdaptiveUiConfig(
    val foldType: FoldableType,
    val isFolded: Boolean,
    val coverDisplayInfo: Result<CoverDisplayInfo>?,
    val showCoverWidgets: Boolean,
    val mainDisplayAdapter: MainDisplayAdapter,
    val coverWidgetAdapter: CoverWidgetAdapter
)

/**
 * Main Display Adapter
 */
data class MainDisplayAdapter(
    val showBottomNav: Boolean,
    val showCoverWidgets: Boolean,
    val splitLayoutForFlexMode: Boolean,
    val coverScreenAccess: Boolean
)

/**
 * Cover Widget Adapter
 */
data class CoverWidgetAdapter(
    val showServerStatus: Boolean,
    val showModelInfo: Boolean,
    val showConnectionStatus: Boolean,
    val showBatteryLevel: Boolean,
    val showThermalStatus: Boolean
)

/**
 * Fold state info
 */
data class FoldStateInfo(
    val foldState: FoldState? = null,
    val isCompact: Boolean = false,
    val availableWidth: Int = 0,
    val availableHeight: Int = 0
)

/**
 * Cover display info
 */
data class CoverDisplayInfo(
    val foldableType: FoldableType,
    val coverWidthPx: Int,
    val coverHeightPx: Int,
    val coverDensity: Float,
    val mainDisplayWidthPx: Int,
    val mainDisplayHeightPx: Int,
    val mainDensity: Float,
    val coverActions: List<String>
)