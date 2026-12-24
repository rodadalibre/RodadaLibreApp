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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.Contribution
import com.rodrigocarreon.rodadalibre.data.model.actionLabel
import com.rodrigocarreon.rodadalibre.data.model.formatContributionDate
import com.rodrigocarreon.rodadalibre.data.model.statusLabel
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ContributionsState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.MyContributionsViewModel

/** The places the user proposed, changed or reported, with how each review ended. */
@Composable
fun MyContributionsScreen(
    onNavigateBack: () -> Unit,
    viewModel: MyContributionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F8))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(painter = painterResource(id = R.drawable.ic_arrow_back), contentDescription = "Regresar")
            }
            Text(text = "Mis contribuciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                        text = "Aún no tienes contribuciones.\nAgrega un lugar desde el botón + del mapa.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(current.contributions, key = { it.id }) { ContributionItem(it) }
                    }
                }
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = contribution.placeName ?: "Lugar eliminado",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(8.dp), color = statusBackground) {
                    Text(
                        text = contribution.statusLabel,
                        color = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = listOfNotNull(contribution.actionLabel, formatContributionDate(contribution.createdAt)).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            contribution.adminComment?.takeIf { it.isNotBlank() }?.let {
                Text(text = "Comentario del moderador: $it", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
