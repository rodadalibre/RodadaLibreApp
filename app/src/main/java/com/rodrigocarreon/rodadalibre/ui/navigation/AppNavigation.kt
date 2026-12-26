package com.rodrigocarreon.rodadalibre.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.rodrigocarreon.rodadalibre.domain.model.Place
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
import com.google.android.gms.maps.model.LatLng
import com.rodrigocarreon.rodadalibre.ui.screens.ChangePasswordScreen
import com.rodrigocarreon.rodadalibre.ui.screens.CreatePlaceScreen
import com.rodrigocarreon.rodadalibre.ui.screens.MapScreen
import com.rodrigocarreon.rodadalibre.ui.screens.ModerationRequestScreen
import com.rodrigocarreon.rodadalibre.ui.screens.ModerationScreen
import com.rodrigocarreon.rodadalibre.ui.screens.MyContributionsScreen
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodrigocarreon.rodadalibre.ui.screens.ProfileScreen
import com.rodrigocarreon.rodadalibre.ui.screens.SearchStationsScreen
import com.rodrigocarreon.rodadalibre.ui.viewmodel.AuthState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.PlacesViewModel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ProfileViewModel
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
private val MainTabs = listOf(BottomNavItem.Map, BottomNavItem.Search, BottomNavItem.Account)
// Space the screens leave free at the bottom so the floating bar never covers their content
private val NavBarSpace = NavBarHeight + NavBarMargin * 2

@Composable
fun AppNavigation(viewModel: PlacesViewModel){
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    // The island is only for the three main tabs; sub screens (settings, password) hide it
    // The map's place sheet covers the nav bar, so hide the bar while a place is open
    val selectedPlace = remember { mutableStateOf<Place?>(null) }
    val onMap = currentRoute == null || currentRoute == BottomNavItem.Map.route
    // Who is logged in: the edit button is for the place's creator, admins and moderators
    val session: ProfileViewModel = hiltViewModel()
    val authState by session.authState.collectAsState()
    val hasSelectedPlace = selectedPlace.value != null
    // Checked when a place opens, so a login or logout in the account tab is seen
    LaunchedEffect(hasSelectedPlace) {
        if (hasSelectedPlace) session.checkSession()
    }
    val showNavBar = (currentRoute == null || MainTabs.any { it.route == currentRoute }) && !(onMap && selectedPlace.value != null)

    Scaffold { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                // Tells imePadding() below that this space is already taken
                .consumeWindowInsets(paddingValues)
                .fillMaxSize()
        ) {
            MapScreen(
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize(),
                bottomInset = NavBarSpace,
                selectedPlaceState = selectedPlace,
                onAddPlace = {
                    navController.navigate("create_place_screen/${it.latitude}/${it.longitude}") { launchSingleTop = true }
                },
                onEditPlace = {
                    navController.navigate("edit_place_screen/$it") { launchSingleTop = true }
                },
                canEdit = { place ->
                    val user = (authState as? AuthState.Authenticated)?.user
                    user != null && (user.role == "admin" || user.role == "moderator" || place.userId == user.id)
                }
            )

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
                            },
                            onNavigateToContributions = {
                                navController.navigate("my_contributions_screen")
                            },
                            onNavigateToModeration = {
                                navController.navigate("moderation_screen")
                            }
                        )
                    }
                }

                composable("create_place_screen/{lat}/{lng}") { entry ->
                    ScreenSurface(reserveNavBar = false) {
                        CreatePlaceScreen(
                            startLocation = LatLng(
                                entry.arguments!!.getString("lat")!!.toDouble(),
                                entry.arguments!!.getString("lng")!!.toDouble()
                            ),
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                            onFinished = { published ->
                                navController.popBackStack()
                                // From my contributions, the new one in the list says it; the message is for the map
                                if (navController.currentDestination?.route != "my_contributions_screen") {
                                    viewModel.notifyPlaceSent(published)
                                }
                                if (published) viewModel.loadPlaces()
                            }
                        )
                    }
                }

                composable("edit_place_screen/{id}") { entry ->
                    ScreenSurface(reserveNavBar = false) {
                        CreatePlaceScreen(
                            startLocation = null,
                            placeId = entry.arguments!!.getString("id")!!.toInt(),
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                            onFinished = { published ->
                                navController.popBackStack()
                                viewModel.notifyPlaceSent(published, edited = true)
                                if (published) {
                                    // Its sheet would keep showing the place as it was
                                    selectedPlace.value = null
                                    viewModel.loadPlaces()
                                }
                            }
                        )
                    }
                }

                composable("my_contributions_screen") {
                    ScreenSurface(reserveNavBar = false) {
                        val context = LocalContext.current
                        MyContributionsScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onAddPlace = {
                                val start = viewModel.newPlaceStart()
                                if (!viewModel.isInternetAvailable() || start == null) {
                                    // No map pill on this screen
                                    Toast.makeText(context, "Conéctate a internet para agregar un lugar.", Toast.LENGTH_LONG).show()
                                } else {
                                    navController.navigate("create_place_screen/${start.latitude}/${start.longitude}") { launchSingleTop = true }
                                }
                            }
                        )
                    }
                }

                composable("profile_settings_screen"){
                    ScreenSurface(reserveNavBar = false) {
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

                composable("moderation_screen") {
                    ScreenSurface(reserveNavBar = false) {
                        ModerationScreen(
                            viewModel = hiltViewModel(),
                            onNavigateBack = { navController.popBackStack() },
                            onOpenRequest = { navController.navigate("moderation_request_screen/$it") { launchSingleTop = true } }
                        )
                    }
                }

                composable("moderation_request_screen/{id}") { entry ->
                    // Shares the list's ViewModel, which already has the request and reloads after a review
                    val listEntry = remember(entry) { navController.getBackStackEntry("moderation_screen") }
                    ScreenSurface(reserveNavBar = false) {
                        ModerationRequestScreen(
                            requestId = entry.arguments!!.getString("id")!!.toInt(),
                            viewModel = hiltViewModel(listEntry),
                            onNavigateBack = { navController.popBackStack() },
                            onReviewed = { approved ->
                                navController.popBackStack()
                                if (approved) viewModel.loadPlaces()
                            }
                        )
                    }
                }

                composable("change_password_screen") { entry ->
                    // Shares the settings screen's ViewModel so it shows "Contraseña actualizada" on return
                    val settingsEntry = remember(entry) { navController.getBackStackEntry("profile_settings_screen") }
                    ScreenSurface(reserveNavBar = false) {
                        ChangePasswordScreen(
                            viewModel = hiltViewModel(settingsEntry),
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }

            }

            if (showNavBar) {
                FloatingNavBar(
                    navController = navController,
                    currentRoute = currentRoute,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

/** Full-screen background for a screen over the map; main tabs leave room for the floating nav bar. */
@Composable
private fun ScreenSurface(reserveNavBar: Boolean = true, content: @Composable () -> Unit) {
    val bottomSpace = if (reserveNavBar) NavBarSpace else 0.dp
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = bottomSpace)
                // The keyboard covers the nav bar space first, so imePadding() only adds the rest
                .consumeWindowInsets(PaddingValues(bottom = bottomSpace))
        ) {
            content()
        }
    }
}

@Composable
private fun FloatingNavBar(navController: NavHostController, currentRoute: String?, modifier: Modifier = Modifier) {
    // Light only, like the rest of the app (there is no dark theme yet)
    val itemColor = Color(0xFF49454F)
    val selectedColor = colorScheme.primary
    // Tinted pill behind the selected tab so it stands out more
    val indicatorColor = colorScheme.primary.copy(alpha = 0.12f)

    Surface(
        modifier = modifier
            .padding(NavBarMargin)
            .fillMaxWidth()
            .height(NavBarHeight),
        shape = RoundedCornerShape(50),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            contentColor = itemColor,
            // The Scaffold already keeps it above the system bar
            windowInsets = WindowInsets(0)
        ){
            MainTabs.forEach { item ->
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
                        indicatorColor = indicatorColor
                    )
                )
            }
        }
    }
}
