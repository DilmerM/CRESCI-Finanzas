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
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomerDialog(
    initialCustomer: Customer? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String) -> Unit,
) {
    val isEditing = initialCustomer != null
    var name by remember(initialCustomer) { mutableStateOf(initialCustomer?.name.orEmpty()) }
    var phone by remember(initialCustomer) { mutableStateOf(initialCustomer?.phone.orEmpty()) }
    var isClosing by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val isConfirmEnabled = !isClosing && name.isNotBlank()
    val fieldShape = remember { RoundedCornerShape(14.dp) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FiadosGreen,
        focusedLabelColor = FiadosGreen,
        unfocusedBorderColor = FiadosNavy.copy(alpha = 0.22f),
        unfocusedLabelColor = FiadosNavy.copy(alpha = 0.55f),
        cursorColor = FiadosGreen,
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
                    onConfirm(name, phone)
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
                color = FiadosGreen.copy(alpha = 0.12f),
            ) {
                Text(
                    text = if (isEditing) "EDITAR CLIENTE" else "DIRECTORIO DE FIADOS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    color = FiadosGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isEditing) "Editar Cliente Fiado" else "Nuevo Cliente Fiado",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = FiadosNavy,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (isEditing) {
                    "Actualiza el nombre o número de WhatsApp para enviar recordatorios."
                } else {
                    "Agrega los datos del cliente para llevar control de sus cargos y abonos."
                },
                fontSize = 13.5.sp,
                color = FiadosNavy.copy(alpha = 0.62f),
            )

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre del cliente *") },
                placeholder = { Text("Ej. María López") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = fieldShape,
                colors = fieldColors,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Teléfono / WhatsApp (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                placeholder = { Text("Ej. 50499887766") },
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
                    text = if (isEditing) "Actualizar" else "Guardar",
                    onClick = confirmSmoothly,
                    enabled = isConfirmEnabled,
                    surfaceGradient = CresciTactileDefaults.GreenGradient,
                    extrusionColor = CresciTactileDefaults.GreenExtrusion,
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
