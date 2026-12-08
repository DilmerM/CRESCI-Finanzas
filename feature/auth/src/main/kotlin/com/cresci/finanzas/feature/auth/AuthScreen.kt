package com.cresci.finanzas.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.cresci.finanzas.feature.auth.theme.FinWiseAuthTheme
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseBiometricSecurityScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseForgotPasswordScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseLoginScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseNewPasswordScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseOnboardingScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWisePasswordChangedScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseSecurityPinScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseSignUpScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseSplashScreen
import com.cresci.finanzas.feature.auth.ui.screens.FinWiseWelcomeScreen
import com.cresci.finanzas.feature.auth.viewmodel.AuthSessionViewModel
import com.cresci.finanzas.feature.auth.viewmodel.SplashDestination
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import kotlin.math.PI
import kotlin.math.sin

private sealed class FinWiseAuthRoute(val route: String) {
    data object Splash : FinWiseAuthRoute("finwise_splash")
    data object Welcome : FinWiseAuthRoute("finwise_welcome")
    data object Onboarding : FinWiseAuthRoute("finwise_onboarding")
    data object Login : FinWiseAuthRoute("finwise_login")
    data object SignUp : FinWiseAuthRoute("finwise_signup")
    data object ForgotPassword : FinWiseAuthRoute("finwise_forgot_password")
    data object SecurityPin : FinWiseAuthRoute("finwise_security_pin")
    data object NewPassword : FinWiseAuthRoute("finwise_new_password")
    data object PasswordChanged : FinWiseAuthRoute("finwise_password_changed")
    data object BiometricSecurity : FinWiseAuthRoute("finwise_biometric_security")
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    skipSplashToWelcome: Boolean = false,
    viewModel: AuthSessionViewModel = koinViewModel(),
) {
    val sessionState by viewModel.sessionState.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val recoveryEmail by viewModel.recoveryEmail.collectAsState()

    val scope = rememberCoroutineScope()
    val initialRoute = if (skipSplashToWelcome) FinWiseAuthRoute.Welcome else FinWiseAuthRoute.Splash
    val backStack = remember(skipSplashToWelcome) { mutableStateListOf(initialRoute) }

    val waveProgress = remember { Animatable(1f) }
    var animatingRoute by remember { mutableStateOf<FinWiseAuthRoute?>(null) }
    var isWaveBusy by remember { mutableStateOf(false) }

    val pushWithWave: (FinWiseAuthRoute, Boolean) -> Unit = { target, replaceCurrent ->
        if (!isWaveBusy && backStack.lastOrNull() != target) {
            scope.launch {
                isWaveBusy = true
                waveProgress.snapTo(0f)
                animatingRoute = target
                backStack.add(target)

                // Esperar 2 frames mientras la nueva vista está recortada al 100% (progress = 0f)
                // para evitar tirones de composición antes de iniciar la ola.
                repeat(2) { withFrameNanos { } }
                waveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 560,
                        easing = CubicBezierEasing(0.28f, 0.06f, 0.18f, 1f),
                    ),
                )

                if (replaceCurrent && backStack.size >= 2) {
                    backStack.removeAt(backStack.lastIndex - 1)
                }
                animatingRoute = null
                isWaveBusy = false
            }
        }
    }

    val popWithWave: () -> Unit = {
        if (!isWaveBusy && backStack.size > 1) {
            scope.launch {
                isWaveBusy = true
                val outgoing = backStack.last()
                waveProgress.snapTo(1f)
                animatingRoute = outgoing

                // Permitir que la vista subyacente realice su primer frame detrás sin parpadeos.
                repeat(2) { withFrameNanos { } }
                waveProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 520,
                        easing = CubicBezierEasing(0.28f, 0.06f, 0.22f, 1f),
                    ),
                )

                if (backStack.size > 1 && backStack.last() == outgoing) {
                    backStack.removeAt(backStack.lastIndex)
                }
                animatingRoute = null
                waveProgress.snapTo(1f)
                isWaveBusy = false
            }
        }
    }

    val resetToLoginWithWave: () -> Unit = {
        if (!isWaveBusy) {
            scope.launch {
                isWaveBusy = true
                waveProgress.snapTo(0f)
                animatingRoute = FinWiseAuthRoute.Login
                backStack.add(FinWiseAuthRoute.Login)

                repeat(2) { withFrameNanos { } }
                waveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 560,
                        easing = CubicBezierEasing(0.28f, 0.06f, 0.18f, 1f),
                    ),
                )

                backStack.clear()
                backStack.add(FinWiseAuthRoute.Welcome)
                backStack.add(FinWiseAuthRoute.Login)
                animatingRoute = null
                isWaveBusy = false
            }
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        if (!isWaveBusy) {
            viewModel.clearFeedback()
            popWithWave()
        }
    }

    val navigateAfterLogin: () -> Unit = {
        if (viewModel.shouldRequireBiometricNow()) {
            pushWithWave(FinWiseAuthRoute.BiometricSecurity, false)
        } else {
            onAuthSuccess()
        }
    }

    @Composable
    fun RenderAuthRoute(route: FinWiseAuthRoute) {
        when (route) {
            FinWiseAuthRoute.Splash -> {
                FinWiseSplashScreen(
                    decideDestination = viewModel::decideSplashDestination,
                    onNavigate = { destination ->
                        when (destination) {
                            SplashDestination.MAIN_APP -> onAuthSuccess()
                            SplashDestination.BIOMETRIC_VERIFICATION ->
                                pushWithWave(FinWiseAuthRoute.BiometricSecurity, true)
                            SplashDestination.WELCOME ->
                                pushWithWave(FinWiseAuthRoute.Welcome, true)
                        }
                    },
                )
            }

            FinWiseAuthRoute.Welcome -> {
                FinWiseWelcomeScreen(
                    onLoginClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.Login, false)
                    },
                    onCreateAccountClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.Onboarding, false)
                    },
                    onForgotPasswordClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.ForgotPassword, false)
                    },
                )
            }

            FinWiseAuthRoute.Onboarding -> {
                FinWiseOnboardingScreen(
                    onFinishedToSignUp = {
                        viewModel.markOnboardingCompleted()
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.SignUp, true)
                    },
                    onGoToLogin = {
                        viewModel.markOnboardingCompleted()
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.Login, true)
                    },
                )
            }

            FinWiseAuthRoute.Login -> {
                FinWiseLoginScreen(
                    initialEmail = sessionState.userEmail,
                    feedback = feedback,
                    onBackClick = {
                        viewModel.clearFeedback()
                        popWithWave()
                    },
                    onLoginSubmit = { identifier, password ->
                        if (viewModel.login(identifier, password)) {
                            navigateAfterLogin()
                        }
                    },
                    onForgotPasswordClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.ForgotPassword, false)
                    },
                    onSignUpClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.Onboarding, false)
                    },
                    onBiometricShortcutClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.BiometricSecurity, false)
                    },
                    onSocialLoginClick = { provider ->
                        if (viewModel.loginWithSocialDemo(provider)) {
                            navigateAfterLogin()
                        }
                    },
                )
            }

            FinWiseAuthRoute.SignUp -> {
                FinWiseSignUpScreen(
                    feedback = feedback,
                    onBackClick = {
                        viewModel.clearFeedback()
                        popWithWave()
                    },
                    onSignUpSubmit = { fullName, email, phone, birthDate, password, confirmPassword, acceptedTerms ->
                        if (viewModel.register(fullName, email, phone, birthDate, password, confirmPassword, acceptedTerms)) {
                            // Regla obligatoria: primer ingreso tras crear cuenta pide huella (3.3-A)
                            pushWithWave(FinWiseAuthRoute.BiometricSecurity, false)
                        }
                    },
                    onGoToLogin = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.Login, true)
                    },
                )
            }

            FinWiseAuthRoute.ForgotPassword -> {
                FinWiseForgotPasswordScreen(
                    feedback = feedback,
                    onBackClick = {
                        viewModel.clearFeedback()
                        popWithWave()
                    },
                    onNextStepClick = { email ->
                        if (viewModel.startPasswordRecovery(email)) {
                            pushWithWave(FinWiseAuthRoute.SecurityPin, false)
                        }
                    },
                    onSignUpClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.Onboarding, false)
                    },
                    onSocialLoginClick = { provider ->
                        if (viewModel.loginWithSocialDemo(provider)) {
                            navigateAfterLogin()
                        }
                    },
                )
            }

            FinWiseAuthRoute.SecurityPin -> {
                FinWiseSecurityPinScreen(
                    recoveryEmail = recoveryEmail,
                    feedback = feedback,
                    onBackClick = {
                        viewModel.clearFeedback()
                        popWithWave()
                    },
                    onAcceptPinClick = { pin ->
                        if (viewModel.verifyRecoveryPin(pin)) {
                            pushWithWave(FinWiseAuthRoute.NewPassword, false)
                        }
                    },
                    onResendCodeClick = {
                        viewModel.resendRecoveryCode()
                    },
                    onSignUpClick = {
                        viewModel.clearFeedback()
                        pushWithWave(FinWiseAuthRoute.Onboarding, false)
                    },
                    onSocialLoginClick = { provider ->
                        if (viewModel.loginWithSocialDemo(provider)) {
                            navigateAfterLogin()
                        }
                    },
                )
            }

            FinWiseAuthRoute.NewPassword -> {
                FinWiseNewPasswordScreen(
                    feedback = feedback,
                    onBackClick = {
                        viewModel.clearFeedback()
                        popWithWave()
                    },
                    onChangePasswordClick = { newPassword, confirmPassword ->
                        if (viewModel.changePassword(newPassword, confirmPassword)) {
                            pushWithWave(FinWiseAuthRoute.PasswordChanged, true)
                        }
                    },
                )
            }

            FinWiseAuthRoute.PasswordChanged -> {
                FinWisePasswordChangedScreen(
                    onFinishedToLogin = {
                        viewModel.showInfo("Contraseña actualizada. Inicia sesión con tu nueva clave.")
                        resetToLoginWithWave()
                    },
                )
            }

            FinWiseAuthRoute.BiometricSecurity -> {
                FinWiseBiometricSecurityScreen(
                    feedback = feedback,
                    onBackClick = if (backStack.size > 1) {
                        {
                            viewModel.clearFeedback()
                            popWithWave()
                        }
                    } else {
                        null
                    },
                    onBiometricAuthenticated = {
                        viewModel.completeBiometricVerification()
                        onAuthSuccess()
                    },
                    onVerifyPin = { pin ->
                        val ok = viewModel.verifyPinAndUnlock(pin)
                        if (ok) {
                            onAuthSuccess()
                        }
                        ok
                    },
                )
            }
        }
    }

    val density = LocalDensity.current
    val maxAmplitudePx = with(density) { 46.dp.toPx() }
    val outerCrestLeadPx = with(density) { 26.dp.toPx() }
    val innerCrestLeadPx = with(density) { 12.dp.toPx() }
    val settleOffsetPx = with(density) { 18.dp.toPx() }
    val outerWavePath = remember { Path() }
    val innerWavePath = remember { Path() }
    val clipWavePath = remember { Path() }

    FinWiseAuthTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            // Mantiene montadas las últimas 2 vistas con clave estable para que
            // el formulario nunca se destruya ni reinicie durante entrada o salida con ola.
            val startIdx = (backStack.size - 2).coerceAtLeast(0)
            for (index in startIdx until backStack.size) {
                val route = backStack[index]
                val isAnimatingTop = route == animatingRoute && index == backStack.lastIndex

                key(route) {
                    val layerModifier = if (isAnimatingTop) {
                        Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val p = waveProgress.value
                                if (p > 0.001f && p < 0.999f) {
                                    populateAuthWavePath(
                                        path = outerWavePath,
                                        width = size.width,
                                        height = size.height,
                                        progress = p,
                                        maxAmplitudePx = maxAmplitudePx,
                                        extraReachPx = outerCrestLeadPx,
                                        phaseShift = 0.55f,
                                    )
                                    drawPath(path = outerWavePath, color = Color(0x66D6F2DE))

                                    populateAuthWavePath(
                                        path = innerWavePath,
                                        width = size.width,
                                        height = size.height,
                                        progress = p,
                                        maxAmplitudePx = maxAmplitudePx,
                                        extraReachPx = innerCrestLeadPx,
                                        phaseShift = 1.65f,
                                    )
                                    drawPath(path = innerWavePath, color = Color(0x382CA547))
                                }
                            }
                            .clip(
                                AuthLiquidWaveRevealShape(
                                    progress = waveProgress.value,
                                    maxAmplitudePx = maxAmplitudePx,
                                    reusablePath = clipWavePath,
                                )
                            )
                            .graphicsLayer {
                                translationX = (1f - waveProgress.value) * settleOffsetPx
                            }
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Box(modifier = layerModifier) {
                        RenderAuthRoute(route)
                    }
                }
            }
        }
    }
}

private class AuthLiquidWaveRevealShape(
    private val progress: Float,
    private val maxAmplitudePx: Float,
    private val reusablePath: Path,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (progress >= 0.999f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }
        if (progress <= 0.001f) {
            return Outline.Rectangle(Rect(size.width, 0f, size.width, size.height))
        }
        populateAuthWavePath(
            path = reusablePath,
            width = size.width,
            height = size.height,
            progress = progress,
            maxAmplitudePx = maxAmplitudePx,
        )
        return Outline.Generic(reusablePath)
    }

    override fun equals(other: Any?): Boolean =
        other is AuthLiquidWaveRevealShape &&
            other.progress == progress &&
            other.maxAmplitudePx == maxAmplitudePx

    override fun hashCode(): Int = 31 * progress.hashCode() + maxAmplitudePx.hashCode()
}

private fun populateAuthWavePath(
    path: Path,
    width: Float,
    height: Float,
    progress: Float,
    maxAmplitudePx: Float,
    extraReachPx: Float = 0f,
    phaseShift: Float = 0f,
) {
    path.rewind()
    if (width <= 0f || height <= 0f || progress <= 0.001f) return

    val clamped = progress.coerceIn(0f, 1f)
    val envelope = sin(clamped * PI).toFloat()
    val amp = maxAmplitudePx * envelope
    val frontX = (1f - clamped) * (width + 2f * amp) - amp - extraReachPx
    val phase = clamped * 2.2f * PI.toFloat() + phaseShift

    val steps = 48
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val y = t * height
        val wave = sin(t * 2.4f * PI.toFloat() - phase) * 0.72f +
            sin(t * 4.8f * PI.toFloat() + phase * 1.35f) * 0.28f
        val x = frontX + wave * amp
        if (i == 0) path.moveTo(x, 0f) else path.lineTo(x, y)
    }
    path.lineTo(width + amp * 2f + 16f, height)
    path.lineTo(width + amp * 2f + 16f, 0f)
    path.close()
}
