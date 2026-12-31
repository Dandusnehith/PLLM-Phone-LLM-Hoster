package com.dsdexdev.pllm.feature.connections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.components.StatusType
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.Typography

/**
 * Connections Screen - Client Connection Management
 */

@Composable
fun ConnectionsScreen(
    viewModel: com.dsdexdev.pllm.MainViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = pllmColors()

    val serverState by viewModel.server.serverState.collectAsStateWithLifecycle()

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
                Text("Connections", style = Typography.DisplaySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text("Connect your AI tools to PLLM", style = Typography.BodyMedium, color = colors.textSecondary)
            }
        }

        // Connection Info
        if (serverState.isRunning) {
            ConnectionInfoSection(serverState = serverState)
        } else {
            ServerOfflineBanner()
        }

        // Client Setup Guides
        ClientSetupSection()

        // Connected Clients
        ConnectedClientsSection()
    }
}

@Composable
fun ConnectionInfoSection(serverState: com.dsdexdev.pllm.server.runtime.ServerState) {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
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
                    StatusIndicator(status = StatusType.ACTIVE, size = 12, showLabel = true, label = "Server Ready")
                }
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

            Text("Connection Details", style = Typography.TitleMedium, color = colors.textPrimary)
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            DetailRow(label = "Base URL", value = serverState.localUrl, icon = androidx.compose.material.icons.filed.Link, onCopy = { copyToClipboard(serverState.localUrl) })
            if (serverState.lanUrl.isNotBlank()) {
                DetailRow(label = "LAN URL", value = serverState.lanUrl, icon = androidx.compose.material.icons.filed.Wifi, onCopy = { copyToClipboard(serverState.lanUrl) })
            }
            DetailRow(label = "Model", value = serverState.currentModel ?: "Not loaded", icon = androidx.compose.material.icons.filed.Psychology)
            DetailRow(label = "API Key", value = "••••••••••••••••", icon = androidx.compose.material.icons.filed.Key, onCopy = { copyToClipboard(serverState.apiKey) })
        }
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCopy: (() -> Unit)? = null
) {
    val colors = pllmColors()

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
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
                Text(label, style = Typography.LabelSmall, color = colors.textTertiary)
                Text(value, style = Typography.BodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace), color = colors.textPrimary)
            }
        }
        onCopy?.let {
            androidx.compose.material3.IconButton(onClick = it) {
                Icon(androidx.compose.material.icons.filed.ContentCopy, contentDescription = "Copy", tint = colors.textSecondary)
            }
        }
    }
}

@Composable
fun ServerOfflineBanner() {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.error.copy(alpha = 0.1f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(androidx.compose.material.icons.filed.Warning, contentDescription = null, tint = colors.error, modifier = Modifier.size(24.dp))
            Column {
                Text("Server is offline", style = Typography.TitleMedium, color = colors.error)
                Text("Start the server to enable connections", style = Typography.BodyMedium, color = colors.textSecondary)
            }
        }
    }
}

@Composable
fun ClientSetupSection() {
    val colors = pllmColors()

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Client Setup", style = Typography.TitleMedium, color = colors.textPrimary)

        LazyColumn(
            modifier = Modifier.height(280.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(listOf(
                ClientSetupItem("OpenCode", "OpenCode CLI", androidx.compose.material.icons.filed.Code, "opencode config set --endpoint http://PHONE_IP:8080/v1 --key YOUR_API_KEY"),
                ClientSetupItem("Python SDK", "OpenAI Python", androidx.compose.material.icons.filed.Laptop, "client = openai.OpenAI(base_url='http://PHONE_IP:8080/v1', api_key='YOUR_API_KEY')"),
                ClientSetupItem("VS Code", "Continue/Cody", androidx.compose.material.icons.filed.DesktopWindows, "Add to settings.json: \"continue.apiEndpoint\": \"http://PHONE_IP:8080/v1\""),
                ClientSetupItem("cURL", "Direct API", androidx.compose.material.icons.filed.Terminal, "curl -X POST http://PHONE_IP:8080/v1/chat/completions -H \"Authorization: Bearer YOUR_API_KEY\" -d '...'")
            )) { item ->
                ClientSetupCard(item = item)
            }
        }
    }
}

@Composable
fun ClientSetupCard(item: ClientSetupItem) {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier
            .fillMaxWidth()
            .width(280.dp)
            .padding(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .background(colors.purple500.copy(alpha = 0.2f))
                ) {
                    Icon(item.icon, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(28.dp).align(Alignment.Center))
                }
                Column {
                    Text(item.name, style = Typography.TitleMedium, color = colors.textPrimary)
                    Text(item.description, style = Typography.BodySmall, color = colors.textSecondary)
                }
            }
            androidx.compose.material3.Text(
                text = item.command,
                style = Typography.BodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                androidx.compose.material3.TextButton(onClick = { copyToClipboard(item.command) }) {
                    Text("Copy Command")
                }
            }
        }
    }
}

data class ClientSetupItem(
    val name: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val command: String
)

@Composable
fun ConnectedClientsSection() {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Connected Clients", style = Typography.TitleMedium, color = colors.textPrimary)
                Text("0 active", style = Typography.LabelMedium, color = colors.textTertiary)
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier.fillMaxWidth().height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(androidx.compose.material.icons.filed.Link, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(48.dp))
                    Text("No clients connected", style = Typography.BodyMedium, color = colors.textSecondary)
                    Text("Clients will appear here when connected", style = Typography.BodySmall, color = colors.textTertiary)
                }
            }
        }
    }
}

private fun copyToClipboard(text: String) {
    // Implementation
}