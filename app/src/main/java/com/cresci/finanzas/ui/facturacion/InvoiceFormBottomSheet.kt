package com.cresci.finanzas.ui.facturacion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.ui.CresciModalBottomSheet
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.core.ui.MoneyText
import kotlin.math.roundToLong

private val FacNavy = Color(0xFF0B3D63)
private val FacGreen = Color(0xFF2CA547)
private val FacRed = Color(0xFFE53935)
private val FacBorder = Color(0xFFE2E8F0)

@Composable
fun InvoiceFormBottomSheet(
    customers: List<Customer>,
    products: List<InventoryProduct>,
    onDismiss: () -> Unit,
    onEmitInvoice: (
        customerName: String,
        customerTaxId: String,
        customerPhone: String,
        customerAddress: String,
        items: List<InvoiceLineItem>,
        taxRatePercent: Int,
        registerInCaja: Boolean,
    ) -> Unit,
) {
    var customerName by remember { mutableStateOf("") }
    var customerTaxId by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var taxRatePercent by remember { mutableIntStateOf(15) }
    var registerInCaja by remember { mutableStateOf(true) }

    var customDesc by remember { mutableStateOf("") }
    var customPriceText by remember { mutableStateOf("") }
    var customQty by remember { mutableIntStateOf(1) }

    val lineItems = remember { mutableStateListOf<InvoiceLineItem>() }

    val subtotalMinor = lineItems.sumOf { it.lineTotalMinor }
    val taxMinor = (subtotalMinor * taxRatePercent) / 100L
    val totalMinor = subtotalMinor + taxMinor

    val fieldShape = remember { RoundedCornerShape(14.dp) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FacGreen,
        focusedLabelColor = FacGreen,
        unfocusedBorderColor = FacNavy.copy(alpha = 0.22f),
        unfocusedLabelColor = FacNavy.copy(alpha = 0.55f),
        cursorColor = FacGreen,
    )

    val canEmit = customerName.isNotBlank() && lineItems.isNotEmpty()

    CresciModalBottomSheet(
        onDismiss = onDismiss,
        scrollable = false,
    ) { dismissSmoothly ->
        Column {
            Text(
                text = "Nueva Factura",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FacNavy,
            )
            Text(
                text = "Emisión fiscal con cálculo de impuesto y PDF",
                fontSize = 12.5.sp,
                color = FacNavy.copy(alpha = 0.6f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {

        // Selección rápida de cliente
        if (customers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Clientes registrados:",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FacNavy.copy(alpha = 0.65f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    customers.take(10).forEach { cust ->
                        val selected = customerName.equals(cust.name, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) FacGreen.copy(alpha = 0.14f) else Color(0xFFF3F6F9),
                            border = BorderStroke(1.dp, if (selected) FacGreen else FacBorder),
                            modifier = Modifier.clickable {
                                customerName = cust.name
                                customerPhone = cust.phone
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = if (selected) FacGreen else FacNavy.copy(alpha = 0.65f),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = cust.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) FacGreen else FacNavy,
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it },
            label = { Text("Nombre o Razón Social *") },
            placeholder = { Text("Ej. Consumidor Final / Comercial López") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = fieldShape,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = customerTaxId,
                onValueChange = { customerTaxId = it.uppercase() },
                label = { Text("RTN / RFC") },
                placeholder = { Text("Opcional") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                label = { Text("Teléfono") },
                placeholder = { Text("Opcional") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedTextField(
            value = customerAddress,
            onValueChange = { customerAddress = it },
            label = { Text("Ubicación / Dirección de envío") },
            placeholder = { Text("Opcional – colonia, calle, referencia") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = fieldShape,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )

        // Productos rápidos de Inventario
        val activeProducts = remember(products) { products.filter { !it.isArchived } }
        if (activeProducts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Agregar desde Inventario:",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FacNavy.copy(alpha = 0.65f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    activeProducts.take(12).forEach { prod ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, FacBorder),
                            modifier = Modifier.clickable {
                                val existingIdx = lineItems.indexOfFirst {
                                    it.description.equals(prod.name, ignoreCase = true) &&
                                        it.unitPriceMinor == prod.unitPrice.amountMinor
                                }
                                if (existingIdx >= 0) {
                                    val curr = lineItems[existingIdx]
                                    lineItems[existingIdx] = curr.copy(quantity = curr.quantity + 1)
                                } else {
                                    lineItems.add(
                                        InvoiceLineItem(
                                            description = prod.name,
                                            quantity = 1,
                                            unitPriceMinor = prod.unitPrice.amountMinor,
                                        )
                                    )
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Inventory2,
                                    contentDescription = null,
                                    tint = FacGreen,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = prod.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FacNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Agregar concepto manual
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, FacBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Agregar concepto o servicio",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = FacNavy,
                )
                OutlinedTextField(
                    value = customDesc,
                    onValueChange = { customDesc = it },
                    label = { Text("Descripción") },
                    placeholder = { Text("Ej. Servicio de entrega / Producto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customPriceText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*([.,]\\d{0,2})?$"))) {
                                customPriceText = input
                            }
                        },
                        label = { Text("Precio unit.") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (customQty > 1) customQty-- },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Menos", tint = FacNavy)
                        }
                        Text(
                            text = customQty.toString(),
                            fontWeight = FontWeight.Bold,
                            color = FacNavy,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        IconButton(
                            onClick = { customQty++ },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Más", tint = FacGreen)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (customDesc.isNotBlank() && (customPriceText.replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0) {
                            FacGreen
                        } else {
                            Color(0xFFCBD5E1)
                        },
                        modifier = Modifier.clickable {
                            val priceMinor = customPriceText
                                .replace(",", ".")
                                .toDoubleOrNull()
                                ?.let { (it * 100.0).roundToLong() }
                                ?: 0L
                            if (customDesc.isNotBlank() && priceMinor > 0L) {
                                lineItems.add(
                                    InvoiceLineItem(
                                        description = customDesc.trim(),
                                        quantity = customQty,
                                        unitPriceMinor = priceMinor,
                                    )
                                )
                                customDesc = ""
                                customPriceText = ""
                                customQty = 1
                            }
                        },
                    ) {
                        Text(
                            text = "+ Añadir",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Lista de conceptos añadidos
        if (lineItems.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, FacBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Conceptos (${lineItems.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = FacNavy,
                    )
                    lineItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.quantity}x ${item.description}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FacNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MoneyText(
                                    money = Money(item.lineTotalMinor),
                                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = FacGreen,
                                )
                                IconButton(
                                    onClick = { lineItems.removeAt(idx) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Quitar",
                                        tint = FacRed.copy(alpha = 0.75f),
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                        if (idx < lineItems.lastIndex) {
                            HorizontalDivider(color = FacBorder)
                        }
                    }
                }
            }
        }

        // Impuesto y Totales
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(15 to "ISV / IVA 15%", 16 to "IVA 16%", 0 to "Exento 0%").forEach { (rate, label) ->
                val selected = taxRatePercent == rate
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) FacNavy else Color(0xFFF3F6F9),
                    border = BorderStroke(1.dp, if (selected) FacNavy else FacBorder),
                    modifier = Modifier.clickable { taxRatePercent = rate },
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else FacNavy,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFEAF7EE),
            border = BorderStroke(1.dp, FacGreen.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", fontSize = 12.5.sp, color = FacNavy.copy(alpha = 0.75f))
                    MoneyText(
                        money = Money(subtotalMinor),
                        style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        color = FacNavy,
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Impuesto ($taxRatePercent%)", fontSize = 12.5.sp, color = FacNavy.copy(alpha = 0.75f))
                    MoneyText(
                        money = Money(taxMinor),
                        style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        color = FacNavy,
                    )
                }
                HorizontalDivider(color = FacGreen.copy(alpha = 0.2f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total a facturar", fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = FacNavy)
                    MoneyText(
                        money = Money(totalMinor),
                        style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                        color = FacGreen,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { registerInCaja = !registerInCaja },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = registerInCaja,
                onCheckedChange = { registerInCaja = it },
                colors = CheckboxDefaults.colors(checkedColor = FacGreen),
            )
            Text(
                text = "Registrar automáticamente como ingreso en Caja",
                fontSize = 12.5.sp,
                color = FacNavy,
                fontWeight = FontWeight.Medium,
            )
        }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CresciTactileButton(
                text = "Cancelar",
                onClick = dismissSmoothly,
                surfaceGradient = CresciTactileDefaults.NeutralGradient,
                extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                textColor = CresciTactileDefaults.NeutralText,
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
            CresciTactileButton(
                text = "Emitir Factura",
                enabled = canEmit,
                onClick = {
                    if (canEmit) {
                        dismissSmoothly()
                        onEmitInvoice(
                            customerName.trim(),
                            customerTaxId.trim(),
                            customerPhone.trim(),
                            customerAddress.trim(),
                            lineItems.toList(),
                            taxRatePercent,
                            registerInCaja,
                        )
                    }
                },
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
        }
    }
}
