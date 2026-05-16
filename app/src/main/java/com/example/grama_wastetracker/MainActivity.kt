package com.example.grama_wastetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.grama_wastetracker.ui.theme.GramaWasteTrackerTheme
import com.google.firebase.auth.FirebaseAuth

sealed class Screen(val route: String, val labelId: Int = 0, val icon: (@Composable () -> Unit)? = null) {
    object LoginSignup : Screen("login_signup")
    object Map : Screen("map", R.string.nav_map, { Icon(Icons.Default.LocationOn, null) })
    object Report : Screen("report", R.string.nav_report, { Icon(Icons.Default.Delete, null) })
    object History : Screen("history", R.string.nav_history, { Icon(Icons.AutoMirrored.Filled.List, null) })
    object Leaderboard : Screen("leaderboard", R.string.nav_leaderboard, { Icon(Icons.Default.Star, null) })
    object Guide : Screen("guide", R.string.nav_guide, { Icon(Icons.Default.Info, null) })
    object Profile : Screen("profile", R.string.nav_profile, { Icon(Icons.Default.Person, null) })
    object ArrivalAlert : Screen("arrival_alert")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GramaWasteTrackerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RootNavigation()
                }
            }
        }
    }
}

@Composable
fun RootNavigation() {
    val navController = rememberNavController()
    val auth = FirebaseAuth.getInstance()
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { fbAuth ->
            currentUser = fbAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    
    NavHost(
        navController = navController, 
        startDestination = if (currentUser != null) "main_flow" else Screen.LoginSignup.route
    ) {
        composable(Screen.LoginSignup.route) {
            LoginSignupScreen(onAuthSuccess = {
                navController.navigate("main_flow") {
                    popUpTo(Screen.LoginSignup.route) { inclusive = true }
                }
            })
        }
        composable("main_flow") {
            MainScreen(
                onShowArrivalAlert = {
                    navController.navigate(Screen.ArrivalAlert.route)
                },
                onLogout = {
                    navController.navigate(Screen.LoginSignup.route) {
                        popUpTo("main_flow") { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.ArrivalAlert.route) {
            ArrivalAlertScreen(onDismiss = {
                navController.popBackStack()
            })
        }
    }
}

@Composable
fun MainScreen(onShowArrivalAlert: () -> Unit, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val items = listOf(Screen.Map, Screen.Report, Screen.History, Screen.Leaderboard, Screen.Profile)

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = screen.icon ?: {},
                        label = { Text(stringResource(screen.labelId)) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController,
            startDestination = Screen.Map.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Map.route) { LiveMapScreen(onAlertClick = onShowArrivalAlert) }
            composable(Screen.Report.route) { ReportBlackspotScreen() }
            composable(Screen.History.route) { ReportsHistoryScreen() }
            composable(Screen.Leaderboard.route) { LeaderboardScreen() }
            composable(Screen.Guide.route) { WasteGuideScreen() }
            composable(Screen.Profile.route) { ProfileScreen(onLogout = onLogout) }
        }
    }
}
