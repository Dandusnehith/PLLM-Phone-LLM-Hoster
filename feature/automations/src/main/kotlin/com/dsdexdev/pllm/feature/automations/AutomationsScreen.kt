package com.dsdexdev.pllm.feature.automations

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsdexdev.pllm.core.designsystem.components.StatusIndicator
import com.dsdexdev.pllm.core.designsystem.components.StatusType
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.Typography

/**
 * Automations Screen - User-Controlled Automation Rules
 */

@Composable
fun AutomationsScreen(
    viewModel: com.dsdexdev.pllm.MainViewModel,
    onNavigate: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = pllmColors()

    val selectedTab = remember { mutableStateOf(0) }
    val tabs = listOf("Rules", "Triggers", "Actions", "History")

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Automations", style = Typography.DisplaySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                    Text("Automate your AI workflow", style = Typography.BodyMedium, color = colors.textSecondary)
                }
                androidx.compose.material3.FloatingActionButton(
                    onClick = { /* create new rule */ }
                ) {
                    Icon(androidx.compose.material.icons.filed.Add, contentDescription = "Add rule")
                }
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
                0 -> RulesTab()
                1 -> TriggersTab()
                2 -> ActionsTab()
                3 -> HistoryTab()
            }
        }
    }
}

@Composable
fun RulesTab() {
    val colors = pllmColors()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(listOf(
            AutomationRule(
                id = "1",
                name = "Notify on Model Download",
                description = "Send notification when a model finishes downloading",
                isEnabled = true,
                trigger = "Model Downloaded",
                action = "Send Notification",
                lastTriggered = "2 hours ago",
                triggerCount = 12
            ),
            AutomationRule(
                id = "2",
                name = "Unload Inactive Model",
                description = "Unload model after 30 minutes of inactivity",
                isEnabled = false,
                trigger = "Inactivity (30 min)",
                action = "Unload Model",
                lastTriggered = "Never",
                triggerCount = 0
            ),
            AutomationRule(
                id = "3",
                name = "Low Storage Warning",
                description = "Alert when storage drops below 2GB",
                isEnabled = true,
                trigger = "Storage < 2GB",
                action = "Send Notification",
                lastTriggered = "Never",
                triggerCount = 0
            ),
            AutomationRule(
                id = "4",
                name = "Thermal Protection",
                description = "Limit requests when device overheats",
                isEnabled = true,
                trigger = "Temperature > 80°C",
                action = "Limit Requests",
                lastTriggered = "1 day ago",
                triggerCount = 3
            )
        )) { rule ->
            AutomationRuleCard(rule = rule)
        }
    }
}

@Composable
fun AutomationRuleCard(rule: AutomationRule) {
    val colors = pllmColors()

    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(rule.name, style = Typography.TitleMedium, color = colors.textPrimary)
                        StatusIndicator(
                            status = if (rule.isEnabled) StatusType.ACTIVE else StatusType.IDLE,
                            size = 8,
                            showLabel = true,
                            label = if (rule.isEnabled) "Enabled" : "Disabled"
                        )
                    }
                    Text(rule.description, style = Typography.BodySmall, color = colors.textSecondary)
                }
                androidx.compose.material3.IconButton(onClick = { /* toggle */ }) {
                    Icon(if (rule.isEnabled) androidx.compose.material.icons.filed.ToggleOn else androidx.compose.material.icons.filed.ToggleOff, contentDescription = "Toggle", tint = colors.textTertiary)
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AutomationDetail(label = "Trigger", value = rule.trigger, icon = androidx.compose.material.icons.filed.Flag)
                AutomationDetail(label = "Action", value = rule.action, icon = androidx.compose.material.icons.filed.FlashOn)
                AutomationDetail(label = "Last Run", value = rule.lastTriggered, icon = androidx.compose.material.icons.filed.History)
                AutomationDetail(label = "Count", value = rule.triggerCount.toString(), icon = androidx.compose.material.icons.filed.BarChart)
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.TextButton(onClick = { /* edit */ }) {
                    Text("Edit")
                }
                androidx.compose.material3.TextButton(onClick = { /* duplicate */ }) {
                    Text("Duplicate")
                }
                androidx.compose.material3.TextButton(onClick = { /* delete */ }) {
                    Text("Delete")
                }
            }
        }
    }
}

data class AutomationRule(
    val id: String,
    val name: String,
    val description: String,
    val isEnabled: Boolean,
    val trigger: String,
    val action: String,
    val lastTriggered: String,
    val triggerCount: Int
)

@Composable
fun AutomationDetail(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val colors = pllmColors()

    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
        Text(label, style = Typography.LabelSmall, color = colors.textTertiary)
        Text(value, style = Typography.BodyMedium, color = colors.textPrimary)
    }
}

@Composable
fun TriggersTab() {
    val colors = pllmColors()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(listOf(
            TriggerType("Model Downloaded", "When a model finishes downloading", androidx.compose.material.icons.filed.Download),
            TriggerType("Server Stopped", "When the server stops unexpectedly", androidx.compose.material.icons.filed.Dns),
            TriggerType("Low Storage", "When available storage drops below threshold", androidx.compose.material.icons.filed.Warning),
            TriggerType("Thermal Throttle", "When device temperature exceeds limit", androidx.compose.material.icons.filed.Thermostat),
            TriggerType("Memory Pressure", "When available RAM is critically low", androidx.compose.material.icons.filed.Storage),
            TriggerType("Schedule", "Run at specific times or intervals", androidx.compose.material.icons.filed.Schedule),
            TriggerType("Inactivity", "When model hasn't been used for X minutes", androidx.compose.material.icons.filed.Timer),
            TriggerType("Connection Lost", "When all clients disconnect", androidx.compose.material.icons.filed.Link)
        )) { trigger ->
            TriggerCard(trigger = trigger)
        }
    }
}

@Composable
fun TriggerCard(trigger: TriggerType) {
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
                Icon(trigger.icon, contentDescription = null, tint = colors.purple500, modifier = Modifier.size(24.dp).align(Alignment.Center))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(trigger.name, style = Typography.TitleMedium, color = colors.textPrimary)
                Text(trigger.description, style = Typography.BodySmall, color = colors.textSecondary)
            }
        }
    }
}

data class TriggerType(
    val name: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun ActionsTab() {
    val colors = pllmColors()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(listOf(
            ActionType("Send Notification", "Show system notification", androidx.compose.material.icons.filed.Notifications),
            ActionType("Unload Model", "Free memory by unloading model", androidx.compose.material.icons.filed.Psychology),
            ActionType("Limit Requests", "Reduce concurrent request limit", androidx.compose.material.icons.filed.Dns),
            ActionType("Apply Profile", "Switch performance profile", androidx.compose.material.icons.filed.Settings),
            ActionType("Run Benchmark", "Execute performance benchmark", androidx.compose.material.icons.filed.Speed),
            ActionType("Log Event", "Record to activity log", androidx.compose.material.icons.filed.History)
        )) { action ->
            ActionCard(action = action)
        }
    }
}

@Composable
fun ActionCard(action: ActionType) {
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
                    .background(colors.success.copy(alpha = 0.2f))
            ) {
                Icon(action.icon, contentDescription = null, tint = colors.success, modifier = Modifier.size(24.dp).align(Alignment.Center))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(action.name, style = Typography.TitleMedium, color = colors.textPrimary)
                Text(action.description, style = Typography.BodySmall, color = colors.textSecondary)
            }
        }
    }
}

data class ActionType(
    val name: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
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
            Text("No automation history", style = Typography.TitleMedium, color = colors.textSecondary)
            Text("Triggered actions will appear here", style = Typography.BodyMedium, color = colors.textTertiary)
        }
    }
}