package com.dsdexdev.pllm.feature.settings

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
import androidx.compose.material3.Switch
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
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.Typography

/**
 * Settings Screen - Application Configuration
 */

@Composable
fun SettingsScreen(
    viewModel: com.dsdexdev.pllm.MainViewModel,
    onNavigate: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = pllmColors()

    val settings = remember {
        mutableStateOf(SettingsState())
    }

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
                Text("Settings", style = Typography.DisplaySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text("Configure PLLM to your needs", style = Typography.BodyMedium, color = colors.textSecondary)
            }
        }

        // Settings List
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General
            item {
                SettingsSection(title = "General") {
                    SettingRow(
                        title = "Auto-start Server",
                        subtitle = "Automatically start server on app launch",
                        icon = androidx.compose.material.icons.filed.Dns,
                        trailing = { Switch(checked = settings.value.autoStartServer, onCheckedChange = { settings.value = settings.value.copy(autoStartServer = it) }) }
                    )
                    SettingRow(
                        title = "Keep Screen On",
                        subtitle = "Prevent screen timeout while server is running",
                        icon = androidx.compose.material.icons.filed.ScreenLockPortrait,
                        trailing = { Switch(checked = settings.value.keepScreenOn, onCheckedChange = { settings.value = settings.value.copy(keepScreenOn = it) }) }
                    )
                    SettingRow(
                        title = "Haptic Feedback",
                        subtitle = "Vibrate on button presses",
                        icon = androidx.compose.material.icons.filed.Vibration,
                        trailing = { Switch(checked = settings.value.hapticFeedback, onCheckedChange = { settings.value = settings.value.copy(hapticFeedback = it) }) }
                    )
                    SettingRow(
                        title = "Language",
                        subtitle = "English",
                        icon = androidx.compose.material.icons.filed.Public,
                        trailing = { Text("English", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                }
            }

            // Appearance
            item {
                SettingsSection(title = "Appearance") {
                    SettingRow(
                        title = "Theme",
                        subtitle = "System default",
                        icon = androidx.compose.material.icons.filed.Palette,
                        trailing = { Text("System", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Accent Color",
                        subtitle = "Purple",
                        icon = androidx.compose.material.icons.filed.ColorLens,
                        trailing = { Text("Purple", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                }
            }

            // Inference
            item {
                SettingsSection(title = "Inference") {
                    SettingRow(
                        title = "Default Threads",
                        subtitle = "4 threads",
                        icon = androidx.compose.material.icons.filed.Memory,
                        trailing = { Text("4", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Default Context Length",
                        subtitle = "4096 tokens",
                        icon = androidx.compose.material.icons.filed.Storage,
                        trailing = { Text("4096", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Default GPU Layers",
                        subtitle = "Auto (use all available)",
                        icon = androidx.compose.material.icons.filed.Layers,
                        trailing = { Text("Auto", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Use MLock",
                        subtitle = "Lock model in RAM to prevent swapping",
                        icon = androidx.compose.material.icons.filed.Lock,
                        trailing = { Switch(checked = settings.value.useMlock, onCheckedChange = { settings.value = settings.value.copy(useMlock = it) }) }
                    )
                    SettingRow(
                        title = "Use MMap",
                        subtitle = "Memory-map model file for faster loading",
                        icon = androidx.compose.material.icons.filed.Storage,
                        trailing = { Switch(checked = settings.value.useMmap, onCheckedChange = { settings.value = settings.value.copy(useMmap = it) }) }
                    )
                }
            }

            // Server
            item {
                SettingsSection(title = "Server") {
                    SettingRow(
                        title = "Port",
                        subtitle = "8080",
                        icon = androidx.compose.material.icons.filed.Router,
                        trailing = { Text("8080", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Bind Address",
                        subtitle = "0.0.0.0 (all interfaces)",
                        icon = androidx.compose.material.icons.filed.Public,
                        trailing = { Text("0.0.0.0", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Require Authentication",
                        subtitle = "API key required for all requests",
                        icon = androidx.compose.material.icons.filed.Shield,
                        trailing = { Switch(checked = settings.value.requireAuth, onCheckedChange = { settings.value = settings.value.copy(requireAuth = it) }) }
                    )
                    SettingRow(
                        title = "Max Concurrent Requests",
                        subtitle = "2 requests",
                        icon = androidx.compose.material.icons.filed.People,
                        trailing = { Text("2", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Request Timeout",
                        subtitle = "120 seconds",
                        icon = androidx.compose.material.icons.filed.Timer,
                        trailing = { Text("120s", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                }
            }

            // Storage
            item {
                SettingsSection(title = "Storage") {
                    SettingRow(
                        title = "Download Path",
                        subtitle = "Internal storage /PLLM/Models",
                        icon = androidx.compose.material.icons.filed.Folder,
                        trailing = { Text("Default", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Max Model Storage",
                        subtitle = "10 GB",
                        icon = androidx.compose.material.icons.filed.Storage,
                        trailing = { Text("10 GB", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Clear Cache",
                        subtitle = "Remove temporary files",
                        icon = androidx.compose.material.icons.filed.Delete,
                        trailing = { androidx.compose.material3.TextButton(onClick = { /* clear cache */ }) { Text("Clear") } }
                    )
                }
            }

            // Privacy
            item {
                SettingsSection(title = "Privacy") {
                    SettingRow(
                        title = "Analytics",
                        subtitle = "Help improve PLLM with anonymous usage data",
                        icon = androidx.compose.material.icons.filed.BarChart,
                        trailing = { Switch(checked = settings.value.analytics, onCheckedChange = { settings.value = settings.value.copy(analytics = it) }) }
                    )
                    SettingRow(
                        title = "Crash Reporting",
                        subtitle = "Automatically send crash reports",
                        icon = androidx.compose.material.icons.filed.BugReport,
                        trailing = { Switch(checked = settings.value.crashReporting, onCheckedChange = { settings.value = settings.value.copy(crashReporting = it) }) }
                    )
                    SettingRow(
                        title = "Local Data Only",
                        subtitle = "All data stays on this device",
                        icon = androidx.compose.material.icons.filed.Lock,
                        trailing = { Text("Enabled", style = Typography.BodyMedium, color = colors.success) }
                    )
                }
            }

            // Notifications
            item {
                SettingsSection(title = "Notifications") {
                    SettingRow(
                        title = "Model Downloads",
                        subtitle = "Notify when downloads complete",
                        icon = androidx.compose.material.icons.filed.Download,
                        trailing = { Switch(checked = settings.value.notifyDownloads, onCheckedChange = { settings.value = settings.value.copy(notifyDownloads = it) }) }
                    )
                    SettingRow(
                        title = "Server Status",
                        subtitle = "Notify when server starts/stops",
                        icon = androidx.compose.material.icons.filed.Dns,
                        trailing = { Switch(checked = settings.value.notifyServer, onCheckedChange = { settings.value = settings.value.copy(notifyServer = it) }) }
                    )
                    SettingRow(
                        title = "Thermal Warnings",
                        subtitle = "Alert when device overheats",
                        icon = androidx.compose.material.icons.filed.Thermostat,
                        trailing = { Switch(checked = settings.value.notifyThermal, onCheckedChange = { settings.value = settings.value.copy(notifyThermal = it) }) }
                    )
                }
            }

            // Advanced
            item {
                SettingsSection(title = "Advanced") {
                    SettingRow(
                        title = "Debug Logging",
                        subtitle = "Enable verbose logging",
                        icon = androidx.compose.material.icons.filed.Terminal,
                        trailing = { Switch(checked = settings.value.debugLogging, onCheckedChange = { settings.value = settings.value.copy(debugLogging = it) }) }
                    )
                    SettingRow(
                        title = "Experimental Features",
                        subtitle = "Enable beta features",
                        icon = androidx.compose.material.icons.filed.Science,
                        trailing = { Switch(checked = settings.value.experimentalFeatures, onCheckedChange = { settings.value = settings.value.copy(experimentalFeatures = it) }) }
                    )
                    SettingRow(
                        title = "Reset All Settings",
                        subtitle = "Restore defaults",
                        icon = androidx.compose.material.icons.filed.RotateCcw,
                        trailing = { androidx.compose.material3.TextButton(onClick = { /* reset */ }) { Text("Reset") } }
                    )
                }
            }

            // About
            item {
                SettingsSection(title = "About") {
                    SettingRow(
                        title = "Version",
                        subtitle = "1.0.0",
                        icon = androidx.compose.material.icons.filed.Info,
                        trailing = { Text("1.0.0", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Build",
                        subtitle = "Debug",
                        icon = androidx.compose.material.icons.filed.Source,
                        trailing = { Text("Debug", style = Typography.BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Licenses",
                        subtitle = "View open source licenses",
                        icon = androidx.compose.material.icons.filed.Gavel,
                        trailing = { androidx.compose.material3.TextButton(onClick = { /* show licenses */ }) { Text("View") } }
                    )
                    SettingRow(
                        title = "Privacy Policy",
                        subtitle = "Read our privacy policy",
                        icon = androidx.compose.material.icons.filed.PrivacyTip,
                        trailing = { androidx.compose.material3.TextButton(onClick = { /* show privacy */ }) { Text("View") } }
                    )
                    SettingRow(
                        title = "GitHub Repository",
                        subtitle = "github.com/dsdexdev/PLLM",
                        icon = androidx.compose.material.icons.filed.Source,
                        trailing = { androidx.compose.material3.TextButton(onClick = { /* open github */ }) { Text("Open") } }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = pllmColors()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = Typography.TitleMedium, color = colors.textPrimary)
        androidx.compose.material3.Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                content()
            }
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trailing: @Composable () -> Unit
) {
    val colors = pllmColors()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .background(colors.surfaceBorder)
            ) {
                Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp).align(Alignment.Center))
            }
            Column {
                Text(title, style = Typography.BodyMedium, color = colors.textPrimary)
                Text(subtitle, style = Typography.BodySmall, color = colors.textSecondary)
            }
        }
        trailing()
    }
}

data class SettingsState(
    var autoStartServer: Boolean = false,
    var keepScreenOn: Boolean = true,
    var hapticFeedback: Boolean = true,
    var useMlock: Boolean = true,
    var useMmap: Boolean = true,
    var requireAuth: Boolean = true,
    var analytics: Boolean = false,
    var crashReporting: Boolean = true,
    var notifyDownloads: Boolean = true,
    var notifyServer: Boolean = true,
    var notifyThermal: Boolean = true,
    var debugLogging: Boolean = false,
    var experimentalFeatures: Boolean = false
) {
    fun copy(
        autoStartServer: Boolean = this.autoStartServer,
        keepScreenOn: Boolean = this.keepScreenOn,
        hapticFeedback: Boolean = this.hapticFeedback,
        useMlock: Boolean = this.useMlock,
        useMmap: Boolean = this.useMmap,
        requireAuth: Boolean = this.requireAuth,
        analytics: Boolean = this.analytics,
        crashReporting: Boolean = this.crashReporting,
        notifyDownloads: Boolean = this.notifyDownloads,
        notifyServer: Boolean = this.notifyServer,
        notifyThermal: Boolean = this.notifyThermal,
        debugLogging: Boolean = this.debugLogging,
        experimentalFeatures: Boolean = this.experimentalFeatures
    ) = SettingsState(
        autoStartServer = autoStartServer,
        keepScreenOn = keepScreenOn,
        hapticFeedback = hapticFeedback,
        useMlock = useMlock,
        useMmap = useMmap,
        requireAuth = requireAuth,
        analytics = analytics,
        crashReporting = crashReporting,
        notifyDownloads = notifyDownloads,
        notifyServer = notifyServer,
        notifyThermal = notifyThermal,
        debugLogging = debugLogging,
        experimentalFeatures = experimentalFeatures
    )
}