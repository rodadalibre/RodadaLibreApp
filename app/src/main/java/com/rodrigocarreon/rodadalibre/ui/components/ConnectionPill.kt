package com.rodrigocarreon.rodadalibre.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Small "En línea / Offline" tag for screen headers. */
@Composable
fun ConnectionPill(isOnline: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isOnline) Color(0xFFE3F4EA) else Color(0xFFF1F1F1)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(if (isOnline) Color(0xFF2E9E5B) else Color(0xFF8A8A8A), CircleShape)
            )
            Text(
                text = if (isOnline) "En línea" else "Offline",
                style = MaterialTheme.typography.labelMedium,
                color = if (isOnline) Color(0xFF1B5E37) else Color(0xFF4A4A4A)
            )
        }
    }
}
