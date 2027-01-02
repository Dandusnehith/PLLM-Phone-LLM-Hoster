package com.dsdexdev.pllm.feature.settings

import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.Icons
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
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
import com.dsdexdev.pllm.core.designsystem.theme.*
import com.dsdexdev.pllm.core.database.DatabaseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope

/**
 * Settings Screen - Application Configuration
 */

@Composable
fun SettingsScreen(
    viewModel: com.dsdexdev.pllm.data.AppDependencies,
    onNavigate: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = pllmColors()
    val scope = rememberCoroutineScope()

    // Load preferences from database
    val preferences by remember {
        mutableStateOf(SettingsPreferences())
    }

    // Initialize preferences from database
    val initialized = remember { mutableStateOf(false) }
    if (!initialized.value) {
        initialized.value = true
        scope.launch(Dispatchers.IO) {
            val repo = viewModel.databaseRepository
            preferences.autoStartServer = repo.getPreference("autoStartServer")?.toBoolean() ?: false
            preferences.keepScreenOn = repo.getPreference("keepScreenOn")?.toBoolean() ?: true
            preferences.hapticFeedback = repo.getPreference("hapticFeedback")?.toBoolean() ?: true
            preferences.useMlock = repo.getPreference("useMlock")?.toBoolean() ?: true
            preferences.useMmap = repo.getPreference("useMmap")?.toBoolean() ?: true
            preferences.requireAuth = repo.getPreference("requireAuth")?.toBoolean() ?: true
            preferences.analytics = repo.getPreference("analytics")?.toBoolean() ?: false
            preferences.crashReporting = repo.getPreference("crashReporting")?.toBoolean() ?: true
            preferences.notifyDownloads = repo.getPreference("notifyDownloads")?.toBoolean() ?: true
            preferences.notifyServer = repo.getPreference("notifyServer")?.toBoolean() ?: true
            preferences.notifyThermal = repo.getPreference("notifyThermal")?.toBoolean() ?: true
            preferences.debugLogging = repo.getPreference("debugLogging")?.toBoolean() ?: false
            preferences.experimentalFeatures = repo.getPreference("experimentalFeatures")?.toBoolean() ?: false
        }
    }

    // Persist preference changes
    val savePreference = { key: String, value: Boolean ->
        scope.launch(Dispatchers.IO) {
            viewModel.databaseRepository.setPreference(key, value.toString())
        }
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
                Text("Settings", style = DisplaySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text("Configure PLLM to your needs", style = BodyMedium, color = colors.textSecondary)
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
                        icon = Icons.Default.Dns,
                        trailing = { Switch(checked = preferences.autoStartServer, onCheckedChange = { savePreference("autoStartServer", it); preferences.autoStartServer = it }) }
                    )
                    SettingRow(
                        title = "Keep Screen On",
                        subtitle = "Prevent screen timeout while server is running",
                        icon = Icons.Default.ScreenLockPortrait,
                        trailing = { Switch(checked = preferences.keepScreenOn, onCheckedChange = { savePreference("keepScreenOn", it); preferences.keepScreenOn = it }) }
                    )
                    SettingRow(
                        title = "Haptic Feedback",
                        subtitle = "Vibrate on button presses",
                        icon = Icons.Default.Vibration,
                        trailing = { Switch(checked = preferences.hapticFeedback, onCheckedChange = { savePreference("hapticFeedback", it); preferences.hapticFeedback = it }) }
                    )
                    SettingRow(
                        title = "Language",
                        subtitle = "English",
                        icon = Icons.Default.Public,
                        trailing = { Text("English", style = BodyMedium, color = colors.textTertiary) }
                    )
                }
            }

            // Appearance
            item {
                SettingsSection(title = "Appearance") {
                    SettingRow(
                        title = "Theme",
                        subtitle = "System default",
                        icon = Icons.Default.Palette,
                        trailing = { Text("System", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Accent Color",
                        subtitle = "Purple",
                        icon = Icons.Default.ColorLens,
                        trailing = { Text("Purple", style = BodyMedium, color = colors.textTertiary) }
                    )
                }
            }

            // Inference
            item {
                SettingsSection(title = "Inference") {
                    SettingRow(
                        title = "Default Threads",
                        subtitle = "4 threads",
                        icon = Icons.Default.Memory,
                        trailing = { Text("4", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Default Context Length",
                        subtitle = "4096 tokens",
                        icon = Icons.Default.Storage,
                        trailing = { Text("4096", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Default GPU Layers",
                        subtitle = "Auto (use all available)",
                        icon = Icons.Default.Layers,
                        trailing = { Text("Auto", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Use MLock",
                        subtitle = "Lock model in RAM to prevent swapping",
                        icon = Icons.Default.Lock,
                        trailing = { Switch(checked = preferences.useMlock, onCheckedChange = { savePreference("useMlock", it); preferences.useMlock = it }) }
                    )
                    SettingRow(
                        title = "Use MMap",
                        subtitle = "Memory-map model file for faster loading",
                        icon = Icons.Default.Storage,
                        trailing = { Switch(checked = preferences.useMmap, onCheckedChange = { savePreference("useMmap", it); preferences.useMmap = it }) }
                    )
                }
            }

            // Server
            item {
                SettingsSection(title = "Server") {
                    SettingRow(
                        title = "Port",
                        subtitle = "8080",
                        icon = Icons.Default.Router,
                        trailing = { Text("8080", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Bind Address",
                        subtitle = "0.0.0.0 (all interfaces)",
                        icon = Icons.Default.Public,
                        trailing = { Text("0.0.0.0", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Require Authentication",
                        subtitle = "API key required for all requests",
                        icon = Icons.Default.Shield,
                        trailing = { Switch(checked = preferences.requireAuth, onCheckedChange = { savePreference("requireAuth", it); preferences.requireAuth = it }) }
                    )
                    SettingRow(
                        title = "Max Concurrent Requests",
                        subtitle = "2 requests",
                        icon = Icons.Default.People,
                        trailing = { Text("2", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Request Timeout",
                        subtitle = "120 seconds",
                        icon = Icons.Default.Timer,
                        trailing = { Text("120s", style = BodyMedium, color = colors.textTertiary) }
                    )
                }
            }

            // Storage
            item {
                SettingsSection(title = "Storage") {
                    SettingRow(
                        title = "Download Path",
                        subtitle = "Internal storage /PLLM/Models",
                        icon = Icons.Default.Folder,
                        trailing = { Text("Default", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Max Model Storage",
                        subtitle = "10 GB",
                        icon = Icons.Default.Storage,
                        trailing = { Text("10 GB", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Clear Cache",
                        subtitle = "Remove temporary files",
                        icon = Icons.Default.Delete,
                        trailing = { TextButton(onClick = { /* clear cache */ }) { Text("Clear") } }
                    )
                }
            }

            // Privacy
            item {
                SettingsSection(title = "Privacy") {
                    SettingRow(
                        title = "Analytics",
                        subtitle = "Help improve PLLM with anonymous usage data",
                        icon = Icons.Default.BarChart,
                        trailing = { Switch(checked = preferences.analytics, onCheckedChange = { savePreference("analytics", it); preferences.analytics = it }) }
                    )
                    SettingRow(
                        title = "Crash Reporting",
                        subtitle = "Automatically send crash reports",
                        icon = Icons.Default.BugReport,
                        trailing = { Switch(checked = preferences.crashReporting, onCheckedChange = { savePreference("crashReporting", it); preferences.crashReporting = it }) }
                    )
                    SettingRow(
                        title = "Local Data Only",
                        subtitle = "All data stays on this device",
                        icon = Icons.Default.Lock,
                        trailing = { Text("Enabled", style = BodyMedium, color = colors.success) }
                    )
                }
            }

            // Notifications
            item {
                SettingsSection(title = "Notifications") {
                    SettingRow(
                        title = "Model Downloads",
                        subtitle = "Notify when downloads complete",
                        icon = Icons.Default.Download,
                        trailing = { Switch(checked = preferences.notifyDownloads, onCheckedChange = { savePreference("notifyDownloads", it); preferences.notifyDownloads = it }) }
                    )
                    SettingRow(
                        title = "Server Status",
                        subtitle = "Notify when server starts/stops",
                        icon = Icons.Default.Dns,
                        trailing = { Switch(checked = preferences.notifyServer, onCheckedChange = { savePreference("notifyServer", it); preferences.notifyServer = it }) }
                    )
                    SettingRow(
                        title = "Thermal Warnings",
                        subtitle = "Alert when device overheats",
                        icon = Icons.Default.Thermostat,
                        trailing = { Switch(checked = preferences.notifyThermal, onCheckedChange = { savePreference("notifyThermal", it); preferences.notifyThermal = it }) }
                    )
                }
            }

            // Advanced
            item {
                SettingsSection(title = "Advanced") {
                    SettingRow(
                        title = "Debug Logging",
                        subtitle = "Enable verbose logging",
                        icon = Icons.Default.Terminal,
                        trailing = { Switch(checked = preferences.debugLogging, onCheckedChange = { savePreference("debugLogging", it); preferences.debugLogging = it }) }
                    )
                    SettingRow(
                        title = "Experimental Features",
                        subtitle = "Enable beta features",
                        icon = Icons.Default.Science,
                        trailing = { Switch(checked = preferences.experimentalFeatures, onCheckedChange = { savePreference("experimentalFeatures", it); preferences.experimentalFeatures = it }) }
                    )
                    SettingRow(
                        title = "Reset All Settings",
                        subtitle = "Restore defaults",
                        icon = Icons.Default.Restore,
                        trailing = { TextButton(onClick = { /* reset */ }) { Text("Reset") } }
                    )
                }
            }

            // About
            item {
                SettingsSection(title = "About") {
                    SettingRow(
                        title = "Version",
                        subtitle = "1.0.0",
                        icon = Icons.Default.Info,
                        trailing = { Text("1.0.0", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Build",
                        subtitle = "Debug",
                        icon = Icons.Default.Source,
                        trailing = { Text("Debug", style = BodyMedium, color = colors.textTertiary) }
                    )
                    SettingRow(
                        title = "Licenses",
                        subtitle = "View open source licenses",
                        icon = Icons.Default.Gavel,
                        trailing = { TextButton(onClick = { /* show licenses */ }) { Text("View") } }
                    )
                    SettingRow(
                        title = "Privacy Policy",
                        subtitle = "Read our privacy policy",
                        icon = Icons.Default.PrivacyTip,
                        trailing = { TextButton(onClick = { /* show privacy */ }) { Text("View") } }
                    )
                    SettingRow(
                        title = "GitHub Repository",
                        subtitle = "github.com/Dandusnehith/PLLM-Phone-LLM-Hoster",
                        icon = Icons.Default.Source,
                        trailing = { TextButton(onClick = { /* open github */ }) { Text("Open") } }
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
        Text(title, style = TitleMedium, color = colors.textPrimary)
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
                Text(title, style = BodyMedium, color = colors.textPrimary)
                Text(subtitle, style = BodySmall, color = colors.textSecondary)
            }
        }
        trailing()
    }
}

data class SettingsPreferences(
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
)
