package com.cresci.finanzas.core.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.cresci.finanzas.core.designsystem.theme.CresciTheme
import com.cresci.finanzas.core.model.CurrencyConfig

/**
 * Campo de texto numérico para ingresar montos en la divisa activa.
 *
 * - Solo acepta dígitos y un único punto decimal.
 * - El teclado se abre en modo decimal ([KeyboardType.Decimal]).
 * - Muestra estado de error con [isError].
 */
@Composable
fun AmountInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Monto",
    isError: Boolean = false,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()

    OutlinedTextField(
        value         = value,
        onValueChange = { nueva ->
            // Filtrar: solo dígitos y un punto decimal
            val filtrada = nueva.filter { it.isDigit() || it == '.' }
            val puntosCount = filtrada.count { it == '.' }
            if (puntosCount <= 1) onValueChange(filtrada)
        },
        modifier      = modifier,
        label         = { Text(label) },
        isError       = isError,
        singleLine    = true,
        shape         = shape,
        colors        = colors,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        leadingIcon   = { Text(activeCurrency.symbol) },
        supportingText = if (isError) {
            { Text("Ingresa un monto válido") }
        } else null,
    )
}

// ── Previews ──────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun AmountInputFieldPreview() {
    CresciTheme {
        AmountInputField(value = "150.00", onValueChange = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun AmountInputFieldErrorPreview() {
    CresciTheme {
        AmountInputField(value = "", onValueChange = {}, isError = true)
    }
}
