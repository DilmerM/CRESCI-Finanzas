package com.cresci.finanzas.feature.proveedores

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.Supplier
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private val SupplierNavy = Color(0xFF0B3D63)
private val SupplierGreen = Color(0xFF2CA547)

private val supplierCategories = listOf(
    "General",
    "Bebidas",
    "Abarrotes",
    "Lácteos",
    "Limpieza",
    "Otro",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierFormBottomSheet(
    initialSupplier: Supplier? = null,
    prefillName: String = "",
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        contactName: String,
        phone: String,
        category: String,
        notes: String,
        pendingOrderAmountMinor: Long,
        pendingOrderNote: String,
    ) -> Unit,
) {
    var name by remember(initialSupplier, prefillName) {
        mutableStateOf(initialSupplier?.name ?: prefillName)
    }
    var contactName by remember(initialSupplier) {
        mutableStateOf(initialSupplier?.contactName.orEmpty())
    }
    var phone by remember(initialSupplier) {
        mutableStateOf(initialSupplier?.phone.orEmpty())
    }
    var category by remember(initialSupplier) {
        mutableStateOf(initialSupplier?.category?.ifBlank { "General" } ?: "General")
    }
    var pendingAmountText by remember(initialSupplier) {
        val minor = initialSupplier?.pendingOrderAmountMinor ?: 0L
        mutableStateOf(if (minor > 0L) String.format(java.util.Locale.US, "%.2f", minor / 100.0) else "")
    }
    var pendingOrderNote by remember(initialSupplier) {
        mutableStateOf(initialSupplier?.pendingOrderNote.orEmpty())
    }
    var notes by remember(initialSupplier) {
        mutableStateOf(initialSupplier?.notes.orEmpty())
    }
    var isClosing by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val isConfirmEnabled = !isClosing && name.isNotBlank()
    val fieldShape = remember { RoundedCornerShape(14.dp) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SupplierGreen,
        focusedLabelColor = SupplierGreen,
        unfocusedBorderColor = SupplierNavy.copy(alpha = 0.22f),
        unfocusedLabelColor = SupplierNavy.copy(alpha = 0.55f),
        cursorColor = SupplierGreen,
    )

    val dismissSmoothly: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            scope.launch {
                try {
                    sheetState.hide()
                } finally {
                    onDismiss()
                }
            }
        }
    }

    val confirmSmoothly: () -> Unit = {
        if (isConfirmEnabled) {
            isClosing = true
            val amountMinor = pendingAmountText
                .replace(",", ".")
                .toDoubleOrNull()
                ?.let { (it * 100.0).roundToLong() }
                ?.coerceAtLeast(0L)
                ?: 0L
            scope.launch {
                try {
                    sheetState.hide()
                } finally {
                    onConfirm(
                        name,
                        contactName,
                        phone,
                        category,
                        notes,
                        amountMinor,
                        pendingOrderNote,
                    )
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isClosing) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.36f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .background(
                            color = SupplierNavy.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(
                    text = if (initialSupplier == null) "Nuevo Proveedor" else "Editar Proveedor",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SupplierNavy,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Registra datos de contacto, categoría y pedidos pendientes",
                    fontSize = 13.sp,
                    color = SupplierNavy.copy(alpha = 0.6f),
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre del proveedor *") },
                placeholder = { Text("Ej. Distribuidora Central") },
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
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Contacto") },
                    placeholder = { Text("Ej. Carlos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono") },
                    placeholder = { Text("9988-7766") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Categoría",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SupplierNavy.copy(alpha = 0.7f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    supplierCategories.forEach { cat ->
                        val selected = category.equals(cat, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) SupplierGreen.copy(alpha = 0.14f) else Color(0xFFF3F6F9),
                            border = BorderStroke(
                                1.dp,
                                if (selected) SupplierGreen else SupplierNavy.copy(alpha = 0.14f),
                            ),
                            modifier = Modifier.clickable { category = cat },
                        ) {
                            Text(
                                text = cat,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) SupplierGreen else SupplierNavy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFFF8EC),
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Pedido pendiente (opcional)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309),
                    )
                    OutlinedTextField(
                        value = pendingAmountText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*([.,]\\d{0,2})?$"))) {
                                pendingAmountText = input
                            }
                        },
                        label = { Text("Monto por pagar (L.)") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = pendingOrderNote,
                        onValueChange = { pendingOrderNote = it },
                        label = { Text("Detalle del pedido") },
                        placeholder = { Text("Ej. 3 cajas de refresco · entrega viernes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas adicionales") },
                placeholder = { Text("Días de visita, crédito, observaciones...") },
                minLines = 2,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CresciTactileButton(
                    text = "Cancelar",
                    onClick = dismissSmoothly,
                    enabled = !isClosing,
                    surfaceGradient = CresciTactileDefaults.NeutralGradient,
                    extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                    textColor = CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                CresciTactileButton(
                    text = if (initialSupplier == null) "Guardar" else "Actualizar",
                    onClick = confirmSmoothly,
                    enabled = isConfirmEnabled,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
