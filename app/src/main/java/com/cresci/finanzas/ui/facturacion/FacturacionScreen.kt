package com.cresci.finanzas.ui.facturacion

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.R
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.UuidV7
import com.cresci.finanzas.core.ui.ConfirmDialog
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.MoneyText
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val FacScreenNavy = Color(0xFF0B3D63)
private val FacScreenGreen = Color(0xFF2CA547)
private val FacScreenRed = Color(0xFFE53935)
private val FacScreenBorder = Color(0xFFE2E8F0)

private enum class InvoiceFilter(val label: String) {
    ALL("Todas"),
    ISSUED("Timbradas"),
    CANCELLED("Anuladas"),
}

@Composable
fun FacturacionScreen(
    onNavigateUp: (() -> Unit)? = null,
    bottomContentPadding: Dp = 0.dp,
    onRecordIncomeInCaja: (Money, String) -> Unit = { _, _ -> },
    customerRepository: CustomerRepository = koinInject(),
    productRepository: ProductRepository = koinInject(),
) {
    val context = LocalContext.current
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    val prefs = remember(context) {
        context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE)
    }
    val businessName = remember(prefs) {
        prefs.getString("user_name", "Mi Negocio CRESCI") ?: "Mi Negocio CRESCI"
    }

    val customers by customerRepository.observeAll("demo-business").collectAsState(initial = emptyList())
    val products by productRepository.observeAll("demo-business").collectAsState(initial = emptyList())

    var invoices by remember(context) { mutableStateOf(InvoiceLocalStore.loadAll(context)) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(InvoiceFilter.ALL) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var invoiceToCancel by remember { mutableStateOf<InvoiceRecord?>(null) }

    val issuedInvoices = remember(invoices) { invoices.filter { it.status == InvoiceStatus.ISSUED } }
    val totalBilledMinor = remember(issuedInvoices) { issuedInvoices.sumOf { it.totalMinor } }
    val totalTaxMinor = remember(issuedInvoices) { issuedInvoices.sumOf { it.taxMinor } }

    val filteredInvoices = remember(invoices, searchQuery, selectedFilter) {
        invoices.filter { inv ->
            val matchesQuery = searchQuery.isBlank() ||
                inv.folio.contains(searchQuery, ignoreCase = true) ||
                inv.customerName.contains(searchQuery, ignoreCase = true) ||
                inv.customerTaxId.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                InvoiceFilter.ALL -> true
                InvoiceFilter.ISSUED -> inv.status == InvoiceStatus.ISSUED
                InvoiceFilter.CANCELLED -> inv.status == InvoiceStatus.CANCELLED
            }
            matchesQuery && matchesFilter
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FA)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Cabecera CRESCI consistente con Reportes y Proveedores
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFEAF7EE),
                                Color(0xFFD6F2DE),
                            )
                        ),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    )
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp, end = 6.dp)
                            .fillMaxWidth(0.64f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onNavigateUp != null) {
                            IconButton(onClick = onNavigateUp) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Regresar",
                                    tint = FacScreenNavy,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(14.dp))
                        }
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = "Comprobantes fiscales",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FacScreenNavy.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Facturación",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = FacScreenNavy,
                                letterSpacing = (-0.5).sp,
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Timbrado, PDF y envío directo",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = FacScreenGreen,
                                maxLines = 1,
                            )
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.facturacion),
                        contentDescription = "Facturación",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(width = 124.dp, height = 94.dp)
                            .offset(x = (-6).dp, y = 4.dp),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 96.dp + bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "summary_card") {
                    InvoiceSummaryCard(
                        issuedCount = issuedInvoices.size,
                        totalBilled = Money(totalBilledMinor),
                        totalTax = Money(totalTaxMinor),
                    )
                }

                item(key = "search_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Buscar por folio, cliente o RTN/RFC...",
                                    fontSize = 13.5.sp,
                                    color = FacScreenNavy.copy(alpha = 0.45f),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = FacScreenNavy.copy(alpha = 0.55f),
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Limpiar",
                                            tint = FacScreenNavy.copy(alpha = 0.55f),
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FacScreenGreen,
                                unfocusedBorderColor = FacScreenBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                cursorColor = FacScreenGreen,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InvoiceFilter.entries.forEach { filter ->
                                val selected = selectedFilter == filter
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) FacScreenNavy else Color.White,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) FacScreenNavy else FacScreenBorder,
                                    ),
                                    modifier = Modifier.clickable { selectedFilter = filter },
                                ) {
                                    Text(
                                        text = filter.label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else FacScreenNavy,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredInvoices.isEmpty()) {
                    item(key = "empty_invoices") {
                        InvoiceEmptyCard(
                            hasAny = invoices.isNotEmpty(),
                            onEmitClick = { showCreateSheet = true },
                        )
                    }
                } else {
                    items(
                        items = filteredInvoices,
                        key = { it.id },
                    ) { invoice ->
                        InvoiceItemCard(
                            invoice = invoice,
                            onExportPdf = {
                                InvoicePdfExporter.exportAndShare(
                                    context = context,
                                    invoice = invoice,
                                    businessName = businessName,
                                    currency = activeCurrency,
                                )
                            },
                            onShareWhatsApp = {
                                InvoicePdfExporter.exportAndShareWhatsApp(
                                    context = context,
                                    invoice = invoice,
                                    businessName = businessName,
                                    currency = activeCurrency,
                                )
                            },
                            onPrint = {
                                InvoicePdfExporter.printInvoice(
                                    context = context,
                                    invoice = invoice,
                                    businessName = businessName,
                                    currency = activeCurrency,
                                )
                            },
                            onCancel = { invoiceToCancel = invoice },
                        )
                    }
                }
            }
        }

        // Botón táctil inferior 3D
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF6F8FA).copy(alpha = 0f),
                            Color(0xFFF6F8FA).copy(alpha = 0.92f),
                            Color(0xFFF6F8FA),
                        )
                    )
                )
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 14.dp + bottomContentPadding,
                ),
        ) {
            CresciTactileButton(
                text = "Nueva Factura",
                onClick = { showCreateSheet = true },
                fillMaxWidth = true,
                content = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Nueva Factura",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            letterSpacing = 0.3.sp,
                            color = Color.White,
                        )
                    }
                },
            )
        }
    }

    if (showCreateSheet) {
        InvoiceFormBottomSheet(
            customers = customers,
            products = products,
            onDismiss = { showCreateSheet = false },
            onEmitInvoice = { custName, taxId, phone, address, items, taxRate, registerInCaja ->
                val subtotal = items.sumOf { it.lineTotalMinor }
                val tax = (subtotal * taxRate) / 100L
                val total = subtotal + tax
                val folio = InvoiceLocalStore.nextFolio(context)
                val newInvoice = InvoiceRecord(
                    id = UuidV7.generate(),
                    folio = folio,
                    fiscalUuid = UUID.randomUUID().toString().uppercase(),
                    customerName = custName,
                    customerTaxId = taxId,
                    customerPhone = phone,
                    customerAddress = address,
                    items = items,
                    taxRatePercent = taxRate,
                    subtotalMinor = subtotal,
                    taxMinor = tax,
                    totalMinor = total,
                    status = InvoiceStatus.ISSUED,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
                val updated = listOf(newInvoice) + invoices
                invoices = updated
                InvoiceLocalStore.saveAll(context, updated)

                if (registerInCaja && total > 0L) {
                    onRecordIncomeInCaja(Money(total), "Factura $folio - $custName")
                }
                showCreateSheet = false
            },
        )
    }

    invoiceToCancel?.let { target ->
        ConfirmDialog(
            title = "Anular factura ${target.folio}",
            message = "¿Deseas marcar esta factura como Anulada? El registro permanecerá en el historial como comprobante cancelado.",
            confirmLabel = "Anular",
            dismissLabel = "Volver",
            isDestructive = true,
            onConfirm = {
                val updated = invoices.map {
                    if (it.id == target.id) it.copy(status = InvoiceStatus.CANCELLED) else it
                }
                invoices = updated
                InvoiceLocalStore.saveAll(context, updated)
                invoiceToCancel = null
            },
            onDismiss = { invoiceToCancel = null },
        )
    }
}

@Composable
private fun InvoiceSummaryCard(
    issuedCount: Int,
    totalBilled: Money,
    totalTax: Money,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FacScreenBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = FacScreenNavy,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Resumen de Facturación",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = FacScreenNavy,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FacScreenGreen.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "$issuedCount timbradas",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = FacScreenGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = FacScreenBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, FacScreenBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Total facturado",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FacScreenNavy.copy(alpha = 0.65f),
                        )
                        MoneyText(
                            money = totalBilled,
                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                            color = FacScreenGreen,
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, FacScreenBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Impuestos incluidos",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FacScreenNavy.copy(alpha = 0.65f),
                        )
                        MoneyText(
                            money = totalTax,
                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                            color = FacScreenNavy,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceItemCard(
    invoice: InvoiceRecord,
    onExportPdf: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onPrint: () -> Unit,
    onCancel: () -> Unit,
) {
    val isIssued = invoice.status == InvoiceStatus.ISSUED
    val dateText = remember(invoice.createdAtEpochMs) {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("es", "HN")).format(Date(invoice.createdAtEpochMs))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FacScreenBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = if (isIssued) FacScreenNavy else FacScreenNavy.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = invoice.folio,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = FacScreenNavy,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isIssued) FacScreenGreen.copy(alpha = 0.12f) else FacScreenRed.copy(alpha = 0.1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isIssued) Icons.Filled.CheckCircle else Icons.Filled.Block,
                                        contentDescription = null,
                                        tint = if (isIssued) FacScreenGreen else FacScreenRed,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = invoice.status.label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIssued) FacScreenGreen else FacScreenRed,
                                    )
                                }
                            }
                        }
                        Text(
                            text = dateText,
                            fontSize = 11.5.sp,
                            color = FacScreenNavy.copy(alpha = 0.55f),
                        )
                    }
                }

                MoneyText(
                    money = Money(invoice.totalMinor),
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                    color = if (isIssued) FacScreenGreen else FacScreenNavy.copy(alpha = 0.45f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = invoice.customerName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = FacScreenNavy,
                )
                if (invoice.customerTaxId.isNotBlank()) {
                    Text(
                        text = "RTN / RFC: ${invoice.customerTaxId}",
                        fontSize = 12.sp,
                        color = FacScreenNavy.copy(alpha = 0.65f),
                    )
                }
                if (invoice.customerPhone.isNotBlank() || invoice.customerAddress.isNotBlank()) {
                    val contactLine = listOfNotNull(
                        invoice.customerPhone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
                        invoice.customerAddress.takeIf { it.isNotBlank() }?.let { "Dir: $it" },
                    ).joinToString(" • ")
                    Text(
                        text = contactLine,
                        fontSize = 11.5.sp,
                        color = FacScreenNavy.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val itemsSummary = invoice.items.joinToString(", ") { "${it.quantity}x ${it.description}" }
                Text(
                    text = itemsSummary,
                    fontSize = 12.sp,
                    color = FacScreenNavy.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(color = FacScreenBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FacScreenNavy.copy(alpha = 0.08f),
                    modifier = Modifier
                        .weight(0.9f)
                        .clickable(onClick = onExportPdf),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = FacScreenNavy,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "PDF",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = FacScreenNavy,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FacScreenGreen.copy(alpha = 0.1f),
                    modifier = Modifier
                        .weight(1.1f)
                        .clickable(onClick = onShareWhatsApp),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            tint = FacScreenGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "WhatsApp",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = FacScreenGreen,
                        )
                    }
                }

                if (isIssued) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = FacScreenRed.copy(alpha = 0.08f),
                        modifier = Modifier
                            .weight(0.95f)
                            .clickable(onClick = onCancel),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = FacScreenRed,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Anular",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = FacScreenRed,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FacScreenNavy.copy(alpha = 0.08f),
                    modifier = Modifier
                        .size(width = 40.dp, height = 34.dp)
                        .clickable(onClick = onPrint),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Print,
                            contentDescription = "Imprimir factura",
                            tint = FacScreenNavy,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceEmptyCard(
    hasAny: Boolean,
    onEmitClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FacScreenBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                contentDescription = null,
                tint = FacScreenNavy.copy(alpha = 0.45f),
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = if (hasAny) "Sin resultados" else "Sin facturas emitidas",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FacScreenNavy,
            )
            Text(
                text = if (hasAny) {
                    "Prueba cambiando el filtro o los términos de búsqueda"
                } else {
                    "Emite comprobantes fiscales con cálculo automático de impuestos y exportación en PDF"
                },
                fontSize = 13.sp,
                color = FacScreenNavy.copy(alpha = 0.65f),
            )
            if (!hasAny) {
                Spacer(modifier = Modifier.height(6.dp))
                CresciTactileButton(
                    text = "Emitir Primera Factura",
                    onClick = onEmitClick,
                    fillMaxWidth = false,
                    horizontalPadding = 22.dp,
                )
            }
        }
    }
}
