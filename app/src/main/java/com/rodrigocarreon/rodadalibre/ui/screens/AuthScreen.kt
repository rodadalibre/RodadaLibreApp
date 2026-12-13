package com.rodrigocarreon.rodadalibre.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodrigocarreon.rodadalibre.R
import com.rodrigocarreon.rodadalibre.ui.viewmodel.AuthStatus
import com.rodrigocarreon.rodadalibre.ui.viewmodel.LoginViewModel

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
){
    var isLoginMode by rememberSaveable { mutableStateOf(true) }

    fun switchMode() {
        isLoginMode = !isLoginMode
        // The last error belongs to the other form
        viewModel.resetState()
    }

    // Back from sign up returns to login, like a separate screen
    BackHandler(enabled = !isLoginMode) { switchMode() }

    // Login and sign up are separate screens: each starts empty and keeps nothing from the other
    key(isLoginMode) {
        AuthForm(
            isLoginMode = isLoginMode,
            onSwitchMode = ::switchMode,
            onAuthenticated = onAuthenticated,
            viewModel = viewModel
        )
    }
}

@Composable
private fun AuthForm(
    isLoginMode: Boolean,
    onSwitchMode: () -> Unit,
    onAuthenticated: () -> Unit,
    viewModel: LoginViewModel
){
    var firstName by remember {mutableStateOf("")}
    var lastName by remember {mutableStateOf("")}
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var password_confirmation by remember { mutableStateOf("") }

    val loginState by viewModel.loginState.collectAsState()
    val isLoading = loginState is AuthStatus.Loading
    val title = if (isLoginMode) "Inicia Sesión" else "Regístrate"
    val scrollState = rememberScrollState()

    LaunchedEffect(loginState) {
        if (loginState is AuthStatus.Success){
            viewModel.resetState()
            onAuthenticated()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Only scrollable when the form doesn't fit (register mode, small screens, keyboard open)
                .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                // Centered in the screen when it fits
                .heightIn(min = maxHeight)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .aspectRatio(240f / 150f),
                contentAlignment = Alignment.Center
            ) {
                // Soft halo behind the illustration
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .background(Color(0xFFF1F3F7), CircleShape)
                )
                // Decorative: the title says what the screen is for
                Image(
                    painter = painterResource(id = R.drawable.ill_cyclist_city),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Sé parte de la familia ciclista de Aguascalientes",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!isLoginMode) {
                    LabeledField(
                        label = "Nombre",
                        value = firstName,
                        onValueChange = { firstName = it },
                        iconRes = R.drawable.ic_account,
                        placeholder = "Tu nombre"
                    )
                    LabeledField(
                        label = "Apellido",
                        value = lastName,
                        onValueChange = { lastName = it },
                        iconRes = R.drawable.ic_account,
                        placeholder = "Tu apellido"
                    )
                }
                LabeledField(
                    label = "Correo electrónico",
                    value = email,
                    onValueChange = { email = it },
                    iconRes = R.drawable.ic_mail,
                    placeholder = "ejemplo@correo.com",
                    keyboardType = KeyboardType.Email
                )
                PasswordField(
                    label = "Contraseña",
                    value = password,
                    onValueChange = { password = it },
                    isLast = isLoginMode
                )
                if (!isLoginMode) {
                    PasswordField(
                        label = "Confirmar contraseña",
                        value = password_confirmation,
                        onValueChange = { password_confirmation = it },
                        isLast = true
                    )
                }
            }

            if (loginState is AuthStatus.Error) {
                Text(
                    text = (loginState as AuthStatus.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    if(isLoginMode){
                        viewModel.login(email, password)
                    }else{
                        viewModel.register(firstName, lastName, email, password, password_confirmation)
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = if (isLoginMode) "Iniciar Sesión" else "Crear Cuenta",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onSwitchMode
            ) {
                Text(
                    text = buildAnnotatedString {
                        append(if (isLoginMode) "¿No tienes una cuenta aún? " else "¿Ya tienes una cuenta? ")
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                            append(if (isLoginMode) "Regístrate" else "Inicia Sesión")
                        }
                    },
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    iconRes: Int,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isLast: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder) },
            leadingIcon = {
                // Decorative: the label above names the field
                Icon(painter = painterResource(id = iconRes), contentDescription = null)
            },
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next
            ),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}

@Composable
private fun PasswordField(label: String, value: String, onValueChange: (String) -> Unit, isLast: Boolean) {
    var isVisible by remember { mutableStateOf(false) }
    LabeledField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        iconRes = R.drawable.ic_lock,
        placeholder = "••••••••",
        keyboardType = KeyboardType.Password,
        isLast = isLast,
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { isVisible = !isVisible }) {
                Icon(
                    painter = painterResource(id = if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    contentDescription = if (isVisible) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        }
    )
}
