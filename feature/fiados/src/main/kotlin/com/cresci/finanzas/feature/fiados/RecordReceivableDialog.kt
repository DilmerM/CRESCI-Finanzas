package com.cresci.finanzas.feature.fiados

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.ReceivableType
import com.cresci.finanzas.core.ui.AmountInputField
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordReceivableDialog(
    type: ReceivableType,
    customerName: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (amountStr: String, note: String) -> Unit,
) {
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var isClosing by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val isCharge = type == ReceivableType.CHARGE
    val accentColor = if (isCharge) FiadosRed else FiadosGreen
    val confirmGradient = if (isCharge) CresciTactileDefaults.RedGradient else CresciTactileDefaults.GreenGradient
    val confirmExtrusion = if (isCharge) CresciTactileDefaults.RedExtrusion else CresciTactileDefaults.GreenExtrusion

    val badgeText = if (isCharge) "CARGO A CLIENTE" else "ABONO DE PAGO"
    val title = if (isCharge) "Registrar Cargo (Fiado)" else "Registrar Abono (Pago)"
    val subtitle = if (isCharge) {
        if (!customerName.isNullOrBlank()) {
            "Suma este monto al saldo pendiente de $customerName."
        } else {
            "Suma este monto al saldo pendiente del cliente."
        }
    } else {
        if (!customerName.isNullOrBlank()) {
            "Descuenta este pago del saldo pendiente de $customerName."
        } else {
            "Descuenta este pago del saldo pendiente del cliente."
        }
    }

    val isConfirmEnabled = !isClosing && (amount.replace(",", ".").toDoubleOrNull()?.let { it > 0 } == true)

    val fieldShape = remember { RoundedCornerShape(14.dp) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accentColor,
        focusedLabelColor = accentColor,
        unfocusedBorderColor = FiadosNavy.copy(alpha = 0.22f),
        unfocusedLabelColor = FiadosNavy.copy(alpha = 0.55f),
        cursorColor = accentColor,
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
            scope.launch {
                try {
                    sheetState.hide()
                } finally {
                    onConfirm(amount, note)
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
                            color = FiadosNavy.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 22.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = accentColor.copy(alpha = 0.12f),
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = FiadosNavy,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                fontSize = 13.5.sp,
                color = FiadosNavy.copy(alpha = 0.62f),
            )

            Spacer(modifier = Modifier.height(18.dp))

            AmountInputField(
                value = amount,
                onValueChange = { amount = it },
                modifier = Modifier.fillMaxWidth(),
                label = "Monto (${activeCurrency.code})",
                shape = fieldShape,
                colors = fieldColors,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Nota / Concepto") },
                placeholder = {
                    Text(if (isCharge) "Ej. Compra de despensa" else "Ej. Abono en efectivo")
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = fieldShape,
                colors = fieldColors,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CresciTactileButton(
                    text = "Cancelar",
                    onClick = dismissSmoothly,
                    enabled = !isClosing,
                    surfaceGradient = CresciTactileDefaults.NeutralGradient,
                    extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                    textColor = CresciTactileDefaults.NeutralText,
                    faceHeight = 48.dp,
                    extrusionDepth = 4.dp,
                    cornerRadius = 15.dp,
                    modifier = Modifier.weight(1f),
                )

                CresciTactileButton(
                    text = "Guardar",
                    onClick = confirmSmoothly,
                    enabled = isConfirmEnabled,
                    surfaceGradient = confirmGradient,
                    extrusionColor = confirmExtrusion,
                    textColor = Color.White,
                    faceHeight = 48.dp,
                    extrusionDepth = 4.dp,
                    cornerRadius = 15.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
