package com.dsdexdev.pllm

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
import com.dsdexdev.pllm.core.designsystem.theme.BrandIcons
import com.dsdexdev.pllm.core.designsystem.theme.PLLMTheme
import com.dsdexdev.pllm.core.designsystem.theme.pllmColors
import com.dsdexdev.pllm.core.designsystem.theme.Typography
import com.dsdexdev.pllm.feature.dashboard.DashboardScreen
import com.dsdexdev.pllm.feature.models.ModelsScreen
import com.dsdexdev.pllm.feature.studio.StudioScreen
import com.dsdexdev.pllm.feature.server.ServerScreen
import com.dsdexdev.pllm.feature.connections.ConnectionsScreen
import com.dsdexdev.pllm.feature.performance.PerformanceScreen
import com.dsdexdev.pllm.feature.automations.AutomationsScreen
import com.dsdexdev.pllm.feature.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Main Activity - PLLM Application Entry Point
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val backDispatcher = this as androidx.activity.OnBackPressedDispatcherOwner
        val backDispatcherOwner = backDispatcher.onBackPressedDispatcher
        backDispatcherOwner.setOnBackPressedCallback(true) { // enabled
            if (!navController.navigateUp()) {
                onBackPressed()
            }
        }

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
                    MainScreen(controller, viewModel)
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    navController: NavController,
    viewModel: MainViewModel
) {
    NavHost(navController, startDestination = "dashboard") {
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

@Composable
fun PLLMBottomNavigation(navController: NavController) {
    val colors = pllmColors()

    val items = listOf(
        BottomNavItem("dashboard", "Dashboard", BrandIcons.Dashboard),
        BottomNavItem("models", "Models", BrandIcons.Models),
        BottomNavItem("studio", "Studio", BrandIcons.Studio),
        BottomNavItem("server", "Server", BrandIcons.Server)
    )

    NavigationBar(
        modifier = Modifier.fillMaxWidth(),
        elevation = 8.dp,
        colors = androidx.compose.material3.NavigationBarDefaults.colors(
            containerColor = colors.surface,
            selectedContentColor = colors.onPrimary,
            unselectedContentColor = colors.onSurface
        )
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = navController.currentDestination?.route?.startsWith(item.route) == true,
                onClick = {
                    if (!navController.currentDestination?.route?.startsWith(item.route) == true) {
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
                label = { Text(item.label, style = Typography.LabelSmall) }
            )
        }
    }
}

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Main ViewModel - Shared state across screens
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val application: PLLMApplication
) : ViewModel() {

    val inferenceEngine = application.inferenceEngine
    val server = application.server
    val databaseRepository = application.databaseRepository
    val deviceDetector = application.deviceDetector

    // Navigation state
    var selectedModelId: String? = null
    var selectedConversationId: String? = null

    fun getDeviceInfo() = application.getDeviceInfo()
    fun getPerformanceTier() = application.getPerformanceTier()
}