package com.rodrigocarreon.rodadalibre.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.domain.model.Place
import com.rodrigocarreon.rodadalibre.ui.components.ConnectionPill
import com.rodrigocarreon.rodadalibre.ui.viewmodel.PlacesViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchStationsScreen(
    viewModel: PlacesViewModel,
    onStationClick: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val places by viewModel.placesList.collectAsState()

    val context = LocalContext.current
    val fusedLocationClient = remember{ LocationServices.getFusedLocationProviderClient(context) }
    var userLat by rememberSaveable{ mutableStateOf<Double?>(null) }
    var userLon by rememberSaveable{ mutableStateOf<Double?>(null) }

    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            @SuppressLint("MissingPermission")
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    userLat = location.latitude
                    userLon = location.longitude
                }
            }
        }
    }

    var sortByName by rememberSaveable { mutableStateOf(false) }
    val totalStations = remember(places) { places.count { it.type == PlaceType.STATION } }
    // shortcut: re-checked only when the places change, not on every connectivity change; upgrade to a ConnectivityManager callback flow if it lags
    val isOnline = remember(places) { viewModel.isInternetAvailable() }

    val filteredStations = remember(searchQuery, places, userLat, userLon, sortByName) {
        val filtered = places.filter { place ->
            place.type == PlaceType.STATION &&
                    place.name.contains(searchQuery, ignoreCase = true)
        }
        val withDistance = if (userLat != null && userLon != null) {
            filtered.map { place ->
                val results = FloatArray(1)
                Location.distanceBetween(userLat!!, userLon!!, place.latitude, place.longitude, results)
                Pair<Place, Float?>(place, results[0])
            }
        } else {
            filtered.map { Pair<Place, Float?>(it, null) }
        }
        if (sortByName) withDistance.sortedBy { it.first.name.lowercase() }
        else withDistance.sortedBy { it.second ?: Float.MAX_VALUE }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Estaciones",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                ConnectionPill(isOnline = isOnline)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Buscar estación...") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_search),
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF1F1F4),
                        unfocusedContainerColor = Color(0xFFF1F1F4),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                SortMenuButton(sortByName = sortByName, onSortByNameChange = { sortByName = it })
            }
        }

        if (filteredStations.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No se ha encontrado ningun resultado",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredStations, key = { it.first.id }) { (station, distance) ->
                    StationItemCard(
                        station = station,
                        distanceInMeters = distance,
                        onClick = {
                            viewModel.selectedCategory("all")
                            viewModel.focusOnPlace(station)
                            onStationClick()
                        }
                    )
                }
            }
        }

        // Offline only: tells the user the list still works without a connection
        if (!isOnline) {
            Surface(color = Color(0xFFF6F6F8), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (totalStations == 1) "1 estación descargada · Disponible sin red"
                    else "$totalStations estaciones descargadas · Disponibles sin red",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF5F5F66),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
        }
    }
}

/** Button next to the search field that opens the sort options. */
@Composable
private fun SortMenuButton(sortByName: Boolean, onSortByNameChange: (Boolean) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(id = R.drawable.ic_tune),
                contentDescription = "Ordenar estaciones"
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(12.dp),
            containerColor = Color.White
        ) {
            listOf(false to "Más cercanas", true to "Nombre (A-Z)").forEach { (byName, label) ->
                val isSelected = sortByName == byName
                DropdownMenuItem(
                    text = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                    onClick = {
                        onSortByNameChange(byName)
                        expanded = false
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check),
                                contentDescription = "Seleccionado",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
fun StationItemCard(
    station: Place,
    distanceInMeters: Float?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                modifier = Modifier.size(64.dp)
            ) {
                // Decorative: every row is a station
                Icon(
                    painter = painterResource(id = R.drawable.ic_bikestation),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = station.name,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (distanceInMeters != null) {
                        Text(
                            text = formatDistance(distanceInMeters),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
                Text(
                    text = station.description ?: "Sin descripción",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                station.capacity?.let { capacity ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFF1F1F4),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = "Capacidad: $capacity",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

fun formatDistance(meters: Float): String{
    return if (meters<1000){
        "${meters.toInt()} m"
    }else{
        String.format(Locale.getDefault(), "%.1f km", meters / 1000f)
    }
}
