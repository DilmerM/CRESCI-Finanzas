package com.cresci.finanzas.feature.auth.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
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
import com.cresci.finanzas.feature.auth.ui.SixDigitPinInput
import com.cresci.finanzas.feature.auth.ui.SocialAuthSection
import com.cresci.finanzas.feature.auth.viewmodel.AuthUiFeedback
import kotlinx.coroutines.delay

/**
 * 3.1-A (Recuperar contraseña)
 */
@Composable
fun FinWiseForgotPasswordScreen(
    feedback: AuthUiFeedback,
    onBackClick: () -> Unit,
    onNextStepClick: (email: String) -> Unit,
    onSignUpClick: () -> Unit,
    onSocialLoginClick: (provider: String) -> Unit,
) {
    var email by remember { mutableStateOf("") }

    FinWiseSplitScreenScaffold(
        title = "Olvidé mi contraseña",
        onBackClick = onBackClick,
    ) {
        Text(
            text = "¿Restablecer contraseña?",
            style = MaterialTheme.typography.titleLarge,
            color = FinWiseColors.InkDark,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Ingresa el correo electrónico vinculado a tu cuenta local y te mostraremos el paso de verificación por PIN.",
            style = MaterialTheme.typography.bodySmall,
            color = FinWiseColors.InkMuted,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(22.dp))
        AuthErrorBanner(feedback.errorMessage)
        AuthInfoBanner(feedback.infoMessage)

        FinWiseLabeledField(
            label = "Ingresa tu correo electrónico",
            value = email,
            onValueChange = { email = it },
            placeholder = "ejemplo@ejemplo.com",
            keyboardType = KeyboardType.Email,
        )

        Spacer(modifier = Modifier.height(22.dp))

        FinWisePrimaryButton(
            text = "Siguiente paso",
            onClick = { onNextStepClick(email) },
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseSecondaryButton(
            text = "Registrarse",
            onClick = onSignUpClick,
        )

        Spacer(modifier = Modifier.height(22.dp))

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
 * 3.2-A (PIN de seguridad)
 */
@Composable
fun FinWiseSecurityPinScreen(
    recoveryEmail: String,
    feedback: AuthUiFeedback,
    onBackClick: () -> Unit,
    onAcceptPinClick: (pin: String) -> Unit,
    onResendCodeClick: () -> Unit,
    onSignUpClick: () -> Unit,
    onSocialLoginClick: (provider: String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }

    FinWiseSplitScreenScaffold(
        title = "PIN de seguridad",
        onBackClick = onBackClick,
    ) {
        Text(
            text = "Ingresa el PIN de seguridad",
            style = MaterialTheme.typography.titleLarge,
            color = FinWiseColors.InkDark,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (recoveryEmail.isNotBlank()) {
                "Verificación demo para $recoveryEmail (PIN de prueba: 123456)"
            } else {
                "Introduce los 6 dígitos de verificación (PIN demo: 123456)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = FinWiseColors.InkMuted,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(22.dp))
        AuthErrorBanner(feedback.errorMessage)
        AuthInfoBanner(feedback.infoMessage)

        SixDigitPinInput(
            pin = pin,
            onPinChange = { pin = it },
        )

        Spacer(modifier = Modifier.height(26.dp))

        FinWisePrimaryButton(
            text = "Aceptar",
            onClick = { onAcceptPinClick(pin) },
        )

        Spacer(modifier = Modifier.height(14.dp))

        FinWiseSecondaryButton(
            text = "Reenviar código",
            onClick = onResendCodeClick,
        )

        Spacer(modifier = Modifier.height(22.dp))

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
 * 3.2-B (Nueva contraseña)
 */
@Composable
fun FinWiseNewPasswordScreen(
    feedback: AuthUiFeedback,
    onBackClick: () -> Unit,
    onChangePasswordClick: (newPassword: String, confirmPassword: String) -> Unit,
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    FinWiseSplitScreenScaffold(
        title = "Nueva contraseña",
        onBackClick = onBackClick,
    ) {
        AuthErrorBanner(feedback.errorMessage)
        AuthInfoBanner(feedback.infoMessage)

        FinWiseLabeledField(
            label = "Nueva contraseña",
            value = newPassword,
            onValueChange = { newPassword = it },
            placeholder = "Mínimo 6 caracteres",
            isPassword = true,
            keyboardType = KeyboardType.Password,
        )

        Spacer(modifier = Modifier.height(16.dp))

        FinWiseLabeledField(
            label = "Confirmar nueva contraseña",
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = "Repite la nueva contraseña",
            isPassword = true,
            keyboardType = KeyboardType.Password,
        )

        Spacer(modifier = Modifier.height(28.dp))

        FinWisePrimaryButton(
            text = "Cambiar contraseña",
            onClick = { onChangePasswordClick(newPassword, confirmPassword) },
        )
    }
}

/**
 * 3.2-C (Contraseña cambiada): Pantalla completa verde con check circular y confirmación.
 */
@Composable
fun FinWisePasswordChangedScreen(
    onFinishedToLogin: () -> Unit,
) {
    val scale = remember { Animatable(0.75f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        delay(2000)
        onFinishedToLogin()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        FinWiseColors.MintLight,
                        FinWiseColors.MintSoftBottom,
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(onClick = onFinishedToLogin)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        ) {
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .clip(CircleShape)
                    .background(FinWiseColors.PureWhite)
                    .border(4.dp, FinWiseColors.MintPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Contraseña cambiada",
                    tint = FinWiseColors.MintPrimary,
                    modifier = Modifier.size(54.dp),
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "La contraseña se ha\ncambiado correctamente",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FinWiseColors.InkDark,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Toca para continuar al inicio de sesión",
                style = MaterialTheme.typography.bodySmall,
                color = FinWiseColors.InkMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
