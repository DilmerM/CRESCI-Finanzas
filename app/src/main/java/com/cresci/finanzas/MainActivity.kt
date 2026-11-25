package com.cresci.finanzas

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cresci.finanzas.core.designsystem.theme.CresciTheme
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.navigation.AppNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Restaurar divisa guardada o mantener Honduras (HNL) por defecto
        val savedCode = getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE)
            .getString("currency_code", "HNL") ?: "HNL"
        CurrencyConfig.setCurrencyByCode(savedCode)

        enableEdgeToEdge()
        setContent {
            CresciTheme {
                AppNavHost()
            }
        }
    }
}
