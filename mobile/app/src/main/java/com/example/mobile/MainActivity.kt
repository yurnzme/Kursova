package com.example.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mobile.ui.AnalyticsScreen
import com.example.mobile.ui.DashboardScreen
import com.example.mobile.ui.DeviceListScreen
import com.example.mobile.ui.LoginScreen
import com.example.mobile.ui.RegisterScreen
import com.example.mobile.ui.theme.VoltGuardianTheme
import com.example.mobile.utils.SessionManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)

        setContent {
            VoltGuardianTheme {
                val navController = rememberNavController()

                val startDestination = if (sessionManager.fetchAuthToken() != null) "dashboard" else "login"

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val bottomBarRoutes = listOf("dashboard", "devices", "analytics")

                Scaffold(
                    bottomBar = {
                        if (currentRoute in bottomBarRoutes) {
                            NavigationBar {
                                BottomNavItem(
                                    label = "Monitor",
                                    icon = Icons.Default.Home,
                                    route = "dashboard",
                                    currentRoute = currentRoute,
                                    navController = navController
                                )
                                BottomNavItem(
                                    label = "Devices",
                                    icon = Icons.Default.Phone,
                                    route = "devices",
                                    currentRoute = currentRoute,
                                    navController = navController
                                )
                                BottomNavItem(
                                    label = "Analytics",
                                    icon = Icons.Default.Info,
                                    route = "analytics",
                                    currentRoute = currentRoute,
                                    navController = navController
                                )
                            }
                        }
                    }
                ) { innerPadding ->

                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        // --- AUTH ---
                        composable("login") {
                            LoginScreen(
                                onLoginSuccess = {
                                    navController.navigate("dashboard") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onNavigateToRegister = {
                                    navController.navigate("register")
                                }
                            )
                        }

                        composable("register") {
                            RegisterScreen(
                                onRegisterSuccess = {
                                    navController.navigate("login") {
                                        popUpTo("register") { inclusive = true }
                                    }
                                },
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("dashboard") {
                            DashboardScreen(
                                onLogout = {
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }                                     }
                                }
                            )
                        }

                        composable("devices") {
                            DeviceListScreen(
                                onDeviceSelected = { deviceId ->
                                    sessionManager.saveDeviceId(deviceId)
                                    navController.navigate("analytics") {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }

                        composable("analytics") {
                            val currentDeviceId = sessionManager.fetchDeviceId()
                            if (currentDeviceId != null) {
                                AnalyticsScreen(deviceId = currentDeviceId)
                            } else {
                                Text(
                                    text = "Select a device first",
                                    style = MaterialTheme.typography.headlineMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun RowScope.BottomNavItem(
        label: String,
        icon: ImageVector,
        route: String,
        currentRoute: String?,
        navController: androidx.navigation.NavController
    ) {
        NavigationBarItem(
            icon = { Icon(icon, contentDescription = label) },
            label = { Text(label) },
            selected = currentRoute == route,
            onClick = {
                if (currentRoute != route) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        )
    }
}