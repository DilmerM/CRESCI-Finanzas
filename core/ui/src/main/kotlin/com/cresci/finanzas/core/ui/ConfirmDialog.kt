package com.cresci.finanzas.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ConfirmNavy = Color(0xFF0B3D63)

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Confirmar",
    dismissLabel: String = "Cancelar",
    isDestructive: Boolean = false,
) {
    CresciModalBottomSheet(onDismiss = onDismiss) { dismissSmoothly ->
        Text(
            text = title,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = ConfirmNavy,
        )
        Text(
            text = message,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = ConfirmNavy.copy(alpha = 0.78f),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CresciTactileButton(
                text = dismissLabel,
                onClick = dismissSmoothly,
                surfaceGradient = CresciTactileDefaults.NeutralGradient,
                extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                textColor = CresciTactileDefaults.NeutralText,
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
            CresciTactileButton(
                text = confirmLabel,
                onClick = {
                    dismissSmoothly()
                    onConfirm()
                },
                surfaceGradient = if (isDestructive) CresciTactileDefaults.RedGradient else CresciTactileDefaults.GreenGradient,
                extrusionColor = if (isDestructive) CresciTactileDefaults.RedExtrusion else CresciTactileDefaults.GreenExtrusion,
                modifier = Modifier.weight(1f),
                fillMaxWidth = true,
            )
        }
    }
}
