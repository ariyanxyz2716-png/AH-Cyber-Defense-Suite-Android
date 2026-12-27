package com.ahcyberdefense.suite.ui.navigation

import com.ahcyberdefense.suite.ui.i18n.tr
import com.ahcyberdefense.suite.ui.i18n.LanguageButton
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ahcyberdefense.suite.ui.screens.AboutScreen
import com.ahcyberdefense.suite.ui.screens.AiAnalystScreen
import com.ahcyberdefense.suite.ui.screens.ApkAnalyzerScreen
import com.ahcyberdefense.suite.ui.screens.AuthorizeScreen
import com.ahcyberdefense.suite.ui.screens.DashboardScreen
import com.ahcyberdefense.suite.ui.screens.ScanHistoryScreen
import com.ahcyberdefense.suite.ui.screens.SettingsScreen
import com.ahcyberdefense.suite.ui.screens.SourceCodeAnalyzerScreen
import com.ahcyberdefense.suite.ui.screens.WebsiteSecurityScreen
import com.ahcyberdefense.suite.ui.theme.CyberColors
import com.ahcyberdefense.suite.ui.viewmodel.SuiteViewModel

data class NavDestination(val route: String, val label: String, val icon: ImageVector)

private val bottomDestinations = listOf(
    NavDestination("dashboard", "Home", Icons.Default.Dashboard),
    NavDestination("website", "Web", Icons.Default.Language),
    NavDestination("apk", "APK", Icons.Default.Android),
    NavDestination("source", "Code", Icons.Default.Code),
    NavDestination("history", "History", Icons.Default.History)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AHCyberDefenseNavHost(viewModel: SuiteViewModel) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route ?: "dashboard"

    Scaffold(
        containerColor = CyberColors.ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text("AH Suite", maxLines = 1) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberColors.SurfaceDark,
                    titleContentColor = CyberColors.TextPrimary
                ),
                actions = {
                    LanguageButton()
                    IconButton(onClick = { navController.navigate("ai") { launchSingleTop = true } }) {
                        Icon(Icons.Default.Psychology, contentDescription = tr("AI Analyst"), tint = CyberColors.CyberBlue)
                    }
                    IconButton(onClick = { navController.navigate("settings") { launchSingleTop = true } }) {
                        Icon(Icons.Default.Settings, contentDescription = tr("Settings"), tint = CyberColors.TextPrimary)
                    }
                    IconButton(onClick = { navController.navigate("about") { launchSingleTop = true } }) {
                        Icon(Icons.Default.Info, contentDescription = tr("About"), tint = CyberColors.TextSecondary)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CyberColors.SurfaceDark) {
                bottomDestinations.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = tr(dest.label)) },
                        label = { Text(tr(dest.label)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("dashboard") {
                DashboardScreen(viewModel = viewModel) { route ->
                    navController.navigate(route) { launchSingleTop = true }
                }
            }
            composable("website") { WebsiteSecurityScreen(viewModel) }
            composable("apk") { ApkAnalyzerScreen(viewModel) }
            composable("source") { SourceCodeAnalyzerScreen(viewModel) }
            composable("history") {
                ScanHistoryScreen(viewModel) {
                    navController.navigate("ai") { launchSingleTop = true }
                }
            }
            composable("ai") { AiAnalystScreen(viewModel) }
            composable("settings") { SettingsScreen(viewModel) }
            composable("about") { AboutScreen() }
            composable("modules") {
                ModuleHubScreen(viewModel = viewModel) { route ->
                    navController.navigate(route) { launchSingleTop = true }
                }
            }
            composable("authorize") {
                AuthorizeScreen(viewModel = viewModel) {
                    navController.popBackStack()
                }
            }
        }
    }
}
