package com.cresci.finanzas.ui.perfil

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.cresci.finanzas.core.ui.CresciModalBottomSheet
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private val PixelNavy = Color(0xFF0B3D63)
private val PixelGreen = Color(0xFF2CA547)
private val PixelRed = Color(0xFFE53935)

data class PixelPaySandboxReceipt(
    val transactionId: String,
    val last4: String,
    val amountLabel: String,
)

@Composable
fun PixelPaySandboxBottomSheet(
    defaultHolderName: String,
    amountLabel: String,
    onDismiss: () -> Unit,
    onPaymentSuccess: (PixelPaySandboxReceipt) -> Unit,
) {
    var holderName by remember { mutableStateOf(defaultHolderName) }
    var cardNumber by remember { mutableStateOf("4532 8910 2234 4242") }
    var expiry by remember { mutableStateOf("12/28") }
    var cvv by remember { mutableStateOf("123") }
    var email by remember { mutableStateOf("negocio@cresci.app") }

    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var approvedReceipt by remember { mutableStateOf<PixelPaySandboxReceipt?>(null) }

    val scope = rememberCoroutineScope()
    val fieldShape = remember { RoundedCornerShape(14.dp) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PixelGreen,
        focusedLabelColor = PixelGreen,
        unfocusedBorderColor = PixelNavy.copy(alpha = 0.22f),
        unfocusedLabelColor = PixelNavy.copy(alpha = 0.55f),
        cursorColor = PixelGreen,
    )

    val digitsOnly = cardNumber.filter { it.isDigit() }
    val canPay = !isProcessing &&
        holderName.isNotBlank() &&
        digitsOnly.length >= 15 &&
        expiry.length >= 4 &&
        cvv.length >= 3

    CresciModalBottomSheet(
        onDismiss = {
            if (!isProcessing) {
                val receipt = approvedReceipt
                if (receipt != null) {
                    onPaymentSuccess(receipt)
                } else {
                    onDismiss()
                }
            }
        },
    ) { dismissSmoothly ->
        // Encabezado PixelPay Checkout
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.CreditCard,
                contentDescription = null,
                tint = PixelNavy,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "PixelPay Checkout",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PixelNavy,
            )
        }

        // Resumen del plan
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF4F8FB),
            border = BorderStroke(1.dp, PixelNavy.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Plan CRESCI Premium",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PixelNavy,
                    )
                    Text(
                        text = "Simulación de pago mensual • Sin cobro real",
                        fontSize = 11.5.sp,
                        color = PixelNavy.copy(alpha = 0.62f),
                    )
                }
                Text(
                    text = amountLabel,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PixelGreen,
                )
            }
        }

        if (approvedReceipt != null) {
            val receipt = approvedReceipt!!
            BriefConfettiOverlay(triggerKey = receipt.transactionId)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFEAF7EE),
                border = BorderStroke(1.dp, PixelGreen.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = PixelGreen,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = "¡Pago Aprobado!",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PixelNavy,
                    )
                    Text(
                        text = "Tu Plan Premium ya está activo.\nReferencia: ${receipt.transactionId} • Tarjeta •••• ${receipt.last4}",
                        fontSize = 12.5.sp,
                        color = PixelNavy.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            CresciTactileButton(
                text = "Listo",
                onClick = {
                    dismissSmoothly()
                },
                fillMaxWidth = true,
            )
        } else {
            // Chips de tarjetas de prueba Sandbox
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tarjetas de prueba rápida:",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PixelNavy.copy(alpha = 0.65f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PixelGreen.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, PixelGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable(enabled = !isProcessing) {
                            cardNumber = "4532 8910 2234 4242"
                            expiry = "12/28"
                            cvv = "123"
                            errorMessage = null
                        },
                    ) {
                        Text(
                            text = "Aprobada •••• 4242",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PixelGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PixelRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, PixelRed.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable(enabled = !isProcessing) {
                            cardNumber = "4532 8910 2234 0002"
                            expiry = "12/28"
                            cvv = "999"
                            errorMessage = null
                        },
                    ) {
                        Text(
                            text = "Rechazada •••• 0002",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PixelRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = holderName,
                onValueChange = { holderName = it; errorMessage = null },
                label = { Text("Titular de la tarjeta") },
                singleLine = true,
                enabled = !isProcessing,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = cardNumber,
                onValueChange = { input ->
                    val clean = input.filter { it.isDigit() }.take(16)
                    cardNumber = clean.chunked(4).joinToString(" ")
                    errorMessage = null
                },
                label = { Text("Número de tarjeta") },
                singleLine = true,
                enabled = !isProcessing,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = expiry,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() }.take(4)
                        expiry = if (clean.length > 2) "${clean.take(2)}/${clean.drop(2)}" else clean
                        errorMessage = null
                    },
                    label = { Text("MM/AA") },
                    singleLine = true,
                    enabled = !isProcessing,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = cvv,
                    onValueChange = { input ->
                        cvv = input.filter { it.isDigit() }.take(4)
                        errorMessage = null
                    },
                    label = { Text("CVV") },
                    singleLine = true,
                    enabled = !isProcessing,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Correo para comprobante") },
                singleLine = true,
                enabled = !isProcessing,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PixelRed.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, PixelRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = PixelRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = err,
                            fontSize = 12.sp,
                            color = PixelRed,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            if (isProcessing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        color = PixelGreen,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = "Procesando con PixelPay Sandbox...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PixelNavy,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CresciTactileButton(
                    text = "Cancelar",
                    enabled = !isProcessing,
                    onClick = dismissSmoothly,
                    surfaceGradient = CresciTactileDefaults.NeutralGradient,
                    extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                    textColor = CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                CresciTactileButton(
                    text = "Pagar $amountLabel",
                    enabled = canPay,
                    onClick = {
                        isProcessing = true
                        errorMessage = null
                        scope.launch {
                            delay(1_300L)
                            isProcessing = false
                            if (digitsOnly.endsWith("0002")) {
                                errorMessage = "Pago rechazado por el emisor en Sandbox (•••• 0002). Prueba con •••• 4242."
                            } else {
                                val txCode = "PP-SBX-" + UUID.randomUUID().toString().take(6).uppercase()
                                approvedReceipt = PixelPaySandboxReceipt(
                                    transactionId = txCode,
                                    last4 = digitsOnly.takeLast(4),
                                    amountLabel = amountLabel,
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = PixelNavy.copy(alpha = 0.45f),
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = "Simulación segura PixelPay Sandbox • No realiza cargos reales",
                    fontSize = 11.sp,
                    color = PixelNavy.copy(alpha = 0.5f),
                )
            }
        }
    }
}

private data class ConfettiPiece(
    val startXFraction: Float,
    val startDelayFraction: Float,
    val speedMultiplier: Float,
    val swayAmplitude: Float,
    val swayFrequency: Float,
    val initialRotation: Float,
    val rotationSpeed: Float,
    val widthDp: Float,
    val heightDp: Float,
    val color: Color,
)

@Composable
private fun BriefConfettiOverlay(triggerKey: String) {
    val progress = remember(triggerKey) { Animatable(0f) }
    val pieces = remember(triggerKey) {
        val rng = Random(triggerKey.hashCode())
        val palette = listOf(
            PixelGreen,
            PixelNavy,
            Color(0xFF107F8D),
            Color(0xFFF59E0B),
            Color(0xFF38C158),
            Color(0xFF60A5FA),
        )
        List(52) { idx ->
            ConfettiPiece(
                startXFraction = rng.nextFloat(),
                startDelayFraction = rng.nextFloat() * 0.25f,
                speedMultiplier = 0.85f + rng.nextFloat() * 0.5f,
                swayAmplitude = 18f + rng.nextFloat() * 28f,
                swayFrequency = 1.5f + rng.nextFloat() * 2.5f,
                initialRotation = rng.nextFloat() * 360f,
                rotationSpeed = (if (rng.nextBoolean()) 1f else -1f) * (240f + rng.nextFloat() * 280f),
                widthDp = 6f + rng.nextFloat() * 5f,
                heightDp = 9f + rng.nextFloat() * 7f,
                color = palette[idx % palette.size],
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1_850, easing = LinearEasing),
        )
    }

    if (progress.value < 1f) {
        Popup(
            alignment = Alignment.TopStart,
            properties = PopupProperties(
                focusable = false,
                clippingEnabled = false,
            ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val globalT = progress.value
                val globalAlpha = if (globalT > 0.72f) {
                    ((1f - globalT) / 0.28f).coerceIn(0f, 1f)
                } else {
                    1f
                }

                pieces.forEach { piece ->
                    val localT = ((globalT - piece.startDelayFraction) / (1f - piece.startDelayFraction))
                        .coerceIn(0f, 1f)
                    if (localT > 0f) {
                        val y = -30f + localT * piece.speedMultiplier * (size.height * 0.92f + 60f)
                        val sway = sin(localT * piece.swayFrequency * 2f * PI).toFloat() * piece.swayAmplitude
                        val x = piece.startXFraction * size.width + sway
                        val rotation = piece.initialRotation + localT * piece.rotationSpeed
                        val w = piece.widthDp.dp.toPx()
                        val h = piece.heightDp.dp.toPx()

                        rotate(degrees = rotation, pivot = Offset(x, y)) {
                            drawRect(
                                color = piece.color.copy(alpha = globalAlpha),
                                topLeft = Offset(x - w / 2f, y - h / 2f),
                                size = Size(w, h),
                            )
                        }
                    }
                }
            }
        }
    }
}
