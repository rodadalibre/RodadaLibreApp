package com.rodrigocarreon.rodadalibre.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.rodrigocarreon.rodadalibre.R
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rodrigocarreon.rodadalibre.ui.screens.ChangePasswordScreen
import com.rodrigocarreon.rodadalibre.ui.screens.MapScreen
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodrigocarreon.rodadalibre.ui.screens.ProfileScreen
import com.rodrigocarreon.rodadalibre.ui.screens.SearchStationsScreen
import com.rodrigocarreon.rodadalibre.ui.viewmodel.PlacesViewModel
import com.rodrigocarreon.rodadalibre.ui.screens.ProfileSettingsScreen

val ic_map = R.drawable.ic_map
val ic_search = R.drawable.ic_search
val ic_account = R.drawable.ic_account

sealed class BottomNavItem(val route: String, val tittle:String, val icon: Int){
    object Map: BottomNavItem("map", "Mapa", ic_map)
    object Search: BottomNavItem("search", "Estaciones", ic_search)
    object Account: BottomNavItem("account", "Perfil", ic_account)
}

private val NavBarHeight = 68.dp
private val NavBarMargin = 16.dp
// Space the screens leave free at the bottom so the floating bar never covers their content
private val NavBarSpace = NavBarHeight + NavBarMargin * 2

@Composable
fun AppNavigation(viewModel: PlacesViewModel){
    val navController = rememberNavController()

    Scaffold { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                // Tells imePadding() below that this space is already taken
                .consumeWindowInsets(paddingValues)
                .fillMaxSize()
        ) {
            MapScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize(), bottomInset = NavBarSpace)

            NavHost(
                navController = navController,
                startDestination = BottomNavItem.Map.route,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) {
                composable(BottomNavItem.Map.route) {
                    Box(modifier = Modifier.fillMaxSize())
                }

                composable(BottomNavItem.Search.route) {
                    ScreenSurface {
                        SearchStationsScreen(
                            viewModel = viewModel,
                            onStationClick = {
                                navController.navigate(BottomNavItem.Map.route){
                                    popUpTo(BottomNavItem.Map.route) { saveState = true}
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }

                composable(BottomNavItem.Account.route) {
                    ScreenSurface {
                        ProfileScreen(
                            onNavigateToProfileSettings = {
                                navController.navigate("profile_settings_screen")
                            }
                        )
                    }
                }

                composable("profile_settings_screen"){
                    ScreenSurface {
                        ProfileSettingsScreen(
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                            onChangePasswordClick = {
                                navController.navigate("change_password_screen")
                            }
                        )
                    }
                }

                composable("change_password_screen") { entry ->
                    // Shares the settings screen's ViewModel so it shows "Contraseña actualizada" on return
                    val settingsEntry = remember(entry) { navController.getBackStackEntry("profile_settings_screen") }
                    ScreenSurface {
                        ChangePasswordScreen(
                            viewModel = hiltViewModel(settingsEntry),
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }

            }

            FloatingNavBar(
                navController = navController,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

/** Full-screen background for a screen over the map, leaving room for the floating nav bar. */
@Composable
private fun ScreenSurface(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = NavBarSpace)
                // The keyboard covers the nav bar space first, so imePadding() only adds the rest
                .consumeWindowInsets(PaddingValues(bottom = NavBarSpace))
        ) {
            content()
        }
    }
}

@Composable
private fun FloatingNavBar(navController: NavHostController, modifier: Modifier = Modifier) {
    val items = listOf(
        BottomNavItem.Map,
        BottomNavItem.Search,
        BottomNavItem.Account
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    // Follows the phone's light/dark mode
    val isDark = isSystemInDarkTheme()
    val barColor = if (isDark) Color(0xFF2D2D2D) else Color.White
    val itemColor = if (isDark) Color.White else Color(0xFF49454F)
    // The default primary is too dark to read on the dark bar; this is its Material 3 dark-mode pair
    val selectedColor = if (isDark) Color(0xFFD0BCFF) else colorScheme.primary

    Surface(
        modifier = modifier
            .padding(NavBarMargin)
            .fillMaxWidth()
            .height(NavBarHeight),
        shape = RoundedCornerShape(50),
        color = barColor,
        shadowElevation = 8.dp
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            contentColor = itemColor,
            // The Scaffold already keeps it above the system bar
            windowInsets = WindowInsets(0)
        ){
            items.forEach { item ->
                NavigationBarItem(
                    icon = { Icon(painter = painterResource(id = item.icon), contentDescription = item.tittle) },
                    label = {Text(item.tittle)},
                    selected = currentRoute == item.route,
                    onClick = {
                        navController.navigate(item.route){
                            navController.navigate(item.route){
                                navController.graph.startDestinationRoute?.let { route ->
                                    popUpTo(route) {saveState = true}
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = selectedColor,
                        unselectedIconColor = itemColor,
                        selectedTextColor = selectedColor,
                        unselectedTextColor = itemColor,
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    }
}
