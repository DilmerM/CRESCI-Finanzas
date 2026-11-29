package com.cresci.finanzas.feature.caja

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.TransactionType
import com.cresci.finanzas.core.ui.AmountInputField
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import kotlinx.coroutines.launch

private val CajaNavy = Color(0xFF0B3D63)
private val CajaGreen = Color(0xFF2CA547)
private val CajaRed = Color(0xFFE53935)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordTransactionDialog(
    type: TransactionType,
    onDismiss: () -> Unit,
    onConfirm: (amount: String, note: String) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var isClosing by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val isIncome = type == TransactionType.INCOME
    val accentColor = if (isIncome) CajaGreen else CajaRed
    val confirmGradient = if (isIncome) {
        CresciTactileDefaults.GreenGradient
    } else {
        CresciTactileDefaults.RedGradient
    }
    val confirmExtrusion = if (isIncome) {
        CresciTactileDefaults.GreenExtrusion
    } else {
        CresciTactileDefaults.RedExtrusion
    }

    val badgeText = if (isIncome) "ENTRADA DE CAJA" else "SALIDA DE CAJA"
    val titleText = if (isIncome) "Registrar Ingreso" else "Registrar Gasto"
    val subtitleText = if (isIncome) {
        "Registra el dinero que entró a tu caja."
    } else {
        "Registra el dinero que salió de tu caja."
    }

    val isConfirmEnabled = !isClosing && (amount.toDoubleOrNull()?.let { it > 0 } == true)

    val fieldShape = remember { RoundedCornerShape(14.dp) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accentColor,
        focusedLabelColor = accentColor,
        unfocusedBorderColor = CajaNavy.copy(alpha = 0.22f),
        unfocusedLabelColor = CajaNavy.copy(alpha = 0.55f),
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
                            color = CajaNavy.copy(alpha = 0.16f),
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
            Text(
                text = titleText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                color = CajaNavy,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitleText,
                fontSize = 13.5.sp,
                color = CajaNavy.copy(alpha = 0.62f),
            )

            Spacer(modifier = Modifier.height(18.dp))

            AmountInputField(
                value = amount,
                onValueChange = { amount = it },
                modifier = Modifier.fillMaxWidth(),
                label = "Monto en pesos",
                shape = fieldShape,
                colors = fieldColors,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Nota / Concepto") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteTransactionBottomSheet(
    amountLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var isClosing by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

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
        if (!isClosing) {
            isClosing = true
            scope.launch {
                try {
                    sheetState.hide()
                } finally {
                    onConfirm()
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
                            color = CajaNavy.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 22.dp),
        ) {
            Text(
                text = "Eliminar movimiento",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = CajaNavy,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "¿Deseas eliminar definitivamente este movimiento de $amountLabel?",
                fontSize = 14.sp,
                color = CajaNavy.copy(alpha = 0.68f),
                lineHeight = 20.sp,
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
                    text = "Eliminar",
                    onClick = confirmSmoothly,
                    enabled = !isClosing,
                    surfaceGradient = CresciTactileDefaults.RedGradient,
                    extrusionColor = CresciTactileDefaults.RedExtrusion,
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
