package com.cresci.finanzas.audio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.ui.CresciModalBottomSheet
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.feature.asistente.ActionExecutionStatus
import com.cresci.finanzas.feature.asistente.AgentCartItem
import com.cresci.finanzas.feature.asistente.AutomaticChatMessage
import java.util.Locale

private val VoiceNavy = Color(0xFF0B3D63)
private val VoiceGreen = Color(0xFF2CA547)
private val VoiceTeal = Color(0xFF107F8D)
private val VoiceRed = Color(0xFFE53935)
private val VoiceBorder = Color(0xFFE2E8F0)

/**
 * HUD del Agente de Habla Activa cuando el usuario interactúa por voz.
 * En modo "Solo Voz", oculta por defecto el guion hablado para priorizar escuchar al agente,
 * mostrando solo animaciones de audio, chips compactos de estado y controles táctiles.
 */
@Composable
fun VoiceCommandConfirmSheet(
    spokenText: String,
    message: AutomaticChatMessage?,
    agentCart: List<AgentCartItem>,
    isSpeaking: Boolean,
    isVoiceListening: Boolean,
    isTtsEnabled: Boolean,
    isAudioFirstMode: Boolean,
    autoListenAfterSpeech: Boolean,
    onToggleTts: () -> Unit,
    onToggleAudioFirstMode: () -> Unit,
    onToggleAutoListen: () -> Unit,
    onStopSpeaking: () -> Unit,
    onReplayVoice: () -> Unit,
    onConfirm: (String) -> Unit,
    onRemoveCartItem: (String) -> Unit,
    onCheckoutCart: () -> Unit,
    onClearCart: () -> Unit,
    onRetryVoice: () -> Unit,
    onSelectSuggestion: (String) -> Unit = {},
    onOpenFullAssistant: () -> Unit,
    onDismiss: () -> Unit,
) {
    var manualRevealText by remember(message?.id, isAudioFirstMode) { mutableStateOf(false) }
    val shouldShowTranscript = !isAudioFirstMode || !isTtsEnabled || manualRevealText
    val currencySymbol = CurrencyConfig.currentCurrency.symbol

    CresciModalBottomSheet(
        onDismiss = onDismiss,
        scrollable = true,
    ) { dismissSmoothly ->
        // ── Encabezado de Habla Activa ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            if (isVoiceListening) VoiceRed.copy(alpha = 0.14f)
                            else Color(0xFFEAF7EE),
                            CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = when {
                            isVoiceListening -> Icons.Filled.Mic
                            isSpeaking -> Icons.Filled.GraphicEq
                            else -> Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = null,
                        tint = when {
                            isVoiceListening -> VoiceRed
                            else -> VoiceGreen
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Cresci Automatic • Habla Activa",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = VoiceNavy,
                    )
                    Text(
                        text = when {
                            isVoiceListening -> "Escuchando tu respuesta..."
                            isSpeaking -> "Agente hablando..."
                            else -> message?.actionChipLabel ?: "Agente listo para conversar"
                        },
                        fontSize = 12.sp,
                        color = when {
                            isVoiceListening -> VoiceRed
                            else -> VoiceGreen
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleTts) {
                    Icon(
                        imageVector = if (isTtsEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (isTtsEnabled) "Silenciar voz" else "Activar voz",
                        tint = if (isTtsEnabled) VoiceGreen else VoiceNavy.copy(alpha = 0.45f),
                    )
                }
                IconButton(onClick = dismissSmoothly) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = VoiceNavy)
                }
            }
        }

        // ── Visualizador de Habla Activa (Onda de Voz sin saturar con texto) ──
        ActiveVoiceWaveCard(
            isSpeaking = isSpeaking,
            isListening = isVoiceListening,
            actionChipLabel = message?.actionChipLabel,
            isAudioFirstMode = isAudioFirstMode,
            isTextRevealed = shouldShowTranscript,
            onToggleReveal = {
                if (isAudioFirstMode && isTtsEnabled) {
                    manualRevealText = !manualRevealText
                } else {
                    onToggleAudioFirstMode()
                }
            },
            onStopOrReplay = {
                if (isSpeaking) onStopSpeaking() else onReplayVoice()
            },
        )

        // ── Transcripción oculta por defecto en Habla Activa ──
        AnimatedVisibility(visible = shouldShowTranscript) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, VoiceBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Tu orden:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = VoiceNavy.copy(alpha = 0.55f),
                        )
                        Text(
                            text = "\"$spokenText\"",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = VoiceNavy,
                        )
                    }
                }

                if (message != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, VoiceGreen.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = message.text,
                                fontSize = 13.5.sp,
                                color = VoiceNavy,
                                lineHeight = 19.sp,
                            )
                            if (!message.codeSnippet.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Code,
                                            contentDescription = null,
                                            tint = Color(0xFFA7F3D0),
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = message.codeSnippet!!,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = Color(0xFFA7F3D0),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Estado de ejecución (confirmado o error) ──
        if (message?.executionStatus == ActionExecutionStatus.EXECUTED) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFEAF7EE),
                border = BorderStroke(1.dp, VoiceGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.CheckCircle, null, tint = VoiceGreen, modifier = Modifier.size(19.dp))
                    Text(
                        text = message.executionFeedback ?: "Acción completada",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = VoiceNavy,
                    )
                }
            }
        } else if (message?.executionStatus == ActionExecutionStatus.ERROR) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, VoiceRed.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.ErrorOutline, null, tint = VoiceRed, modifier = Modifier.size(19.dp))
                    Text(
                        text = message.executionFeedback ?: "No se pudo ejecutar",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = VoiceRed,
                    )
                }
            }
        }

        // ── Mini-Carrito Agéntico (cuando hay artículos acumulados) ──
        if (agentCart.isNotEmpty()) {
            val cartTotal = agentCart.sumOf { it.lineTotalMinor }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF0FDF4),
                border = BorderStroke(1.dp, VoiceGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.ShoppingCart, null, tint = VoiceGreen, modifier = Modifier.size(17.dp))
                            Text(
                                text = "Carrito de Voz (${agentCart.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = VoiceNavy,
                            )
                        }
                        Text(
                            text = formatSheetMoney(cartTotal, currencySymbol),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = VoiceGreen,
                        )
                    }

                    agentCart.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${item.quantity}x ${item.product.name}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = VoiceNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = formatSheetMoney(item.lineTotalMinor, currencySymbol),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VoiceNavy.copy(alpha = 0.75f),
                                )
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color(0xFFFEE2E2),
                                    modifier = Modifier.clickable { onRemoveCartItem(item.product.id) },
                                ) {
                                    Text(
                                        text = "Quitar",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VoiceRed,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Sugerencias rápidas contextuales ──
        val suggestions = message?.quickSuggestions.orEmpty()
        if (suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                suggestions.forEach { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFEAF7EE),
                        border = BorderStroke(1.dp, VoiceGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable { onSelectSuggestion(suggestion) },
                    ) {
                        Text(
                            text = suggestion,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = VoiceNavy,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // ── Switch de conversación continua manos libres ──
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, VoiceBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Escucha automática al responder",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = VoiceNavy,
                    )
                    Text(
                        text = "Abre el micrófono cuando el agente termine su pregunta",
                        fontSize = 10.5.sp,
                        color = VoiceNavy.copy(alpha = 0.6f),
                    )
                }
                Switch(
                    checked = autoListenAfterSpeech,
                    onCheckedChange = { onToggleAutoListen() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = VoiceGreen,
                    ),
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        // ── Botones de acción principales ──
        if (message?.executionStatus == ActionExecutionStatus.PENDING) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CresciTactileButton(
                    text = if (isVoiceListening) "Parar" else "Responder",
                    onClick = onRetryVoice,
                    surfaceGradient = if (isVoiceListening) CresciTactileDefaults.RedGradient else CresciTactileDefaults.NeutralGradient,
                    extrusionColor = if (isVoiceListening) CresciTactileDefaults.RedExtrusion else CresciTactileDefaults.NeutralExtrusion,
                    textColor = if (isVoiceListening) Color.White else CresciTactileDefaults.NeutralText,
                    faceHeight = 48.dp,
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1f),
                )
                CresciTactileButton(
                    text = "Confirmar",
                    onClick = { onConfirm(message.id) },
                    faceHeight = 48.dp,
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1.5f),
                    content = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Confirmar y Registrar",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.5.sp,
                                color = Color.White,
                            )
                        }
                    },
                )
            }
        } else if (agentCart.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CresciTactileButton(
                    text = "Vaciar",
                    onClick = onClearCart,
                    surfaceGradient = CresciTactileDefaults.NeutralGradient,
                    extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                    textColor = CresciTactileDefaults.NeutralText,
                    faceHeight = 46.dp,
                    horizontalPadding = 6.dp,
                    modifier = Modifier.weight(0.78f),
                )
                CresciTactileButton(
                    text = if (isVoiceListening) "Parar" else "Agregar más",
                    onClick = onRetryVoice,
                    surfaceGradient = if (isVoiceListening) CresciTactileDefaults.RedGradient else CresciTactileDefaults.NavyGradient,
                    extrusionColor = if (isVoiceListening) CresciTactileDefaults.RedExtrusion else CresciTactileDefaults.NavyExtrusion,
                    faceHeight = 46.dp,
                    horizontalPadding = 6.dp,
                    modifier = Modifier.weight(1.25f),
                )
                CresciTactileButton(
                    text = "Cobrar",
                    onClick = onCheckoutCart,
                    faceHeight = 46.dp,
                    horizontalPadding = 6.dp,
                    modifier = Modifier.weight(0.97f),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CresciTactileButton(
                    text = if (isVoiceListening) "Parar micrófono" else "Hablar / Responder",
                    onClick = onRetryVoice,
                    surfaceGradient = if (isVoiceListening) CresciTactileDefaults.RedGradient else CresciTactileDefaults.GreenGradient,
                    extrusionColor = if (isVoiceListening) CresciTactileDefaults.RedExtrusion else CresciTactileDefaults.GreenExtrusion,
                    faceHeight = 46.dp,
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1.2f),
                )
                CresciTactileButton(
                    text = "Abrir módulo",
                    onClick = {
                        dismissSmoothly()
                        onOpenFullAssistant()
                    },
                    surfaceGradient = CresciTactileDefaults.NeutralGradient,
                    extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                    textColor = CresciTactileDefaults.NeutralText,
                    faceHeight = 46.dp,
                    horizontalPadding = 8.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text(
            text = "Abrir Cresci Automatic completo →",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = VoiceNavy,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable {
                    dismissSmoothly()
                    onOpenFullAssistant()
                }
                .padding(vertical = 4.dp),
        )
    }
}

@Composable
private fun ActiveVoiceWaveCard(
    isSpeaking: Boolean,
    isListening: Boolean,
    actionChipLabel: String?,
    isAudioFirstMode: Boolean,
    isTextRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onStopOrReplay: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "voice_bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    val gradientColors = if (isListening) {
        listOf(Color(0xFFFEF2F2), Color(0xFFFEE2E2))
    } else {
        listOf(Color(0xFFEAF7EE), Color(0xFFD6F2DE))
    }
    val borderColor = if (isListening) VoiceRed.copy(alpha = 0.35f) else Color(0xFFC6EAD0)
    val barColor = if (isListening) VoiceRed else VoiceGreen
    val titleColor = if (isListening) VoiceRed else VoiceNavy
    val subtitleColor = if (isListening) VoiceRed else VoiceGreen
    val buttonBorderColor = if (isListening) VoiceRed.copy(alpha = 0.25f) else Color(0xFFCBEAD4)
    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Brush.verticalGradient(gradientColors))
            .border(1.dp, borderColor, cardShape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val heights = listOf(0.55f, 0.95f, 0.7f, 1f, 0.6f, 0.85f, 0.5f)
                    heights.forEachIndexed { idx, base ->
                        val activeFactor = if (isSpeaking || isListening) {
                            val wave = kotlin.math.sin((phase + idx * 0.8f).toDouble()).toFloat()
                            (0.45f + 0.55f * ((wave + 1f) / 2f)) * base
                        } else {
                            0.28f
                        }
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height((26f * activeFactor).coerceAtLeast(6f).dp)
                                .clip(RoundedCornerShape(50))
                                .background(barColor.copy(alpha = if (isSpeaking || isListening) 0.95f else 0.7f)),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(
                            text = when {
                                isListening -> "Te escucho..."
                                isSpeaking -> "Hablando en voz alta..."
                                else -> "Modo solo voz activo"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                        )
                        if (!actionChipLabel.isNullOrBlank()) {
                            Text(
                                text = actionChipLabel,
                                fontSize = 11.sp,
                                color = subtitleColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, buttonBorderColor),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onStopOrReplay),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.Replay,
                                contentDescription = if (isSpeaking) "Detener voz" else "Repetir respuesta",
                                tint = titleColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (isAudioFirstMode) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, buttonBorderColor),
                            modifier = Modifier
                                .size(34.dp)
                                .clickable(onClick = onToggleReveal),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isTextRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (isTextRevealed) "Ocultar texto" else "Mostrar texto",
                                    tint = titleColor,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = if (!isTextRevealed) {
                    "Escucha al agente sin texto en pantalla. Toca el ojo si necesitas leerlo."
                } else {
                    "Mostrando texto en pantalla. Toca el ojo para modo solo audio."
                },
                fontSize = 11.sp,
                color = VoiceNavy.copy(alpha = 0.72f),
            )
        }
    }
}

private fun formatSheetMoney(minor: Long, symbol: String): String =
    "$symbol ${String.format(Locale.US, "%,.2f", minor / 100.0)}"
