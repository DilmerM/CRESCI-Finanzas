package com.cresci.finanzas.feature.auth

import android.content.Context
import android.content.SharedPreferences
import com.cresci.finanzas.feature.auth.data.AuthSessionStore
import com.cresci.finanzas.feature.auth.viewmodel.AuthSessionViewModel
import com.cresci.finanzas.feature.auth.viewmodel.SplashDestination
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthSessionViewModelTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false
            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {}
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearAll) data.clear()
                pending.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
            }
        }
    }

    private fun createViewModel(): AuthSessionViewModel {
        val prefs = InMemorySharedPreferences()
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context
        every { context.getSharedPreferences(any(), any()) } returns prefs
        return AuthSessionViewModel(AuthSessionStore(context))
    }

    @Test
    fun `primera vez al registrar cuenta solicita huella, reapertura entra directo y cerrar sesion reinicia huella`() {
        val vm = createViewModel()

        // Estado inicial sin sesión -> Welcome
        assertEquals(SplashDestination.WELCOME, vm.decideSplashDestination())

        // 1. Primera vez: registro exitoso requiere huella
        val registered = vm.register(
            fullName = "Ana López",
            email = "ana@finwise.app",
            phone = "99887766",
            birthDate = "15/05/1996",
            password = "secreta123",
            confirmPassword = "secreta123",
        )
        assertTrue(registered)
        assertTrue(vm.shouldRequireBiometricNow())
        assertEquals(SplashDestination.BIOMETRIC_VERIFICATION, vm.decideSplashDestination())

        // Completar verificación biométrica
        vm.completeBiometricVerification()
        assertFalse(vm.shouldRequireBiometricNow())

        // 2. Reapertura normal sin cerrar sesión -> entra directo a MAIN_APP sin pedir huella
        assertEquals(SplashDestination.MAIN_APP, vm.decideSplashDestination())

        // 3. Cerrar sesión reinicia estado biométrico para la sesión
        vm.logout()
        assertEquals(SplashDestination.WELCOME, vm.decideSplashDestination())
        assertTrue(vm.shouldRequireBiometricNow())

        // Volver a iniciar sesión desde cero -> exige huella otra vez
        val loggedInAgain = vm.login("ana@finwise.app", "secreta123")
        assertTrue(loggedInAgain)
        assertTrue(vm.shouldRequireBiometricNow())
    }

    @Test
    fun `registro rechaza envio si no se aceptan terminos y politicas`() {
        val vm = createViewModel()

        val registered = vm.register(
            fullName = "Carlos Ruiz",
            email = "carlos@cresci.app",
            phone = "99887766",
            birthDate = "10/03/1995",
            password = "secreta123",
            confirmPassword = "secreta123",
            acceptedTerms = false,
        )

        assertFalse(registered)
        assertEquals(
            "Debes aceptar los Términos de uso y la Política de privacidad.",
            vm.feedback.value.errorMessage,
        )
    }
}
