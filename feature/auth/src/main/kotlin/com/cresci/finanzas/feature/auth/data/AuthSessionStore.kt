package com.cresci.finanzas.feature.auth.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AuthSessionState(
    val isLoggedIn: Boolean = false,
    val isBiometricCompletedForCurrentSession: Boolean = false,
    val hasCompletedFirstLogin: Boolean = false,
    val hasRegisteredAccount: Boolean = false,
    val hasSeenOnboarding: Boolean = false,
    val userName: String = "",
    val userEmail: String = "",
    val userPhone: String = "",
    val userBirthDate: String = "",
    val securityPin: String = DEFAULT_DEMO_PIN,
) {
    companion object {
        const val DEFAULT_DEMO_PIN = "123456"
    }
}

/**
 * Almacenamiento local autónomo (sin backend remoto) para el flujo demo de FinWise.
 * Comparte "cresci_prefs" con la pantalla de Perfil para mantener sincronizados
 * los datos personales del titular y las banderas de sesión / biometría.
 */
class AuthSessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<AuthSessionState> = _state.asStateFlow()

    fun refresh() {
        _state.value = readState()
    }

    private fun readState(): AuthSessionState = AuthSessionState(
        isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false),
        isBiometricCompletedForCurrentSession = prefs.getBoolean(KEY_BIOMETRIC_COMPLETED_SESSION, false),
        hasCompletedFirstLogin = prefs.getBoolean(KEY_HAS_COMPLETED_FIRST_LOGIN, false),
        hasRegisteredAccount = prefs.getBoolean(KEY_HAS_REGISTERED_ACCOUNT, false),
        hasSeenOnboarding = prefs.getBoolean(KEY_HAS_SEEN_ONBOARDING, false),
        userName = prefs.getString(KEY_USER_NAME, "") ?: "",
        userEmail = prefs.getString(KEY_USER_EMAIL, "") ?: "",
        userPhone = prefs.getString(KEY_USER_PHONE, "") ?: "",
        userBirthDate = prefs.getString(KEY_USER_BIRTH_DATE, "") ?: "",
        securityPin = prefs.getString(KEY_SECURITY_PIN, AuthSessionState.DEFAULT_DEMO_PIN)
            ?: AuthSessionState.DEFAULT_DEMO_PIN,
    )

    fun markOnboardingSeen() {
        prefs.edit().putBoolean(KEY_HAS_SEEN_ONBOARDING, true).apply()
        refresh()
    }

    fun registerUser(
        fullName: String,
        email: String,
        phone: String,
        birthDate: String,
        password: String,
    ) {
        prefs.edit()
            .putString(KEY_USER_NAME, fullName.trim())
            .putString(KEY_USER_EMAIL, email.trim().lowercase())
            .putString(KEY_USER_PHONE, phone.trim())
            .putString(KEY_USER_BIRTH_DATE, birthDate.trim())
            .putString(KEY_USER_PASSWORD, password)
            .putBoolean(KEY_HAS_REGISTERED_ACCOUNT, true)
            .putBoolean(KEY_HAS_SEEN_ONBOARDING, true)
            .putBoolean(KEY_IS_LOGGED_IN, true)
            // Regla obligatoria: tras crear cuenta, el primer ingreso solicita huella (3.3-A)
            .putBoolean(KEY_BIOMETRIC_COMPLETED_SESSION, false)
            .apply()
        refresh()
    }

    fun validateLocalLogin(identifier: String, password: String): Boolean {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isBlank()) return false

        val savedEmail = (prefs.getString(KEY_USER_EMAIL, "") ?: "").trim()
        val savedName = (prefs.getString(KEY_USER_NAME, "") ?: "").trim()
        val savedPassword = prefs.getString(KEY_USER_PASSWORD, "") ?: ""
        val hasAccount = prefs.getBoolean(KEY_HAS_REGISTERED_ACCOUNT, false)

        if (!hasAccount) {
            // Modo demo: si aún no registró cuenta, permitir acceso demo con contraseña >= 4
            if (password.length >= 4) {
                val inferredName = cleanId.substringBefore("@")
                    .replaceFirstChar { it.uppercase() }
                    .ifBlank { "Usuario FinWise" }
                prefs.edit()
                    .putString(KEY_USER_NAME, if (savedName.isBlank()) inferredName else savedName)
                    .putString(KEY_USER_EMAIL, if (cleanId.contains("@")) cleanId.lowercase() else savedEmail)
                    .putString(KEY_USER_PASSWORD, password)
                    .putBoolean(KEY_HAS_REGISTERED_ACCOUNT, true)
                    .putBoolean(KEY_IS_LOGGED_IN, true)
                    .apply()
                refresh()
                return true
            }
            return false
        }

        val matchesIdentifier = cleanId.equals(savedEmail, ignoreCase = true) ||
            cleanId.equals(savedName, ignoreCase = true)
        val matchesPassword = savedPassword.isBlank() || password == savedPassword

        return if (matchesIdentifier && matchesPassword) {
            prefs.edit().putBoolean(KEY_IS_LOGGED_IN, true).apply()
            refresh()
            true
        } else {
            false
        }
    }

    fun loginWithSocialDemo(provider: String) {
        val currentName = prefs.getString(KEY_USER_NAME, "") ?: ""
        val currentEmail = prefs.getString(KEY_USER_EMAIL, "") ?: ""
        prefs.edit()
            .putString(KEY_USER_NAME, currentName.ifBlank { "Titular $provider" })
            .putString(KEY_USER_EMAIL, currentEmail.ifBlank { "demo.${provider.lowercase()}@finwise.app" })
            .putBoolean(KEY_HAS_REGISTERED_ACCOUNT, true)
            .putBoolean(KEY_HAS_SEEN_ONBOARDING, true)
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .apply()
        refresh()
    }

    fun completeBiometricForSession() {
        prefs.edit()
            .putBoolean(KEY_BIOMETRIC_COMPLETED_SESSION, true)
            .putBoolean(KEY_HAS_COMPLETED_FIRST_LOGIN, true)
            .apply()
        refresh()
    }

    fun updatePassword(newPassword: String) {
        prefs.edit()
            .putString(KEY_USER_PASSWORD, newPassword)
            .apply()
        refresh()
    }

    fun getSavedEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""

    fun verifyPin(inputPin: String): Boolean {
        val savedPin = prefs.getString(KEY_SECURITY_PIN, AuthSessionState.DEFAULT_DEMO_PIN)
            ?: AuthSessionState.DEFAULT_DEMO_PIN
        return inputPin == savedPin || inputPin == AuthSessionState.DEFAULT_DEMO_PIN
    }

    /**
     * Regla obligatoria: únicamente al cerrar sesión se reinicia
     * isBiometricCompletedForCurrentSession para volver a exigir huella
     * cuando el usuario inicie sesión nuevamente desde cero.
     */
    fun logout() {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .putBoolean(KEY_BIOMETRIC_COMPLETED_SESSION, false)
            .apply()
        refresh()
    }

    companion object {
        const val PREFS_NAME = "cresci_prefs"
        const val KEY_IS_LOGGED_IN = "auth_is_logged_in"
        const val KEY_BIOMETRIC_COMPLETED_SESSION = "auth_biometric_completed_session"
        const val KEY_HAS_COMPLETED_FIRST_LOGIN = "auth_has_completed_first_login"
        const val KEY_HAS_REGISTERED_ACCOUNT = "auth_has_registered_account"
        const val KEY_HAS_SEEN_ONBOARDING = "auth_has_seen_onboarding"
        const val KEY_SECURITY_PIN = "auth_security_pin"

        // Claves compartidas con PerfilScreen
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_EMAIL = "user_email"
        const val KEY_USER_PHONE = "user_phone"
        const val KEY_USER_BIRTH_DATE = "user_birth_date"
        const val KEY_USER_PASSWORD = "user_password"
    }
}
