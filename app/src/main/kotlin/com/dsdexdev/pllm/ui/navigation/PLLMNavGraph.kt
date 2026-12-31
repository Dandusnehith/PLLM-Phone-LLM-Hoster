package com.dsdexdev.pllm.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dsdexdev.pllm.feature.dashboard.DashboardScreen
import com.dsdexdev.pllm.feature.models.ModelsScreen
import com.dsdexdev.pllm.feature.studio.StudioScreen
import com.dsdexdev.pllm.feature.server.ServerScreen
import com.dsdexdev.pllm.feature.connections.ConnectionsScreen
import com.dsdexdev.pllm.feature.performance.PerformanceScreen
import com.dsdexdev.pllm.feature.automations.AutomationsScreen
import com.dsdexdev.pllm.feature.settings.SettingsScreen
import com.dsdexdev.pllm.MainViewModel

/**
 * PLLM Navigation Graph
 * Defines all app routes and their destinations
 */

@Composable
fun PLLMNavHost(
    viewModel: MainViewModel,
    startDestination: String = "dashboard"
) {
    val navController = rememberNavController()
    NavHost(navController, startDestination) {
        composable("dashboard") {
            DashboardScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("models") {
            ModelsScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("studio") {
            StudioScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("server") {
            ServerScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("connections") {
            ConnectionsScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("performance") {
            PerformanceScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("automations") {
            AutomationsScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable("settings") {
            SettingsScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
    }
}

/**
 * Navigation destinations
 */
object PLLMRoutes {
    const val DASHBOARD = "dashboard"
    const val MODELS = "models"
    const val STUDIO = "studio"
    const val SERVER = "server"
    const val CONNECTIONS = "connections"
    const val PERFORMANCE = "performance"
    const val AUTOMATIONS = "automations"
    const val SETTINGS = "settings"

    // Sub-routes
    const val MODEL_DETAIL = "model_detail"
    const val MODEL_DOWNLOAD = "model_download"
    const val CHAT = "chat"
    const val CONVERSATION = "conversation"
    const val SERVER_LOGS = "server_logs"
    const val CLIENT_SETUP = "client_setup"
    const val BENCHMARK = "benchmark"
    const val AUTOMATION_RULE = "automation_rule"
}