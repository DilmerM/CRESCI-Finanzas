package com.cresci.finanzas.core.model

import kotlinx.serialization.Serializable

/**
 * Valor monetario almacenado en centavos (minor units).
 * Nunca se persiste como Double para evitar errores de punto flotante.
 *
 * @param amountMinor cantidad en centavos (p. ej. 1500 = L. 15.00)
 * @param currency    código ISO-4217 (p. ej. "HNL" para Lempira hondureño)
 */
@Serializable
data class Money(
    val amountMinor: Long,
    val currency: String = "HNL",
) {
    init {
        require(currency.length == 3) { "currency debe ser un código ISO-4217 de 3 letras" }
    }

    operator fun plus(other: Money): Money {
        return copy(amountMinor = amountMinor + other.amountMinor)
    }

    operator fun minus(other: Money): Money {
        return copy(amountMinor = amountMinor - other.amountMinor)
    }

    fun isPositive() = amountMinor > 0
    fun isNegative() = amountMinor < 0
    fun isZero()     = amountMinor == 0L

    /** Representación legible formateada. */
    override fun toString(): String {
        val absMinor = kotlin.math.abs(amountMinor)
        val units = absMinor / 100
        val centavos = (absMinor % 100).toString().padStart(2, '0')
        val sign = if (amountMinor < 0) "-" else ""
        val sym = when (currency) {
            "HNL" -> "L."
            "USD", "MXN", "COP" -> "$"
            "GTQ" -> "Q"
            "NIO" -> "C$"
            "CRC" -> "₡"
            "EUR" -> "€"
            else -> CurrencyConfig.currentSymbol
        }
        val space = if (sym.endsWith(".")) " " else ""
        return "$sign$sym$space$units.$centavos"
    }
}
