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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.designsystem.components.MetricCard
import com.dsdexdev.pllm.core.designsystem.components.ProgressRing
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.components.StatusType
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.Typography

/**
 * Performance Screen - Live Monitoring & Benchmarks
 */

@Composable
fun PerformanceScreen(
    viewModel: com.dsdexdev.pllm.MainViewModel,
    onNavigate: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = pllmColors()

    val selectedTab = remember { mutableStateOf(0) }
    val tabs = listOf("Live", "Benchmarks", "History", "Profiles")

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
                0 -> LiveMonitoringTab()
                1 -> BenchmarksTab()
                2 -> HistoryTab()
                3 -> ProfilesTab()
            }
        }
    }
}

@Composable
fun LiveMonitoringTab() {
    val colors = pllmColors()

    LazyColumn(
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
                    value = "23%",
                    unit = "%",
                    icon = { Icon(androidx.compose.material.icons.filled.Memory, contentDescription = null, tint = colors.info, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Memory",
                    value = "2.4",
                    unit = "GB / 8GB",
                    icon = { Icon(androidx.compose.material.icons.filed.Storage, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp)) },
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
                    value = "42",
                    unit = "°C",
                    icon = { Icon(androidx.compose.material.icons.filed.Thermostat, contentDescription = null, tint = colors.warning, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Battery",
                    value = "78",
                    unit = "%",
                    icon = { Icon(androidx.compose.material.icons.filed.BatteryFull, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Inference Performance
        item {
            Text("Inference Performance", style = Typography.TitleMedium, color = colors.textPrimary)
        }

        item {
            androidx.compose.material3.Card(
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
                        Text("12.4 tok/s", style = Typography.TitleLarge.copy(fontWeight = FontWeight.Bold), color = colors.purple500)
                    }
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = 0.62f,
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
                    value = "45.2",
                    unit = "tok/s",
                    icon = { Icon(androidx.compose.material.icons.filed.Speed, contentDescription = null, tint = colors.info, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Generation",
                    value = "12.4",
                    unit = "tok/s",
                    icon = { Icon(androidx.compose.material.icons.filed.Speed, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Thermal Status
        item {
            Text("Thermal Status", style = Typography.TitleMedium, color = colors.textPrimary)
        }

        item {
            ThermalStatusCard()
        }
    }
}

@Composable
fun ThermalStatusCard() {
    val colors = pllmColors()

    androidx.compose.material3.Card(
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
                    StatusIndicator(status = StatusType.ACTIVE, size = 10, showLabel = true, label = "Normal")
                }
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Current",
                    value = "42",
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
fun BenchmarksTab() {
    val colors = pllmColors()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Run Benchmarks", style = Typography.TitleMedium, color = colors.textPrimary)
        }

        items(listOf(
            BenchmarkItem("Model Load", "Measure model loading time", androidx.compose.material.icons.filed.Download, "~5s"),
            BenchmarkItem("Short Prompt", "100 token prompt, 50 token response", androidx.compose.material.icons.filed.Chat, "~2s"),
            BenchmarkItem("Long Prompt", "2000 token prompt, 100 token response", androidx.compose.material.icons.filed.Chat, "~8s"),
            BenchmarkItem("Token Generation", "Sustained 500 token generation", androidx.compose.material.icons.filed.Speed, "~15s"),
            BenchmarkItem("Context Performance", "Various context lengths", androidx.compose.material.icons.filed.Memory, "~30s"),
            BenchmarkItem("Sustained Inference", "10 min continuous generation", androidx.compose.material.icons.filed.MonitorHeart, "~10m"),
            BenchmarkItem("Server Request", "End-to-end API latency", androidx.compose.material.icons.filed.Dns, "~3s")
        )) { benchmark ->
            BenchmarkCard(benchmark = benchmark)
        }
    }
}

@Composable
fun BenchmarkCard(benchmark: BenchmarkItem) {
    val colors = pllmColors()

    androidx.compose.material3.Card(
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
            Column(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(benchmark.duration, style = Typography.BodyMedium, color = colors.textTertiary)
                androidx.compose.material3.TextButton(onClick = { /* run benchmark */ }) {
                    Text("Run")
                }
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

@Composable
fun HistoryTab() {
    val colors = pllmColors()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(androidx.compose.material.icons.filed.History, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(64.dp))
            Text("No benchmarks yet", style = Typography.TitleMedium, color = colors.textSecondary)
            Text("Run benchmarks to see history", style = Typography.BodyMedium, color = colors.textTertiary)
        }
    }
}

@Composable
fun ProfilesTab() {
    val colors = pllmColors()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(listOf(
            ProfileItem("Battery Saver", "Minimize power consumption", "Low performance", androidx.compose.material.icons.filed.BatteryFull, false),
            ProfileItem("Balanced", "Good performance, reasonable power", "Recommended", androidx.compose.material.icons.filed.Balance, true),
            ProfileItem("Performance", "Maximum speed, higher power usage", "High performance", androidx.compose.material.icons.filed.Speed, false),
            ProfileItem("Custom", "Configure your own settings", "Custom", androidx.compose.material.icons.filed.Settings, false)
        )) { profile ->
            ProfileCard(profile = profile)
        }
    }
}

@Composable
fun ProfileCard(profile: ProfileItem) {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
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
                Icon(androidx.compose.material.icons.filed.Check, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(24.dp))
            }
        }
    }
}

data class ProfileItem(
    val name: String,
    val description: String,
    val badge: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val isSelected: Boolean
)