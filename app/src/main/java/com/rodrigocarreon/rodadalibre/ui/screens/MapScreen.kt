package com.rodrigocarreon.rodadalibre.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.location.Location
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.ui.graphics.toArgb
import com.google.android.gms.maps.model.BitmapDescriptor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.domain.model.Place
import com.rodrigocarreon.rodadalibre.ui.viewmodel.PlacesViewModel
import kotlinx.coroutines.launch

import com.rodrigocarreon.rodadalibre.ui.components.icon_bikestation
import com.rodrigocarreon.rodadalibre.ui.components.icon_workshop
import com.rodrigocarreon.rodadalibre.ui.components.icon_store
import com.rodrigocarreon.rodadalibre.ui.components.icon_wc
import com.rodrigocarreon.rodadalibre.ui.components.icon_myLocation

import com.rodrigocarreon.rodadalibre.core.pinBitmapDescriptor
import com.rodrigocarreon.rodadalibre.ui.components.CategoryFilterMenu
import com.rodrigocarreon.rodadalibre.ui.components.ConnectionPill
import com.rodrigocarreon.rodadalibre.ui.components.PlaceCard
import com.rodrigocarreon.rodadalibre.ui.components.icon_map
import com.rodrigocarreon.rodadalibre.ui.components.StatusPill
import kotlinx.coroutines.delay

@Composable
fun MapScreen(
    viewModel: PlacesViewModel,
    modifier: Modifier = Modifier,
    // Room kept clear at the bottom for the floating nav bar drawn over the map
    bottomInset: Dp = 0.dp,
    // Owned by the caller so it can hide the nav bar in the same frame the sheet opens or closes
    selectedPlaceState: MutableState<Place?> = remember { mutableStateOf(null) },
    // Receives the center of the map
    onAddPlace: (LatLng) -> Unit = {},
    // Receives the place's id
    onEditPlace: (Int) -> Unit = {},
    canEdit: (Place) -> Boolean = { false }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope() // Camera animation

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    val places by viewModel.fileredPlaces.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()

    var selectedPlace by selectedPlaceState
    var userLatLng by remember { mutableStateOf<LatLng?>(null) }

    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingArea by viewModel.isLoadingArea.collectAsState()
    val showNoAreaPlaces by viewModel.showNoAreaPlaces.collectAsState()
    val networkMessage by viewModel.networkMessage.collectAsState()

    // Default Aguascalientes coordinates
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(21.8818, -102.2915), 13f)
    }

    val focusedPlace by viewModel.focusedPlace.collectAsState()

    var hasLocationPermission by remember { mutableStateOf(false) }

    @SuppressLint("MissingPermission")
    fun centerCameraOnUser(animate: Boolean = false) {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val ubication = LatLng(location.latitude, location.longitude)
                userLatLng = ubication
                val zoomLevel = 14.5f

                coroutineScope.launch {
                    if(animate){
                        cameraPositionState.animate(
                            update = CameraUpdateFactory.newLatLngZoom(ubication, zoomLevel),
                            durationMs = 600
                        )
                    }else{
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(ubication, zoomLevel)
                    }
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (hasLocationPermission) {
                centerCameraOnUser(animate = false)
                // First sync ran with the default location; refresh with the real one
                viewModel.loadPlaces()
            }
        }
    )

    LaunchedEffect(focusedPlace) {
        focusedPlace?.let { place ->
            coroutineScope.launch {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(
                        LatLng(place.latitude, place.longitude),
                        16f
                    ),
                    durationMs = 600
                )

                selectedPlace = place

                viewModel.clearFocusPlace()
            }
        }
    }

    LaunchedEffect(Unit) {
        val fineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (fineLocation || coarseLocation) {
            hasLocationPermission = true
            centerCameraOnUser(animate = false)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            val position = cameraPositionState.position
            viewModel.onCameraIdle(
                position.target.latitude,
                position.target.longitude,
                position.zoom,
                cameraPositionState.projection?.visibleRegion?.latLngBounds
            )
        }
    }

    LaunchedEffect(networkMessage) {
        if (networkMessage != null) {
            delay(MESSAGE_PILL_MILLIS)
            viewModel.clearNetworkMessage()
        }
    }

    // shortcut: re-checked only when places or the network message change, not on every connectivity change; upgrade to a ConnectivityManager callback flow if it lags
    val isOnline = remember(places, networkMessage) { viewModel.isInternetAvailable() }
    val pinColor = MaterialTheme.colorScheme.primary.toArgb()
    // One bitmap per place type instead of one per marker on every recomposition
    val pinIcons = remember(pinColor) { mutableMapOf<Int, BitmapDescriptor?>() }

    Column(modifier = modifier.fillMaxSize()) {
        MapHeader(isOnline = isOnline)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                // Keeps the Google logo above the floating nav bar
                contentPadding = PaddingValues(bottom = bottomInset),
                properties = MapProperties(
                    isMyLocationEnabled = hasLocationPermission,
                    mapStyleOptions = MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style)
                ),
                uiSettings = MapUiSettings(
                    compassEnabled = false,
                    indoorLevelPickerEnabled = false,
                    mapToolbarEnabled = false,
                    myLocationButtonEnabled = false,
                    zoomControlsEnabled = false
                ),
                onMapClick = { selectedPlace = null }
            ) {
                places.forEach { place ->
                    val iconResId = when(place.type) {
                        PlaceType.STATION -> icon_bikestation
                        PlaceType.WORKSHOP -> icon_workshop
                        PlaceType.STORE -> icon_store
                        PlaceType.RESTROOM -> icon_wc
                        else -> icon_map
                    }

                    Marker(
                        state = MarkerState(position = LatLng(place.latitude, place.longitude)),
                        title = place.name,
                        snippet = place.description,
                        icon = pinIcons.getOrPut(iconResId) { pinBitmapDescriptor(context, iconResId, pinColor) },
                        onClick = {
                            selectedPlace = place
                            true
                        }
                    )
                }
            }

            Box(modifier = Modifier.align(Alignment.TopCenter)) {
                CategoryFilterMenu(
                    selectedCategory = selectedCategory,
                    onCategorySelected = {
                        viewModel.selectedCategory(it)
                    }
                )
            }

            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            // Non-blocking: the user can keep moving the map while the browsed city loads
            val pillModifier = Modifier.align(Alignment.TopCenter).padding(top = 70.dp, start = 16.dp, end = 16.dp)
            if (isLoadingArea) {
                StatusPill("Cargando puntos de esta zona…", showSpinner = true, modifier = pillModifier)
            } else if (networkMessage != null) {
                val message = networkMessage!!
                StatusPill(
                    title = message.title,
                    description = message.description,
                    iconRes = when {
                        message.isOffline -> R.drawable.ic_wifi_off
                        message.isSuccess -> R.drawable.ic_check
                        else -> R.drawable.ic_warning
                    },
                    iconTint = if (message.isSuccess) Color(0xFF2E9E5B) else Color(0xFFF9A825),
                    modifier = pillModifier
                )
            } else if (showNoAreaPlaces) {
                StatusPill("No hay puntos disponibles en esta zona", iconRes = R.drawable.ic_warning, modifier = pillModifier)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                if (hasLocationPermission) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        MapRoundButton(iconRes = icon_myLocation, description = "Mi ubicación") {
                            centerCameraOnUser(animate = true)
                        }
                    }
                }

                Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    MapRoundButton(iconRes = R.drawable.ic_add, description = "Agregar lugar") {
                        if (viewModel.isInternetAvailable()) {
                            onAddPlace(cameraPositionState.position.target)
                        } else {
                            viewModel.notifyOfflineAddPlace()
                        }
                    }
                }

                AnimatedVisibility(
                    visible = selectedPlace != null,
                    enter = slideInVertically(tween(CARD_IN_MILLIS)) { it } + fadeIn(tween(CARD_IN_MILLIS)),
                    // Closing is instant on purpose
                    exit = ExitTransition.None
                ) {
                    val place = selectedPlace ?: return@AnimatedVisibility
                    val distanceKm = userLatLng?.let { user ->
                        val result = FloatArray(1)
                        Location.distanceBetween(user.latitude, user.longitude, place.latitude, place.longitude, result)
                        result[0] / 1000f
                    }
                    PlaceCard(
                        place = place,
                        isOnline = isOnline,
                        distanceKm = distanceKm,
                        onDismiss = { selectedPlace = null },
                        onSuggestChanges = if (canEdit(place)) ({ onEditPlace(place.id) }) else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Without a sheet, keep the buttons above the floating nav island
                if (selectedPlace == null) {
                    Spacer(modifier = Modifier.height(bottomInset))
                }
            }
        }
    }
}

@Composable
private fun MapHeader(isOnline: Boolean) {
    Surface(color = Color.White) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Rodada Libre",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            ConnectionPill(isOnline = isOnline)
        }
    }
}

@Composable
private fun MapRoundButton(iconRes: Int, description: String, onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        containerColor = Color.White,
        contentColor = MaterialTheme.colorScheme.onSurface,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
    ) {
        Icon(painter = painterResource(id = iconRes), contentDescription = description, modifier = Modifier.size(22.dp))
    }
}

private const val MESSAGE_PILL_MILLIS = 4_000L
private const val CARD_IN_MILLIS = 80
