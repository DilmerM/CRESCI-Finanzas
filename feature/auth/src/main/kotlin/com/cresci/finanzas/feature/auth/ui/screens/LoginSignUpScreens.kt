package com.cresci.finanzas.feature.auth.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.cresci.finanzas.feature.auth.theme.FinWiseColors
import com.cresci.finanzas.feature.auth.ui.AuthErrorBanner
import com.cresci.finanzas.feature.auth.ui.AuthInfoBanner
import com.cresci.finanzas.feature.auth.ui.FinWiseLabeledField
import com.cresci.finanzas.feature.auth.ui.FinWisePrimaryButton
import com.cresci.finanzas.feature.auth.ui.FinWiseSecondaryButton
import com.cresci.finanzas.feature.auth.ui.FinWiseSplitScreenScaffold
import com.cresci.finanzas.feature.auth.ui.SocialAuthSection
import com.cresci.finanzas.feature.auth.viewmodel.AuthUiFeedback

/**
 * 3.0-A (Iniciar sesión)
 */
@Composable
fun FinWiseLoginScreen(
    initialEmail: String,
    feedback: AuthUiFeedback,
    onBackClick: () -> Unit,
    onLoginSubmit: (identifier: String, password: String) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onSignUpClick: () -> Unit,
    onBiometricShortcutClick: () -> Unit,
    onSocialLoginClick: (provider: String) -> Unit,
) {
    var identifier by remember { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }

    FinWiseSplitScreenScaffold(
        title = "Bienvenido",
        onBackClick = onBackClick,
    ) {
        AuthErrorBanner(feedback.errorMessage)
        AuthInfoBanner(feedback.infoMessage)

        FinWiseLabeledField(
            label = "Usuario o correo electrónico",
            value = identifier,
            onValueChange = { identifier = it },
            placeholder = "ejemplo@ejemplo.com",
            keyboardType = KeyboardType.Email,
        )

        Spacer(modifier = Modifier.height(16.dp))

        FinWiseLabeledField(
            label = "Contraseña",
            value = password,
            onValueChange = { password = it },
            placeholder = "••••••••",
            isPassword = true,
            keyboardType = KeyboardType.Password,
        )

        Spacer(modifier = Modifier.height(22.dp))

        FinWisePrimaryButton(
            text = "Iniciar sesión",
            onClick = { onLoginSubmit(identifier, password) },
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "¿Olvidaste tu contraseña?",
            style = MaterialTheme.typography.labelMedium,
            color = FinWiseColors.InkDark,
            modifier = Modifier
                .clickable(onClick = onForgotPasswordClick)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseSecondaryButton(
            text = "Registrarse",
            onClick = onSignUpClick,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .clickable(onClick = onBiometricShortcutClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Fingerprint,
                contentDescription = "Usar huella para acceder",
                tint = FinWiseColors.MintPrimary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Usar huella para acceder",
                style = MaterialTheme.typography.labelMedium,
                color = FinWiseColors.InkDark,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        SocialAuthSection(
            label = "o inicia sesión con",
            onFacebookClick = { onSocialLoginClick("Facebook") },
            onGoogleClick = { onSocialLoginClick("Google") },
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = FinWiseColors.InkMuted)) {
                    append("¿No tienes una cuenta? ")
                }
                withStyle(
                    SpanStyle(
                        color = FinWiseColors.MintPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                ) {
                    append("Regístrate")
                }
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .clickable(onClick = onSignUpClick)
                .padding(8.dp),
        )
    }
}

/**
 * 3.0-A-2 (Crear cuenta)
 */
@Composable
fun FinWiseSignUpScreen(
    feedback: AuthUiFeedback,
    onBackClick: () -> Unit,
    onSignUpSubmit: (
        fullName: String,
        email: String,
        phone: String,
        birthDate: String,
        password: String,
        confirmPassword: String,
    ) -> Unit,
    onGoToLogin: () -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    FinWiseSplitScreenScaffold(
        title = "Crear cuenta",
        onBackClick = onBackClick,
    ) {
        AuthErrorBanner(feedback.errorMessage)
        AuthInfoBanner(feedback.infoMessage)

        FinWiseLabeledField(
            label = "Nombre completo",
            value = fullName,
            onValueChange = { fullName = it },
            placeholder = "Ej. María González",
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseLabeledField(
            label = "Correo electrónico",
            value = email,
            onValueChange = { email = it },
            placeholder = "ejemplo@ejemplo.com",
            keyboardType = KeyboardType.Email,
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseLabeledField(
            label = "Número de teléfono",
            value = phone,
            onValueChange = { phone = it },
            placeholder = "+504 9999-9999",
            keyboardType = KeyboardType.Phone,
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseLabeledField(
            label = "Fecha de nacimiento",
            value = birthDate,
            onValueChange = { birthDate = it },
            placeholder = "DD/MM/AAAA",
            keyboardType = KeyboardType.Number,
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseLabeledField(
            label = "Contraseña",
            value = password,
            onValueChange = { password = it },
            placeholder = "Mínimo 6 caracteres",
            isPassword = true,
            keyboardType = KeyboardType.Password,
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseLabeledField(
            label = "Confirmar contraseña",
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = "Repite tu contraseña",
            isPassword = true,
            keyboardType = KeyboardType.Password,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Al continuar, aceptas los Términos de uso y la Política de privacidad.",
            style = MaterialTheme.typography.bodySmall,
            color = FinWiseColors.InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(18.dp))

        FinWisePrimaryButton(
            text = "Registrarse",
            onClick = {
                onSignUpSubmit(fullName, email, phone, birthDate, password, confirmPassword)
            },
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = FinWiseColors.InkMuted)) {
                    append("¿Ya tienes una cuenta? ")
                }
                withStyle(
                    SpanStyle(
                        color = FinWiseColors.MintPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                ) {
                    append("Inicia sesión")
                }
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .clickable(onClick = onGoToLogin)
                .padding(8.dp),
        )
    }
}
