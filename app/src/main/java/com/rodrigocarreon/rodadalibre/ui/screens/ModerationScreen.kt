package com.rodrigocarreon.rodadalibre.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import coil.compose.AsyncImage
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.FieldChange
import com.rodrigocarreon.rodadalibre.data.model.ModerationRequest
import com.rodrigocarreon.rodadalibre.data.model.PhotoItem
import com.rodrigocarreon.rodadalibre.data.model.ReviewResult
import com.rodrigocarreon.rodadalibre.data.model.actionLabel
import com.rodrigocarreon.rodadalibre.data.model.createdAtIso
import com.rodrigocarreon.rodadalibre.data.model.formatContributionDate
import com.rodrigocarreon.rodadalibre.data.model.placeName
import com.rodrigocarreon.rodadalibre.data.model.placeType
import com.rodrigocarreon.rodadalibre.data.model.reason
import com.rodrigocarreon.rodadalibre.data.model.requestChanges
import com.rodrigocarreon.rodadalibre.ui.components.typeLabel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ModerationState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ModerationViewModel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ReviewState

/** The requests waiting for review: new places, changes and reports. */
@Composable
fun ModerationScreen(
    viewModel: ModerationViewModel,
    onNavigateBack: () -> Unit,
    onOpenRequest: (Int) -> Unit
) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F8))) {
        ScreenHeader(title = "Moderación", subtitle = "Solicitudes por revisar", onNavigateBack = onNavigateBack)

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when (val current = state) {
                is ModerationState.Loading -> CircularProgressIndicator()

                is ModerationState.Error -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "No se pudieron cargar las solicitudes. Revisa tu conexión.")
                    Button(onClick = viewModel::load) { Text(text = "Reintentar") }
                }

                is ModerationState.Loaded -> if (current.requests.isEmpty()) {
                    Text(
                        text = "No hay solicitudes por revisar.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(current.requests, key = { it.id }) { request ->
                            RequestItem(request, onClick = { onOpenRequest(request.id) })
                        }
                    }
                }
            }
        }
    }
}

/** Back arrow, title and subtitle on white, as in my contributions. */
@Composable
private fun ScreenHeader(title: String, subtitle: String, onNavigateBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(painter = painterResource(id = R.drawable.ic_arrow_back), contentDescription = "Regresar")
        }
        Column {
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun RequestItem(request: ModerationRequest, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlaceTypeIcon(request.placeType)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = request.placeName ?: "Lugar sin nombre",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(request.actionLabel, formatContributionDate(request.createdAtIso)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Por ${request.user.firstName} ${request.user.lastName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** One request with what it would change, to approve or reject it. */
@Composable
fun ModerationRequestScreen(
    requestId: Int,
    viewModel: ModerationViewModel,
    onNavigateBack: () -> Unit,
    // approved: so the map reloads the places
    onReviewed: (approved: Boolean) -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val reviewState by viewModel.reviewState.collectAsState()
    val request = (state as? ModerationState.Loaded)?.requests?.firstOrNull { it.id == requestId }
    var isRejecting by rememberSaveable { mutableStateOf(false) }
    var comment by rememberSaveable { mutableStateOf("") }
    val isSending = reviewState is ReviewState.Sending

    LaunchedEffect(reviewState) {
        val finished = reviewState as? ReviewState.Finished ?: return@LaunchedEffect
        val message = when (finished.result) {
            ReviewResult.DONE -> if (finished.approved) "Solicitud aprobada" else "Solicitud rechazada"
            ReviewResult.ALREADY_REVIEWED -> "Otro moderador ya revisó esta solicitud."
            ReviewResult.ERROR -> "No se pudo enviar. Revisa tu conexión e inténtalo de nuevo."
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        viewModel.clearReview()
        if (finished.result != ReviewResult.ERROR) onReviewed(finished.approved && finished.result == ReviewResult.DONE)
    }
    // Reviewed or gone from the list, and not waiting for its answer
    LaunchedEffect(request == null, state) {
        if (request == null && state is ModerationState.Loaded && reviewState is ReviewState.Idle) onNavigateBack()
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F8))) {
        ScreenHeader(
            title = request?.placeName ?: "Solicitud",
            subtitle = request?.let { "${it.actionLabel} · Por ${it.user.firstName} ${it.user.lastName}" }.orEmpty(),
            onNavigateBack = onNavigateBack
        )
        if (request == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (request.action) {
                "delete" -> DetailCard(title = "Reporte") {
                    Text(text = request.reason?.let { "Motivo: $it" } ?: "Sin motivo.", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "Si lo apruebas, el lugar se ocultará del mapa.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                else -> {
                    val changes = requestChanges(request, ::typeLabel)
                    DetailCard(title = if (request.action == "update") "Lo que cambia" else "Lugar propuesto") {
                        if (changes.isEmpty()) {
                            Text(
                                text = "No cambia ningún dato.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        changes.forEach { FieldChangeRow(it, showBefore = request.action == "update") }
                    }
                }
            }

            if (request.photosToAdd.isNotEmpty()) {
                DetailCard(title = "Fotos nuevas") { PhotoRow(request.photosToAdd) }
            }
            if (request.photosToRemove.isNotEmpty()) {
                DetailCard(title = "Fotos que se quitan") { PhotoRow(request.photosToRemove, removed = true) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { isRejecting = true },
                enabled = !isSending,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Text(text = "Rechazar", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { viewModel.review(request.id, approve = true) },
                enabled = !isSending,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(text = if (request.action == "delete") "Ocultar lugar" else "Aprobar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (isRejecting && request != null) {
        AlertDialog(
            onDismissRequest = { isRejecting = false },
            title = { Text(text = "Rechazar solicitud") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "El autor verá el motivo en sus contribuciones.")
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(text = "Motivo (opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    isRejecting = false
                    viewModel.review(request.id, approve = false, comment = comment)
                }) { Text(text = "Rechazar") }
            },
            dismissButton = { TextButton(onClick = { isRejecting = false }) { Text(text = "Cancelar") } }
        )
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

/** A field: before, crossed out, and after. A new place only has the after. */
@Composable
private fun FieldChangeRow(change: FieldChange, showBefore: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = change.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (showBefore) {
            Text(
                text = change.before ?: "Vacío",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = if (change.before != null) TextDecoration.LineThrough else null
            )
        }
        Text(
            text = (if (showBefore) "→ " else "") + (change.after ?: "Vacío"),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (showBefore) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun PhotoRow(photos: List<PhotoItem>, removed: Boolean = false) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(photos, key = { it.id }) { photo ->
            AsyncImage(
                model = photo.url,
                contentDescription = if (removed) "Foto que se quita" else "Foto nueva",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (removed) Modifier.border(2.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(12.dp)) else Modifier)
            )
        }
    }
}
