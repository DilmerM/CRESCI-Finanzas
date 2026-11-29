package com.cresci.finanzas.feature.auth.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.feature.auth.theme.FinWiseColors
import com.cresci.finanzas.feature.auth.ui.FinWiseLogo
import com.cresci.finanzas.feature.auth.ui.FinWisePrimaryButton
import com.cresci.finanzas.feature.auth.ui.FinWiseSecondaryButton
import com.cresci.finanzas.feature.auth.viewmodel.SplashDestination
import kotlinx.coroutines.delay

/**
 * 1-A (Splash): Fondo verde principal con logotipo ascendente y "FinWise" en blanco al centro.
 * Evalúa el estado local y transita automáticamente sin pedir huella si la sesión sigue activa.
 */
@Composable
fun FinWiseSplashScreen(
    decideDestination: () -> SplashDestination,
    onNavigate: (SplashDestination) -> Unit,
) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(450, easing = FastOutSlowInEasing))
        scale.animateTo(1f, animationSpec = tween(450, easing = FastOutSlowInEasing))
        delay(850)
        onNavigate(decideDestination())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FinWiseColors.PureWhite)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            },
        ) {
            FinWiseLogo(
                size = 112.dp,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "CRESCI Finanzas",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FinWiseColors.InkDark,
                letterSpacing = (-0.5).sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tu negocio bajo control",
                style = MaterialTheme.typography.labelMedium,
                color = FinWiseColors.MintPrimary,
            )
        }
    }
}

/**
 * 1-B (Bienvenida inicial): Fondo claro con logo y nombre FinWise en verde,
 * subtítulo breve en español, "Iniciar sesión", "Crear cuenta" y "Olvidé mi contraseña".
 */
@Composable
fun FinWiseWelcomeScreen(
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinWiseColors.CardSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FinWiseLogo(
                size = 96.dp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "CRESCI Finanzas",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FinWiseColors.InkDark,
                letterSpacing = (-0.5).sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Controla tus finanzas, ahorros y metas en un solo lugar de forma segura.",
                style = MaterialTheme.typography.bodyMedium,
                color = FinWiseColors.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 16.dp),
        ) {
            FinWisePrimaryButton(
                text = "Iniciar sesión",
                onClick = onLoginClick,
            )
            Spacer(modifier = Modifier.height(14.dp))
            FinWiseSecondaryButton(
                text = "Crear cuenta",
                onClick = onCreateAccountClick,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Olvidé mi contraseña",
                style = MaterialTheme.typography.labelMedium,
                color = FinWiseColors.InkDark,
                modifier = Modifier
                    .clickable(onClick = onForgotPasswordClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}
