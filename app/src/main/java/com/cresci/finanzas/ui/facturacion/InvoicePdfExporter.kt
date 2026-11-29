package com.cresci.finanzas.ui.facturacion

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.R as AppR
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object InvoicePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun exportAndShare(
        context: Context,
        invoice: InvoiceRecord,
        businessName: String,
        currency: CurrencyInfo,
    ) {
        val file = createInvoicePdfFile(context, invoice, businessName, currency)
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Factura ${invoice.folio} - $businessName")
            putExtra(
                Intent.EXTRA_TEXT,
                "Adjunto comprobante ${invoice.folio} emitido por $businessName por un total de ${formatMoney(invoice.totalMinor, currency)}."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir Factura ${invoice.folio}"))
    }

    fun exportAndShareWhatsApp(
        context: Context,
        invoice: InvoiceRecord,
        businessName: String,
        currency: CurrencyInfo,
    ) {
        val file = createInvoicePdfFile(context, invoice, businessName, currency)
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return

        val totalStr = formatMoney(invoice.totalMinor, currency)
        val addressPart = if (invoice.customerAddress.isNotBlank()) {
            " Entrega en: ${invoice.customerAddress}."
        } else {
            ""
        }
        val caption = "Hola ${invoice.customerName}, adjunto tu factura PDF ${invoice.folio} de $businessName por $totalStr.$addressPart Sello: ${invoice.fiscalUuid}"

        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage(pkg)
            }
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return
        }

        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(fallback, "Enviar Factura ${invoice.folio} en PDF"))
        }.onFailure {
            Toast.makeText(context, "No se pudo compartir la factura en PDF", Toast.LENGTH_SHORT).show()
        }
    }

    fun printInvoice(
        context: Context,
        invoice: InvoiceRecord,
        businessName: String,
        currency: CurrencyInfo,
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Servicio de impresión no disponible", Toast.LENGTH_SHORT).show()
            return
        }

        val pdfFile = createInvoicePdfFile(context, invoice, businessName, currency)
        val jobName = "Factura_${invoice.folio}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("CRESCI_${invoice.folio}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.message)
                }
            }
        }

        runCatching {
            printManager.print(
                jobName,
                adapter,
                PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .build(),
            )
        }.onFailure {
            Toast.makeText(context, "No se pudo abrir la vista de impresión", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createInvoicePdfFile(
        context: Context,
        invoice: InvoiceRecord,
        businessName: String,
        currency: CurrencyInfo,
    ): File {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "CRESCI_Facturas")
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, "CRESCI_${invoice.folio}.pdf")
        writePdf(context, file, invoice, businessName, currency)
        return file
    }

    private fun writePdf(
        context: Context,
        file: File,
        invoice: InvoiceRecord,
        businessName: String,
        currency: CurrencyInfo,
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val navy = Color.parseColor("#0B3D63")
        val green = Color.parseColor("#2CA547")
        val slate = Color.parseColor("#64748B")
        val border = Color.parseColor("#E2E8F0")
        val lightGreen = Color.parseColor("#EAF7EE")
        val lightBg = Color.parseColor("#F8FAFC")

        // Header band
        val headerPaint = Paint().apply { color = lightGreen }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, headerPaint)

        // Logo CRESCI
        val logoBmp = runCatching {
            BitmapFactory.decodeResource(context.resources, AppR.drawable.cresci_launcher_logo)
        }.getOrNull()
        if (logoBmp != null) {
            val logoH = 54f
            val logoW = logoBmp.width.toFloat() / logoBmp.height.toFloat().coerceAtLeast(1f) * logoH
            val scaled = Bitmap.createScaledBitmap(logoBmp, logoW.toInt().coerceAtLeast(1), logoH.toInt(), true)
            canvas.drawBitmap(scaled, MARGIN, 30f, null)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 10.5f
            textAlign = Paint.Align.RIGHT
        }
        val rightX = PAGE_WIDTH - MARGIN
        canvas.drawText("FACTURA ELECTRÓNICA", rightX, 46f, titlePaint)
        canvas.drawText("Folio: ${invoice.folio}", rightX, 64f, subPaint)
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(invoice.createdAtEpochMs))
        canvas.drawText("Emisión: $dateStr", rightX, 80f, subPaint)
        canvas.drawText("Estado: ${invoice.status.label}", rightX, 96f, subPaint.apply {
            color = if (invoice.status == InvoiceStatus.ISSUED) green else Color.parseColor("#E53935")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })

        var y = 144f
        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
        }

        // Emisor & Receptor boxes
        val boxPaint = Paint().apply {
            color = lightBg
            style = Paint.Style.FILL
        }
        val boxStroke = Paint().apply {
            color = border
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val midX = PAGE_WIDTH / 2f + 10f
        val maxReceptorWidth = (PAGE_WIDTH - MARGIN - 12f) - midX

        val addrLines = if (invoice.customerAddress.isNotBlank()) {
            wrapText("Dir: ${invoice.customerAddress}", bodyPaint, maxReceptorWidth, maxLines = 2)
        } else {
            emptyList()
        }
        val receptorExtraLines = (if (invoice.customerPhone.isNotBlank()) 1 else 0) + addrLines.size
        val boxHeight = (82f + receptorExtraLines * 15f).coerceAtLeast(92f)

        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + boxHeight)
        canvas.drawRoundRect(boxRect, 10f, 10f, boxPaint)
        canvas.drawRoundRect(boxRect, 10f, 10f, boxStroke)

        canvas.drawText("EMISOR", MARGIN + 14f, y + 20f, leftPaint)
        canvas.drawText(ellipsizeText(businessName, bodyPaint, midX - MARGIN - 24f), MARGIN + 14f, y + 38f, bodyPaint)
        canvas.drawText("Moneda: ${currency.name} (${currency.code})", MARGIN + 14f, y + 54f, bodyPaint)
        canvas.drawText(
            "UUID: ${invoice.fiscalUuid}",
            MARGIN + 14f,
            y + 70f,
            Paint(bodyPaint).apply { textSize = 8.5f; color = slate },
        )

        var ry = y + 20f
        canvas.drawText("RECEPTOR", midX, ry, leftPaint)
        ry += 18f
        canvas.drawText(ellipsizeText(invoice.customerName, bodyPaint, maxReceptorWidth), midX, ry, bodyPaint)
        ry += 16f
        val taxLabel = if (invoice.customerTaxId.isNotBlank()) "RTN / RFC: ${invoice.customerTaxId}" else "Consumidor Final"
        canvas.drawText(ellipsizeText(taxLabel, bodyPaint, maxReceptorWidth), midX, ry, bodyPaint)
        if (invoice.customerPhone.isNotBlank()) {
            ry += 16f
            canvas.drawText(ellipsizeText("Tel: ${invoice.customerPhone}", bodyPaint, maxReceptorWidth), midX, ry, bodyPaint)
        }
        addrLines.forEach { line ->
            ry += 15f
            canvas.drawText(line, midX, ry, bodyPaint)
        }

        y += boxHeight + 20f

        // Table header
        val tblHeaderPaint = Paint().apply { color = navy }
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f), 6f, 6f, tblHeaderPaint)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val thRight = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("DESCRIPCIÓN", MARGIN + 10f, y + 17f, thPaint)
        canvas.drawText("CANT.", MARGIN + 300f, y + 17f, thRight)
        canvas.drawText("P. UNIT", MARGIN + 410f, y + 17f, thRight)
        canvas.drawText("IMPORTE", PAGE_WIDTH - MARGIN - 10f, y + 17f, thRight)

        y += 38f
        val tdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val tdRight = Paint(tdPaint).apply { textAlign = Paint.Align.RIGHT }
        val linePaint = Paint().apply {
            color = border
            strokeWidth = 1f
        }

        invoice.items.forEach { item ->
            canvas.drawText(ellipsizeText(item.description, tdPaint, 240f), MARGIN + 10f, y, tdPaint)
            canvas.drawText(item.quantity.toString(), MARGIN + 300f, y, tdRight)
            canvas.drawText(formatMoney(item.unitPriceMinor, currency), MARGIN + 410f, y, tdRight)
            canvas.drawText(formatMoney(item.lineTotalMinor, currency), PAGE_WIDTH - MARGIN - 10f, y, tdRight)
            canvas.drawLine(MARGIN, y + 8f, PAGE_WIDTH - MARGIN, y + 8f, linePaint)
            y += 24f
        }

        y += 14f
        val totLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }
        val totValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        val labelX = PAGE_WIDTH - MARGIN - 110f
        val valX = PAGE_WIDTH - MARGIN - 10f
        canvas.drawText("Subtotal:", labelX, y, totLabelPaint)
        canvas.drawText(formatMoney(invoice.subtotalMinor, currency), valX, y, totValPaint)
        y += 18f
        canvas.drawText("Impuesto (${invoice.taxRatePercent}%):", labelX, y, totLabelPaint)
        canvas.drawText(formatMoney(invoice.taxMinor, currency), valX, y, totValPaint)
        y += 24f

        canvas.drawText("TOTAL:", labelX, y, totLabelPaint.apply {
            color = navy
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        canvas.drawText(formatMoney(invoice.totalMinor, currency), valX, y, totValPaint.apply {
            color = green
            textSize = 14f
        })

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Documento generado con CRESCI Finanzas • Sello Digital: ${invoice.fiscalUuid}",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 32f,
            footerPaint,
        )

        doc.finishPage(page)
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
    }

    fun formatMoney(minor: Long, currency: CurrencyInfo): String =
        "${currency.symbol} ${String.format(Locale.US, "%,.2f", minor / 100.0)}"

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "..."
        val targetWidth = (maxWidth - paint.measureText(ellipsis)).coerceAtLeast(10f)
        val count = paint.breakText(text, true, targetWidth, null)
        return text.take(count.coerceAtLeast(1)) + ellipsis
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val result = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.isNotEmpty() && result.size < maxLines) {
            if (paint.measureText(remaining) <= maxWidth) {
                result.add(remaining)
                remaining = ""
                break
            }
            if (result.size == maxLines - 1) {
                result.add(ellipsizeText(remaining, paint, maxWidth))
                remaining = ""
                break
            }
            var count = paint.breakText(remaining, true, maxWidth, null)
            val spaceIdx = remaining.lastIndexOf(' ', (count - 1).coerceAtLeast(0))
            if (spaceIdx > 0) count = spaceIdx
            result.add(remaining.substring(0, count).trimEnd())
            remaining = remaining.substring(count).trimStart()
        }
        return result
    }
}
