package com.cresci.finanzas.feature.inventario

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Environment
import androidx.core.content.FileProvider
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.StockMovement
import com.cresci.finanzas.core.model.StockMovementType
import com.cresci.finanzas.core.ui.R as CoreUiR
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class InventoryReportKind(val title: String) {
    GENERAL("Inventario General"),
    VALUED("Inventario Valorizado"),
    MOVEMENTS("Historial de Movimientos"),
    CRITICAL("Productos Críticos"),
}

enum class ReportExportFormat(val ext: String, val mime: String, val label: String) {
    CSV("csv", "text/csv", "CSV"),
    PDF("pdf", "application/pdf", "PDF"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Excel (.xlsx)"),
}

private data class PdfColumnSpec(
    val title: String,
    val weight: Float,
    val alignRight: Boolean = false,
)

private data class PdfRowCell(
    val text: String,
    val color: Int? = null,
    val bold: Boolean = false,
)

private data class PdfInventoryMetrics(
    val activeCount: Int,
    val archivedCount: Int,
    val totalUnits: Int,
    val totalCostVal: Double,
    val totalSaleVal: Double,
    val potentialProfit: Double,
    val marginPct: Double,
    val outOfStockCount: Int,
    val lowStockCount: Int,
    val restockEstimatedCost: Double,
    val salesCount: Int,
    val salesUnits: Int,
    val entriesCount: Int,
    val entriesUnits: Int,
    val adjustmentsCount: Int,
    val topProductLine: String?,
)

object InventoryReportExporter {

    fun exportAndShare(
        context: Context,
        kind: InventoryReportKind,
        format: ReportExportFormat,
        products: List<InventoryProduct>,
        movements: List<StockMovement>,
        currency: CurrencyInfo,
    ): File {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "CRESCI_Reportes")
        if (!dir.exists()) dir.mkdirs()

        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val file = File(dir, "CRESCI_${kind.name.lowercase()}_$stamp.${format.ext}")

        val rows = buildTableRows(kind, products, movements, currency)

        when (format) {
            ReportExportFormat.CSV -> writeCsv(file, rows)
            ReportExportFormat.PDF -> writePdf(context, file, kind, products, movements, currency)
            ReportExportFormat.XLSX -> writeXlsx(file, kind.title, rows)
        }

        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()

        if (uri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = format.mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Reporte CRESCI - ${kind.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir ${kind.title}"))
        }

        return file
    }

    private fun buildTableRows(
        kind: InventoryReportKind,
        products: List<InventoryProduct>,
        movements: List<StockMovement>,
        currency: CurrencyInfo,
    ): List<List<String>> {
        val active = products.filter { !it.isArchived }
        return when (kind) {
            InventoryReportKind.GENERAL -> {
                val header = listOf(
                    "Producto",
                    "Categoría",
                    "SKU",
                    "Stock",
                    "Mín.",
                    "Costo (${currency.symbol})",
                    "Precio (${currency.symbol})",
                    "Estado",
                )
                val data = active.map {
                    val status = when {
                        it.stock <= 0 -> "AGOTADO"
                        it.stock <= it.minStock -> "STOCK BAJO"
                        else -> "OK"
                    }
                    listOf(
                        it.name,
                        it.category,
                        it.sku.ifBlank { "-" },
                        "${it.stock} ${it.unit}",
                        it.minStock.toString(),
                        String.format(Locale.US, "%.2f", it.costPrice.amountMinor / 100.0),
                        String.format(Locale.US, "%.2f", it.unitPrice.amountMinor / 100.0),
                        status,
                    )
                }
                listOf(header) + data
            }

            InventoryReportKind.VALUED -> {
                val header = listOf(
                    "Producto",
                    "Stock",
                    "Costo Unit.",
                    "Precio Venta",
                    "Valor Costo",
                    "Valor Venta",
                    "Ganancia Est.",
                )
                val data = active.map {
                    val cost = it.costPrice.amountMinor / 100.0
                    val sale = it.unitPrice.amountMinor / 100.0
                    val costTotal = cost * it.stock
                    val saleTotal = sale * it.stock
                    listOf(
                        it.name,
                        it.stock.toString(),
                        String.format(Locale.US, "%.2f", cost),
                        String.format(Locale.US, "%.2f", sale),
                        String.format(Locale.US, "%.2f", costTotal),
                        String.format(Locale.US, "%.2f", saleTotal),
                        String.format(Locale.US, "%.2f", saleTotal - costTotal),
                    )
                }
                listOf(header) + data
            }

            InventoryReportKind.MOVEMENTS -> {
                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                val header = listOf("Fecha", "Producto", "Tipo", "Cantidad", "Motivo", "Usuario")
                val data = movements.map {
                    listOf(
                        sdf.format(Date(it.createdAtEpochMs)),
                        it.productName,
                        it.type.label,
                        if (it.quantityDelta > 0) "+${it.quantityDelta}" else it.quantityDelta.toString(),
                        it.reason.ifBlank { "-" },
                        it.userName,
                    )
                }
                listOf(header) + data
            }

            InventoryReportKind.CRITICAL -> {
                val header = listOf(
                    "Producto",
                    "Categoría",
                    "Actual",
                    "Mínimo",
                    "Faltante",
                    "Costo Repos.",
                    "Estado",
                )
                val data = active.filter { it.stock <= it.minStock }.map {
                    val missing = (it.minStock - it.stock).coerceAtLeast(1)
                    val restockCost = (it.costPrice.amountMinor / 100.0) * missing
                    listOf(
                        it.name,
                        it.category,
                        it.stock.toString(),
                        it.minStock.toString(),
                        missing.toString(),
                        String.format(Locale.US, "%.2f", restockCost),
                        if (it.stock <= 0) "AGOTADO" else "STOCK BAJO",
                    )
                }
                listOf(header) + data
            }
        }
    }

    private fun writeCsv(file: File, rows: List<List<String>>) {
        val sb = StringBuilder()
        rows.forEach { row ->
            sb.append(row.joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }).append("\n")
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
    }

    private fun computeMetrics(
        products: List<InventoryProduct>,
        movements: List<StockMovement>,
        currency: CurrencyInfo,
    ): PdfInventoryMetrics {
        val active = products.filter { !it.isArchived }
        val archivedCount = products.count { it.isArchived }
        val totalUnits = active.sumOf { it.stock.coerceAtLeast(0) }
        val totalCostVal = active.sumOf { (it.costPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0) }
        val totalSaleVal = active.sumOf { (it.unitPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0) }
        val potentialProfit = totalSaleVal - totalCostVal
        val marginPct = if (totalSaleVal > 0.0) (potentialProfit / totalSaleVal) * 100.0 else 0.0

        val outOfStock = active.count { it.stock <= 0 }
        val lowStock = active.count { it.stock in 1..it.minStock }
        val restockCost = active.filter { it.stock <= it.minStock }.sumOf {
            val missing = (it.minStock - it.stock).coerceAtLeast(1)
            (it.costPrice.amountMinor / 100.0) * missing
        }

        val salesMovs = movements.filter { it.type == StockMovementType.SALE }
        val entryMovs = movements.filter { it.type == StockMovementType.ENTRY }
        val adjMovs = movements.filter { it.type == StockMovementType.ADJUSTMENT }

        val topProd = active.maxByOrNull { (it.unitPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0) }
        val topLine = topProd?.let {
            val valSale = (it.unitPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0)
            "${it.name} (${it.stock} ${it.unit} · ${currency.symbol} ${formatMoney(valSale)})"
        }

        return PdfInventoryMetrics(
            activeCount = active.size,
            archivedCount = archivedCount,
            totalUnits = totalUnits,
            totalCostVal = totalCostVal,
            totalSaleVal = totalSaleVal,
            potentialProfit = potentialProfit,
            marginPct = marginPct,
            outOfStockCount = outOfStock,
            lowStockCount = lowStock,
            restockEstimatedCost = restockCost,
            salesCount = salesMovs.size,
            salesUnits = salesMovs.sumOf { (-it.quantityDelta).coerceAtLeast(0) },
            entriesCount = entryMovs.size,
            entriesUnits = entryMovs.sumOf { it.quantityDelta.coerceAtLeast(0) },
            adjustmentsCount = adjMovs.size,
            topProductLine = topLine,
        )
    }

    private fun buildPdfTableSpecAndRows(
        kind: InventoryReportKind,
        products: List<InventoryProduct>,
        movements: List<StockMovement>,
        currency: CurrencyInfo,
    ): Triple<List<PdfColumnSpec>, List<List<PdfRowCell>>, List<PdfRowCell>> {
        val navy = Color.rgb(11, 61, 99)
        val green = Color.rgb(44, 165, 71)
        val red = Color.rgb(229, 57, 53)
        val amber = Color.rgb(217, 119, 6)
        val darkGray = Color.rgb(51, 65, 85)

        val active = products.filter { !it.isArchived }
        val sym = currency.symbol

        return when (kind) {
            InventoryReportKind.GENERAL -> {
                val cols = listOf(
                    PdfColumnSpec("Producto", 0.25f),
                    PdfColumnSpec("Categoría", 0.14f),
                    PdfColumnSpec("SKU", 0.12f),
                    PdfColumnSpec("Stock", 0.10f, alignRight = true),
                    PdfColumnSpec("Mín.", 0.07f, alignRight = true),
                    PdfColumnSpec("Costo", 0.10f, alignRight = true),
                    PdfColumnSpec("Precio", 0.10f, alignRight = true),
                    PdfColumnSpec("Estado", 0.12f, alignRight = true),
                )
                val rows = active.map { prod ->
                    val statusText: String
                    val statusColor: Int
                    when {
                        prod.stock <= 0 -> {
                            statusText = "AGOTADO"
                            statusColor = red
                        }
                        prod.stock <= prod.minStock -> {
                            statusText = "BAJO"
                            statusColor = amber
                        }
                        else -> {
                            statusText = "OK"
                            statusColor = green
                        }
                    }
                    listOf(
                        PdfRowCell(prod.name, navy, bold = true),
                        PdfRowCell(prod.category, darkGray),
                        PdfRowCell(prod.sku.ifBlank { "-" }, darkGray),
                        PdfRowCell("${prod.stock} ${prod.unit}", darkGray, bold = true),
                        PdfRowCell(prod.minStock.toString(), darkGray),
                        PdfRowCell("$sym${formatMoney(prod.costPrice.amountMinor / 100.0)}", darkGray),
                        PdfRowCell("$sym${formatMoney(prod.unitPrice.amountMinor / 100.0)}", navy, bold = true),
                        PdfRowCell(statusText, statusColor, bold = true),
                    )
                }
                val totalUnits = active.sumOf { it.stock.coerceAtLeast(0) }
                val totalCost = active.sumOf { (it.costPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0) }
                val totalSale = active.sumOf { (it.unitPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0) }
                val totals = listOf(
                    PdfRowCell("TOTAL (${active.size} prod.)", navy, bold = true),
                    PdfRowCell("", navy),
                    PdfRowCell("", navy),
                    PdfRowCell("$totalUnits uds", navy, bold = true),
                    PdfRowCell("", navy),
                    PdfRowCell("$sym${formatMoney(totalCost)}", navy, bold = true),
                    PdfRowCell("$sym${formatMoney(totalSale)}", green, bold = true),
                    PdfRowCell("", navy),
                )
                Triple(cols, rows, totals)
            }

            InventoryReportKind.VALUED -> {
                val cols = listOf(
                    PdfColumnSpec("Producto", 0.27f),
                    PdfColumnSpec("Stock", 0.09f, alignRight = true),
                    PdfColumnSpec("Costo U.", 0.12f, alignRight = true),
                    PdfColumnSpec("Precio V.", 0.12f, alignRight = true),
                    PdfColumnSpec("Val. Costo", 0.13f, alignRight = true),
                    PdfColumnSpec("Val. Venta", 0.14f, alignRight = true),
                    PdfColumnSpec("Ganancia", 0.13f, alignRight = true),
                )
                val rows = active.map { prod ->
                    val cost = prod.costPrice.amountMinor / 100.0
                    val sale = prod.unitPrice.amountMinor / 100.0
                    val costTotal = cost * prod.stock.coerceAtLeast(0)
                    val saleTotal = sale * prod.stock.coerceAtLeast(0)
                    val profit = saleTotal - costTotal
                    listOf(
                        PdfRowCell(prod.name, navy, bold = true),
                        PdfRowCell(prod.stock.toString(), darkGray, bold = true),
                        PdfRowCell("$sym${formatMoney(cost)}", darkGray),
                        PdfRowCell("$sym${formatMoney(sale)}", darkGray),
                        PdfRowCell("$sym${formatMoney(costTotal)}", darkGray),
                        PdfRowCell("$sym${formatMoney(saleTotal)}", navy, bold = true),
                        PdfRowCell("$sym${formatMoney(profit)}", if (profit >= 0) green else red, bold = true),
                    )
                }
                val totalUnits = active.sumOf { it.stock.coerceAtLeast(0) }
                val totalCost = active.sumOf { (it.costPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0) }
                val totalSale = active.sumOf { (it.unitPrice.amountMinor / 100.0) * it.stock.coerceAtLeast(0) }
                val totalProfit = totalSale - totalCost
                val totals = listOf(
                    PdfRowCell("TOTAL VALORIZADO", navy, bold = true),
                    PdfRowCell("$totalUnits", navy, bold = true),
                    PdfRowCell("", navy),
                    PdfRowCell("", navy),
                    PdfRowCell("$sym${formatMoney(totalCost)}", navy, bold = true),
                    PdfRowCell("$sym${formatMoney(totalSale)}", navy, bold = true),
                    PdfRowCell("$sym${formatMoney(totalProfit)}", green, bold = true),
                )
                Triple(cols, rows, totals)
            }

            InventoryReportKind.MOVEMENTS -> {
                val sdf = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                val cols = listOf(
                    PdfColumnSpec("Fecha", 0.15f),
                    PdfColumnSpec("Producto", 0.25f),
                    PdfColumnSpec("Tipo", 0.14f),
                    PdfColumnSpec("Cant.", 0.09f, alignRight = true),
                    PdfColumnSpec("Motivo", 0.23f),
                    PdfColumnSpec("Usuario", 0.14f),
                )
                val rows = movements.map { mov ->
                    val typeColor = when (mov.type) {
                        StockMovementType.ENTRY -> green
                        StockMovementType.SALE -> navy
                        StockMovementType.ADJUSTMENT -> amber
                    }
                    val qtyText = if (mov.quantityDelta > 0) "+${mov.quantityDelta}" else mov.quantityDelta.toString()
                    listOf(
                        PdfRowCell(sdf.format(Date(mov.createdAtEpochMs)), darkGray),
                        PdfRowCell(mov.productName, navy, bold = true),
                        PdfRowCell(mov.type.label, typeColor, bold = true),
                        PdfRowCell(qtyText, if (mov.quantityDelta >= 0) green else red, bold = true),
                        PdfRowCell(mov.reason.ifBlank { "-" }, darkGray),
                        PdfRowCell(mov.userName, darkGray),
                    )
                }
                val netDelta = movements.sumOf { it.quantityDelta }
                val totals = listOf(
                    PdfRowCell("TOTAL (${movements.size} movs)", navy, bold = true),
                    PdfRowCell("", navy),
                    PdfRowCell("", navy),
                    PdfRowCell(if (netDelta > 0) "+$netDelta" else netDelta.toString(), navy, bold = true),
                    PdfRowCell("", navy),
                    PdfRowCell("", navy),
                )
                Triple(cols, rows, totals)
            }

            InventoryReportKind.CRITICAL -> {
                val critical = active.filter { it.stock <= it.minStock }
                val cols = listOf(
                    PdfColumnSpec("Producto", 0.28f),
                    PdfColumnSpec("Categoría", 0.16f),
                    PdfColumnSpec("Actual", 0.09f, alignRight = true),
                    PdfColumnSpec("Mín.", 0.09f, alignRight = true),
                    PdfColumnSpec("Faltante", 0.10f, alignRight = true),
                    PdfColumnSpec("Costo Rep.", 0.15f, alignRight = true),
                    PdfColumnSpec("Estado", 0.13f, alignRight = true),
                )
                val rows = critical.map { prod ->
                    val missing = (prod.minStock - prod.stock).coerceAtLeast(1)
                    val restockCost = (prod.costPrice.amountMinor / 100.0) * missing
                    val isOut = prod.stock <= 0
                    listOf(
                        PdfRowCell(prod.name, navy, bold = true),
                        PdfRowCell(prod.category, darkGray),
                        PdfRowCell(prod.stock.toString(), if (isOut) red else amber, bold = true),
                        PdfRowCell(prod.minStock.toString(), darkGray),
                        PdfRowCell("+$missing", navy, bold = true),
                        PdfRowCell("$sym${formatMoney(restockCost)}", darkGray, bold = true),
                        PdfRowCell(if (isOut) "AGOTADO" else "STOCK BAJO", if (isOut) red else amber, bold = true),
                    )
                }
                val totalMissing = critical.sumOf { (it.minStock - it.stock).coerceAtLeast(1) }
                val totalRestock = critical.sumOf {
                    val missing = (it.minStock - it.stock).coerceAtLeast(1)
                    (it.costPrice.amountMinor / 100.0) * missing
                }
                val totals = listOf(
                    PdfRowCell("TOTAL CRÍTICOS (${critical.size})", navy, bold = true),
                    PdfRowCell("", navy),
                    PdfRowCell("", navy),
                    PdfRowCell("", navy),
                    PdfRowCell("+$totalMissing uds", navy, bold = true),
                    PdfRowCell("$sym${formatMoney(totalRestock)}", red, bold = true),
                    PdfRowCell("", navy),
                )
                Triple(cols, rows, totals)
            }
        }
    }

    private fun writePdf(
        context: Context,
        file: File,
        kind: InventoryReportKind,
        products: List<InventoryProduct>,
        movements: List<StockMovement>,
        currency: CurrencyInfo,
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentWidth = pageWidth - margin * 2f
        val footerTopY = pageHeight - 38f

        val navy = Color.rgb(11, 61, 99)
        val green = Color.rgb(44, 165, 71)
        val teal = Color.rgb(16, 127, 141)
        val red = Color.rgb(229, 57, 53)
        val slate = Color.rgb(100, 116, 139)
        val lightSurface = Color.rgb(248, 250, 252)
        val softGreenBg = Color.rgb(234, 247, 238)
        val borderGray = Color.rgb(226, 232, 240)

        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val fullDateStr = "$dateStr · $timeStr"

        val logoBitmap: Bitmap? = runCatching {
            BitmapFactory.decodeResource(context.resources, CoreUiR.drawable.logo_cresi_pdf)
        }.getOrNull()

        val metrics = computeMetrics(products, movements, currency)
        val (cols, dataRows, totalRow) = buildPdfTableSpecAndRows(kind, products, movements, currency)

        val colWidths = cols.map { it.weight * contentWidth }
        val colStarts = buildList {
            var x = margin
            colWidths.forEach { w ->
                add(x)
                x += w
            }
        }

        // Paints reutilizables
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val brandTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 17f
            isFakeBoldText = true
        }
        val reportTypePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = teal
            textSize = 11.5f
            isFakeBoldText = true
        }
        val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 8.5f
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 8.5f
        }
        val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 7.8f
            isFakeBoldText = true
        }
        val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 12.5f
            isFakeBoldText = true
        }
        val kpiSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 7.5f
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.4f
            isFakeBoldText = true
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.3f
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 10.5f
            isFakeBoldText = true
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 8f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        fun drawFooter(targetCanvas: Canvas, pageNum: Int) {
            strokePaint.color = borderGray
            targetCanvas.drawLine(margin, footerTopY - 8f, pageWidth - margin, footerTopY - 8f, strokePaint)
            footerPaint.textAlign = Paint.Align.LEFT
            targetCanvas.drawText(
                "CRESCI Finanzas · Control local de inventario · Generado el $fullDateStr",
                margin,
                footerTopY + 8f,
                footerPaint,
            )
            footerPaint.textAlign = Paint.Align.RIGHT
            targetCanvas.drawText("Página $pageNum", pageWidth - margin, footerTopY + 8f, footerPaint)
            footerPaint.textAlign = Paint.Align.LEFT
        }

        fun drawCompactContinuationHeader(targetCanvas: Canvas): Float {
            if (logoBitmap != null) {
                val logoW = 24f
                val logoH = logoW * (logoBitmap.height.toFloat() / logoBitmap.width.coerceAtLeast(1))
                targetCanvas.drawBitmap(
                    logoBitmap,
                    null,
                    RectF(margin, 24f, margin + logoW, 24f + logoH),
                    bitmapPaint,
                )
            }
            val textX = if (logoBitmap != null) margin + 32f else margin
            reportTypePaint.textSize = 10.5f
            targetCanvas.drawText("CRESCI Finanzas — ${kind.title}", textX, 39f, reportTypePaint)
            strokePaint.color = borderGray
            targetCanvas.drawLine(margin, 54f, pageWidth - margin, 54f, strokePaint)
            return 66f
        }

        fun drawTableHeaderRow(targetCanvas: Canvas, topY: Float): Float {
            val rowH = 22f
            fillPaint.color = navy
            targetCanvas.drawRoundRect(
                RectF(margin, topY, pageWidth - margin, topY + rowH),
                5f,
                5f,
                fillPaint,
            )
            val baselineY = topY + 14.5f
            cols.forEachIndexed { idx, col ->
                val xStart = colStarts[idx]
                val w = colWidths[idx]
                val text = fitTextToWidth(col.title, tableHeaderPaint, w - 8f)
                if (col.alignRight) {
                    tableHeaderPaint.textAlign = Paint.Align.RIGHT
                    targetCanvas.drawText(text, xStart + w - 5f, baselineY, tableHeaderPaint)
                } else {
                    tableHeaderPaint.textAlign = Paint.Align.LEFT
                    targetCanvas.drawText(text, xStart + 5f, baselineY, tableHeaderPaint)
                }
            }
            tableHeaderPaint.textAlign = Paint.Align.LEFT
            return topY + rowH
        }

        // ── Portada / Encabezado completo Página 1 ──
        var cursorY = 26f
        val headerHeight = 64f
        if (logoBitmap != null) {
            val aspect = logoBitmap.height.toFloat() / logoBitmap.width.coerceAtLeast(1)
            val logoH = 56f
            val logoW = logoH / aspect
            canvas.drawBitmap(
                logoBitmap,
                null,
                RectF(margin, cursorY, margin + logoW, cursorY + logoH),
                bitmapPaint,
            )
            val textX = margin + logoW + 12f
            canvas.drawText("CRESCI FINANZAS", textX, cursorY + 20f, brandTitlePaint)
            canvas.drawText("Reporte: ${kind.title}", textX, cursorY + 36f, reportTypePaint)
            canvas.drawText("Gestión local de stock, costos y movimientos", textX, cursorY + 50f, subTextPaint)
        } else {
            canvas.drawText("CRESCI FINANZAS", margin, cursorY + 20f, brandTitlePaint)
            canvas.drawText("Reporte: ${kind.title}", margin, cursorY + 36f, reportTypePaint)
            canvas.drawText("Gestión local de stock, costos y movimientos", margin, cursorY + 50f, subTextPaint)
        }

        // Caja de metadatos derecha
        val metaBoxRect = RectF(pageWidth - margin - 165f, cursorY, pageWidth - margin, cursorY + 56f)
        fillPaint.color = lightSurface
        canvas.drawRoundRect(metaBoxRect, 8f, 8f, fillPaint)
        strokePaint.color = borderGray
        canvas.drawRoundRect(metaBoxRect, 8f, 8f, strokePaint)
        canvas.drawText("Fecha: $dateStr", metaBoxRect.left + 10f, metaBoxRect.top + 15f, metaPaint)
        canvas.drawText("Hora: $timeStr", metaBoxRect.left + 10f, metaBoxRect.top + 28f, metaPaint)
        canvas.drawText("Moneda: ${currency.code} (${currency.symbol})", metaBoxRect.left + 10f, metaBoxRect.top + 41f, metaPaint)
        canvas.drawText("Filas del reporte: ${dataRows.size}", metaBoxRect.left + 10f, metaBoxRect.top + 52f, kpiSubPaint)

        cursorY += headerHeight

        // Barra divisoria bicolor CRESCI
        fillPaint.color = navy
        canvas.drawRect(margin, cursorY, margin + contentWidth * 0.65f, cursorY + 2.5f, fillPaint)
        fillPaint.color = green
        canvas.drawRect(margin + contentWidth * 0.65f, cursorY, pageWidth - margin, cursorY + 2.5f, fillPaint)
        cursorY += 14f

        // ── Tarjetas KPI ejecutivas ──
        val cardGap = 8f
        val cardW = (contentWidth - cardGap * 3f) / 4f
        val cardH = 54f
        val sym = currency.symbol

        data class KpiCardData(
            val label: String,
            val value: String,
            val sub: String,
            val valueColor: Int,
            val bgColor: Int = lightSurface,
        )

        val kpiCards = listOf(
            KpiCardData(
                label = "PRODUCTOS ACTIVOS",
                value = "${metrics.activeCount}",
                sub = "${metrics.totalUnits} uds · ${metrics.archivedCount} arch.",
                valueColor = navy,
            ),
            KpiCardData(
                label = "VALOR EN COSTO",
                value = "$sym${formatMoney(metrics.totalCostVal)}",
                sub = "Capital invertido",
                valueColor = navy,
            ),
            KpiCardData(
                label = "VALOR EN VENTA",
                value = "$sym${formatMoney(metrics.totalSaleVal)}",
                sub = "Margen: ${String.format(Locale.US, "%.1f", metrics.marginPct)}%",
                valueColor = green,
                bgColor = softGreenBg,
            ),
            KpiCardData(
                label = "ALERTAS DE STOCK",
                value = if (metrics.outOfStockCount + metrics.lowStockCount == 0) "Sin alertas" else "${metrics.outOfStockCount + metrics.lowStockCount} críticas",
                sub = "${metrics.outOfStockCount} agot. · ${metrics.lowStockCount} bajos",
                valueColor = if (metrics.outOfStockCount > 0) red else if (metrics.lowStockCount > 0) Color.rgb(217, 119, 6) else green,
            ),
        )

        kpiCards.forEachIndexed { idx, card ->
            val left = margin + idx * (cardW + cardGap)
            val rect = RectF(left, cursorY, left + cardW, cursorY + cardH)
            fillPaint.color = card.bgColor
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            strokePaint.color = borderGray
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            canvas.drawText(fitTextToWidth(card.label, kpiLabelPaint, cardW - 14f), left + 8f, cursorY + 15f, kpiLabelPaint)
            kpiValuePaint.color = card.valueColor
            canvas.drawText(fitTextToWidth(card.value, kpiValuePaint, cardW - 14f), left + 8f, cursorY + 33f, kpiValuePaint)
            canvas.drawText(fitTextToWidth(card.sub, kpiSubPaint, cardW - 14f), left + 8f, cursorY + 46f, kpiSubPaint)
        }

        cursorY += cardH + 16f

        // Título de tabla
        canvas.drawText("Detalle: ${kind.title}", margin, cursorY, sectionTitlePaint)
        cursorY += 8f
        cursorY = drawTableHeaderRow(canvas, cursorY)

        // Filas de datos
        val rowH = 19f
        if (dataRows.isEmpty()) {
            fillPaint.color = lightSurface
            canvas.drawRect(margin, cursorY, pageWidth - margin, cursorY + 28f, fillPaint)
            cellPaint.color = slate
            cellPaint.isFakeBoldText = false
            canvas.drawText("No hay registros disponibles para este reporte en este momento.", margin + 8f, cursorY + 18f, cellPaint)
            cursorY += 32f
        } else {
            dataRows.forEachIndexed { rIdx, row ->
                if (cursorY + rowH > footerTopY - 14f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    cursorY = drawCompactContinuationHeader(canvas)
                    cursorY = drawTableHeaderRow(canvas, cursorY)
                }

                if (rIdx % 2 == 1) {
                    fillPaint.color = lightSurface
                    canvas.drawRect(margin, cursorY, pageWidth - margin, cursorY + rowH, fillPaint)
                }
                strokePaint.color = borderGray
                canvas.drawLine(margin, cursorY + rowH, pageWidth - margin, cursorY + rowH, strokePaint)

                val baselineY = cursorY + 13f
                row.forEachIndexed { colIdx, cell ->
                    val spec = cols[colIdx]
                    val xStart = colStarts[colIdx]
                    val w = colWidths[colIdx]
                    cellPaint.color = cell.color ?: Color.DKGRAY
                    cellPaint.isFakeBoldText = cell.bold
                    val fitted = fitTextToWidth(cell.text, cellPaint, w - 8f)
                    if (spec.alignRight) {
                        cellPaint.textAlign = Paint.Align.RIGHT
                        canvas.drawText(fitted, xStart + w - 5f, baselineY, cellPaint)
                    } else {
                        cellPaint.textAlign = Paint.Align.LEFT
                        canvas.drawText(fitted, xStart + 5f, baselineY, cellPaint)
                    }
                }
                cellPaint.textAlign = Paint.Align.LEFT
                cellPaint.isFakeBoldText = false
                cursorY += rowH
            }

            // Fila de totales
            val totalRowH = 22f
            if (cursorY + totalRowH > footerTopY - 14f) {
                drawFooter(canvas, pageNumber)
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                cursorY = drawCompactContinuationHeader(canvas)
            }
            fillPaint.color = softGreenBg
            canvas.drawRoundRect(
                RectF(margin, cursorY + 2f, pageWidth - margin, cursorY + totalRowH),
                4f,
                4f,
                fillPaint,
            )
            val totalBaseline = cursorY + 15.5f
            totalRow.forEachIndexed { colIdx, cell ->
                if (cell.text.isNotEmpty()) {
                    val spec = cols[colIdx]
                    val xStart = colStarts[colIdx]
                    val w = colWidths[colIdx]
                    cellPaint.color = cell.color ?: navy
                    cellPaint.isFakeBoldText = true
                    val fitted = fitTextToWidth(cell.text, cellPaint, w - 8f)
                    if (spec.alignRight) {
                        cellPaint.textAlign = Paint.Align.RIGHT
                        canvas.drawText(fitted, xStart + w - 5f, totalBaseline, cellPaint)
                    } else {
                        cellPaint.textAlign = Paint.Align.LEFT
                        canvas.drawText(fitted, xStart + 5f, totalBaseline, cellPaint)
                    }
                }
            }
            cellPaint.textAlign = Paint.Align.LEFT
            cellPaint.isFakeBoldText = false
            cursorY += totalRowH + 14f
        }

        // ── Resumen Ejecutivo / Notas importantes ──
        val notes = buildList {
            metrics.topProductLine?.let {
                add("• Mayor valor en inventario: $it")
            }
            add(
                "• Ganancia bruta potencial en stock actual: $sym${formatMoney(metrics.potentialProfit)} " +
                    "(margen promedio ${String.format(Locale.US, "%.1f", metrics.marginPct)}%)."
            )
            if (metrics.outOfStockCount + metrics.lowStockCount > 0) {
                add(
                    "• Reabastecimiento sugerido: ${metrics.outOfStockCount} agotado(s) y ${metrics.lowStockCount} en stock bajo " +
                        "(inversión estimada: $sym${formatMoney(metrics.restockEstimatedCost)})."
                )
            } else {
                add("• Nivel de inventario saludable: todos los productos activos superan su stock mínimo.")
            }
            add(
                "• Actividad registrada: ${metrics.entriesCount} entradas (+${metrics.entriesUnits} uds), " +
                    "${metrics.salesCount} ventas (-${metrics.salesUnits} uds) y ${metrics.adjustmentsCount} ajustes."
            )
        }

        val boxHeight = 26f + notes.size * 14f
        if (cursorY + boxHeight > footerTopY - 10f) {
            drawFooter(canvas, pageNumber)
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            cursorY = drawCompactContinuationHeader(canvas)
        }

        val summaryRect = RectF(margin, cursorY, pageWidth - margin, cursorY + boxHeight)
        fillPaint.color = lightSurface
        canvas.drawRoundRect(summaryRect, 8f, 8f, fillPaint)
        strokePaint.color = borderGray
        canvas.drawRoundRect(summaryRect, 8f, 8f, strokePaint)

        canvas.drawText("Resumen e Indicadores Clave", margin + 12f, cursorY + 16f, sectionTitlePaint)
        var noteY = cursorY + 32f
        cellPaint.color = Color.rgb(51, 65, 85)
        cellPaint.isFakeBoldText = false
        notes.forEach { line ->
            canvas.drawText(fitTextToWidth(line, cellPaint, contentWidth - 24f), margin + 12f, noteY, cellPaint)
            noteY += 14f
        }

        drawFooter(canvas, pageNumber)
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }

    private fun fitTextToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 0f || paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val avail = (maxWidth - paint.measureText(ellipsis)).coerceAtLeast(0f)
        val count = paint.breakText(text, true, avail, null)
        return if (count <= 0) ellipsis else text.take(count).trimEnd() + ellipsis
    }

    private fun formatMoney(value: Double): String {
        return String.format(Locale.US, "%,.2f", value)
    }

    private fun writeXlsx(file: File, sheetTitle: String, rows: List<List<String>>) {
        val safeTitle = sheetTitle.take(28).replace(Regex("""[:\\/?*\[\]]"""), " ")
        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rows.forEachIndexed { rIdx, row ->
                val rNum = rIdx + 1
                append("""<row r="$rNum">""")
                row.forEachIndexed { cIdx, cell ->
                    val colLetter = ('A' + cIdx)
                    val ref = "$colLetter$rNum"
                    val numVal = if (rIdx > 0) cell.toDoubleOrNull() else null
                    if (numVal != null) {
                        append("""<c r="$ref"><v>$numVal</v></c>""")
                    } else {
                        val escaped = cell
                            .replace("&", "&amp;")
                            .replace("<", "&lt;")
                            .replace(">", "&gt;")
                        append("""<c r="$ref" t="inlineStr"><is><t>$escaped</t></is></c>""")
                    }
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-officedocument.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="$safeTitle" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val wbRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypes)
            put("_rels/.rels", rels)
            put("xl/workbook.xml", workbook)
            put("xl/_rels/workbook.xml.rels", wbRels)
            put("xl/worksheets/sheet1.xml", sheetXml)
        }
    }
}
