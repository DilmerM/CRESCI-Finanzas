package com.cresci.finanzas.feature.auth.ui.screens

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cresci.finanzas.core.ui.CresciModalBottomSheet
import com.cresci.finanzas.feature.auth.theme.FinWiseColors
import com.cresci.finanzas.feature.auth.ui.AuthErrorBanner
import com.cresci.finanzas.feature.auth.ui.FinWisePrimaryButton
import com.cresci.finanzas.feature.auth.ui.FinWiseSecondaryButton
import com.cresci.finanzas.feature.auth.ui.FinWiseSplitScreenScaffold
import com.cresci.finanzas.feature.auth.ui.SixDigitPinInput
import com.cresci.finanzas.feature.auth.viewmodel.AuthUiFeedback

/**
 * 3.3-A (Seguridad por huella dactilar)
 */
@Composable
fun FinWiseBiometricSecurityScreen(
    feedback: AuthUiFeedback,
    onBackClick: (() -> Unit)? = null,
    onBiometricAuthenticated: () -> Unit,
    onVerifyPin: (pin: String) -> Boolean,
) {
    val context = LocalContext.current
    var showDemoFingerprintSheet by remember { mutableStateOf(false) }
    var showPinSheet by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val triggerBiometricOrFallback: () -> Unit = {
        localError = null
        val launchedNative = tryLaunchNativeBiometricPrompt(
            context = context,
            onSuccess = onBiometricAuthenticated,
            onFallbackToDemo = { showDemoFingerprintSheet = true },
            onError = { errMsg -> localError = errMsg },
        )
        if (!launchedNative) {
            showDemoFingerprintSheet = true
        }
    }

    FinWiseSplitScreenScaffold(
        title = "Seguridad con huella",
        onBackClick = onBackClick,
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .size(144.dp)
                .clip(CircleShape)
                .background(FinWiseColors.MintLight)
                .border(2.dp, FinWiseColors.MintLightBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Fingerprint,
                contentDescription = "Huella dactilar",
                tint = FinWiseColors.MintPrimary,
                modifier = Modifier.size(84.dp),
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Usar huella para acceder",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = FinWiseColors.InkDark,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Verifica tu identidad por única vez en esta sesión. En próximas aperturas entrarás directo sin volver a pedirla hasta que cierres sesión.",
            style = MaterialTheme.typography.bodyMedium,
            color = FinWiseColors.InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(22.dp))

        AuthErrorBanner(localError ?: feedback.errorMessage)

        FinWisePrimaryButton(
            text = "Usar Touch ID / Huella",
            onClick = triggerBiometricOrFallback,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "¿Prefieres usar código PIN?",
            style = MaterialTheme.typography.labelMedium,
            color = FinWiseColors.InkDark,
            modifier = Modifier
                .clickable {
                    localError = null
                    pinInput = ""
                    showPinSheet = true
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }

    // Fallback interactivo para emuladores o dispositivos sin huella registrada
    if (showDemoFingerprintSheet) {
        CresciModalBottomSheet(
            onDismiss = { showDemoFingerprintSheet = false },
        ) { dismissSmoothly ->
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(FinWiseColors.MintLight)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = "Sensor biométrico demo",
                    tint = FinWiseColors.MintPrimary,
                    modifier = Modifier.size(46.dp),
                )
            }
            Text(
                text = "Verificación Biométrica (Demo)",
                style = MaterialTheme.typography.titleLarge,
                color = FinWiseColors.InkDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "No se detectó una huella registrada en este dispositivo. Toca confirmar para completar la verificación local de tu primera sesión.",
                style = MaterialTheme.typography.bodySmall,
                color = FinWiseColors.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            FinWisePrimaryButton(
                text = "Confirmar huella",
                onClick = {
                    showDemoFingerprintSheet = false
                    onBiometricAuthenticated()
                },
            )
            FinWiseSecondaryButton(
                text = "Cancelar",
                onClick = dismissSmoothly,
            )
        }
    }

    // Opción secundaria: verificación por PIN de 6 dígitos
    if (showPinSheet) {
        CresciModalBottomSheet(
            onDismiss = { showPinSheet = false },
        ) { dismissSmoothly ->
            Text(
                text = "Ingresa tu PIN de seguridad",
                style = MaterialTheme.typography.titleLarge,
                color = FinWiseColors.InkDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Introduce los 6 dígitos para acceder (PIN demo: 123456).",
                style = MaterialTheme.typography.bodySmall,
                color = FinWiseColors.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            AuthErrorBanner(localError)
            SixDigitPinInput(
                pin = pinInput,
                onPinChange = {
                    localError = null
                    pinInput = it
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FinWisePrimaryButton(
                    text = "Verificar PIN",
                    onClick = {
                        if (onVerifyPin(pinInput)) {
                            showPinSheet = false
                        } else {
                            localError = "PIN incorrecto. Usa el PIN demo 123456."
                        }
                    },
                )
                FinWiseSecondaryButton(
                    text = "Cancelar",
                    onClick = dismissSmoothly,
                )
            }
        }
    }
}

private fun tryLaunchNativeBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit,
    onFallbackToDemo: () -> Unit,
    onError: (String) -> Unit,
): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val manager = context.getSystemService(BiometricManager::class.java)
        val canAuthenticate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        } else {
            @Suppress("DEPRECATION")
            manager?.canAuthenticate()
        }
        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
            return false
        }
    }

    val cancellationSignal = CancellationSignal()
    val prompt = BiometricPrompt.Builder(context)
        .setTitle("Verificación con huella FinWise")
        .setSubtitle("Confirma tu identidad para acceder")
        .setNegativeButton(
            "Cancelar",
            context.mainExecutor,
        ) { _, _ -> }
        .build()

    return try {
        prompt.authenticate(
            cancellationSignal,
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ||
                        errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT ||
                        errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE
                    ) {
                        onFallbackToDemo()
                    } else if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString?.toString() ?: "No se pudo verificar la huella.")
                    }
                }
            },
        )
        true
    } catch (_: Exception) {
        false
    }
}
