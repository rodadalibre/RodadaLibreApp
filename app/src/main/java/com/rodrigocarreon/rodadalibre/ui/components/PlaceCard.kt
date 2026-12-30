package com.rodrigocarreon.rodadalibre.ui.components

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.domain.model.Place
import com.rodrigocarreon.rodadalibre.domain.model.scheduleTo12Hour

val icon_myLocation = R.drawable.ic_mylocation;

// px/s: a flick this fast counts as a swipe even if it moved only a little
private const val SWIPE_VELOCITY = 1000f

private val PHOTO_HEIGHT = 200.dp
// Width / height: photos narrower than this get cropped to it
private const val MIN_PHOTO_RATIO = 0.9f

/**
 * Sheet over the bottom of the map with the selected place's info, directions and photos.
 * Three states, changed by swiping (the sheet doesn't follow the finger):
 * initial (a third of the screen), open (all content, with photos) and closed ([onDismiss]).
 * shortcut: no inner scroll, so the expanded sheet must fit the map; add one if content grows.
 */
@Composable
fun PlaceCard(
    place: Place,
    isOnline: Boolean,
    distanceKm: Float?,
    onDismiss: () -> Unit,
    // Null when the user can't edit this place
    onSuggestChanges: (() -> Unit)?,
    modifier: Modifier = Modifier
){
    val context = LocalContext.current
    val density = LocalDensity.current
    val swipeDistance = with(density) { 24.dp.toPx() }
    // Initial height: a third of the screen; open: all the content, measured
    val collapsedPx = with(density) { (LocalConfiguration.current.screenHeightDp / 3).dp.toPx() }
    var expandedPx by remember(place) { mutableFloatStateOf(0f) }
    val height = remember(place) { Animatable(collapsedPx) }
    var dragTotal by remember { mutableFloatStateOf(0f) }
    val subtitle = listOfNotNull(
        place.description?.takeIf { it.isNotBlank() },
        distanceKm?.let { "%.1f km".format(it) }
    ).joinToString(" · ")
    val details = placeDetails(place)

    Surface(
        modifier = modifier
            .height(with(density) { height.value.toDp() })
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta -> dragTotal += delta },
                onDragStarted = { dragTotal = 0f },
                onDragStopped = { velocity ->
                    // Positive = down
                    val swipe = if (abs(velocity) > SWIPE_VELOCITY) velocity else dragTotal.takeIf { abs(it) > swipeDistance } ?: 0f
                    val isOpen = height.targetValue > collapsedPx
                    when {
                        swipe > 0 && isOpen -> height.animateTo(collapsedPx)
                        // Closing stays instant, like the rest of the sheet
                        swipe > 0 -> onDismiss()
                        swipe < 0 && !isOpen -> height.animateTo(maxOf(collapsedPx, expandedPx))
                    }
                }
            ),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color(0xFFF7F7F9),
        shadowElevation = 8.dp
    ) {
        // Laid out at full height and clipped by the sheet's current height
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .onSizeChanged { expandedPx = it.height.toFloat() }
        ){
            Column(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Drag handle: swipe up for photos, down (or tap the map) to close
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 36.dp, height = 4.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp))
                )

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFE3F4EA)) {
                            Text(
                                text = typeLabel(place.type),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF1B5E37),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = "Cerrar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (subtitle.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_place),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (details.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            details.forEach { detail ->
                                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFECECF0)) {
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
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
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ){
                        Icon(
                            painter = painterResource(id = R.drawable.ic_directions),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isOnline) "¿Cómo llegar?" else "¿Cómo llegar? (Offline)",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    // The changes are sent to the API, so only with connection
                    if (isOnline && onSuggestChanges != null) {
                        OutlinedButton(
                            onClick = onSuggestChanges,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = "Sugerir cambios", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (isOnline && place.photos.isNotEmpty()) {
                // Another place starts again at its first photo
                key(place) { PlacePhotos(place) }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/** "Fotos del lugar": a row of photos with the same height, each as wide as its own proportions. */
@Composable
private fun PlacePhotos(place: Place) {
    // Index of the photo open in full screen
    var openPhoto by remember(place) { mutableStateOf<Int?>(null) }
    openPhoto?.let { PhotoViewer(place = place, initialPhoto = it, onDismiss = { openPhoto = null }) }
    val listState = rememberLazyListState()
    val currentPhoto by remember {
        derivedStateOf {
            // The last photo never becomes the first visible one, so take it once the row hits the end
            val isAtEnd = listState.canScrollBackward && !listState.canScrollForward
            if (isAtEnd) place.photos.lastIndex else listState.firstVisibleItemIndex
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Fotos del lugar",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(place.photos) { index, photo ->
                PlacePhoto(
                    url = photo,
                    contentDescription = "Foto ${index + 1} de ${place.name}",
                    onClick = { openPhoto = index }
                )
            }
        }
        if (place.photos.size > 1) {
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(place.photos.size) { index ->
                    val isCurrent = index == currentPhoto
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

/** Full screen photos, uncropped; swipe to see the others. */
@Composable
private fun PhotoViewer(place: Place, initialPhoto: Int, onDismiss: () -> Unit) {
    val pagerState = rememberPagerState(initialPage = initialPhoto) { place.photos.size }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { index ->
                AsyncImage(
                    model = place.photos[index],
                    contentDescription = "Foto ${index + 1} de ${place.name}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (place.photos.size > 1) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${place.photos.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .safeDrawingPadding()
                        .padding(top = 20.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(12.dp)
                    // Keeps the icon visible over light photos
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "Cerrar",
                    tint = Color.White
                )
            }
        }
    }
}

/** Photo with a pulsing skeleton until it loads; if it fails, the skeleton stays still. */
@Composable
private fun PlacePhoto(url: String, contentDescription: String, onClick: () -> Unit) {
    var isLoading by remember(url) { mutableStateOf(true) }
    var isLoaded by remember(url) { mutableStateOf(false) }
    // Saveable so the row doesn't jump when a photo scrolls back in
    var aspectRatio by rememberSaveable(url) { mutableFloatStateOf(MIN_PHOTO_RATIO) }
    val width by animateDpAsState(PHOTO_HEIGHT * aspectRatio, label = "photoWidth")

    Box(
        modifier = Modifier
            .size(width = width, height = PHOTO_HEIGHT)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = isLoaded, onClickLabel = "Ver foto completa", onClick = onClick)
    ) {
        if (!isLoaded) PhotoSkeleton(isPulsing = isLoading, modifier = Modifier.matchParentSize())
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            onSuccess = { state ->
                val image = state.result.drawable
                // Photos outside this range (tall ones, panoramas) get cropped
                aspectRatio = (image.intrinsicWidth.toFloat() / image.intrinsicHeight).coerceIn(MIN_PHOTO_RATIO, 1.6f)
                isLoading = false
                isLoaded = true
            },
            onError = { isLoading = false },
            modifier = Modifier.matchParentSize()
        )
    }
}

@Composable
private fun PhotoSkeleton(isPulsing: Boolean, modifier: Modifier = Modifier) {
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(isPulsing) {
        if (isPulsing) {
            pulse.animateTo(0.4f, infiniteRepeatable(tween(800), RepeatMode.Reverse))
        } else {
            pulse.snapTo(1f)
        }
    }
    Box(
        modifier = modifier
            .graphicsLayer { alpha = pulse.value }
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

/** Kind of place, for the tag next to the name. */
fun typeLabel(type: PlaceType): String = when (type) {
    PlaceType.STATION -> "Estación"
    PlaceType.STORE -> "Tienda"
    PlaceType.WORKSHOP -> "Agencia"
    PlaceType.RESTROOM -> "Baño"
    else -> "Punto"
}

/** Short facts shown as tags under the description; missing values are skipped. */
private fun placeDetails(place: Place): List<String> = when (place.type) {
    PlaceType.STATION -> listOfNotNull(place.capacity?.let { "Capacidad: $it" })
    PlaceType.STORE, PlaceType.WORKSHOP -> listOfNotNull(place.schedule?.let { "Horario: ${scheduleTo12Hour(it)}" })
    PlaceType.RESTROOM -> listOfNotNull(
        place.schedule?.let { "Horario: ${scheduleTo12Hour(it)}" },
        place.cost?.let { "Costo: $$it" }
    )
    else -> emptyList()
}
