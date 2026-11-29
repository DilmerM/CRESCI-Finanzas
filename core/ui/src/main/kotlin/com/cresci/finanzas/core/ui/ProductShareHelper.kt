package com.cresci.finanzas.core.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.cresci.finanzas.core.model.InventoryProduct
import java.io.File

/**
 * Comparte un producto (con su imagen local si existe, nombre, precio y stock)
 * directamente hacia WhatsApp, o mediante el selector de apps si WhatsApp no está disponible.
 */
fun shareProductViaWhatsApp(
    context: Context,
    product: InventoryProduct,
    currencySymbol: String,
) {
    val priceFormatted = String.format("%.2f", product.unitPrice.amountMinor / 100.0)
    val message = buildString {
        append("*${product.name}*\n")
        if (product.description.isNotBlank()) {
            append("${product.description}\n")
        }
        if (product.category.isNotBlank() && !product.category.equals("General", ignoreCase = true)) {
            append("Categoría: ${product.category}\n")
        }
        if (product.sku.isNotBlank()) {
            append("Código: ${product.sku}\n")
        }
        append("Precio: *$currencySymbol$priceFormatted* / ${product.unit}\n")
        append(
            when {
                product.stock <= 0 -> "Bajo pedido / Consultar disponibilidad"
                product.minStock > 0 && product.stock <= product.minStock ->
                    "¡Últimas ${product.stock} ${product.unit} disponibles!"
                else -> "Disponible: ${product.stock} ${product.unit}"
            }
        )
    }

    val imageUris = product.imagePaths
        .mapNotNull { path -> File(path).takeIf { it.exists() } }
        .mapNotNull { file ->
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }

    val baseIntent = if (imageUris.size > 1) {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_TEXT, message)
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(imageUris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, message)
            val singleUri = imageUris.firstOrNull()
            if (singleUri != null) {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, singleUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
        }
    }

    val launchedWhatsApp = listOf("com.whatsapp", "com.whatsapp.w4b").any { pkg ->
        runCatching {
            context.startActivity(Intent(baseIntent).apply { setPackage(pkg) })
            true
        }.getOrDefault(false)
    }

    if (!launchedWhatsApp) {
        runCatching {
            context.startActivity(Intent.createChooser(baseIntent, "Compartir ${product.name}"))
        }.onFailure {
            Toast.makeText(context, "No se pudo abrir WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }
}
