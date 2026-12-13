package com.rodrigocarreon.rodadalibre.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.domain.model.Place

val icon_myLocation = R.drawable.ic_mylocation;

/** Floating card over the map with the selected place's info and directions. */
@Composable
fun PlaceCard(
    place: Place,
    isOnline: Boolean,
    distanceKm: Float?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
){
    val context = LocalContext.current
    val subtitle = listOfNotNull(
        place.description?.takeIf { it.isNotBlank() },
        distanceKm?.let { "%.1f km".format(it) }
    ).joinToString(" · ")

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ){
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Cerrar",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val details = placeDetails(place)
            if (details.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(details) { detail ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = Color.White
                        ) {
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (isOnline && place.photos.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(place.photos) { photoUrl ->
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Foto de ${place.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(90.dp)
                                .width(120.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val uri =
                        "https://www.google.com/maps/dir/?api=1&destination=${place.latitude},${place.longitude}&travelmode=bicycling".toUri()

                    val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                    mapIntent.setPackage("com.google.android.apps.maps")

                    try{
                        context.startActivity(mapIntent)
                    }catch (e: Exception){
                        // If maps app not work use web maps
                        val webIntent = Intent(Intent.ACTION_VIEW, uri)
                        context.startActivity(webIntent)
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                shape = RoundedCornerShape(10.dp)
            ){
                Icon(
                    painter = painterResource(id = R.drawable.ic_near_me),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isOnline) "Cómo llegar" else "Cómo llegar (Offline)",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

/** Short facts shown as tags, depending on the kind of place; missing values are skipped. */
private fun placeDetails(place: Place): List<String> = when (place.type) {
    PlaceType.STATION -> listOfNotNull(place.capacity?.let { "Capacidad: $it" })
    PlaceType.STORE, PlaceType.WORKSHOP -> listOfNotNull(place.schedule?.let { "Horario: $it" })
    PlaceType.RESTROOM -> listOfNotNull(
        place.schedule?.let { "Horario: $it" },
        place.cost?.let { "Costo: $$it" }
    )
    else -> emptyList()
}
