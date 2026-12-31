package com.dsdexdev.pllm.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsStateWithLifecycle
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
import androidx.compose.ui.graphics.drawscope.Canvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.common.InferenceState
import com.dsdexdev.pllm.core.common.StatusType
import com.dsdexdev.pllm.core.designsystem.components.MetricCard
import com.dsdexdev.pllm.core.designsystem.components.ProgressRing
import com.dsdexdev.pllm.core.designsystem.components.ServerStatusCard
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.Typography
import com.dsdexdev.pllm.inference.api.InferenceEngine
import com.dsdexdev.pllm.server.runtime.PLLMServer
import kotlinx.coroutines.flow.Flow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Dashboard Screen - Main overview of PLLM status
 */

@Composable
fun DashboardScreen(
    viewModel: com.dsdexdev.pllm.MainViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = pllmColors()

    val serverState by viewModel.server.serverState.collectAsStateWithLifecycle()
    val inferenceState by viewModel.inferenceEngine.stateFlow.collectAsStateWithLifecycle()
    val deviceInfo = viewModel.getDeviceInfo()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            DashboardHeader(
                serverState = serverState,
                inferenceState = inferenceState,
                deviceInfo = deviceInfo,
                onSettingsClick = { onNavigate("settings") }
            )

            // Server Status Card
            ServerStatusCard(
                isRunning = serverState.isRunning,
                uptime = serverState.uptimeMs,
                activeConnections = serverState.activeConnections,
                totalRequests = serverState.totalRequests,
                currentModel = serverState.currentModel,
                onToggle = {
                    if (serverState.isRunning) {
                        viewModel.server.stopServer()
                    } else {
                        viewModel.server.startServer()
                    }
                }
            )

            // Metrics Grid
            MetricsGrid(
                serverState = serverState,
                inferenceState = inferenceState,
                deviceInfo = deviceInfo
            )

            // Quick Actions
            QuickActions(
                serverState = serverState,
                inferenceState = inferenceState,
                onModelClick = { onNavigate("models") },
                onStudioClick = { onNavigate("studio") },
                onServerClick = { onNavigate("server") },
                onConnectionsClick = { onNavigate("connections") },
                onPerformanceClick = { onNavigate("performance") }
            )

            // Recent Activity
            RecentActivitySection()
        }
    }
}

@Composable
fun DashboardHeader(
    serverState: com.dsdexdev.pllm.server.runtime.ServerState,
    inferenceState: InferenceState,
    deviceInfo: com.dsdexdev.pllm.core.common.DeviceInfo,
    onSettingsClick: () -> Unit
) {
    val colors = pllmColors()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "PLLM",
                style = Typography.DisplaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            )
            Text(
                text = "Phone LLM Hoster",
                style = Typography.BodyMedium,
                color = colors.textSecondary
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Device info
            StatusIndicator(
                status = if (serverState.isRunning) StatusType.ACTIVE else StatusType.OFFLINE,
                size = 10,
                showLabel = true,
                label = if (serverState.isRunning) "Server Running" else "Server Stopped"
            )

            // Settings button
            androidx.compose.material3.IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.filled.Settings,
                    contentDescription = "Settings",
                    tint = colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun MetricsGrid(
    serverState: com.dsdexdev.pllm.server.runtime.ServerState,
    inferenceState: InferenceState,
    deviceInfo: com.dsdexdev.pllm.core.common.DeviceInfo
) {
    val colors = pllmColors()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MetricCard(
            title = "Inference Speed",
            value = String.format("%.1f", inferenceState.generationSpeed),
            unit = "tok/s",
            trend = if (inferenceState.generationSpeed > 0) com.dsdexdev.pllm.core.designsystem.components.TrendDirection.UP else com.dsdexdev.pllm.core.designsystem.components.TrendDirection.NEUTRAL,
            trendValue = if (inferenceState.generationSpeed > 0) "Active" else "Idle",
            icon = { Icon(androidx.compose.material.icons.filled.Speed, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(20.dp)) },
            modifier = Modifier.weight(1f)
        )

        MetricCard(
            title = "Memory Used",
            value = String.format("%.1f", inferenceState.memoryUsedMB),
            unit = "MB",
            trend = com.dsdexdev.pllm.core.designsystem.components.TrendDirection.NEUTRAL,
            icon = { Icon(androidx.compose.material.icons.filled.Memory, contentDescription = null, tint = colors.info, modifier = Modifier.size(20.dp)) },
            modifier = Modifier.weight(1f)
        )

        MetricCard(
            title = "Device RAM",
            value = String.format("%.1f", deviceInfo.totalRamBytes / (1024.0 * 1024.0 * 1024.0)),
            unit = "GB",
            trend = com.dsdexdev.pllm.core.designsystem.components.TrendDirection.NEUTRAL,
            icon = { Icon(androidx.compose.material.icons.filled.DeviceUnknown, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp)) },
            modifier = Modifier.weight(1f)
        )

        MetricCard(
            title = "Requests",
            value = serverState.totalRequests.toString(),
            trend = if (serverState.totalRequests > 0) com.dsdexdev.pllm.core.designsystem.components.TrendDirection.UP else com.dsdexdev.pllm.core.designsystem.components.TrendDirection.NEUTRAL,
            icon = { Icon(androidx.compose.material.icons.filled.Api, contentDescription = null, tint = colors.warning, modifier = Modifier.size(20.dp)) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun QuickActions(
    serverState: com.dsdexdev.pllm.server.runtime.ServerState,
    inferenceState: InferenceState,
    onModelClick: () -> Unit,
    onStudioClick: () -> Unit,
    onServerClick: () -> Unit,
    onConnectionsClick: () -> Unit,
    onPerformanceClick: () -> Unit
) {
    val colors = pllmColors()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Quick Actions",
            style = Typography.TitleMedium,
            color = colors.textPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionButton(
                icon = androidx.compose.material.icons.filled.Psychology,
                label = "Models",
                onClick = onModelClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                icon = androidx.compose.material.icons.filled.Chat,
                label = "AI Studio",
                onClick = onStudioClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                icon = androidx.compose.material.icons.filled.Dns,
                label = serverState.isRunning ? "Stop Server" : "Start Server",
                onClick = onServerClick,
                isPrimary = !serverState.isRunning,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionButton(
                icon = androidx.compose.material.icons.filled.Link,
                label = "Connections",
                onClick = onConnectionsClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                icon = androidx.compose.material.icons.filled.MonitorHeart,
                label = "Performance",
                onClick = onPerformanceClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                icon = androidx.compose.material.icons.filled.Settings,
                label = "Settings",
                onClick = { /* navigate to settings */ },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    isPrimary: Boolean = false,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .combinedClickable(onClick = onClick),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (isPrimary) colors.purple500 else colors.surfaceCard,
            contentColor = if (isPrimary) colors.onPrimary else colors.textPrimary
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPrimary) colors.onPrimary else colors.purple500,
                modifier = Modifier.size(24.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = Typography.LabelMedium.copy(
                    color = if (isPrimary) colors.onPrimary else colors.textPrimary
                )
            )
        }
    }
}

@Composable
fun RecentActivitySection() {
    val colors = pllmColors()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Recent Activity",
                style = Typography.TitleMedium,
                color = colors.textPrimary
            )
            Text(
                text = "View all",
                style = Typography.LabelMedium,
                color = colors.purple500
            )
        }

        androidx.compose.material3.Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = colors.surfaceCard
            ),
            shape = MaterialTheme.shapes.medium
        ) {
            Column {
                RecentActivityItem(
                    icon = androidx.compose.material.icons.filed.Download,
                    title = "Model downloaded",
                    subtitle = "Llama-3-8B-Instruct-Q4_K_M",
                    time = "2 min ago",
                    color = colors.success
                )
                RecentActivityItem(
                    icon = androidx.compose.material.icons.filled.Dns,
                    title = "Server started",
                    subtitle = "Port 8080, LAN accessible",
                    time = "5 min ago",
                    color = colors.info
                )
                RecentActivityItem(
                    icon = androidx.compose.material.icons.filled.Chat,
                    title = "Chat completed",
                    subtitle = "156 tokens generated",
                    time = "12 min ago",
                    color = colors.purple500
                )
                RecentActivityItem(
                    icon = androidx.compose.material.icons.filled.Warning,
                    title = "Thermal throttle",
                    subtitle = "Reduced performance to manage heat",
                    time = "1 hour ago",
                    color = colors.warning
                )
            }
        }
    }
}

@Composable
fun RecentActivityItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    time: String,
    color: Color
) {
    val colors = pllmColors()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                .background(color.copy(alpha = 0.2f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.Center)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = Typography.BodyMedium, color = colors.textPrimary)
            Text(text = subtitle, style = Typography.BodySmall, color = colors.textSecondary)
        }
        Text(text = time, style = Typography.LabelSmall, color = colors.textTertiary)
    }
}