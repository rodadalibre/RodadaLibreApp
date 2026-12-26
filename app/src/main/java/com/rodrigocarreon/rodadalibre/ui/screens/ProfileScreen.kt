package com.rodrigocarreon.rodadalibre.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.User
import com.rodrigocarreon.rodadalibre.ui.viewmodel.AuthState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    onNavigateToProfileSettings: () -> Unit,
    onNavigateToContributions: () -> Unit,
    onNavigateToModeration: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val authState by viewModel.authState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.checkSession()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val state = authState) {
            is AuthState.Loading -> {
                CircularProgressIndicator()
            }

            is AuthState.Unauthenticated -> {
                // No session: the account tab is the login form itself
                AuthScreen(onAuthenticated = { viewModel.checkSession() })
            }

            is AuthState.Authenticated -> {
                UserProfileContent(
                    user = state.user,
                    onLogoutClick = { viewModel.logout() },
                    onProfileSettingsClick = onNavigateToProfileSettings,
                    onContributionsClick = onNavigateToContributions,
                    onModerationClick = onNavigateToModeration
                )
            }
        }
    }
}

@Composable
fun UserProfileContent(
    user: User,
    onLogoutClick: () -> Unit,
    onProfileSettingsClick: () -> Unit,
    onContributionsClick: () -> Unit,
    onModerationClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F6F8))) {
        Text(
            text = "Perfil",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                // Only scrollable when the content doesn't fit
                .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ProfileCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(88.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        // Decorative: the greeting below names the user
                        Icon(
                            painter = painterResource(id = R.drawable.ic_account),
                            contentDescription = null,
                            modifier = Modifier.padding(18.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "¡Hola, ${user.first_name}!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ProfileCard {
                Column {
                    ProfileOption(
                        iconRes = R.drawable.ic_account,
                        title = "Ver Perfil",
                        subtitle = "Información personal y contraseña",
                        onClick = onProfileSettingsClick
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ProfileOption(
                        iconRes = R.drawable.ic_place,
                        title = "Mis contribuciones",
                        subtitle = "Lugares que agregaste, cambiaste o reportaste",
                        onClick = onContributionsClick
                    )
                    if (user.role == "admin" || user.role == "moderator") {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ProfileOption(
                            iconRes = R.drawable.ic_check,
                            title = "Moderación",
                            subtitle = "Revisar lugares, cambios y reportes",
                            onClick = onModerationClick
                        )
                    }
                }
            }

        }

        OutlinedButton(
            onClick = onLogoutClick,
            // Pinned at the bottom, outside the scroll
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = MaterialTheme.colorScheme.error
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        ) {
            Icon(painter = painterResource(id = R.drawable.ic_logout), contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cerrar Sesión", fontWeight = FontWeight.Bold)
        }
    }
}

/** A row of the profile that opens another screen. */
@Composable
private fun ProfileOption(iconRes: Int, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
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

/** White rounded card with a light border, as used on the profile screen. */
@Composable
private fun ProfileCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        content()
    }
}
