package com.dsdexdev.pllm.core.device

import android.content.Context
import android.view.WindowInfo
import androidx.window.layout.WindowInfoTracker
import com.dsdexdev.pllm.core.common.FoldableType
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.Result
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
class ZFlipExperience(private val context: Context, private val inferenceEngine: InferenceEngine) {

    /**
     * Get Z Flip model name
     */
    fun getDeviceModel(): String {
        return Build.MODEL
    }

    /**
     * Get One UI version
     */
    fun getOneUIVersion(): String {
        return try {
            java.util.Properties().apply {
                java.util.Scanner(java.io.InputStreamReader(
                    Runtime.getRuntime().exec("getprop ro.build.version.oneui").inputStream
                ).useDelimiter("\\A").next())
            } catch (e: Exception) {
                "Unknown"
            }
        }
    }

    /**
     * Get Foldable type
     */
    fun getFoldableType(): FoldableType {
        val isFoldable = context.packageManager.hasSystemFeature(PackageManager.FEATURE_FOLDABLE) ||
                         context.resources.getBoolean(android.R.bool.config_isFoldable) ||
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
    fun getCoverDisplayDimensions(): Result<CoverDisplayInfo> = withContext(Dispatchers.IO) {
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
    fun getFoldState(): Result<FoldStateInfo> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val windowInfoTracker = WindowInfoTracker.getOrCreate(context)
            val windowLayoutInfos = windowInfoTracker.getWindowLayoutInfos(context)

            for (info in windowLayoutInfos) {
                val foldingFeature = info.displayFeatures
                    .firstOrNull { it is androidx.window.layout.FoldingFeature }

                if (foldingFeature != null) {
                    val foldState = when (foldingFeature.state) {
                        androidx.window.layout.FoldingFeature.State.FLAT -> FoldStateInfo.FLAT
                        androidx.window.layout.FoldingFeature.State.HALF_OPENED -> FoldStateInfo.HALF_OPENED
                        androidx.window.layout.FoldingFeature.State.COLLAPSED -> FoldStateInfo.COLLAPSED
                        else -> FoldStateInfo.UNKNOWN
                    }

                    return FoldStateInfo(
                        foldState = foldState,
                        isCompact = foldingFeature.isStateCollapsed,
                        availableWidth = info.rect.width(),
                        availableHeight = info.rect.height()
                    )
                }
            }
        }
    }

    /**
     * Send data to cover screen / Flex Window
     */
    fun sendToCoverScreen(action: String, data: Map<String, String>): Result<Unit> = withContext(Dispatchers.IO) {
        Result.runCatching {
            // Samsung Flex Window / Cover Screen SDK
            // Would use Samsung's official APIs here
            // For now, log the intent
            Result.success(Unit)
        }
    }

    /**
     * Get current foldable type for UI adaptation
     */
    fun getAdaptiveUiConfig(): AdaptiveUiConfig {
        val foldType = getFoldableType()
        val foldStateResult = getFoldState()

        return AdaptiveUiConfig(
            foldType = foldType,
            isFolded = foldStateResult.success && foldStateResult.value?.isCompact == true,
            coverDisplayInfo = getCoverDisplayInfo(),
            showCoverWidgets = foldType != FoldableType.NONE && foldStateResult.success,
            mainDisplayAdapter = getMainDisplayAdapter(foldType),
            coverWidgetAdapter = getCoverWidgetAdapter(foldType)
        )
    }

    private fun getCoverDisplayInfo(): CoverDisplayInfo? {
        return try {
            val result = getCoverDisplayInfo()
            if (result.foldableType != FoldableType.NONE) result else null
        } catch (e: Exception) {
            null
        }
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
    val foldState: FoldableType.FoldState? = null,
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