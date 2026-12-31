package com.dsdexdev.pllm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dsdexdev.pllm.core.designsystem.theme.PLLMTheme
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PLLMTheme {
                Surface(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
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
            }
        }
    }

    private fun enableEdgeToEdge() {
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
    }
}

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