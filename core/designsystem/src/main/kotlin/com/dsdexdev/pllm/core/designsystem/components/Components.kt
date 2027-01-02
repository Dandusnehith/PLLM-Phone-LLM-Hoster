package com.dsdexdev.pllm.core.designsystem.components

import com.dsdexdev.pllm.core.common.QuantizationType.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.dsdexdev.pllm.core.common.ModelArchitecture.*
import com.dsdexdev.pllm.core.designsystem.theme.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * PLLM Design System Components
 */

// Status Indicator
@Composable
fun StatusIndicator(
    status: StatusType,
    modifier: Modifier = Modifier,
    size: Int = 8,
    showLabel: Boolean = false,
    label: String? = null
) {
    val colors = pllmColors()
    val (color, pulseColor) = when (status) {
        StatusType.ACTIVE -> colors.success to colors.success.copy(alpha = 0.5f)
        StatusType.CONNECTING -> colors.warning to colors.warning.copy(alpha = 0.5f)
        StatusType.IDLE -> colors.textTertiary to colors.textTertiary.copy(alpha = 0.5f)
        StatusType.ERROR -> colors.error to colors.error.copy(alpha = 0.5f)
        StatusType.WARNING -> colors.warning to colors.warning.copy(alpha = 0.5f)
        StatusType.OFFLINE -> colors.textDisabled to colors.textDisabled.copy(alpha = 0.5f)
    }

    val showPulse = remember { mutableStateOf(false) }

    Box(modifier = modifier
        .padding(4.dp)
        .clip(RoundedCornerShape(4.dp))
    ) {
        // Pulse animation for active/connecting states
        if (status in listOf(StatusType.ACTIVE, StatusType.CONNECTING)) {
            AnimatedPulse(
                color = pulseColor,
                size = (size * 3).dp,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Main indicator dot
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(size / 2))
                .background(color)
                .align(Alignment.Center)
        )

        if (showLabel) {
            Text(
                text = label ?: status.displayName,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier.padding(start = 8.dp).align(Alignment.Center)
            )
        }
    }
}

enum class StatusType(val displayName: String) {
    ACTIVE("Active"),
    CONNECTING("Connecting"),
    IDLE("Idle"),
    ERROR("Error"),
    WARNING("Warning"),
    OFFLINE("Offline");

}

// Animated Pulse Effect
@Composable
fun AnimatedPulse(
    color: Color,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .size(size)
            .clip(RoundedCornerShape(size.value / 2))
            .background(color)
    )
}

// Metric Card
@Composable
fun MetricCard(
    title: String,
    value: String,
    unit: String? = null,
    trend: TrendDirection = TrendDirection.NEUTRAL,
    trendValue: String? = null,
    icon: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = pllmColors()

    PLLMCard(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
            .padding(16.dp),
        elevated = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    icon?.invoke()
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                    unit?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textTertiary
                        )
                    }
                }
                trendValue?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = trend.icon,
                            contentDescription = null,
                            tint = trend.color(colors),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = trend.color(colors)
                        )
                    }
                }
            }
        }
    }
}

enum class TrendDirection {
    UP, DOWN, NEUTRAL;

    val icon: androidx.compose.ui.graphics.vector.ImageVector
        get() = when (this) {
            UP -> Icons.Default.TrendingUp
            DOWN -> Icons.Default.TrendingDown
            NEUTRAL -> Icons.Default.Remove
        }

    fun color(colors: com.dsdexdev.pllm.core.designsystem.theme.PLLMColors): Color = when (this) {
        UP -> colors.success
        DOWN -> colors.error
        NEUTRAL -> colors.textTertiary
    }
}

// Server Status Card
@Composable
fun ServerStatusCard(
    isRunning: Boolean,
    uptime: Long,
    activeConnections: Int,
    totalRequests: Long,
    currentModel: String?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = pllmColors()

    PLLMCard(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        elevated = true
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatusIndicator(
                        status = if (isRunning) StatusType.ACTIVE else StatusType.OFFLINE,
                        size = 12,
                        showLabel = true,
                        label = if (isRunning) "Server Running" else "Server Stopped"
                    )
                }
                PLLMButton(
                    onClick = onToggle,
                    variant = if (isRunning) ButtonVariant.DESTRUCTIVE else ButtonVariant.PRIMARY
                ) {
                    Text(
                        text = if (isRunning) "Stop Server" else "Start Server",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MetricItem(
                    label = "Uptime",
                    value = formatUptime(uptime),
                    colors = colors
                )
                MetricItem(
                    label = "Connections",
                    value = activeConnections.toString(),
                    colors = colors
                )
                MetricItem(
                    label = "Requests",
                    value = formatNumber(totalRequests),
                    colors = colors
                )
                MetricItem(
                    label = "Model",
                    value = currentModel ?: "None",
                    colors = colors,
                    truncate = true
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.MetricItem(
    label: String,
    value: String,
    colors: com.dsdexdev.pllm.core.designsystem.theme.PLLMColors,
    truncate: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f, fill = false)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            ),
            maxLines = 1,
            overflow = if (truncate) androidx.compose.ui.text.style.TextOverflow.Ellipsis else androidx.compose.ui.text.style.TextOverflow.Clip
        )
    }
}

private fun formatUptime(uptimeMs: Long): String {
    val seconds = uptimeMs / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        days > 0 -> "${days}d ${hours % 24}h"
        hours > 0 -> "${hours}h ${minutes % 60}m"
        minutes > 0 -> "${minutes}m ${seconds % 60}s"
        else -> "${seconds}s"
    }
}

private fun formatNumber(number: Long): String {
    return when {
        number >= 1_000_000 -> "${number / 1_000_000}M"
        number >= 1_000 -> "${number / 1_000}K"
        else -> number.toString()
    }
}

// Progress Ring
@Composable
fun ProgressRing(
    progress: Float, // 0.0 to 1.0
    modifier: Modifier = Modifier,
    size: Int = 48,
    strokeWidth: Int = 4,
    trackColor: Color? = null,
    progressColor: Color? = null,
    content: (@Composable () -> Unit)? = null
) {
    val colors = pllmColors()
    val track = trackColor ?: colors.surfaceBorder
    val progressC = progressColor ?: colors.primary

    Box(
        modifier = modifier.size(size.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size.dp)) {
            // Track
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(strokeWidth.dp.toPx()),
                size = Size(size.dp.toPx(), size.dp.toPx())
            )

            // Progress
            drawArc(
                color = progressC,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(strokeWidth.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
                size = Size(size.dp.toPx(), size.dp.toPx())
            )
        }

        content?.invoke()
    }
}

// Log Entry
@Composable
fun LogEntry(
    timestamp: Long,
    level: LogLevel,
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = pllmColors()
    val timeString = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.getDefault())
        .format(java.util.Date(timestamp))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = timeString,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.width(72.dp)
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(level.color(colors))
                .padding(top = 2.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}

enum class LogLevel {
    DEBUG, INFO, WARNING, ERROR;

    fun color(colors: com.dsdexdev.pllm.core.designsystem.theme.PLLMColors): Color = when (this) {
        DEBUG -> colors.textTertiary
        INFO -> colors.info
        WARNING -> colors.warning
        ERROR -> colors.error
    }
}

// Model Card
@Composable
fun ModelCard(
    model: com.dsdexdev.pllm.core.common.ModelInfo,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = pllmColors()
    val isDownloaded = model.isDownloaded

    PLLMCard(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        elevated = true,
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Model icon based on architecture
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(model.architecture.color(colors))
                        ) {
                            Icon(
                                imageVector = model.architecture.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.Center)
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = model.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${model.architecture.displayName} • ${model.quantization.displayName} • ${model.displaySize}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    // Compatibility badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompatibilityBadge(compatibility = model.compatibility, colors = colors)
                        if (model.isLoaded) {
                            Badge(text = "Loaded", color = colors.success, colors = colors)
                        }
                    }
                }

                // Action buttons
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isDownloaded) {
                        PLLMButton(
                            onClick = onDownload ?: {},
                            variant = ButtonVariant.PRIMARY,
                            modifier = Modifier.width(100.dp)
                        ) {
                            Text(text = "Download", style = MaterialTheme.typography.labelSmall)
                        }
                    } else if (onDelete != null) {
                        PLLMButton(
                            onClick = onDelete,
                            variant = ButtonVariant.GHOST,
                            modifier = Modifier.width(100.dp)
                        ) {
                            Text(text = "Delete", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Progress bar for downloading
            if (model.downloadStatus == com.dsdexdev.pllm.core.common.DownloadStatus.DOWNLOADING) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = model.downloadProgress,
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primary,
                    trackColor = colors.surfaceBorder
                )
            }
        }
    }
}

@Composable
fun CompatibilityBadge(
    compatibility: com.dsdexdev.pllm.core.common.ModelCompatibility,
    colors: com.dsdexdev.pllm.core.designsystem.theme.PLLMColors,
    modifier: Modifier = Modifier
) {
    val (text, color) = when (compatibility) {
        com.dsdexdev.pllm.core.common.ModelCompatibility.COMPATIBLE -> "Compatible" to colors.success
        com.dsdexdev.pllm.core.common.ModelCompatibility.MARGINAL -> "Marginal" to colors.warning
        com.dsdexdev.pllm.core.common.ModelCompatibility.INCOMPATIBLE -> "Incompatible" to colors.error
        com.dsdexdev.pllm.core.common.ModelCompatibility.REQUIRES_OFFLOAD -> "Offload Required" to colors.info
        else -> "Unknown" to colors.textTertiary
    }

    Badge(text = text, color = color, colors = colors, modifier = modifier)
}

@Composable
fun Badge(
    text: String,
    color: Color,
    colors: com.dsdexdev.pllm.core.designsystem.theme.PLLMColors,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .background(color.copy(alpha = 0.15f))
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, color)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                color = color
            )
        )
    }
}

// Architecture extensions
@Composable
fun BrandIcons() {
    // Placeholder - will be implemented with actual icons
}

private val com.dsdexdev.pllm.core.common.ModelArchitecture.icon: androidx.compose.ui.graphics.vector.ImageVector
    get() = when (this) {
        LLAMA, LLAMA2, LLAMA3 -> Icons.Default.Psychology
        MISTRAL, MIXTRAL -> Icons.Default.AutoAwesome
        GEMMA -> Icons.Default.Diamond
        PHI -> Icons.Default.Science
        QWEN -> Icons.Default.Translate
        DEEPSEEK -> Icons.Default.Search
        else -> Icons.Default.SmartToy
    }

private fun com.dsdexdev.pllm.core.common.ModelArchitecture.color(colors: com.dsdexdev.pllm.core.designsystem.theme.PLLMColors): Color = when (this) {
    LLAMA, LLAMA2, LLAMA3 -> colors.purple500
    MISTRAL, MIXTRAL -> colors.info
    GEMMA -> colors.warning
    PHI -> colors.success
    QWEN -> colors.purple400
    DEEPSEEK -> colors.error
    else -> colors.textTertiary
}

private val com.dsdexdev.pllm.core.common.ModelArchitecture.displayName: String
    get() = when (this) {
        LLAMA -> "LLaMA"
        LLAMA2 -> "LLaMA 2"
        LLAMA3 -> "LLaMA 3"
        MISTRAL -> "Mistral"
        MIXTRAL -> "Mixtral"
        GEMMA -> "Gemma"
        PHI -> "Phi"
        QWEN -> "Qwen"
        DEEPSEEK -> "DeepSeek"
        YI -> "Yi"
        BAICHUAN -> "Baichuan"
        CHATGLM -> "ChatGLM"
        INTERNLM -> "InternLM"
        OTHER -> "Other"
    }

private val com.dsdexdev.pllm.core.common.QuantizationType.displayName: String
    get() = when (this) {
        Q2_K -> "Q2_K"
        Q3_K_S -> "Q3_K_S"
        Q3_K_M -> "Q3_K_M"
        Q3_K_L -> "Q3_K_L"
        Q4_0 -> "Q4_0"
        Q4_1 -> "Q4_1"
        Q4_K_S -> "Q4_K_S"
        Q4_K_M -> "Q4_K_M"
        Q5_0 -> "Q5_0"
        Q5_1 -> "Q5_1"
        Q5_K_S -> "Q5_K_S"
        Q5_K_M -> "Q5_K_M"
        Q6_K -> "Q6_K"
        Q8_0 -> "Q8_0"
        F16 -> "F16"
        F32 -> "F32"
        BF16 -> "BF16"
        UNKNOWN -> "Unknown"
    }