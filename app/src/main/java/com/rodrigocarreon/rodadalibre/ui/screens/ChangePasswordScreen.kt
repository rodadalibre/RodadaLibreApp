package com.rodrigocarreon.rodadalibre.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ChangePasswordState
import com.rodrigocarreon.rodadalibre.ui.viewmodel.ProfileViewModel

private val RuleMetColor = Color(0xFF1E8A50)

/**
 * Change password as its own screen. [viewModel] is the profile settings one, so that screen
 * shows "Contraseña actualizada" after this one closes.
 */
@Composable
fun ChangePasswordScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.passwordState.collectAsState()

    var currentPassword by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordConfirmation by remember { mutableStateOf("") }

    LaunchedEffect(state) {
        if (state is ChangePasswordState.Saved) onNavigateBack()
    }

    val isSaving = state is ChangePasswordState.Saving
    // Same rules as the backend: min 6, confirmed, different from the current one
    val hasMinLength = password.length >= 6
    val isDifferent = password.isNotEmpty() && password != currentPassword
    val confirmationError = passwordConfirmation.isNotEmpty() && password != passwordConfirmation
    val canSave = currentPassword.isNotEmpty() && hasMinLength && isDifferent &&
        passwordConfirmation == password && !isSaving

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
            IconButton(onClick = onNavigateBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = "Regresar"
                )
            }
            Text(
                text = "Cambiar contraseña",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                // Only scrollable when the content doesn't fit
                .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LabeledPasswordField(
                        label = "Contraseña actual",
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            viewModel.clearPasswordState()
                        },
                        error = (state as? ChangePasswordState.WrongCurrentPassword)?.let { "La contraseña actual es incorrecta" }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LabeledPasswordField(
                            label = "Nueva contraseña",
                            value = password,
                            onValueChange = {
                                password = it
                                viewModel.clearPasswordState()
                            }
                        )
                        PasswordRule(text = "Mínimo 6 caracteres", isMet = hasMinLength)
                        PasswordRule(text = "Distinta a la actual", isMet = isDifferent)
                    }
                    LabeledPasswordField(
                        label = "Confirmar nueva contraseña",
                        value = passwordConfirmation,
                        onValueChange = {
                            passwordConfirmation = it
                            viewModel.clearPasswordState()
                        },
                        isLast = true,
                        error = if (confirmationError) "Las contraseñas no coinciden" else null
                    )
                }
            }

            // A wrong current password is shown under its field
            if (state is ChangePasswordState.Error) {
                Text(
                    text = "No se pudo cambiar la contraseña. Inténtalo de nuevo.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            Button(
                onClick = { viewModel.changePassword(currentPassword, password, passwordConfirmation) },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = "Guardar contraseña", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LabeledPasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isLast: Boolean = false,
    error: String? = null
) {
    var isVisible by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = error != null,
            leadingIcon = {
                // Decorative: the label above names the field
                Icon(painter = painterResource(id = R.drawable.ic_lock), contentDescription = null)
            },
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
            supportingText = error?.let { { Text(text = it) } },
            visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next
            ),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}

/** One password requirement: green with a check once it is met. */
@Composable
private fun PasswordRule(text: String, isMet: Boolean) {
    val color = if (isMet) RuleMetColor else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_check),
            contentDescription = if (isMet) "Cumplido" else "Pendiente",
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}
