package com.dsdexdev.pllm

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.dsdexdev.pllm.core.designsystem.theme.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dsdexdev.pllm.core.designsystem.theme.PLLMTheme
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.feature.dashboard.DashboardScreen
import com.dsdexdev.pllm.feature.models.ModelsScreen
import com.dsdexdev.pllm.feature.studio.StudioScreen
import com.dsdexdev.pllm.feature.server.ServerScreen
import com.dsdexdev.pllm.feature.connections.ConnectionsScreen
import com.dsdexdev.pllm.feature.performance.PerformanceScreen
import com.dsdexdev.pllm.feature.automations.AutomationsScreen
import com.dsdexdev.pllm.feature.settings.SettingsScreen

/**
 * Main Activity - PLLM Application Entry Point
 */
class MainActivity : ComponentActivity() {

    private val dependencies get() = application as PLLMApplication

    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PLLMTheme {
                val controller = rememberNavController()
                navController = controller
                Scaffold(
                    bottomBar = {
                        PLLMBottomNavigation(
                            navController = controller
                        )
                    }
                ) { padding ->
                    MainScreen(controller, dependencies, Modifier.padding(padding))
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    navController: androidx.navigation.NavHostController,
    viewModel: PLLMApplication,
    modifier: Modifier = Modifier,
    startDestination: String = "dashboard"
) {
    NavHost(navController, startDestination = startDestination, modifier = modifier) {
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
                viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T = modelClass.cast(com.dsdexdev.pllm.feature.performance.PerformanceViewModel(viewModel.database, viewModel.inferenceEngine))!!
                }),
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

@Composable
fun PLLMBottomNavigation(navController: NavController) {
    val colors = pllmColors()

    val items = listOf(
        BottomNavItem("dashboard", "Dashboard", Icons.Default.Dashboard),
        BottomNavItem("models", "Models", Icons.Default.Psychology),
        BottomNavItem("studio", "Studio", Icons.Default.Chat),
        BottomNavItem("server", "Server", Icons.Default.Dns)
    )

    NavigationBar(
        modifier = Modifier.fillMaxWidth(),
        tonalElevation = 8.dp,
        containerColor = colors.surface
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = navController.currentDestination?.route?.startsWith(item.route) == true,
                onClick = {
                    if (navController.currentDestination?.route?.startsWith(item.route) != true) {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (navController.currentDestination?.route?.startsWith(item.route) == true)
                            colors.onPrimary else colors.onSurface
                    )
                },
                label = { Text(item.label, style = LabelSmall) }
            )
        }
    }
}

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

