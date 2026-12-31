package com.dsdexdev.pllm.feature.performance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.common.StatusType
import com.dsdexdev.pllm.core.designsystem.components.MetricCard
import com.dsdexdev.pllm.core.designsystem.components.ProgressRing
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.Typography
import com.dsdexdev.pllm.feature.performance.PerformanceViewModel
import com.dsdexdev.pllm.feature.performance.PerformanceViewModel.BenchmarkType
import com.dsdexdev.pllm.feature.performance.PerformanceViewModel.PerformanceProfile
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PerformanceScreen(
    onNavigate: (String) -> Unit
) {
    val viewModel: PerformanceViewModel = viewModel()
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = pllmColors()

    val selectedTab = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0) }
    val tabs = listOf("Live", "Benchmarks", "History", "Profiles")

    val cpuUsage by viewModel.cpuUsage.collectAsStateWithLifecycle()
    val memoryUsage by viewModel.memoryUsage.collectAsStateWithLifecycle()
    val temperature by viewModel.temperature.collectAsStateWithLifecycle()
    val batteryLevel by viewModel.batteryLevel.collectAsStateWithLifecycle()
    val tokensPerSecond by viewModel.tokensPerSecond.collectAsStateWithLifecycle()
    val promptSpeed by viewModel.promptProcessingSpeed.collectAsStateWithLifecycle()
    val benchmarks by viewModel.benchmarks.collectAsStateWithLifecycle()
    val runningBenchmark by viewModel.runningBenchmark.collectAsStateWithLifecycle()
    val benchmarkProgress by viewModel.benchmarkProgress.collectAsStateWithLifecycle()
    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Column {
                Text("Performance Lab", style = Typography.DisplaySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text("Monitor and benchmark your AI inference", style = Typography.BodyMedium, color = colors.textSecondary)
            }
        }

        // Tab Row
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = selectedTab.value == index
                    androidx.compose.material3.FilterChip(
                        selected = isSelected,
                        onClick = { selectedTab.value = index },
                        label = { Text(tab, style = Typography.LabelMedium) },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                            containerColor = if (isSelected) colors.purple500 else colors.surfaceCard,
                            selectedContainerColor = colors.purple500,
                            contentColor = if (isSelected) colors.onPrimary else colors.textPrimary
                        ),
                        shape = MaterialTheme.shapes.small
                    )
                }
            }
        }

        // Content
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            when (selectedTab.value) {
                0 -> LiveMonitoringTab(
                    cpuUsage = cpuUsage,
                    memoryUsage = memoryUsage,
                    temperature = temperature,
                    batteryLevel = batteryLevel,
                    tokensPerSecond = tokensPerSecond,
                    promptSpeed = promptSpeed
                )
                1 -> BenchmarksTab(
                    runningBenchmark = runningBenchmark,
                    benchmarkProgress = benchmarkProgress,
                    onRunBenchmark = { type -> viewModel.runBenchmark(type) }
                )
                2 -> HistoryTab(benchmarks = benchmarks)
                3 -> ProfilesTab(
                    selectedProfile = selectedProfile,
                    onProfileChange = { viewModel.setProfile(it) }
                )
            }
        }
    }
}

@Composable
fun LiveMonitoringTab(
    cpuUsage: Float,
    memoryUsage: Float,
    temperature: Float,
    batteryLevel: Int,
    tokensPerSecond: Float,
    promptSpeed: Float
) {
    val colors = pllmColors()

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Real-time metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "CPU Usage",
                    value = String.format("%.1f", cpuUsage),
                    unit = "%",
                    icon = { Icon(androidx.compose.material.icons.filled.Memory, contentDescription = null, tint = colors.info, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Memory",
                    value = String.format("%.1f", memoryUsage),
                    unit = "MB",
                    icon = { Icon(androidx.compose.material.icons.filled.Storage, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Temperature",
                    value = String.format("%.1f", temperature),
                    unit = "°C",
                    icon = { Icon(androidx.compose.material.icons.filled.Thermostat, contentDescription = null, tint = colors.warning, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Battery",
                    value = batteryLevel.toString(),
                    unit = "%",
                    icon = { Icon(androidx.compose.material.icons.filled.BatteryFull, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Inference Performance
        item {
            Text("Inference Performance", style = Typography.TitleMedium, color = colors.textPrimary)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tokens per Second", style = Typography.BodyMedium, color = colors.textSecondary)
                        Text(String.format("%.1f tok/s", tokensPerSecond), style = Typography.TitleLarge.copy(fontWeight = FontWeight.Bold), color = colors.purple500)
                    }
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = (tokensPerSecond / 50).coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.LinearProgressIndicatorDefaults.linearProgressIndicatorColors(
                            color = colors.purple500,
                            trackColor = colors.surfaceBorder
                        )
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Prompt Processing",
                    value = String.format("%.1f", promptSpeed),
                    unit = "tok/s",
                    icon = { Icon(androidx.compose.material.icons.filled.Speed, contentDescription = null, tint = colors.info, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Generation",
                    value = String.format("%.1f", tokensPerSecond),
                    unit = "tok/s",
                    icon = { Icon(androidx.compose.material.icons.filled.Speed, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Thermal Status
        item {
            Text("Thermal Status", style = Typography.TitleMedium, color = colors.textPrimary)
        }

        item {
            ThermalStatusCard(temperature = temperature)
        }
    }
}

@Composable
fun ThermalStatusCard(temperature: Float) {
    val colors = pllmColors()

    val status = when {
        temperature < 50 -> StatusType.ACTIVE
        temperature < 75 -> StatusType.WARNING
        else -> StatusType.ERROR
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatusIndicator(status = status, size = 10, showLabel = true, label = when (status) {
                        StatusType.ACTIVE -> "Normal"
                        StatusType.WARNING -> "Warm"
                        else -> "Critical"
                    })
                }
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Current",
                    value = String.format("%.1f", temperature),
                    unit = "°C",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Throttle",
                    value = "85",
                    unit = "°C",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Critical",
                    value = "95",
                    unit = "°C",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun BenchmarksTab(
    runningBenchmark: String?,
    benchmarkProgress: Float,
    onRunBenchmark: (PerformanceViewModel.BenchmarkType) -> Unit
) {
    val colors = pllmColors()

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Run Benchmarks", style = Typography.TitleMedium, color = colors.textPrimary)
        }

        items(PerformanceViewModel.BenchmarkType.values()) { type ->
            BenchmarkCard(
                benchmark = BenchmarkItem(
                    name = type.name.replace("_", " "),
                    description = getBenchmarkDescription(type),
                    icon = getBenchmarkIcon(type),
                    duration = getBenchmarkDuration(type)
                ),
                isRunning = runningBenchmark == type.name,
                progress = if (runningBenchmark == type.name) benchmarkProgress else 0f,
                onRun = { onRunBenchmark(type) }
            )
        }
    }
}

@Composable
fun BenchmarkCard(
    benchmark: BenchmarkItem,
    isRunning: Boolean,
    progress: Float,
    onRun: () -> Unit
) {
    val colors = pllmColors()

    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .background(colors.purple500.copy(alpha = 0.2f))
                ) {
                    Icon(benchmark.icon, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(24.dp).align(Alignment.Center))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(benchmark.name, style = Typography.TitleMedium, color = colors.textPrimary)
                    Text(benchmark.description, style = Typography.BodySmall, color = colors.textSecondary)
                }
            }

            if (isRunning) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.LinearProgressIndicatorDefaults.linearProgressIndicatorColors(
                            color = colors.purple500,
                            trackColor = colors.surfaceBorder
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Running… ${(progress * 100).toInt()}%", style = Typography.BodySmall, color = colors.textSecondary)
                        Text("Est. ${benchmark.duration}", style = Typography.BodySmall, color = colors.textTertiary)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(benchmark.duration, style = Typography.BodyMedium, color = colors.textTertiary)
                    androidx.compose.material3.FilledButton(onClick = onRun) {
                        Text("Run")
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTab(benchmarks: List<com.dsdexdev.pllm.core.database.BenchmarkEntity>) {
    val colors = pllmColors()

    if (benchmarks.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(androidx.compose.material.icons.filled.History, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(64.dp))
                Text("No benchmarks yet", style = Typography.TitleMedium, color = colors.textSecondary)
                Text("Run benchmarks to see history", style = Typography.BodyMedium, color = colors.textTertiary)
            }
        }
    } else {
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(benchmarks) { benchmark ->
                BenchmarkHistoryItem(benchmark = benchmark)
            }
        }
    }
}

@Composable
fun BenchmarkHistoryItem(benchmark: com.dsdexdev.pllm.core.database.BenchmarkEntity) {
    val colors = pllmColors()

    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                    .background(if (benchmark.success) colors.success.copy(alpha = 0.2f) else colors.error.copy(alpha = 0.2f))
            ) {
                Icon(if (benchmark.success) androidx.compose.material.icons.filled.CheckCircle else androidx.compose.material.icons.filled.Error, contentDescription = null, tint = if (benchmark.success) colors.success else colors.error, modifier = Modifier.size(24.dp).align(Alignment.Center))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(benchmark.benchmarkType.replace("_", " "), style = Typography.TitleMedium, color = colors.textPrimary)
                Text("Model: ${benchmark.modelId} • ${benchmark.durationMs}ms", style = Typography.BodySmall, color = colors.textSecondary)
            }
            Text(
                if (benchmark.success) "Success" : "Failed",
                style = Typography.BodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (benchmark.success) colors.success else colors.error
            )
        }
    }
}

@Composable
fun ProfilesTab(
    selectedProfile: PerformanceProfile,
    onProfileChange: (PerformanceProfile) -> Unit
) {
    val colors = pllmColors()

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(PerformanceProfile.values()) { profile ->
            ProfileCard(
                profile = ProfileItem(
                    name = profile.name,
                    description = getProfileDescription(profile),
                    badge = if (profile == PerformanceProfile.BALANCED) "Recommended" else "",
                    icon = getProfileIcon(profile),
                    isSelected = profile == selectedProfile
                ),
                onClick = { onProfileChange(profile) }
            )
        }
    }
}

@Composable
fun ProfileCard(profile: ProfileItem, onClick: () -> Unit) {
    val colors = pllmColors()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .combinedClickable(onClick = onClick),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (profile.isSelected) colors.purple500.copy(alpha = 0.1f) else colors.surfaceCard
        ),
        shape = MaterialTheme.shapes.medium,
        border = if (profile.isSelected) androidx.compose.ui.graphics.drawscope.Stroke(2.dp, colors.purple500) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                    .background(if (profile.isSelected) colors.purple500 else colors.surfaceBorder)
            ) {
                Icon(profile.icon, contentDescription = null, tint = if (profile.isSelected) colors.onPrimary else colors.textSecondary, modifier = Modifier.size(24.dp).align(Alignment.Center))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(profile.name, style = Typography.TitleMedium, color = colors.textPrimary)
                    if (profile.badge != "") {
                        androidx.compose.material3.Text(text = profile.badge, style = Typography.LabelSmall, color = colors.purple500)
                    }
                }
                Text(profile.description, style = Typography.BodySmall, color = colors.textSecondary)
            }
            if (profile.isSelected) {
                Icon(androidx.compose.material.icons.filled.Check, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(24.dp))
            }
        }
    }
}

data class BenchmarkItem(
    val name: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val duration: String
)

data class ProfileItem(
    val name: String,
    val description: String,
    val badge: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val isSelected: Boolean
)

private fun getBenchmarkDescription(type: PerformanceViewModel.BenchmarkType): String = when (type) {
    PerformanceViewModel.BenchmarkType.MODEL_LOAD -> "Measure model loading time"
    PerformanceViewModel.BenchmarkType.SHORT_PROMPT -> "100 token prompt, 50 token response"
    PerformanceViewModel.BenchmarkType.LONG_PROMPT -> "2000 token prompt, 100 token response"
    PerformanceViewModel.BenchmarkType.TOKEN_GENERATION -> "Sustained 500 token generation"
    PerformanceViewModel.BenchmarkType.CONTEXT_PERFORMANCE -> "Various context lengths"
    PerformanceViewModel.BenchmarkType.SUSTAINED_INFERENCE -> "10 min continuous generation"
    PerformanceViewModel.BenchmarkType.SERVER_REQUEST -> "End-to-end API latency"
}

private fun getBenchmarkIcon(type: PerformanceViewModel.BenchmarkType): androidx.compose.ui.graphics.vector.ImageVector = when (type) {
    PerformanceViewModel.BenchmarkType.MODEL_LOAD -> androidx.compose.material.icons.filled.Download
    PerformanceViewModel.BenchmarkType.SHORT_PROMPT -> androidx.compose.material.icons.filled.Chat
    PerformanceViewModel.BenchmarkType.LONG_PROMPT -> androidx.compose.material.icons.filled.Chat
    PerformanceViewModel.BenchmarkType.TOKEN_GENERATION -> androidx.compose.material.icons.filled.Speed
    PerformanceViewModel.BenchmarkType.CONTEXT_PERFORMANCE -> androidx.compose.material.icons.filled.Memory
    PerformanceViewModel.BenchmarkType.SUSTAINED_INFERENCE -> androidx.compose.material.icons.filled.MonitorHeart
    PerformanceViewModel.BenchmarkType.SERVER_REQUEST -> androidx.compose.material.icons.filled.Dns
}

private fun getBenchmarkDuration(type: PerformanceViewModel.BenchmarkType): String = when (type) {
    PerformanceViewModel.BenchmarkType.MODEL_LOAD -> "~5s"
    PerformanceViewModel.BenchmarkType.SHORT_PROMPT -> "~2s"
    PerformanceViewModel.BenchmarkType.LONG_PROMPT -> "~8s"
    PerformanceViewModel.BenchmarkType.TOKEN_GENERATION -> "~15s"
    PerformanceViewModel.BenchmarkType.CONTEXT_PERFORMANCE -> "~30s"
    PerformanceViewModel.BenchmarkType.SUSTAINED_INFERENCE -> "~10m"
    PerformanceViewModel.BenchmarkType.SERVER_REQUEST -> "~3s"
}

private fun getProfileDescription(profile: PerformanceProfile): String = when (profile) {
    PerformanceProfile.BATTERY_SAVER -> "Minimize power consumption"
    PerformanceProfile.BALANCED -> "Good performance, reasonable power"
    PerformanceProfile.PERFORMANCE -> "Maximum speed, higher power usage"
    PerformanceProfile.CUSTOM -> "Configure your own settings"
}

private fun getProfileIcon(profile: PerformanceProfile): androidx.compose.ui.graphics.vector.ImageVector = when (profile) {
    PerformanceProfile.BATTERY_SAVER -> androidx.compose.material.icons.filled.BatteryFull
    PerformanceProfile.BALANCED -> androidx.compose.material.icons.filled.Balance
    PerformanceProfile.PERFORMANCE -> androidx.compose.material.icons.filled.Speed
    PerformanceProfile.CUSTOM -> androidx.compose.material.icons.filled.Settings
}