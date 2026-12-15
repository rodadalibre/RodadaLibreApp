package com.rodrigocarreon.rodadalibre.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.data.model.User
import com.rodrigocarreon.rodadalibre.ui.viewmodel.AuthState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ChangePasswordState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.DeleteAccountState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ProfileUpdateState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ProfileViewModel

@Composable
fun ProfileSettingsScreen(
    onNavigateBack: () -> Unit,
    onChangePasswordClick: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val authState by viewModel.authState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val passwordState by viewModel.passwordState.collectAsState()
    val deleteState by viewModel.deleteState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.checkSession()
    }

    when (val state = authState) {

        is AuthState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is AuthState.Unauthenticated -> {
            LaunchedEffect(Unit) {
                onNavigateBack()
            }
        }

        is AuthState.Authenticated -> {
            ProfileSettingsContent(
                user = state.user,
                updateState = updateState,
                onSaveProfile = viewModel::updateProfile,
                onEditProfile = viewModel::clearUpdateState,
                passwordState = passwordState,
                onChangePasswordClick = {
                    viewModel.clearPasswordState()
                    onChangePasswordClick()
                },
                deleteState = deleteState,
                onDeleteAccount = viewModel::deleteAccount,
                onClearDeleteState = viewModel::clearDeleteState,
                onNavigateBack = onNavigateBack
            )
        }
    }
}

@Composable
private fun ProfileSettingsContent(
    user: User,
    updateState: ProfileUpdateState,
    onSaveProfile: (String, String) -> Unit,
    onEditProfile: () -> Unit,
    passwordState: ChangePasswordState,
    onChangePasswordClick: () -> Unit,
    deleteState: DeleteAccountState,
    onDeleteAccount: (String) -> Unit,
    onClearDeleteState: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            state = deleteState,
            onConfirm = onDeleteAccount,
            onEdit = onClearDeleteState,
            onDismiss = {
                showDeleteDialog = false
                onClearDeleteState()
            }
        )
    }

    var firstName by remember {
        mutableStateOf(user.first_name)
    }

    var lastName by remember {
        mutableStateOf(user.last_name ?: "")
    }

    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F6F8))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = "Regresar"
                )
            }
            Text(
                text = "Perfil",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Only scrollable when the content doesn't fit
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    // At least the screen height, so the account section can sit at the bottom
                    .heightIn(min = maxHeight)
                    .padding(20.dp)
            ) {
                SectionTitle("Datos Personales")
                SettingsCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ProfileTextField(
                            label = "Nombre",
                            value = firstName,
                            onValueChange = {
                                firstName = it
                                onEditProfile()
                            }
                        )
                        ProfileTextField(
                            label = "Apellido",
                            value = lastName,
                            onValueChange = {
                                lastName = it
                                onEditProfile()
                            }
                        )
                        val isSaving = updateState is ProfileUpdateState.Saving
                        val hasChanges = firstName.trim() != user.first_name || lastName.trim() != user.last_name
                        Column {
                            Button(
                                onClick = {
                                    onSaveProfile(firstName, lastName)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                // The backend requires both names
                                enabled = firstName.isNotBlank() && lastName.isNotBlank() && hasChanges && !isSaving
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Guardar cambios",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            when (updateState) {
                                is ProfileUpdateState.Saved -> ProfileUpdateMessage(
                                    text = "Cambios guardados",
                                    color = MaterialTheme.colorScheme.primary
                                )
                                is ProfileUpdateState.Error -> ProfileUpdateMessage(
                                    text = "No se pudieron guardar los cambios. Inténtalo de nuevo.",
                                    color = MaterialTheme.colorScheme.error
                                )
                                else -> Unit
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
                // Pushes the account section to the bottom when there is room
                Spacer(modifier = Modifier.weight(1f))
                SectionTitle("Información de la cuenta")
                SettingsCard {
                    Column {
                        AccountOption(
                            title = "Cambiar contraseña",
                            iconRes = R.drawable.ic_lock,
                            onClick = onChangePasswordClick
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        AccountOption(
                            title = "Eliminar mi cuenta",
                            iconRes = R.drawable.ic_delete,
                            color = MaterialTheme.colorScheme.error,
                            onClick = {
                                onClearDeleteState()
                                showDeleteDialog = true
                            }
                        )
                    }
                }
                if (passwordState is ChangePasswordState.Saved) {
                    ProfileUpdateMessage(
                        text = "Contraseña actualizada",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

/** White rounded card with a light border that groups a section. */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        content()
    }
}

@Composable
private fun DeleteAccountDialog(
    state: DeleteAccountState,
    onConfirm: (String) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }

    val isDeleting = state is DeleteAccountState.Deleting

    Dialog(onDismissRequest = { if (!isDeleting) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color(0xFFFDE4E4), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Decorative: the title says what the dialog is for
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete),
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Eliminar mi cuenta",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tu cuenta y tus solicitudes de cambio se eliminarán de forma permanente. " +
                        "Esta acción no se puede deshacer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "Confirma tu contraseña actual", style = MaterialTheme.typography.labelLarge)
                    PasswordField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            onEdit()
                        }
                    )
                }
                val error = when (state) {
                    is DeleteAccountState.WrongPassword -> "La contraseña es incorrecta"
                    is DeleteAccountState.Error -> "No se pudo eliminar la cuenta. Inténtalo de nuevo."
                    else -> null
                }
                if (error != null) {
                    ProfileUpdateMessage(
                        text = error,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isDeleting,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Text(text = "Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onConfirm(currentPassword) },
                        enabled = currentPassword.isNotEmpty() && !isDeleting,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                    ) {
                        if (isDeleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = DangerRed
                            )
                        } else {
                            Text(text = "Eliminar", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private val DangerRed = Color(0xFFD92D20)

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        leadingIcon = {
            // Decorative: the label above names the field
            Icon(painter = painterResource(id = R.drawable.ic_lock), contentDescription = null)
        },
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { isVisible = !isVisible }) {
                Icon(
                    painter = painterResource(
                        id = if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
                    ),
                    contentDescription = if (isVisible) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
    )
}

@Composable
private fun ProfileUpdateMessage(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .padding(top = 10.dp)
            // Announce the result to TalkBack
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun ProfileTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        label = {
            Text(text = label)
        },
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

@Composable
private fun AccountOption(
    title: String,
    iconRes: Int,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Decorative: the title says what the option does
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = color
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
