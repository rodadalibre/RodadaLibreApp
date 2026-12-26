package com.rodrigocarreon.rodadalibre.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceResult
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.domain.model.PlaceForm
import com.rodrigocarreon.rodadalibre.domain.model.hasCapacity
import com.rodrigocarreon.rodadalibre.domain.model.hasCost
import com.rodrigocarreon.rodadalibre.domain.model.hasSchedule
import com.rodrigocarreon.rodadalibre.domain.model.to12Hour
import com.rodrigocarreon.rodadalibre.ui.components.CategoryFilterMenu
import com.rodrigocarreon.rodadalibre.ui.components.typeLabel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.AuthState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.CreatePlaceState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.CreatePlaceViewModel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.CurrentLocationState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.LoadPlaceState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ProfileViewModel
import java.io.IOException

// Backend limits
private const val MAX_NAME_LENGTH = 100
private const val MAX_PHOTOS = 5

private val CostInput = Regex("""\d{0,6}([.,]\d{0,2})?""")

/**
 * Proposes a new place, or changes to [placeId]: log in if needed, then one form with the details
 * and the location, adjusted on its own map. When editing, the form starts with what the place has now.
 */
@Composable
fun CreatePlaceScreen(
    startLocation: LatLng?,
    onNavigateBack: () -> Unit,
    // published: the place is already visible, with no review
    onFinished: (published: Boolean) -> Unit,
    placeId: Int? = null,
    viewModel: CreatePlaceViewModel = hiltViewModel(),
    sessionViewModel: ProfileViewModel = hiltViewModel()
) {
    val authState by sessionViewModel.authState.collectAsState()
    val state by viewModel.state.collectAsState()
    val result = (state as? CreatePlaceState.Finished)?.result
    val isSent = result == CreatePlaceResult.PUBLISHED || result == CreatePlaceResult.PENDING
    val locationState by viewModel.locationState.collectAsState()
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.findCurrentLocation() }

    // Kept here, above the login, so an expired session doesn't lose what the user typed
    var form by rememberSaveable {
        mutableStateOf(PlaceForm(latitude = startLocation?.latitude, longitude = startLocation?.longitude))
    }
    // Saved so turning the phone doesn't load the place again over what the user changed
    var isFormReady by rememberSaveable { mutableStateOf(placeId == null) }
    val loadState by viewModel.loadState.collectAsState()
    val isEditing = placeId != null
    val role = (authState as? AuthState.Authenticated)?.user?.role
    // Their changes are applied with no review
    val isModerator = role == "admin" || role == "moderator"
    // Only an admin or moderator can change the type of a place that exists
    val canChangeType = !isEditing || isModerator
    var isChoosingLocation by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (authState is AuthState.Loading) sessionViewModel.checkSession()
        if (!isFormReady) viewModel.loadPlace(placeId!!)
    }
    LaunchedEffect(loadState) {
        (loadState as? LoadPlaceState.Loaded)?.takeIf { !isFormReady }?.let {
            form = it.form
            isFormReady = true
        }
    }
    LaunchedEffect(locationState) {
        (locationState as? CurrentLocationState.Found)?.let {
            form = form.copy(latitude = it.latitude, longitude = it.longitude)
            viewModel.clearLocationState()
        }
    }
    LaunchedEffect(result) {
        // Shows the login
        if (result == CreatePlaceResult.SESSION_EXPIRED) sessionViewModel.checkSession()
        if (isSent) onFinished(result == CreatePlaceResult.PUBLISHED)
    }

    val showLocationStep = authState is AuthState.Authenticated && isChoosingLocation
    BackHandler(enabled = showLocationStep) { isChoosingLocation = false }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F8))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (showLocationStep) isChoosingLocation = false else onNavigateBack() }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = "Regresar"
                )
            }
            Text(
                text = when {
                    !isEditing -> "Agregar lugar"
                    isModerator -> "Editar lugar"
                    else -> "Sugerir cambios"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when {
                authState is AuthState.Loading -> CircularProgressIndicator()

                authState is AuthState.Unauthenticated ->
                    AuthScreen(onAuthenticated = { sessionViewModel.checkSession() })

                !isFormReady -> if (loadState is LoadPlaceState.Error) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(text = "No se pudo cargar el lugar. Revisa tu conexión.")
                        Button(onClick = { viewModel.loadPlace(placeId!!) }) { Text(text = "Reintentar") }
                    }
                } else {
                    CircularProgressIndicator()
                }

                isChoosingLocation -> LocationStep(
                    start = LatLng(form.latitude!!, form.longitude!!),
                    onConfirm = {
                        form = form.copy(latitude = it.latitude, longitude = it.longitude)
                        isChoosingLocation = false
                    }
                )

                else -> DetailsStep(
                    form = form,
                    onFormChange = { form = it },
                    locationState = locationState,
                    onUseCurrentLocation = {
                        if (viewModel.hasLocationPermission()) {
                            viewModel.findCurrentLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onAdjustLocation = {
                        viewModel.clearLocationState()
                        isChoosingLocation = true
                    },
                    // Stays busy until the screen closes, so it can't be sent twice
                    isSending = state is CreatePlaceState.Sending || isSent,
                    error = when (result) {
                        CreatePlaceResult.SESSION_EXPIRED -> "Tu sesión había expirado. Vuelve a enviarlo."
                        CreatePlaceResult.FORBIDDEN -> "Solo puedes editar los lugares que agregaste."
                        CreatePlaceResult.PHOTO_ERROR -> "No se pudieron subir las fotos. Inténtalo de nuevo o quítalas."
                        CreatePlaceResult.ERROR -> if (isEditing) {
                            "No se pudieron enviar los cambios. Revisa tu conexión e inténtalo de nuevo."
                        } else {
                            "No se pudo enviar el lugar. Revisa tu conexión e inténtalo de nuevo."
                        }
                        else -> null
                    },
                    newPhotoUri = viewModel::newPhotoUri,
                    canChangeType = canChangeType,
                    submitLabel = when {
                        !isEditing -> "Enviar"
                        isModerator -> "Guardar cambios"
                        else -> "Enviar sugerencia"
                    },
                    onSubmit = { viewModel.submit(form, placeId) }
                )
            }
        }
    }
}

/** The pin stays at the center and the user moves the map under it. */
@Composable
private fun LocationStep(start: LatLng, onConfirm: (LatLng) -> Unit) {
    val context = LocalContext.current
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(start, 17f)
    }
    val hasLocationPermission = remember {
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }
    val properties = remember {
        MapProperties(
            isMyLocationEnabled = hasLocationPermission,
            mapStyleOptions = MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style)
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = properties,
                uiSettings = MapUiSettings(
                    compassEnabled = false,
                    indoorLevelPickerEnabled = false,
                    mapToolbarEnabled = false,
                    zoomControlsEnabled = false
                )
            )
            CenterPin()
        }
        Surface(color = Color.White) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Mueve el mapa hasta que el pin quede sobre el lugar",
                    style = MaterialTheme.typography.bodyLarge
                )
                Button(
                    onClick = { onConfirm(cameraPositionState.position.target) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "Confirmar ubicación", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Still map with the chosen point. It doesn't pan, because that would fight with scrolling the form. */
@Composable
private fun LocationField(
    location: LatLng,
    state: CurrentLocationState,
    onUseCurrentLocation: () -> Unit,
    onOpenMap: () -> Unit
) {
    val context = LocalContext.current
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(location, 16f)
    }
    val properties = remember {
        MapProperties(mapStyleOptions = MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style))
    }
    LaunchedEffect(location) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(location, 16f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(12.dp))
                    // One button for screen readers, instead of the map's own content
                    .clearAndSetSemantics {
                        contentDescription = "Abrir el mapa para ajustar la ubicación exacta"
                        role = Role.Button
                        onClick { onOpenMap(); true }
                    },
                contentAlignment = Alignment.Center
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = properties,
                    uiSettings = MapUiSettings(
                        compassEnabled = false,
                        indoorLevelPickerEnabled = false,
                        mapToolbarEnabled = false,
                        myLocationButtonEnabled = false,
                        zoomControlsEnabled = false
                    )
                )
                CenterPin()
                // On top of the map, so it never gets the gestures
                Box(modifier = Modifier.matchParentSize().clickable(onClick = onOpenMap))
            }
            Text(
                text = "Toca el mapa para abrirlo y ajustar la ubicación exacta",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onUseCurrentLocation,
                enabled = state !is CurrentLocationState.Locating,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (state is CurrentLocationState.Locating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_mylocation),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state is CurrentLocationState.Locating) "Buscando tu ubicación…" else "Usar ubicación actual",
                    fontWeight = FontWeight.Bold
                )
            }
            val error = when (state) {
                CurrentLocationState.NoPermission -> "Permite el acceso a tu ubicación en los ajustes o elige el punto en el mapa."
                CurrentLocationState.NotFound -> "No se pudo obtener tu ubicación. Activa el GPS o elige el punto en el mapa."
                else -> null
            }
            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
}

/** Pin whose tip, not its middle, is on the center of the map. */
@Composable
private fun CenterPin() {
    Icon(
        painter = painterResource(id = R.drawable.ic_place),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.offset(y = (-20).dp).size(48.dp)
    )
}

@Composable
private fun DetailsStep(
    form: PlaceForm,
    onFormChange: (PlaceForm) -> Unit,
    locationState: CurrentLocationState,
    onUseCurrentLocation: () -> Unit,
    onAdjustLocation: () -> Unit,
    isSending: Boolean,
    error: String?,
    newPhotoUri: () -> Uri,
    submitLabel: String,
    canChangeType: Boolean,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = "Categoría",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (canChangeType) {
                CategoryFilterMenu(
                    selectedCategory = form.type.name,
                    onCategorySelected = { onFormChange(form.copy(type = PlaceType.valueOf(it))) },
                    showAll = false,
                    verticalPadding = 4.dp
                )
            } else {
                Text(
                    text = "${typeLabel(form.type)} · Solo un moderador puede cambiarla",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        LocationField(
            location = LatLng(form.latitude!!, form.longitude!!),
            state = locationState,
            onUseCurrentLocation = onUseCurrentLocation,
            onOpenMap = onAdjustLocation
        )

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledField(
                    label = "Nombre",
                    value = form.name,
                    onValueChange = { onFormChange(form.copy(name = it.take(MAX_NAME_LENGTH))) }
                )
                LabeledField(
                    label = "Descripción (opcional)",
                    value = form.description,
                    onValueChange = { onFormChange(form.copy(description = it)) },
                    placeholder = "Referencias para encontrarlo",
                    singleLine = false
                )
                if (form.type.hasSchedule) {
                    ScheduleField(form = form, onFormChange = onFormChange)
                }
                if (form.type.hasCapacity) {
                    LabeledField(
                        label = "Capacidad de bicicletas (opcional)",
                        value = form.capacity,
                        onValueChange = { value ->
                            onFormChange(form.copy(capacity = value.filter { it in '0'..'9' }.take(4)))
                        },
                        keyboardType = KeyboardType.Number
                    )
                }
                if (form.type.hasCost) {
                    LabeledField(
                        label = "Costo en pesos (opcional)",
                        value = form.cost,
                        onValueChange = { if (CostInput.matches(it)) onFormChange(form.copy(cost = it)) },
                        keyboardType = KeyboardType.Decimal
                    )
                }
            }
        }

        PhotosField(
            photos = form.photos,
            onPhotosChange = { onFormChange(form.copy(photos = it)) },
            newPhotoUri = newPhotoUri
        )

        if (error != null && !isSending) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        Button(
            onClick = onSubmit,
            enabled = form.toRequest() != null && !isSending,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(52.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(text = submitLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ScheduleField(form: PlaceForm, onFormChange: (PlaceForm) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Horario (opcional)", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimeButton(
                label = "Abre",
                time = form.opensAt,
                onTimeChange = { onFormChange(form.copy(opensAt = it)) },
                modifier = Modifier.weight(1f)
            )
            TimeButton(
                label = "Cierra",
                time = form.closesAt,
                onTimeChange = { onFormChange(form.copy(closesAt = it)) },
                modifier = Modifier.weight(1f)
            )
            if (form.opensAt.isNotEmpty() || form.closesAt.isNotEmpty() || form.oldSchedule.isNotEmpty()) {
                IconButton(onClick = { onFormChange(form.copy(opensAt = "", closesAt = "", oldSchedule = "")) }) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Quitar horario",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        if (form.oldSchedule.isNotEmpty() && form.opensAt.isEmpty() && form.closesAt.isEmpty()) {
            Text(
                text = "Horario actual: ${form.oldSchedule}. Elige las horas para cambiarlo.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (form.isScheduleIncomplete) {
            Text(
                text = if (form.opensAt.isEmpty()) "Falta la hora de apertura" else "Falta la hora de cierre",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** Shows an "HH:mm" time in 12 hours and opens a clock with am and pm to change it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeButton(
    label: String,
    time: String,
    onTimeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    OutlinedButton(
        onClick = { isOpen = true },
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = if (time.isEmpty()) "Elegir hora" else to12Hour(time))
        }
    }

    if (isOpen) {
        val state = rememberTimePickerState(
            initialHour = time.substringBefore(':').toIntOrNull() ?: 9,
            initialMinute = time.substringAfter(':').toIntOrNull() ?: 0,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { isOpen = false },
            title = { Text(text = label) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeChange(
                            state.hour.toString().padStart(2, '0') + ":" + state.minute.toString().padStart(2, '0')
                        )
                        isOpen = false
                    }
                ) { Text(text = "Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { isOpen = false }) { Text(text = "Cancelar") }
            }
        )
    }
}

@Composable
private fun PhotosField(
    photos: List<String>,
    onPhotosChange: (List<String>) -> Unit,
    newPhotoUri: () -> Uri
) {
    val context = LocalContext.current
    var isMenuOpen by remember { mutableStateOf(false) }
    // Saved because the system may kill the app while the camera is open
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val photo = pendingPhoto
        if (taken && photo != null) onPhotosChange((photos + photo).take(MAX_PHOTOS))
        pendingPhoto = null
    }
    fun takePhoto() {
        try {
            val uri = newPhotoUri().toString()
            pendingPhoto = uri
            camera.launch(uri.toUri())
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No se encontró una app de cámara", Toast.LENGTH_LONG).show()
        } catch (e: IOException) {
            Toast.makeText(context, "No hay espacio para guardar la foto", Toast.LENGTH_LONG).show()
        }
    }
    val dashColor = MaterialTheme.colorScheme.outline
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS)
    ) { uris ->
        onPhotosChange((photos + uris.map { it.toString() }).distinct().take(MAX_PHOTOS))
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Fotos (${photos.size}/$MAX_PHOTOS, opcional)",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(photos, key = { it }) { photo ->
                Box {
                    AsyncImage(
                        model = photo,
                        contentDescription = "Foto del lugar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp))
                    )
                    IconButton(
                        onClick = { onPhotosChange(photos - photo) },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Quitar foto",
                            tint = Color.White,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                .padding(4.dp)
                                .size(16.dp)
                        )
                    }
                }
            }
            if (photos.size < MAX_PHOTOS) {
                item {
                    Column(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .drawBehind {
                                drawRoundRect(
                                    color = dashColor,
                                    cornerRadius = CornerRadius(12.dp.toPx()),
                                    style = Stroke(
                                        // Half of it is clipped at the edge
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                                    )
                                )
                            }
                            .clickable(role = Role.Button) { isMenuOpen = true },
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_camera),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(text = "+ Agregar foto", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (isMenuOpen) {
        PhotoSourceSheet(
            onDismiss = { isMenuOpen = false },
            onTakePhoto = {
                isMenuOpen = false
                takePhoto()
            },
            onOpenGallery = {
                isMenuOpen = false
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }
}

/** Card that slides up from the bottom to choose between the camera and the gallery. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoSourceSheet(onDismiss: () -> Unit, onTakePhoto: () -> Unit, onOpenGallery: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Opens whole, also in landscape
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Agregar foto",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotoSourceOption("Tomar foto", R.drawable.ic_camera, onTakePhoto, Modifier.weight(1f))
                PhotoSourceOption("Elegir de la galería", R.drawable.ic_gallery, onOpenGallery, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PhotoSourceOption(label: String, iconRes: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF6F6F8),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(16.dp).size(28.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            placeholder = placeholder?.let { { Text(text = it) } },
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                keyboardType = keyboardType
            ),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}
