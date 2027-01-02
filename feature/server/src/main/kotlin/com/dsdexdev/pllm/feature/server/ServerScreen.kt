package com.dsdexdev.pllm.feature.server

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.designsystem.components.StatusType
import com.dsdexdev.pllm.core.designsystem.components.MetricCard
import com.dsdexdev.pllm.core.designsystem.components.ServerStatusCard
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.*
import com.dsdexdev.pllm.server.runtime.PLLMServer
import kotlinx.coroutines.flow.Flow

/**
 * Server Screen - PLLM Server Management
 */

@Composable
fun ServerScreen(
    viewModel: com.dsdexdev.pllm.data.AppDependencies,
    onNavigate: (String) -> Unit
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current
    val colors = pllmColors()

    val serverState by viewModel.server.serverState.collectAsStateWithLifecycle()
    val showApiKey = remember { mutableStateOf(false) }
    val apiKey = remember { mutableStateOf(serverState.apiKey ?: "") }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Column {
                Text("PLLM Server", style = DisplaySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text("OpenAI-compatible API hosting", style = BodyMedium, color = colors.textSecondary)
            }
        }

        // Server Status Card
        ServerStatusCard(
            isRunning = serverState.isRunning,
            uptime = serverState.uptimeMs,
            activeConnections = serverState.activeConnections,
            totalRequests = serverState.totalRequests,
            currentModel = serverState.currentModel,
            onToggle = {
                if (serverState.isRunning) {
                    scope.launch { viewModel.server.stopServer() }
                } else {
                    scope.launch { viewModel.server.startServer() }
                }
            }
        )

        // URLs
        if (serverState.isRunning) {
            ServerUrlsSection(
                localUrl = serverState.localUrl,
                lanUrl = serverState.lanUrl,
                apiKey = serverState.apiKey,
                showApiKey = showApiKey,
                onCopyLocal = { copyToClipboard(context, serverState.localUrl) },
                onCopyLan = { copyToClipboard(context, serverState.lanUrl) },
                onCopyKey = { copyToClipboard(context, serverState.apiKey) },
                onToggleKey = { showApiKey.value = !showApiKey.value }
            )
        }

        // Configuration
        ServerConfigSection(
            serverState = serverState,
            onPortChange = { /* update port */ },
            onBindChange = { /* update bind address */ },
            onKeyRegenerate = { /* regenerate key */ }
        )

        // Server Logs
        ServerLogsSection()
    }
}

@Composable
fun ServerUrlsSection(
    localUrl: String,
    lanUrl: String,
    apiKey: String,
    showApiKey: androidx.compose.runtime.MutableState<Boolean>,
    onCopyLocal: () -> Unit,
    onCopyLan: () -> Unit,
    onCopyKey: () -> Unit,
    onToggleKey: () -> Unit
) {
    val colors = pllmColors()
    val context = LocalContext.current

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("API Endpoints", style = TitleMedium, color = colors.textPrimary)
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            UrlRow(
                label = "Local",
                url = localUrl,
                icon = Icons.Default.ScreenLockPortrait,
                onCopy = onCopyLocal,
                isPrimary = true
            )

            if (lanUrl.isNotBlank()) {
                UrlRow(
                    label = "LAN",
                    url = lanUrl,
                    icon = Icons.Default.Wifi,
                    onCopy = onCopyLan,
                    isPrimary = false
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
                    Text("API Key", style = BodyMedium, color = colors.textPrimary)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (showApiKey.value) apiKey else "••••••••••••••••",
                        style = BodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        color = colors.textPrimary
                    )
                    androidx.compose.material3.IconButton(onClick = onToggleKey) {
                        Icon(if (showApiKey.value) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle visibility", tint = colors.textSecondary)
                    }
                    androidx.compose.material3.TextButton(onClick = onCopyKey) {
                        Text("Copy")
                    }
                }
            }
        }
    }
}

@Composable
fun UrlRow(
    label: String,
    url: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCopy: () -> Unit,
    isPrimary: Boolean
) {
    val colors = pllmColors()

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                .background(if (isPrimary) colors.purple500.copy(alpha = 0.2f) else colors.info.copy(alpha = 0.2f))
        ) {
            Icon(icon, contentDescription = null, tint = if (isPrimary) colors.purple500 else colors.info, modifier = Modifier.size(20.dp).align(Alignment.Center))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = LabelSmall, color = colors.textTertiary)
            Text(url, style = BodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace), color = colors.textPrimary)
        }
        androidx.compose.material3.TextButton(onClick = onCopy) {
            Text("Copy")
        }
    }
}

@Composable
fun ServerConfigSection(
    serverState: com.dsdexdev.pllm.server.runtime.ServerState,
    onPortChange: (Int) -> Unit,
    onBindChange: (String) -> Unit,
    onKeyRegenerate: () -> Unit
) {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Configuration", style = TitleMedium, color = colors.textPrimary)
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

            ConfigRow(
                label = "Port",
                value = serverState.port.toString(),
                icon = Icons.Default.Router,
                onEdit = { /* show port dialog */ }
            )

            ConfigRow(
                label = "Bind Address",
                value = serverState.bindAddress,
                icon = Icons.Default.Public,
                onEdit = { /* show bind dialog */ }
            )

            ConfigRow(
                label = "Max Concurrent Requests",
                value = serverState.maxConcurrentRequests.toString(),
                icon = Icons.Default.People,
                onEdit = { /* show dialog */ }
            )

            ConfigRow(
                label = "Request Timeout",
                value = "${serverState.requestTimeoutMs / 1000}s",
                icon = Icons.Default.Timer,
                onEdit = { /* show dialog */ }
            )

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.material3.TextButton(onClick = onKeyRegenerate) {
                Text("Regenerate API Key")
            }
        }
    }
}

@Composable
fun ConfigRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onEdit: () -> Unit
) {
    val colors = pllmColors()

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .background(colors.surfaceBorder)
            ) {
                Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp).align(Alignment.Center))
            }
            Column {
                Text(label, style = LabelMedium, color = colors.textSecondary)
                Text(value, style = BodyMedium, color = colors.textPrimary)
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.textTertiary)
    }
}

@Composable
fun ServerLogsSection() {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(200.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Recent Logs", style = TitleMedium, color = colors.textPrimary)
                Text("View all", style = LabelMedium, color = colors.purple500)
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(listOf(
                    "2024-01-15 14:32:12 [INFO] Server started on port 8080",
                    "2024-01-15 14:32:15 [INFO] Model loaded: Llama-3-8B-Instruct-Q4_K_M",
                    "2024-01-15 14:32:45 [INFO] Request: POST /v1/chat/completions",
                    "2024-01-15 14:32:47 [INFO] Response: 156 tokens, 2.3s",
                    "2024-01-15 14:33:12 [INFO] Request: POST /v1/chat/completions",
                    "2024-01-15 14:33:14 [WARN] Slow response detected: 5.1s"
                )) { log ->
                    Text(log, style = BodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace), color = colors.textSecondary)
                }
            }
        }
    }
}

fun copyToClipboard(context: android.content.Context, text: String) {
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText("PLLM", text)
    clipboard.setPrimaryClip(clip)
}