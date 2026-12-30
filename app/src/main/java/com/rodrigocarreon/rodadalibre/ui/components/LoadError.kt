package com.rodrigocarreon.rodadalibre.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.core.NetworkChecker
import com.rodrigocarreon.rodadalibre.core.NetworkState

/** Fills a screen that couldn't load. [message] says what failed, for example "No pudimos cargar el lugar." */
@Composable
fun LoadError(message: String, onRetry: () -> Unit) {
    val context = LocalContext.current
    // The load can also fail with a connection, for example when the server is down
    val isOnline = remember { NetworkChecker(context).getCurrentState() == NetworkState.ONLINE }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isOnline) {
            // Decorative: the title says it
            Image(painter = painterResource(id = R.drawable.ill_no_connection), contentDescription = null)
            Spacer(modifier = Modifier.height(24.dp))
        }
        Text(
            text = if (isOnline) "Algo salió mal" else "Sin conexión a internet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "$message\n" + if (isOnline) "Vuelve a intentarlo en un momento." else "Revisa tu conexión y vuelve a intentarlo.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRetry) {
            Icon(painter = painterResource(id = R.drawable.ic_refresh), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Reintentar")
        }
    }
}
