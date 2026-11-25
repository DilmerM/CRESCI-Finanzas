package com.cresci.finanzas.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/**
 * Información de una moneda soportada por la aplicación.
 */
@Serializable
data class CurrencyInfo(
    val code: String,       // Ej: "HNL"
    val symbol: String,     // Ej: "L."
    val name: String,       // Ej: "Lempira hondureño"
    val country: String,    // Ej: "Honduras"
    val flagEmoji: String,  // Ej: "🇭🇳"
)

/**
 * Configuración global de moneda de CRESCI Finanzas.
 * Por defecto está configurada en la divisa de Honduras (HNL - Lempira).
 */
object CurrencyConfig {
    val AVAILABLE_CURRENCIES: List<CurrencyInfo> = listOf(
        CurrencyInfo(
            code = "HNL",
            symbol = "L.",
            name = "Lempira hondureño",
            country = "Honduras",
            flagEmoji = "🇭🇳"
        ),
        CurrencyInfo(
            code = "USD",
            symbol = "$",
            name = "Dólar estadounidense",
            country = "EE. UU. / El Salvador / Panamá",
            flagEmoji = "🇺🇸"
        ),
        CurrencyInfo(
            code = "MXN",
            symbol = "$",
            name = "Peso mexicano",
            country = "México",
            flagEmoji = "🇲🇽"
        ),
        CurrencyInfo(
            code = "GTQ",
            symbol = "Q",
            name = "Quetzal guatemalteco",
            country = "Guatemala",
            flagEmoji = "🇬🇹"
        ),
        CurrencyInfo(
            code = "NIO",
            symbol = "C$",
            name = "Córdoba nicaragüense",
            country = "Nicaragua",
            flagEmoji = "🇳🇮"
        ),
        CurrencyInfo(
            code = "CRC",
            symbol = "₡",
            name = "Colón costarricense",
            country = "Costa Rica",
            flagEmoji = "🇨🇷"
        ),
        CurrencyInfo(
            code = "EUR",
            symbol = "€",
            name = "Euro",
            country = "Unión Europea",
            flagEmoji = "🇪🇺"
        ),
        CurrencyInfo(
            code = "COP",
            symbol = "$",
            name = "Peso colombiano",
            country = "Colombia",
            flagEmoji = "🇨🇴"
        ),
    )

    // Por defecto: Honduras (HNL)
    private val _currentCurrency = MutableStateFlow(AVAILABLE_CURRENCIES[0])
    val currentCurrencyFlow: StateFlow<CurrencyInfo> = _currentCurrency.asStateFlow()

    var currentCurrency: CurrencyInfo
        get() = _currentCurrency.value
        set(value) {
            _currentCurrency.value = value
        }

    val currentCode: String get() = _currentCurrency.value.code
    val currentSymbol: String get() = _currentCurrency.value.symbol

    fun setCurrencyByCode(code: String) {
        val found = AVAILABLE_CURRENCIES.find { it.code.equals(code, ignoreCase = true) }
        if (found != null) {
            _currentCurrency.value = found
        }
    }
}
