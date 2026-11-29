package com.cresci.finanzas.feature.inventario

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.domain.repository.StockMovementRepository
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.StockMovement
import com.cresci.finanzas.core.model.StockMovementType
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MovNavy = Color(0xFF0B3D63)
private val MovGreen = Color(0xFF2CA547)
private val MovRed = Color(0xFFE53935)
private val MovAmber = Color(0xFFF57F17)

private enum class SummaryPeriod(val label: String, val millis: Long) {
    TODAY("Hoy", 24L * 60 * 60 * 1000),
    WEEK("Semana", 7L * 24 * 60 * 60 * 1000),
    MONTH("Mes", 30L * 24 * 60 * 60 * 1000),
}

@Composable
fun InventarioMovementsTab(
    products: List<InventoryProduct>,
    movements: List<StockMovement>,
    productRepository: ProductRepository,
    stockMovementRepository: StockMovementRepository,
    activeCurrency: CurrencyInfo,
    isPremium: Boolean = false,
    onTogglePremium: () -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()

    var selectedPeriod by remember { mutableStateOf(SummaryPeriod.TODAY) }
    var activeOperationDialog by remember { mutableStateOf<StockMovementType?>(null) }
    var showNlpDialog by remember { mutableStateOf(false) }
    var showPremiumNlpLock by remember { mutableStateOf(false) }

    val now = remember(movements.size) { System.currentTimeMillis() }
    val periodMovements = remember(movements, selectedPeriod, now) {
        val cutoff = now - selectedPeriod.millis
        movements.filter { it.createdAtEpochMs >= cutoff }
    }

    val totalSalesMinor = remember(periodMovements) {
        periodMovements.filter { it.type == StockMovementType.SALE }
            .sumOf { (-it.quantityDelta).coerceAtLeast(0) * it.unitPriceMinor }
    }
    val totalCostMinor = remember(periodMovements) {
        periodMovements.filter { it.type == StockMovementType.SALE }
            .sumOf { (-it.quantityDelta).coerceAtLeast(0) * it.unitCostMinor }
    }
    val estimatedProfitMinor = totalSalesMinor - totalCostMinor

    val lowStockCount = remember(products) {
        products.count { !it.isArchived && it.stock <= it.minStock }
    }
    val lowRotationCount = remember(products, movements, now) {
        val thirtyDaysAgo = now - 30L * 24 * 60 * 60 * 1000
        val recentProductIds = movements.filter { it.createdAtEpochMs >= thirtyDaysAgo }.map { it.productId }.toSet()
        products.count { !it.isArchived && it.id !in recentProductIds }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = 24.dp + bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Panel de Resumen Periódico
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Resumen Operativo", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MovNavy)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryPeriod.entries.forEach { period ->
                                FilterChip(
                                    selected = selectedPeriod == period,
                                    onClick = { selectedPeriod = period },
                                    label = { Text(period.label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MovNavy,
                                        selectedLabelColor = Color.White,
                                    ),
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryMetricBox(
                            label = "Ingresos",
                            value = "${activeCurrency.symbol}${String.format("%.2f", totalSalesMinor / 100.0)}",
                            color = MovGreen,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryMetricBox(
                            label = "Costo",
                            value = "${activeCurrency.symbol}${String.format("%.2f", totalCostMinor / 100.0)}",
                            color = MovNavy,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryMetricBox(
                            label = "Ganancia Est.",
                            value = "${activeCurrency.symbol}${String.format("%.2f", estimatedProfitMinor / 100.0)}",
                            color = if (estimatedProfitMinor >= 0) MovGreen else MovRed,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Alertas Locales (Stock Mínimo + Baja Rotación)
        if (lowStockCount > 0 || lowRotationCount > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    border = BorderStroke(1.dp, MovAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MovAmber)
                        Column {
                            if (lowStockCount > 0) {
                                Text(
                                    text = "$lowStockCount producto(s) con stock bajo o agotado",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = MovNavy,
                                )
                            }
                            if (lowRotationCount > 0) {
                                Text(
                                    text = "$lowRotationCount producto(s) sin movimiento en 30+ días (baja rotación)",
                                    fontSize = 11.5.sp,
                                    color = MovNavy.copy(alpha = 0.75f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Botones de Flujo Operativo Directo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CresciTactileButton(
                    text = "Venta",
                    onClick = { activeOperationDialog = StockMovementType.SALE },
                    surfaceGradient = CresciTactileDefaults.GreenGradient,
                    extrusionColor = CresciTactileDefaults.GreenExtrusion,
                    faceHeight = 42.dp,
                    extrusionDepth = 3.5.dp,
                    cornerRadius = 12.dp,
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Venta", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }

                CresciTactileButton(
                    text = "Entrada",
                    onClick = { activeOperationDialog = StockMovementType.ENTRY },
                    surfaceGradient = CresciTactileDefaults.NavyGradient,
                    extrusionColor = CresciTactileDefaults.NavyExtrusion,
                    faceHeight = 42.dp,
                    extrusionDepth = 3.5.dp,
                    cornerRadius = 12.dp,
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Entrada", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }

                CresciTactileButton(
                    text = "Merma",
                    onClick = { activeOperationDialog = StockMovementType.ADJUSTMENT },
                    surfaceGradient = CresciTactileDefaults.AmberGradient,
                    extrusionColor = CresciTactileDefaults.AmberExtrusion,
                    faceHeight = 42.dp,
                    extrusionDepth = 3.5.dp,
                    cornerRadius = 12.dp,
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Merma", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            CresciTactileButton(
                text = "Entrada por Voz / Texto Natural IA ★",
                onClick = {
                    if (isPremium) showNlpDialog = true else showPremiumNlpLock = true
                },
                surfaceGradient = if (isPremium) CresciTactileDefaults.TealGradient else CresciTactileDefaults.NeutralGradient,
                extrusionColor = if (isPremium) CresciTactileDefaults.TealExtrusion else CresciTactileDefaults.NeutralExtrusion,
                textColor = if (isPremium) Color.White else MovNavy,
                faceHeight = 44.dp,
                extrusionDepth = 3.5.dp,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (!isPremium) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.cresci.finanzas.core.ui.R.drawable.candado),
                            contentDescription = "Premium",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "Entrada por Voz / Texto Natural IA ★",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPremium) Color.White else MovNavy,
                    )
                }
            }
        }

        item {
            Text(
                text = "Bitácora de Movimientos (${movements.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MovNavy,
            )
        }

        if (movements.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Aún no hay movimientos registrados. Registra una venta, entrada o merma arriba.",
                        fontSize = 13.sp,
                        color = MovNavy.copy(alpha = 0.6f),
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(movements, key = { it.id }) { mov ->
                MovementHistoryRow(mov)
            }
        }
    }

    activeOperationDialog?.let { opType ->
        OperationDialog(
            type = opType,
            products = products.filter { !it.isArchived },
            currencySymbol = activeCurrency.symbol,
            onDismiss = { activeOperationDialog = null },
            onConfirm = { product, qty, reason, cashReceived ->
                scope.launch {
                    val delta = when (opType) {
                        StockMovementType.ENTRY -> qty
                        StockMovementType.SALE, StockMovementType.ADJUSTMENT -> -qty
                    }
                    productRepository.adjustStock(product.id, delta)
                    stockMovementRepository.recordMovement(
                        StockMovement(
                            productId = product.id,
                            productName = product.name,
                            type = opType,
                            quantityDelta = delta,
                            unitCostMinor = product.costPrice.amountMinor,
                            unitPriceMinor = product.unitPrice.amountMinor,
                            reason = reason.ifBlank { opType.label },
                        )
                    )
                    activeOperationDialog = null
                }
            },
        )
    }

    if (showNlpDialog) {
        NlpCommandAndDictDialog(
            products = products,
            currencySymbol = activeCurrency.symbol,
            onDismiss = { showNlpDialog = false },
            onExecuteCommand = { parsed ->
                val prod = parsed.matchedProduct ?: return@NlpCommandAndDictDialog
                scope.launch {
                    val delta = when (parsed.type) {
                        StockMovementType.ENTRY -> parsed.quantity
                        StockMovementType.SALE, StockMovementType.ADJUSTMENT -> -parsed.quantity
                    }
                    productRepository.adjustStock(prod.id, delta)
                    val unitMinor = parsed.unitAmount?.let { (it * 100).toLong() }
                    stockMovementRepository.recordMovement(
                        StockMovement(
                            productId = prod.id,
                            productName = prod.name,
                            type = parsed.type,
                            quantityDelta = delta,
                            unitCostMinor = if (parsed.type == StockMovementType.ENTRY && unitMinor != null) unitMinor else prod.costPrice.amountMinor,
                            unitPriceMinor = if (parsed.type == StockMovementType.SALE && unitMinor != null) unitMinor else prod.unitPrice.amountMinor,
                            reason = "PLN / Voz",
                        )
                    )
                    showNlpDialog = false
                }
            },
        )
    }

    if (showPremiumNlpLock) {
        com.cresci.finanzas.core.ui.CresciModalBottomSheet(
            onDismiss = { showPremiumNlpLock = false },
        ) { dismissSmoothly ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.cresci.finanzas.core.ui.R.drawable.candado),
                    contentDescription = "Premium",
                    modifier = Modifier.size(64.dp),
                )
                Text(
                    text = "Cresci Automatic Premium",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MovNavy,
                )
                Text(
                    text = "El dictado por voz, procesamiento de lenguaje natural y diccionario configurable están disponibles exclusivamente en el Plan Premium.",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = MovNavy.copy(alpha = 0.78f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Cerrar",
                    onClick = dismissSmoothly,
                    surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                    extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                    textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Activar Premium",
                    onClick = {
                        dismissSmoothly()
                        onTogglePremium()
                    },
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }
        }
    }
}

@Composable
private fun NlpCommandAndDictDialog(
    products: List<InventoryProduct>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onExecuteCommand: (ParsedInventoryCommand) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var commandText by remember { mutableStateOf("") }
    var newKeyword by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("") }
    var rules by remember { mutableStateOf(InventoryNlpEngine.loadCustomRules(context)) }

    val voiceLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            commandText = spoken
        }
    }

    val parsed = remember(commandText, products) {
        InventoryNlpEngine.parseNaturalCommand(commandText, products)
    }

    com.cresci.finanzas.core.ui.CresciModalBottomSheet(onDismiss = onDismiss) { dismissSmoothly ->
        Text(
            text = "Asistente PLN y Diccionario",
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MovNavy,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Ej: «Ingresaron 15 refrescos a 20 lempiras» o «Vendí 3 cocas»",
                fontSize = 11.5.sp,
                color = MovNavy.copy(alpha = 0.65f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    label = { Text("Comando de texto o voz") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "es-HN")
                        }
                        runCatching { voiceLauncher.launch(intent) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MovNavy),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                ) {
                    Text("Voz", fontSize = 12.sp)
                }
            }

            if (parsed != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Acción: ${parsed.type.label} (${parsed.quantity} u.)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = MovNavy)
                        Text(
                            text = if (parsed.matchedProduct != null) {
                                "Producto: ${parsed.matchedProduct.name}"
                            } else {
                                "Producto no encontrado («${parsed.productQuery}»)"
                            },
                            fontSize = 12.sp,
                            color = if (parsed.matchedProduct != null) MovGreen else MovRed,
                        )
                        parsed.unitAmount?.let { amt ->
                            Text("Monto unitario: $currencySymbol${String.format("%.2f", amt)}", fontSize = 12.sp, color = MovNavy)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Diccionario Configurable (Palabra → Categoría)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MovNavy)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newKeyword,
                    onValueChange = { newKeyword = it },
                    label = { Text("Palabra") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = newCategory,
                    onValueChange = { newCategory = it },
                    label = { Text("Categoría") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Reglas guardadas: ${rules.size}", fontSize = 11.sp, color = MovNavy.copy(alpha = 0.6f))
                TextButton(
                    onClick = {
                        if (newKeyword.isNotBlank() && newCategory.isNotBlank()) {
                            InventoryNlpEngine.saveCustomRule(context, newKeyword, newCategory)
                            rules = InventoryNlpEngine.loadCustomRules(context)
                            newKeyword = ""
                            newCategory = ""
                        }
                    }
                ) {
                    Text("+ Guardar regla", fontSize = 12.sp, color = MovGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.cresci.finanzas.core.ui.CresciTactileButton(
                text = "Cerrar",
                onClick = dismissSmoothly,
                surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
            com.cresci.finanzas.core.ui.CresciTactileButton(
                text = "Ejecutar",
                enabled = parsed?.matchedProduct != null,
                onClick = {
                    val cmd = parsed ?: return@CresciTactileButton
                    dismissSmoothly()
                    onExecuteCommand(cmd)
                },
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
        }
    }
}

@Composable
private fun SummaryMetricBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(color.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = 11.sp, color = MovNavy.copy(alpha = 0.65f))
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun MovementHistoryRow(mov: StockMovement) {
    val isPositive = mov.quantityDelta > 0
    val color = when (mov.type) {
        StockMovementType.ENTRY -> MovGreen
        StockMovementType.SALE -> MovNavy
        StockMovementType.ADJUSTMENT -> MovRed
    }
    val dateStr = remember(mov.createdAtEpochMs) {
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(mov.createdAtEpochMs))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(color.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mov.productName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MovNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${mov.type.label} • ${mov.reason} • $dateStr",
                    fontSize = 11.5.sp,
                    color = MovNavy.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (isPositive) "+${mov.quantityDelta}" else "${mov.quantityDelta}",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (isPositive) MovGreen else MovRed,
            )
        }
    }
}

@Composable
private fun OperationDialog(
    type: StockMovementType,
    products: List<InventoryProduct>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (InventoryProduct, Int, String, Double) -> Unit,
) {
    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
    var showProductMenu by remember { mutableStateOf(false) }
    var qtyText by remember { mutableStateOf("1") }
    var reason by remember { mutableStateOf("") }
    var cashText by remember { mutableStateOf("") }

    val qty = qtyText.toIntOrNull() ?: 0
    val total = (selectedProduct?.unitPrice?.amountMinor ?: 0L) / 100.0 * qty
    val cash = cashText.toDoubleOrNull() ?: 0.0
    val change = (cash - total).coerceAtLeast(0.0)

    com.cresci.finanzas.core.ui.CresciModalBottomSheet(onDismiss = onDismiss) { dismissSmoothly ->
        Text(
            text = "Registrar ${type.label}",
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MovNavy,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedProduct?.name ?: "Sin productos",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Producto") },
                    trailingIcon = {
                        TextButton(onClick = { showProductMenu = true }) { Text("Elegir", fontSize = 12.sp) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(expanded = showProductMenu, onDismissRequest = { showProductMenu = false }) {
                    products.forEach { prod ->
                        DropdownMenuItem(
                            text = { Text("${prod.name} (Stock: ${prod.stock})") },
                            onClick = {
                                selectedProduct = prod
                                showProductMenu = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Cantidad") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (type == StockMovementType.SALE && selectedProduct != null) {
                Text(
                    text = "Total: $currencySymbol${String.format("%.2f", total)}",
                    fontWeight = FontWeight.Bold,
                    color = MovGreen,
                )
                OutlinedTextField(
                    value = cashText,
                    onValueChange = { cashText = it },
                    label = { Text("Efectivo recibido (para cambio)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (cash > 0) {
                    Text(
                        text = "Cambio: $currencySymbol${String.format("%.2f", change)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MovNavy,
                    )
                }
            } else {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = {
                        Text(if (type == StockMovementType.ADJUSTMENT) "Motivo (daño, vencimiento...)" else "Nota / Proveedor")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.cresci.finanzas.core.ui.CresciTactileButton(
                text = "Cancelar",
                onClick = dismissSmoothly,
                surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
            com.cresci.finanzas.core.ui.CresciTactileButton(
                text = "Confirmar",
                enabled = selectedProduct != null && qty > 0,
                onClick = {
                    val prod = selectedProduct
                    if (prod != null && qty > 0) {
                        dismissSmoothly()
                        onConfirm(prod, qty, reason, cash)
                    }
                },
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
        }
    }
}
