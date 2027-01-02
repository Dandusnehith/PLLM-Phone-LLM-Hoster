package com.dsdexdev.pllm.feature.connections

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.Icons
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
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
import com.dsdexdev.pllm.core.designsystem.theme.*

/**
 * Connections Screen - Client Connection Management
 */

@Composable
fun ConnectionsScreen(
    viewModel: com.dsdexdev.pllm.data.AppDependencies,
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
                Text("Connections", style = DisplaySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Text("Connect your AI tools to PLLM", style = BodyMedium, color = colors.textSecondary)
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
    val context = LocalContext.current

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

            Text("Connection Details", style = TitleMedium, color = colors.textPrimary)
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            DetailRow(label = "Base URL", value = serverState.localUrl, icon = Icons.Default.Link, onCopy = { copyToClipboard(context, serverState.localUrl) })
            if (serverState.lanUrl.isNotBlank()) {
                DetailRow(label = "LAN URL", value = serverState.lanUrl, icon = Icons.Default.Wifi, onCopy = { copyToClipboard(context, serverState.lanUrl) })
            }
            DetailRow(label = "Model", value = serverState.currentModel ?: "Not loaded", icon = Icons.Default.Psychology)
            DetailRow(label = "API Key", value = "••••••••••••••••", icon = Icons.Default.Key, onCopy = { copyToClipboard(context, serverState.apiKey) })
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
                Text(label, style = LabelSmall, color = colors.textTertiary)
                Text(value, style = BodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace), color = colors.textPrimary)
            }
        }
        onCopy?.let {
            androidx.compose.material3.IconButton(onClick = it) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = colors.textSecondary)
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
            Icon(Icons.Default.Warning, contentDescription = null, tint = colors.error, modifier = Modifier.size(24.dp))
            Column {
                Text("Server is offline", style = TitleMedium, color = colors.error)
                Text("Start the server to enable connections", style = BodyMedium, color = colors.textSecondary)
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
        Text("Client Setup", style = TitleMedium, color = colors.textPrimary)

        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.height(280.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(listOf(
                ClientSetupItem("OpenCode", "OpenCode CLI", Icons.Default.Code, "opencode config set --endpoint http://PHONE_IP:8080/v1 --key YOUR_API_KEY"),
                ClientSetupItem("Python SDK", "OpenAI Python", Icons.Default.Laptop, "client = openai.OpenAI(base_url='http://PHONE_IP:8080/v1', api_key='YOUR_API_KEY')"),
                ClientSetupItem("VS Code", "Continue/Cody", Icons.Default.DesktopWindows, "Add to settings.json: \"continue.apiEndpoint\": \"http://PHONE_IP:8080/v1\""),
                ClientSetupItem("cURL", "Direct API", Icons.Default.Terminal, "curl -X POST http://PHONE_IP:8080/v1/chat/completions -H \"Authorization: Bearer YOUR_API_KEY\" -d '...'")
            )) { item ->
                ClientSetupCard(item = item)
            }
        }
    }
}

@Composable
fun ClientSetupCard(item: ClientSetupItem) {
    val colors = pllmColors()
    val context = LocalContext.current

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
                    Text(item.name, style = TitleMedium, color = colors.textPrimary)
                    Text(item.description, style = BodySmall, color = colors.textSecondary)
                }
            }
            androidx.compose.material3.Text(
                text = item.command,
                style = BodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                androidx.compose.material3.TextButton(onClick = { copyToClipboard(context, item.command) }) {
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
                Text("Connected Clients", style = TitleMedium, color = colors.textPrimary)
                Text("0 active", style = LabelMedium, color = colors.textTertiary)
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
                    Icon(Icons.Default.Link, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(48.dp))
                    Text("No clients connected", style = BodyMedium, color = colors.textSecondary)
                    Text("Clients will appear here when connected", style = BodySmall, color = colors.textTertiary)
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