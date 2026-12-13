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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
                onChangePassword = viewModel::changePassword,
                onClearPasswordState = viewModel::clearPasswordState,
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
    onChangePassword: (String, String, String) -> Unit,
    onClearPasswordState: () -> Unit,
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

    var showPasswordDialog by remember {
        mutableStateOf(false)
    }

    // Close the dialog once the password is saved; the success message stays on the screen
    LaunchedEffect(passwordState) {
        if (passwordState is ChangePasswordState.Saved) showPasswordDialog = false
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            state = passwordState,
            onConfirm = onChangePassword,
            onEdit = onClearPasswordState,
            onDismiss = {
                showPasswordDialog = false
                onClearPasswordState()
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
                            onClick = {
                                onClearPasswordState()
                                showPasswordDialog = true
                            }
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
private fun ChangePasswordDialog(
    state: ChangePasswordState,
    onConfirm: (String, String, String) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordConfirmation by remember { mutableStateOf("") }

    val isSaving = state is ChangePasswordState.Saving
    // Same rules as the backend: min 6, confirmed, different from the current one
    val validationError = when {
        password.isNotEmpty() && password.length < 6 -> "Debe tener al menos 6 caracteres"
        passwordConfirmation.isNotEmpty() && password != passwordConfirmation -> "Las contraseñas no coinciden"
        password.isNotEmpty() && password == currentPassword -> "Debe ser distinta a la actual"
        else -> null
    }
    val canSave = currentPassword.isNotEmpty() && password.isNotEmpty() &&
        passwordConfirmation.isNotEmpty() && validationError == null && !isSaving

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(text = "Cambiar contraseña") },
        text = {
            Column {
                PasswordField(
                    label = "Contraseña actual",
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        onEdit()
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PasswordField(
                    label = "Nueva contraseña",
                    value = password,
                    onValueChange = {
                        password = it
                        onEdit()
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PasswordField(
                    label = "Confirmar nueva contraseña",
                    value = passwordConfirmation,
                    onValueChange = {
                        passwordConfirmation = it
                        onEdit()
                    }
                )
                val error = validationError ?: when (state) {
                    is ChangePasswordState.WrongCurrentPassword -> "La contraseña actual es incorrecta"
                    is ChangePasswordState.Error -> "No se pudo cambiar la contraseña. Inténtalo de nuevo."
                    else -> null
                }
                if (error != null) {
                    ProfileUpdateMessage(
                        text = error,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(currentPassword, password, passwordConfirmation) },
                enabled = canSave
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = "Guardar")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text(text = "Cancelar")
            }
        }
    )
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

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = { Text(text = "Eliminar mi cuenta") },
        text = {
            Column {
                Text(
                    text = "Tu cuenta y tus solicitudes de cambio se eliminarán para siempre. " +
                        "Esta acción no se puede deshacer.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                PasswordField(
                    label = "Contraseña actual",
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        onEdit()
                    }
                )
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(currentPassword) },
                enabled = currentPassword.isNotEmpty() && !isDeleting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(text = "Eliminar")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting
            ) {
                Text(text = "Cancelar")
            }
        }
    )
}

@Composable
private fun PasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = label) },
        singleLine = true,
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
        shape = RoundedCornerShape(12.dp)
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
