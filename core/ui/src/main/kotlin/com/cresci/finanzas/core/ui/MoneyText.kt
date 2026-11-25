package com.cresci.finanzas.core.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.cresci.finanzas.core.designsystem.theme.CresciTheme
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.model.Money
import java.util.Locale
import kotlin.math.abs

/**
 * Permite proveer la moneda activa una sola vez en la raíz de la navegación
 * para evitar recolectar [CurrencyConfig.currentCurrencyFlow] en cada celda de lista.
 */
val LocalActiveCurrency = compositionLocalOf<CurrencyInfo?> { null }

/**
 * Composable que muestra un valor [Money] formateado según la moneda activa.
 *
 * - Montos positivos: color verde ([MaterialTheme.colorScheme.primary]).
 * - Montos negativos: color rojo ([MaterialTheme.colorScheme.error]).
 * - Si [color] es distinto de [Color.Unspecified], se usa ese color directamente.
 * - Formato:
 *   - HNL (Honduras) → "L. 15.00"
 *   - USD / MXN / COP → "$15.00"
 *   - EUR → "€15.00"
 *   - GTQ → "Q 15.00"
 */
@Composable
fun MoneyText(
    money: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val activeCurrency = LocalActiveCurrency.current
        ?: CurrencyConfig.currentCurrencyFlow.collectAsState().value
    val formattedText = remember(money.amountMinor, activeCurrency.symbol) {
        money.formatDisplay(activeCurrency)
    }

    val resolvedColor = when {
        color != Color.Unspecified -> color
        money.isNegative()        -> MaterialTheme.colorScheme.error
        else                      -> MaterialTheme.colorScheme.primary
    }

    Text(
        text     = formattedText,
        modifier = modifier,
        style    = style,
        color    = resolvedColor,
    )
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun Money.formatDisplay(activeCurrency: CurrencyInfo): String {
    val absMinor = abs(amountMinor)
    val units = absMinor / 100
    val centavos = (absMinor % 100).toString().padStart(2, '0')
    val sign = if (amountMinor < 0) "-" else ""

    // Siempre usar el símbolo de la moneda activa seleccionada por el usuario
    val sym = activeCurrency.symbol

    val space = if (sym.endsWith(".")) " " else ""
    val formattedUnits = String.format(Locale.US, "%,d", units)
    return "$sign$sym$space$formattedUnits.$centavos"
}

// ── Previews ──────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun MoneyTextPositivePreview() {
    CresciTheme {
        MoneyText(money = Money(amountMinor = 1500, currency = "HNL"))
    }
}

@Preview(showBackground = true)
@Composable
private fun MoneyTextNegativePreview() {
    CresciTheme {
        MoneyText(money = Money(amountMinor = -7550, currency = "HNL"))
    }
}

@Preview(showBackground = true)
@Composable
private fun MoneyTextUsdPreview() {
    CresciTheme {
        MoneyText(money = Money(amountMinor = 9999, currency = "USD"))
    }
}
