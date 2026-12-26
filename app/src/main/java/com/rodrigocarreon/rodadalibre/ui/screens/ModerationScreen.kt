package com.rodrigocarreon.rodadalibre.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.BitmapDescriptorFactory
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
import com.rodrigocarreon.rodadalibre.data.model.FieldChange
import com.rodrigocarreon.rodadalibre.data.model.ModerationRequest
import com.rodrigocarreon.rodadalibre.data.model.PhotoItem
import com.rodrigocarreon.rodadalibre.data.model.ReviewResult
import com.rodrigocarreon.rodadalibre.data.model.actionLabel
import com.rodrigocarreon.rodadalibre.data.model.authorName
import com.rodrigocarreon.rodadalibre.data.model.createdAtIso
import com.rodrigocarreon.rodadalibre.data.model.formatContributionDate
import com.rodrigocarreon.rodadalibre.data.model.location
import com.rodrigocarreon.rodadalibre.data.model.placeName
import com.rodrigocarreon.rodadalibre.data.model.previousLocation
import com.rodrigocarreon.rodadalibre.data.model.reason
import com.rodrigocarreon.rodadalibre.data.model.requestChanges
import com.rodrigocarreon.rodadalibre.data.model.shortName
import com.rodrigocarreon.rodadalibre.ui.components.typeLabel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ModerationState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ModerationViewModel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ReviewState

private val ApproveGreen = Color(0xFF2E7D32)

private enum class ActionFilter(val label: String, val action: String?) {
    ALL("Todas", null), CREATE("Lugares nuevos", "create"), UPDATE("Cambios", "update"), DELETE("Reportes", "delete")
}

/** The requests to review, each one with what it changes and its buttons, and the latest reviewed ones. */
@Composable
fun ModerationScreen(
    viewModel: ModerationViewModel,
    onNavigateBack: () -> Unit,
    // So the map reloads the places after an approval
    onApproved: () -> Unit
) {
    val context = LocalContext.current
    val pending by viewModel.pending.collectAsState()
    val reviewed by viewModel.reviewed.collectAsState()
    val reviewState by viewModel.reviewState.collectAsState()
    var showReviewed by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(ActionFilter.ALL) }
    var isFilterOpen by remember { mutableStateOf(false) }
    // The request whose rejection is being written
    var rejectingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var comment by rememberSaveable { mutableStateOf("") }
    val pendingCount = (pending as? ModerationState.Loaded)?.requests?.size

    LaunchedEffect(showReviewed) {
        if (showReviewed && reviewed !is ModerationState.Loaded) viewModel.loadReviewed()
    }
    LaunchedEffect(reviewState) {
        val finished = reviewState as? ReviewState.Finished ?: return@LaunchedEffect
        val message = when (finished.result) {
            ReviewResult.DONE -> if (finished.approved) "Solicitud aprobada" else "Solicitud rechazada"
            ReviewResult.ALREADY_REVIEWED -> "Otro moderador ya revisó esta solicitud."
            ReviewResult.ERROR -> "No se pudo enviar. Revisa tu conexión e inténtalo de nuevo."
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        if (finished.approved && finished.result == ReviewResult.DONE) onApproved()
        viewModel.clearReview()
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F8))) {
        Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(painter = painterResource(id = R.drawable.ic_arrow_back), contentDescription = "Regresar")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Moderación de puntos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (pendingCount != null && pendingCount > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFBE4E4), modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                text = if (pendingCount == 1) "1 Pendiente" else "$pendingCount Pendientes",
                                color = Color(0xFFA32020),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { isFilterOpen = true }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_tune),
                            contentDescription = "Filtrar: ${filter.label}",
                            tint = if (filter == ActionFilter.ALL) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                        )
                    }
                    DropdownMenu(expanded = isFilterOpen, onDismissRequest = { isFilterOpen = false }) {
                        ActionFilter.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(text = option.label, fontWeight = if (option == filter) FontWeight.Bold else null) },
                                onClick = {
                                    filter = option
                                    isFilterOpen = false
                                }
                            )
                        }
                    }
                }
            }
            TabRow(selectedTabIndex = if (showReviewed) 1 else 0, containerColor = Color.White) {
                Tab(
                    selected = !showReviewed,
                    onClick = { showReviewed = false },
                    text = { Text(text = pendingCount?.let { "Pendientes ($it)" } ?: "Pendientes") }
                )
                Tab(selected = showReviewed, onClick = { showReviewed = true }, text = { Text(text = "Revisados") })
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when (val current = if (showReviewed) reviewed else pending) {
                is ModerationState.Loading -> CircularProgressIndicator()

                is ModerationState.Error -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "No se pudieron cargar las solicitudes. Revisa tu conexión.")
                    Button(onClick = { if (showReviewed) viewModel.loadReviewed() else viewModel.loadPending() }) {
                        Text(text = "Reintentar")
                    }
                }

                is ModerationState.Loaded -> {
                    val shown = current.requests.filter { filter.action == null || it.action == filter.action }
                    if (shown.isEmpty()) {
                        Text(
                            text = if (showReviewed) "Aún no hay solicitudes revisadas." else "No hay solicitudes por revisar.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(shown, key = { it.id }) { request ->
                                RequestCard(
                                    request = request,
                                    sending = (reviewState as? ReviewState.Sending)?.requestId == request.id,
                                    busy = reviewState is ReviewState.Sending,
                                    onApprove = { viewModel.review(request.id, approve = true) },
                                    onReject = {
                                        comment = ""
                                        rejectingId = request.id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    rejectingId?.let { id ->
        RejectDialog(
            comment = comment,
            onCommentChange = { comment = it },
            onConfirm = {
                rejectingId = null
                viewModel.review(id, approve = false, comment = comment)
            },
            onDismiss = { rejectingId = null }
        )
    }
}

private val DangerRed = Color(0xFFD92D20)

/** Same look as the profile's "Eliminar mi cuenta" dialog: red circle, centered text, two buttons. */
@Composable
private fun RejectDialog(
    comment: String,
    onCommentChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color(0xFFFDE4E4), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Decorative: the title says what the dialog is for
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Rechazar solicitud", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "La solicitud no se aplicará. Su autor verá el motivo en sus contribuciones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Motivo (opcional)", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = comment,
                        onValueChange = onCommentChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(text = "Ej. Duplicado con una estación existente") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Text(text = "Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                    ) {
                        Text(text = "Rechazar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** A request: who and when, where, its photos, what it changes and, while pending, its buttons. */
@Composable
private fun RequestCard(
    request: ModerationRequest,
    sending: Boolean,
    busy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val isPending = request.status == "pending"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = request.placeName ?: "Lugar sin nombre",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Tag(
                    text = when (request.status) {
                        "approved" -> "Aprobado"
                        "rejected" -> "Rechazado"
                        else -> request.actionLabel
                    },
                    colors = when (request.status) {
                        "approved" -> Color(0xFFE3F4E8) to Color(0xFF1E6B34)
                        "rejected" -> Color(0xFFFBE4E4) to Color(0xFFA32020)
                        else -> Color(0xFFECECF0) to MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Text(
                text = listOfNotNull(
                    "Por: ${request.authorName}",
                    formatContributionDate(request.createdAtIso),
                    request.actionLabel.takeIf { !isPending }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            request.location?.let { LocationPreview(it, request.previousLocation) }

            if (request.photosToAdd.isNotEmpty() || request.photosToRemove.isNotEmpty()) {
                PhotoRow(request.photosToAdd, request.photosToRemove)
            }

            when (request.action) {
                "delete" -> {
                    Text(text = request.reason?.let { "Motivo del reporte: $it" } ?: "Reporte sin motivo.", style = MaterialTheme.typography.bodyMedium)
                    if (isPending) {
                        Text(
                            text = "Si lo apruebas, el lugar se ocultará del mapa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                "update" -> {
                    val changes = requestChanges(request, ::typeLabel)
                    if (changes.isEmpty()) {
                        Text(text = "No cambia ningún dato.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    changes.forEach { FieldChangeRow(it) }
                }

                // A new place: its data in one line, as "Categoría: Estación • Capacidad: 12"
                else -> {
                    val details = requestChanges(request, ::typeLabel)
                        .filter { it.label != "Nombre" && it.label != "Ubicación" }
                        .joinToString(" • ") { "${if (it.label == "Tipo") "Categoría" else it.label}: ${it.after}" }
                    if (details.isNotEmpty()) Text(text = details, style = MaterialTheme.typography.bodyMedium)
                }
            }

            request.reviewer?.let {
                Text(
                    text = "Revisado por ${it.shortName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            request.adminComment?.takeIf { !isPending && it.isNotBlank() }?.let {
                Text(
                    text = (if (request.status == "rejected") "Motivo: " else "Nota: ") + it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isPending) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_delete), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Rechazar", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        // Approving a report hides the place, so it doesn't look like a harmless yes
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (request.action == "delete") MaterialTheme.colorScheme.error else ApproveGreen
                        )
                    ) {
                        if (sending) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Text(
                                text = when (request.action) {
                                    "create" -> "Aprobar y publicar"
                                    "delete" -> "Ocultar lugar"
                                    else -> "Aprobar cambios"
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String, colors: Pair<Color, Color>) {
    Surface(shape = RoundedCornerShape(8.dp), color = colors.first) {
        Text(
            text = text,
            color = colors.second,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/** A still map of the point. When an edit moves it, the current point shows faded beside the new one. */
@Composable
private fun LocationPreview(location: LatLng, previous: LatLng?) {
    val context = LocalContext.current
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(location, 15f)
    }
    val properties = remember { MapProperties(mapStyleOptions = MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style)) }

    GoogleMap(
        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
        cameraPositionState = cameraPositionState,
        // Lite: a picture of the map, cheap enough for every card of a list
        googleMapOptionsFactory = { GoogleMapOptions().liteMode(true) },
        properties = properties,
        uiSettings = MapUiSettings(mapToolbarEnabled = false, zoomControlsEnabled = false, compassEnabled = false),
        // A click listener stops lite mode from opening the Google Maps app
        onMapClick = {}
    ) {
        previous?.let {
            Marker(
                state = remember(it) { MarkerState(position = it) },
                title = "Ubicación actual",
                alpha = 0.5f,
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            )
        }
        Marker(state = remember(location) { MarkerState(position = location) }, title = if (previous != null) "Ubicación nueva" else null)
    }
}

/** A changed field: before, crossed out, and after. */
@Composable
private fun FieldChangeRow(change: FieldChange) {
    Column {
        Text(text = change.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = change.before ?: "Vacío",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = if (change.before != null) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f, fill = false)
            )
            Text(text = "→", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = change.after ?: "Vacío",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/** New photos, and the ones an edit removes with a red border. */
@Composable
private fun PhotoRow(added: List<PhotoItem>, removed: List<PhotoItem>) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(added.map { it to false } + removed.map { it to true }, key = { it.first.id }) { (photo, isRemoved) ->
            AsyncImage(
                model = photo.url,
                contentDescription = if (isRemoved) "Foto que se quita" else "Foto nueva",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .then(if (isRemoved) Modifier.border(2.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(10.dp)) else Modifier)
            )
        }
    }
}
