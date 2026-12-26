package com.rodrigocarreon.rodadalibre.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.Contribution
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.data.model.actionLabel
import com.rodrigocarreon.rodadalibre.data.model.formatContributionDate
import com.rodrigocarreon.rodadalibre.data.model.statusLabel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ContributionsState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.MyContributionsViewModel

private enum class ContributionFilter(val label: String) { ALL("Todos"), PENDING("Pendientes"), REVIEWED("Revisados") }

private fun ContributionFilter.matches(contribution: Contribution) = when (this) {
    ContributionFilter.ALL -> true
    ContributionFilter.PENDING -> contribution.status == "pending"
    ContributionFilter.REVIEWED -> contribution.status != "pending"
}

/** The places the user proposed, changed or reported, with how each review ended. */
@Composable
fun MyContributionsScreen(
    onNavigateBack: () -> Unit,
    onAddPlace: () -> Unit,
    viewModel: MyContributionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var filter by rememberSaveable { mutableStateOf(ContributionFilter.ALL) }

    // Also when coming back from adding a place, so the new one shows
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F8))) {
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
                    Text(text = "Mis contribuciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Lugares que agregaste, cambiaste o reportaste",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                when (val current = state) {
                    is ContributionsState.Loading -> CircularProgressIndicator()

                    is ContributionsState.Error -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = "No se pudieron cargar tus contribuciones. Revisa tu conexión.")
                        Button(onClick = viewModel::load) { Text(text = "Reintentar") }
                    }

                    is ContributionsState.Loaded -> if (current.contributions.isEmpty()) {
                        Text(
                            text = "Aún no tienes contribuciones.\nAgrega un lugar con el botón +.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    } else {
                        val shown = current.contributions.filter { filter.matches(it) }
                        Column(modifier = Modifier.fillMaxSize()) {
                            FilterTabs(
                                selected = filter,
                                total = current.contributions.size,
                                onSelect = { filter = it },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                            )
                            if (shown.isEmpty()) {
                                Text(
                                    text = if (filter == ContributionFilter.PENDING) "No tienes contribuciones en revisión." else "Aún no se ha revisado ninguna.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                                )
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                // Room at the bottom so the + button doesn't cover the last card
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(shown, key = { it.id }) { ContributionItem(it) }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddPlace,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painter = painterResource(id = R.drawable.ic_add), contentDescription = "Agregar lugar")
        }
    }
}

/** The place type's icon in a lilac square, for the cards of contributions and moderation. */
@Composable
fun PlaceTypeIcon(type: PlaceType?) {
    val iconRes = when (type) {
        PlaceType.STATION -> R.drawable.ic_bikestation
        PlaceType.WORKSHOP -> R.drawable.ic_workshop
        PlaceType.STORE -> R.drawable.ic_store
        PlaceType.RESTROOM -> R.drawable.ic_wc
        else -> R.drawable.ic_place
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Decorative: the type is not needed to read the card
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Segmented control: the selected tab is a white pill over a gray track. */
@Composable
private fun FilterTabs(
    selected: ContributionFilter,
    total: Int,
    onSelect: (ContributionFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFE9E9EE), RoundedCornerShape(12.dp))
            .padding(4.dp)
            .selectableGroup()
    ) {
        ContributionFilter.entries.forEach { tab ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(2.dp, RoundedCornerShape(10.dp))
                                .background(Color.White, RoundedCornerShape(10.dp))
                        } else {
                            Modifier
                        }
                    )
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (tab == ContributionFilter.ALL) "${tab.label} ($total)" else tab.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ContributionItem(contribution: Contribution) {
    // Background and text of the status tag
    val (statusBackground, statusText) = when (contribution.status) {
        "approved" -> Color(0xFFE3F4E8) to Color(0xFF1E6B34)
        "rejected" -> Color(0xFFFBE4E4) to Color(0xFFA32020)
        else -> Color(0xFFFFF1D6) to Color(0xFF8A5A00)
    }
    val statusIcon = when (contribution.status) {
        "approved" -> R.drawable.ic_check
        "rejected" -> R.drawable.ic_close
        else -> R.drawable.ic_schedule
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            PlaceTypeIcon(contribution.type)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = contribution.placeName ?: "Lugar eliminado",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = statusBackground) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = statusIcon),
                                contentDescription = null,
                                tint = statusText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(text = contribution.statusLabel, color = statusText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Text(
                    text = listOfNotNull(contribution.actionLabel, formatContributionDate(contribution.createdAt)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                contribution.adminComment?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = (if (contribution.status == "rejected") "Motivo: " else "Nota del moderador: ") + it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
