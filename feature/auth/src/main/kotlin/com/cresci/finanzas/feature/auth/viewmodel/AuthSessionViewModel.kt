package com.cresci.finanzas.feature.auth.viewmodel

import androidx.lifecycle.ViewModel
import com.cresci.finanzas.feature.auth.data.AuthSessionState
import com.cresci.finanzas.feature.auth.data.AuthSessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SplashDestination {
    MAIN_APP,
    BIOMETRIC_VERIFICATION,
    WELCOME,
}

data class AuthUiFeedback(
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

class AuthSessionViewModel(
    private val sessionStore: AuthSessionStore,
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = sessionStore.state

    private val _feedback = MutableStateFlow(AuthUiFeedback())
    val feedback: StateFlow<AuthUiFeedback> = _feedback.asStateFlow()

    private val _recoveryEmail = MutableStateFlow("")
    val recoveryEmail: StateFlow<String> = _recoveryEmail.asStateFlow()

    fun clearFeedback() {
        _feedback.value = AuthUiFeedback()
    }

    fun showInfo(message: String) {
        _feedback.value = AuthUiFeedback(infoMessage = message)
    }

    /**
     * Evalúa el destino después del Splash (1-A) siguiendo la regla de huella:
     * - Sesión activa + huella completada en esta sesión -> entra directo a la app (sin pedir huella).
     * - Sesión activa + huella pendiente -> va a 3.3-A (Seguridad con huella).
     * - Sin sesión activa -> va a 1-B (Bienvenida inicial).
     */
    fun decideSplashDestination(): SplashDestination {
        sessionStore.refresh()
        val current = sessionStore.state.value
        return when {
            current.isLoggedIn && current.isBiometricCompletedForCurrentSession ->
                SplashDestination.MAIN_APP
            current.isLoggedIn && !current.isBiometricCompletedForCurrentSession ->
                SplashDestination.BIOMETRIC_VERIFICATION
            else -> SplashDestination.WELCOME
        }
    }

    fun markOnboardingCompleted() {
        sessionStore.markOnboardingSeen()
    }

    /**
     * Registro local (3.0-A-2 Crear cuenta):
     * Al crear cuenta por primera vez, siempre exige configuración/verificación de huella (3.3-A).
     */
    fun register(
        fullName: String,
        email: String,
        phone: String,
        birthDate: String,
        password: String,
        confirmPassword: String,
        acceptedTerms: Boolean = true,
    ): Boolean {
        clearFeedback()
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()
        val cleanBirth = birthDate.trim()

        val validationError = when {
            cleanName.length < 2 -> "Ingresa tu nombre completo."
            !cleanEmail.contains("@") || !cleanEmail.contains(".") ->
                "Ingresa un correo electrónico válido."
            cleanPhone.filter { it.isDigit() }.length < 8 ->
                "Ingresa un número de teléfono válido (mínimo 8 dígitos)."
            cleanBirth.length < 8 ->
                "Ingresa tu fecha de nacimiento en formato DD/MM/AAAA."
            password.length < 6 ->
                "La contraseña debe tener al menos 6 caracteres."
            password != confirmPassword ->
                "Las contraseñas no coinciden."
            !acceptedTerms ->
                "Debes aceptar los Términos de uso y la Política de privacidad."
            else -> null
        }

        if (validationError != null) {
            _feedback.update { it.copy(errorMessage = validationError) }
            return false
        }

        sessionStore.registerUser(
            fullName = cleanName,
            email = cleanEmail,
            phone = cleanPhone,
            birthDate = cleanBirth,
            password = password,
        )
        return true
    }

    /**
     * Inicio de sesión local (3.0-A):
     * Retorna true si es válido; luego la navegación verifica si requiere huella (3.3-A)
     * o entra directo si ya fue verificada para la sesión actual.
     */
    fun login(identifier: String, password: String): Boolean {
        clearFeedback()
        if (identifier.isBlank()) {
            _feedback.update { it.copy(errorMessage = "Ingresa tu usuario o correo electrónico.") }
            return false
        }
        if (password.isBlank()) {
            _feedback.update { it.copy(errorMessage = "Ingresa tu contraseña.") }
            return false
        }

        val ok = sessionStore.validateLocalLogin(identifier, password)
        if (!ok) {
            _feedback.update {
                it.copy(errorMessage = "Credenciales incorrectas. Verifica tu correo/usuario y contraseña.")
            }
            return false
        }
        return true
    }

    fun loginWithSocialDemo(provider: String): Boolean {
        clearFeedback()
        sessionStore.loginWithSocialDemo(provider)
        return true
    }

    fun shouldRequireBiometricNow(): Boolean {
        return !sessionStore.state.value.isBiometricCompletedForCurrentSession
    }

    fun completeBiometricVerification() {
        clearFeedback()
        sessionStore.completeBiometricForSession()
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        clearFeedback()
        if (pin.length != 6) {
            _feedback.update { it.copy(errorMessage = "Ingresa el PIN completo de 6 dígitos.") }
            return false
        }
        return if (sessionStore.verifyPin(pin)) {
            sessionStore.completeBiometricForSession()
            true
        } else {
            _feedback.update { it.copy(errorMessage = "PIN incorrecto. En modo demo puedes usar 123456.") }
            false
        }
    }

    fun startPasswordRecovery(email: String): Boolean {
        clearFeedback()
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            _feedback.update { it.copy(errorMessage = "Ingresa un correo electrónico válido.") }
            return false
        }
        _recoveryEmail.value = cleanEmail
        return true
    }

    fun verifyRecoveryPin(pin: String): Boolean {
        clearFeedback()
        if (pin.length != 6) {
            _feedback.update { it.copy(errorMessage = "Ingresa los 6 dígitos del PIN de seguridad.") }
            return false
        }
        return if (sessionStore.verifyPin(pin)) {
            true
        } else {
            _feedback.update { it.copy(errorMessage = "Código incorrecto. Usa el código demo 123456.") }
            false
        }
    }

    fun resendRecoveryCode() {
        _feedback.value = AuthUiFeedback(
            infoMessage = "Código demo enviado nuevamente: 123456"
        )
    }

    fun changePassword(newPassword: String, confirmPassword: String): Boolean {
        clearFeedback()
        val error = when {
            newPassword.length < 6 -> "La nueva contraseña debe tener al menos 6 caracteres."
            newPassword != confirmPassword -> "Las contraseñas no coinciden."
            else -> null
        }
        if (error != null) {
            _feedback.update { it.copy(errorMessage = error) }
            return false
        }
        sessionStore.updatePassword(newPassword)
        return true
    }

    fun logout() {
        clearFeedback()
        sessionStore.logout()
    }
}
