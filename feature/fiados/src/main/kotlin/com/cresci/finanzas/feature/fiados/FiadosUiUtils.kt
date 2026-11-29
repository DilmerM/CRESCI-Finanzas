package com.cresci.finanzas.feature.fiados

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.ui.MoneyText
import kotlinx.datetime.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

internal val FiadosNavy = Color(0xFF0B3D63)
internal val FiadosGreen = Color(0xFF2CA547)
internal val FiadosTeal = Color(0xFF107F8D)
internal val FiadosRed = Color(0xFFE53935)
internal val FiadosWhatsAppGreen = Color(0xFF1E9E52)
internal val FiadosBg = Color(0xFFF6F8FA)
internal val FiadosCardBorder = Color(0xFFE2E8F0)

private val fiadosEsHnLocale: Locale = Locale.forLanguageTag("es-HN")
private val fiadosDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", fiadosEsHnLocale)

internal fun formatFiadosDate(date: LocalDate): String {
    val javaDate = java.time.LocalDate.of(date.year, date.monthNumber, date.dayOfMonth)
    return javaDate.format(fiadosDateFormatter)
}

internal fun customerInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

internal fun formatMoneyPlain(money: Money, currency: CurrencyInfo): String {
    val absMinor = abs(money.amountMinor)
    val sym = currency.symbol
    val space = if (sym.endsWith(".")) " " else ""
    val formatted = String.format(Locale.US, "%,.2f", absMinor / 100.0)
    val sign = if (money.amountMinor < 0) "-" else ""
    return "$sign$sym$space$formatted"
}

internal fun currentDayGreeting(hourOfDay: Int = java.time.LocalTime.now().hour): String =
    when (hourOfDay) {
        in 5..11 -> "buenos días"
        in 12..18 -> "buenas tardes"
        else -> "buenas noches"
    }

internal fun formatReminderLempiras(money: Money, currency: CurrencyInfo): String {
    val absMinor = abs(money.amountMinor)
    val formatted = String.format(Locale.US, "%,.2f", absMinor / 100.0)
    val sign = if (money.amountMinor < 0) "-" else ""
    val symbol = if (currency.code.equals("HNL", ignoreCase = true)) "L" else currency.symbol
    return "$sign$symbol $formatted"
}

internal fun resolveBusinessName(context: Context): String {
    val prefs = context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE)
    return prefs.getString("user_name", null)
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: "CRESCI Finanzas"
}

internal fun buildFiadoReminderMessage(
    customerName: String,
    balance: Money,
    businessName: String,
    currency: CurrencyInfo,
    greeting: String = currentDayGreeting(),
): String {
    val cleanName = customerName.trim().ifBlank { "cliente" }
    val formattedDebt = formatReminderLempiras(balance, currency)
    return if (balance.amountMinor > 0L) {
        "Hola, $greeting, estimado(a) $cleanName. Le saludamos cordialmente de parte de $businessName. Pasamos a saludarle y recordarle amablemente su cuenta de fiado: a la fecha nos debe $formattedDebt. Agradecemos mucho su atención y preferencia. ¡Que tenga un excelente día!"
    } else {
        "Hola, $greeting, estimado(a) $cleanName. Le saludamos cordialmente de parte de $businessName para desearle un excelente día y confirmar que su cuenta de fiado se encuentra al día ($formattedDebt). ¡Muchas gracias por su preferencia!"
    }
}

internal fun buildBulkFiadoSummaryMessage(
    debtors: List<CustomerWithBalance>,
    businessName: String,
    currency: CurrencyInfo,
    greeting: String = currentDayGreeting(),
): String = buildString {
    appendLine("Hola, $greeting. Les saludamos cordialmente de parte de $businessName.")
    appendLine("Compartimos el recordatorio amable de cuentas de fiado pendientes:")
    appendLine()
    debtors.forEach { item ->
        val debt = formatReminderLempiras(item.balance, currency)
        appendLine("• Estimado(a) ${item.customer.name}, su cuenta de fiado: nos debe $debt")
    }
    appendLine()
    append("¡Muchas gracias por su atención y preferencia!")
}

internal fun openWhatsAppReminder(
    context: Context,
    customer: Customer,
    balance: Money,
    currency: CurrencyInfo,
    greetingOverride: String? = null,
) {
    val cleanDigits = customer.phone.filter { it.isDigit() }
    val businessName = resolveBusinessName(context)
    val message = buildFiadoReminderMessage(
        customerName = customer.name,
        balance = balance,
        businessName = businessName,
        currency = currency,
        greeting = greetingOverride ?: currentDayGreeting(),
    )

    if (cleanDigits.isNotBlank()) {
        val url = "https://wa.me/$cleanDigits?text=${Uri.encode(message)}"
        val launched = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            true
        }.getOrDefault(false)
        if (!launched) {
            shareTextViaWhatsAppOrChooser(context, message)
        }
    } else {
        Toast.makeText(
            context,
            "Sin teléfono guardado: selecciona el contacto en WhatsApp",
            Toast.LENGTH_SHORT,
        ).show()
        shareTextViaWhatsAppOrChooser(context, message)
    }
}

internal fun shareTextViaWhatsAppOrChooser(context: Context, message: String) {
    val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in packages) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage(pkg)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) return
    }

    val generic = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching {
        context.startActivity(Intent.createChooser(generic, "Enviar recordatorio por"))
    }.onFailure {
        Toast.makeText(context, "No se pudo abrir WhatsApp en este dispositivo", Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun FiadosSummaryMetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    money: Money,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, FiadosCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FiadosNavy.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MoneyText(
                money = money,
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = valueColor,
            )
        }
    }
}
