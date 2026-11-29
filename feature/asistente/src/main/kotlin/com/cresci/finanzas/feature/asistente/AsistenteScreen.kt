package com.cresci.finanzas.feature.asistente

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import com.cresci.finanzas.core.model.CurrencyConfig
import java.util.Locale
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.ui.CresciModalBottomSheet
import com.cresci.finanzas.core.ui.CresciSubScreenHeader
import com.cresci.finanzas.core.ui.CresciTabHeader
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import org.koin.androidx.compose.koinViewModel

private val AutoNavy = Color(0xFF0B3D63)
private val AutoGreen = Color(0xFF2CA547)
private val AutoTeal = Color(0xFF107F8D)
private val AutoRed = Color(0xFFE53935)
private val AutoBg = Color(0xFFF6F8FA)
private val AutoBorder = Color(0xFFE2E8F0)
private val CodeBg = Color(0xFF0F172A)
private val CodeText = Color(0xFFA7F3D0)

@Composable
fun AsistenteScreen(
    onNavigateUp: (() -> Unit)? = null,
    isPremium: Boolean = false,
    onTogglePremium: () -> Unit = {},
    isVoiceListening: Boolean = false,
    onVoiceButtonClick: (() -> Unit)? = null,
    viewModel: AsistenteViewModel = koinViewModel(),
) {
    val mode by viewModel.mode.collectAsState()
    val autoExecute by viewModel.autoExecute.collectAsState()
    val isTtsEnabled by viewModel.isTtsEnabled.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val isAudioFirstMode by viewModel.isAudioFirstMode.collectAsState()
    val autoListenAfterSpeech by viewModel.autoListenAfterSpeech.collectAsState()
    val agentCart by viewModel.agentCart.collectAsState()
    val customRules by viewModel.customRules.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val snapshot by viewModel.businessSnapshot.collectAsState()
    val products by viewModel.products.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var showDictionarySheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = AutoBg,
        topBar = {
            if (onNavigateUp != null) {
                CresciSubScreenHeader(
                    title = "Cresci Automatic",
                    subtitle = if (isSpeaking) "Agente hablando..." else "Diccionario de datos y modo agéntico",
                    onNavigateUp = onNavigateUp,
                    trailingContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeaderIconCircle(
                                icon = when {
                                    isSpeaking -> Icons.Filled.GraphicEq
                                    isTtsEnabled -> Icons.AutoMirrored.Filled.VolumeUp
                                    else -> Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = if (isTtsEnabled) "Voz activa" else "Voz silenciada",
                                tint = if (isTtsEnabled) AutoTeal else AutoNavy.copy(alpha = 0.45f),
                                onClick = {
                                    if (isSpeaking) viewModel.stopSpeaking() else viewModel.toggleTtsEnabled()
                                },
                            )
                            DictionaryHeaderIcon(
                                onClick = { showDictionarySheet = true },
                            )
                        }
                    },
                )
            } else {
                CresciTabHeader(
                    eyebrow = if (isSpeaking) "Habla Activa" else "Asistente Inteligente",
                    title = "Cresci Automatic",
                    subtitle = if (isSpeaking) "Agente hablando..." else "Diccionario de datos y modo agéntico",
                    modifier = Modifier.statusBarsPadding(),
                    trailingContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeaderIconCircle(
                                icon = when {
                                    isSpeaking -> Icons.Filled.GraphicEq
                                    isTtsEnabled -> Icons.AutoMirrored.Filled.VolumeUp
                                    else -> Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = if (isTtsEnabled) "Voz activa" else "Voz silenciada",
                                tint = if (isTtsEnabled) AutoTeal else AutoNavy.copy(alpha = 0.45f),
                                onClick = {
                                    if (isSpeaking) viewModel.stopSpeaking() else viewModel.toggleTtsEnabled()
                                },
                            )
                            HeaderIconCircle(
                                icon = Icons.Filled.Refresh,
                                contentDescription = "Limpiar chat",
                                tint = AutoNavy,
                                onClick = { viewModel.clearChat() },
                            )
                            DictionaryHeaderIcon(
                                onClick = { showDictionarySheet = true },
                            )
                        }
                    },
                )
            }
        },
        modifier = Modifier.imePadding(),
    ) { innerPadding ->
        if (!isPremium) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, AutoBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(AutoTeal.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = AutoTeal,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Text(
                            text = "Cresci Automatic (Premium)",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AutoNavy,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Activa el Plan Premium para registrar ventas, gastos, stock y fiados por código, diccionario de datos o voz.",
                            fontSize = 13.5.sp,
                            color = AutoNavy.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        CresciTactileButton(
                            text = "Activar Plan Premium",
                            onClick = onTogglePremium,
                            surfaceGradient = CresciTactileDefaults.TealGradient,
                            extrusionColor = CresciTactileDefaults.TealExtrusion,
                            fillMaxWidth = true,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                // ── Contexto en vivo + Selector Dual de Modo ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Snapshot rápido
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SnapshotBadge("Caja: ${snapshot.balanceFormatted}", AutoGreen)
                        SnapshotBadge("Productos: ${snapshot.productCount}", AutoNavy)
                        if (snapshot.lowStockCount > 0) {
                            SnapshotBadge("Stock bajo: ${snapshot.lowStockCount}", AutoRed)
                        }
                        SnapshotBadge("Clientes: ${snapshot.customerCount}", AutoTeal)
                    }

                    // Selector Dual: Diccionario de Datos vs Agéntico
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AutoBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ModeOptionTab(
                                selected = mode == AutomaticMode.DICTIONARY,
                                title = "Diccionario de Datos",
                                subtitle = "Código & reglas",
                                icon = Icons.Filled.Code,
                                accentColor = AutoGreen,
                                onClick = { viewModel.setMode(AutomaticMode.DICTIONARY) },
                                modifier = Modifier.weight(1f),
                            )
                            ModeOptionTab(
                                selected = mode == AutomaticMode.AGENTIC,
                                title = "Modo Agéntico",
                                subtitle = "Flujo autónomo",
                                icon = Icons.Filled.Hub,
                                accentColor = AutoTeal,
                                onClick = { viewModel.setMode(AutomaticMode.AGENTIC) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Barra de controles del modo activo
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (mode == AutomaticMode.DICTIONARY) Color(0xFFEAF7EE) else Color(0xFFE0F7FA),
                        border = BorderStroke(
                            1.dp,
                            if (mode == AutomaticMode.DICTIONARY) AutoGreen.copy(alpha = 0.25f) else AutoTeal.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (mode == AutomaticMode.DICTIONARY) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, AutoGreen.copy(alpha = 0.35f)),
                                    modifier = Modifier.clickable { showDictionarySheet = true },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = AutoGreen,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Diccionario (${customRules.size})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AutoNavy,
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AutoTeal,
                                    modifier = Modifier.clickable { viewModel.runAgenticAudit() },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Auditoría 360°",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Auto-ejecutar",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AutoNavy,
                                )
                                Switch(
                                    checked = autoExecute,
                                    onCheckedChange = viewModel::toggleAutoExecute,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = if (mode == AutomaticMode.DICTIONARY) AutoGreen else AutoTeal,
                                    ),
                                )
                            }
                        }
                    }

                    // Chips rápidos de comandos / consultas
                    val quickPrompts = remember(mode) {
                        if (mode == AutomaticMode.DICTIONARY) {
                            listOf(
                                "¿Cuántos productos vendí hoy?" to true,
                                "Total productos vendidos" to true,
                                "Stock bajo" to true,
                                "Resumen hoy" to true,
                                "/crear " to false,
                                "/venta " to false,
                                "Predicción" to true,
                            )
                        } else {
                            listOf(
                                "¿Cuántos productos vendí hoy?" to true,
                                "Total productos vendidos" to true,
                                "Stock bajo" to true,
                                "¿Quién me debe?" to true,
                                "Anota en fiados" to true,
                                "Quiero crear un producto" to true,
                                "Agrega 2 cocas al carrito" to true,
                                "Analiza mi negocio" to true,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        // Chip para alternar modo Solo Voz / Mostrar Texto
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isAudioFirstMode && isTtsEnabled) AutoTeal else Color.White,
                            border = BorderStroke(1.dp, if (isAudioFirstMode && isTtsEnabled) AutoTeal else AutoBorder),
                            modifier = Modifier.clickable { viewModel.toggleAudioFirstMode() },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isAudioFirstMode) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = if (isAudioFirstMode && isTtsEnabled) Color.White else AutoNavy,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (isAudioFirstMode) "Solo Voz" else "Ver Texto",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAudioFirstMode && isTtsEnabled) Color.White else AutoNavy,
                                )
                            }
                        }

                        // Chip para activar/desactivar escucha continua automática en Modo Agéntico
                        if (mode == AutomaticMode.AGENTIC) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (autoListenAfterSpeech) AutoGreen else Color.White,
                                border = BorderStroke(1.dp, if (autoListenAfterSpeech) AutoGreen else AutoBorder),
                                modifier = Modifier.clickable { viewModel.toggleAutoListenAfterSpeech() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = if (autoListenAfterSpeech) Color.White else AutoNavy,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (autoListenAfterSpeech) "Escucha activa" else "Escucha manual",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (autoListenAfterSpeech) Color.White else AutoNavy,
                                    )
                                }
                            }
                        }

                        quickPrompts.forEach { (prompt, executeDirectly) ->
                            val prefillText = if (prompt == "Meter stock al inventario") "Meter 10 cocas al inventario" else prompt
                            val submitPrompt = if (prompt == "Anota en fiados") "Crear un registro en fiados" else prompt
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, AutoBorder),
                                modifier = Modifier.clickable {
                                    if (executeDirectly) {
                                        viewModel.submitCommand(submitPrompt)
                                    } else {
                                        inputText = if (prompt == "Meter stock al inventario") "Meter 10 " else prefillText
                                    }
                                },
                            ) {
                                Text(
                                    text = prompt,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AutoNavy,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // ── Historial del Chat ──
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(messages, key = { it.id }) { msg ->
                        AutomaticMessageBubble(
                            message = msg,
                            isAudioFirstMode = isAudioFirstMode && isTtsEnabled,
                            isSpeaking = isSpeaking,
                            onSpeakClick = {
                                if (isSpeaking) viewModel.stopSpeaking()
                                else viewModel.speakMessage(msg.spokenText ?: msg.text)
                            },
                            onConfirmAction = { viewModel.confirmAction(msg.id) },
                            onCancelAction = { viewModel.cancelAction(msg.id) },
                            onSuggestionClick = { suggestion -> viewModel.submitCommand(suggestion) },
                        )
                    }
                }

                // ── Banner de Carrito Conversacional Activo ──
                AnimatedVisibility(visible = agentCart.isNotEmpty()) {
                    val cartTotalMinor = agentCart.sumOf { it.lineTotalMinor }
                    val currencySymbol = CurrencyConfig.currentCurrency.symbol
                    val cartTotalFormatted = "$currencySymbol ${String.format(Locale.US, "%,.2f", cartTotalMinor / 100.0)}"
                    Surface(
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, AutoGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                    Icon(Icons.Filled.ShoppingCart, null, tint = AutoGreen, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Carrito (${agentCart.size}) • $cartTotalFormatted",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AutoNavy,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.clickable { viewModel.clearAgentCart() },
                                    ) {
                                        Text(
                                            text = "Vaciar",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AutoRed,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AutoGreen,
                                        modifier = Modifier.clickable { viewModel.checkoutAgentCart() },
                                    ) {
                                        Text(
                                            text = "Cobrar",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                agentCart.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, AutoBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "${item.quantity}x ${item.product.name}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AutoNavy,
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Quitar",
                                                tint = AutoRed,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clickable { viewModel.removeFromAgentCart(item.product.id) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Barra de entrada inferior ──
                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, AutoBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = if (mode == AutomaticMode.DICTIONARY) {
                                        "Ej. Vendi 2 cocas o /gasto 150 luz"
                                    } else {
                                        "Ej. Vende 2 cocas y revisa la caja"
                                    },
                                    fontSize = 13.sp,
                                    color = AutoNavy.copy(alpha = 0.45f),
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (mode == AutomaticMode.DICTIONARY) AutoGreen else AutoTeal,
                                unfocusedBorderColor = AutoBorder,
                                focusedContainerColor = Color(0xFFF8FAFC),
                                unfocusedContainerColor = Color(0xFFF8FAFC),
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank()) {
                                        viewModel.submitCommand(inputText)
                                        inputText = ""
                                    }
                                }
                            ),
                            modifier = Modifier.weight(1f),
                        )

                        if (onVoiceButtonClick != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isVoiceListening) AutoRed else Color(0xFFEAF7EE)
                                    )
                                    .clickable(onClick = onVoiceButtonClick),
                            ) {
                                Icon(
                                    imageVector = if (isVoiceListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = if (isVoiceListening) "Parar voz" else "Hablar",
                                    tint = if (isVoiceListening) Color.White else AutoGreen,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        inputText.isBlank() || isProcessing -> AutoBorder
                                        mode == AutomaticMode.DICTIONARY -> AutoGreen
                                        else -> AutoTeal
                                    }
                                )
                                .clickable(enabled = inputText.isNotBlank() && !isProcessing) {
                                    viewModel.submitCommand(inputText)
                                    inputText = ""
                                },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDictionarySheet) {
        DictionaryManagerBottomSheet(
            products = products.filter { !it.isArchived },
            customRules = customRules,
            onAddRule = viewModel::addCustomRule,
            onDeleteRule = viewModel::removeCustomRule,
            onTryCommand = { example ->
                showDictionarySheet = false
                viewModel.submitCommand(example)
            },
            onDismiss = { showDictionarySheet = false },
        )
    }
}

@Composable
private fun DictionaryHeaderIcon(onClick: () -> Unit) {
    HeaderIconCircle(
        icon = Icons.Filled.MenuBook,
        contentDescription = "Diccionario de datos",
        tint = AutoGreen,
        onClick = onClick,
    )
}

@Composable
private fun HeaderIconCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.88f))
            .border(1.dp, Color(0xFFCBEAD4), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SnapshotBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ModeOptionTab(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor else Color.Transparent,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else AutoNavy.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) Color.White else AutoNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = if (selected) Color.White.copy(alpha = 0.82f) else AutoNavy.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AutomaticMessageBubble(
    message: AutomaticChatMessage,
    isAudioFirstMode: Boolean,
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit,
    onConfirmAction: () -> Unit,
    onCancelAction: () -> Unit,
    onSuggestionClick: (String) -> Unit,
) {
    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                color = AutoNavy,
                modifier = Modifier.widthIn(max = 290.dp),
            ) {
                Text(
                    text = message.text,
                    fontSize = 13.5.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    } else {
        val badgeColor = if (message.mode == AutomaticMode.DICTIONARY) AutoGreen else AutoTeal
        var revealedInBubble by remember(message.id, isAudioFirstMode) { mutableStateOf(false) }
        val hideSpokenText = isAudioFirstMode && !message.spokenText.isNullOrBlank() && !revealedInBubble

        Card(
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, AutoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth(0.95f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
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
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeColor.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = if (message.mode == AutomaticMode.DICTIONARY) "DICCIONARIO" else "AGÉNTICO",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = message.actionChipLabel ?: "Cresci Automatic",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AutoNavy.copy(alpha = 0.65f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFF0FDFA),
                            border = BorderStroke(1.dp, AutoTeal.copy(alpha = 0.25f)),
                            modifier = Modifier.clickable(onClick = onSpeakClick),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Filled.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Escuchar",
                                    tint = AutoTeal,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Escuchar",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AutoTeal,
                                )
                            }
                        }
                    }
                }

                // Trazabilidad de pasos en Modo Agéntico
                if (message.agentSteps.isNotEmpty() && !hideSpokenText) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF0FDFA),
                        border = BorderStroke(1.dp, AutoTeal.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            message.agentSteps.forEachIndexed { idx, step ->
                                Text(
                                    text = "${idx + 1}. ${step.toolName}",
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = AutoTeal,
                                )
                                Text(
                                    text = step.detail,
                                    fontSize = 11.sp,
                                    color = AutoNavy.copy(alpha = 0.78f),
                                    modifier = Modifier.padding(start = 12.dp),
                                )
                            }
                        }
                    }
                }

                if (hideSpokenText) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, AutoBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { revealedInBubble = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.GraphicEq, null, tint = AutoTeal, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Respuesta hablada por voz activa",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AutoNavy.copy(alpha = 0.75f),
                                )
                            }
                            Text(
                                text = "Ver",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AutoTeal,
                            )
                        }
                    }
                } else {
                    Text(
                        text = message.text,
                        fontSize = 13.5.sp,
                        color = AutoNavy,
                        lineHeight = 19.sp,
                    )
                }

                // Bloque de código generado por el diccionario
                if (!message.codeSnippet.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CodeBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = message.codeSnippet,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = CodeText,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }

                // Botones de confirmación o estado ejecutado
                when (message.executionStatus) {
                    ActionExecutionStatus.PENDING -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CresciTactileButton(
                                text = "Cancelar",
                                onClick = onCancelAction,
                                surfaceGradient = CresciTactileDefaults.NeutralGradient,
                                extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                                textColor = CresciTactileDefaults.NeutralText,
                                faceHeight = 42.dp,
                                extrusionDepth = 3.dp,
                                cornerRadius = 12.dp,
                                horizontalPadding = 8.dp,
                                modifier = Modifier.weight(1f),
                            )
                            CresciTactileButton(
                                text = "Ejecutar",
                                onClick = onConfirmAction,
                                faceHeight = 42.dp,
                                extrusionDepth = 3.dp,
                                cornerRadius = 12.dp,
                                horizontalPadding = 8.dp,
                                modifier = Modifier.weight(1.4f),
                                content = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Text(
                                            text = "Ejecutar",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.5.sp,
                                            color = Color.White,
                                        )
                                    }
                                },
                            )
                        }
                    }

                    ActionExecutionStatus.EXECUTED -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFEAF7EE),
                            border = BorderStroke(1.dp, AutoGreen.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = AutoGreen,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = message.executionFeedback ?: "Ejecutado correctamente",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AutoNavy,
                                )
                            }
                        }
                    }

                    ActionExecutionStatus.CANCELLED -> {
                        Text(
                            text = "Acción cancelada",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AutoNavy.copy(alpha = 0.5f),
                        )
                    }

                    ActionExecutionStatus.ERROR -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, AutoRed.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = AutoRed,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = message.executionFeedback ?: "Error al ejecutar",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AutoRed,
                                )
                            }
                        }
                    }

                    ActionExecutionStatus.NONE -> Unit
                }

                if (message.quickSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.quickSuggestions.forEach { suggestion ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFEAF7EE),
                                border = BorderStroke(1.dp, AutoGreen.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable { onSuggestionClick(suggestion) },
                            ) {
                                Text(
                                    text = suggestion,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AutoNavy,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DictionaryManagerBottomSheet(
    products: List<InventoryProduct>,
    customRules: List<DictionaryCustomRule>,
    onAddRule: (keyword: String, type: DictionaryRuleType, target: String) -> Unit,
    onDeleteRule: (DictionaryCustomRule) -> Unit,
    onTryCommand: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedType by remember { mutableStateOf(DictionaryRuleType.PRODUCT_ALIAS) }
    var keywordText by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }

    CresciModalBottomSheet(
        onDismiss = onDismiss,
        scrollable = false,
    ) { dismissSmoothly ->
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Diccionario de Datos",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AutoNavy,
                    )
                    Text(
                        text = "Alias, palabras clave y comandos de código CRESCI",
                        fontSize = 12.sp,
                        color = AutoNavy.copy(alpha = 0.6f),
                    )
                }
                IconButton(onClick = dismissSmoothly) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = AutoNavy)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Agregar regla personalizada
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, AutoBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Agregar regla al diccionario",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AutoNavy,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DictionaryRuleType.entries.forEach { rType ->
                                val active = selectedType == rType
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (active) AutoGreen else Color.White,
                                    border = BorderStroke(1.dp, if (active) AutoGreen else AutoBorder),
                                    modifier = Modifier.clickable {
                                        selectedType = rType
                                        targetText = ""
                                    },
                                ) {
                                    Text(
                                        text = rType.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else AutoNavy,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = keywordText,
                            onValueChange = { keywordText = it },
                            label = { Text("Cuando diga / escriba...") },
                            placeholder = {
                                Text(
                                    if (selectedType == DictionaryRuleType.PRODUCT_ALIAS) {
                                        "Ej. chesco, botellon, fresco"
                                    } else {
                                        "Ej. despache, abonar, compra"
                                    }
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it },
                            label = {
                                Text(
                                    if (selectedType == DictionaryRuleType.PRODUCT_ALIAS) {
                                        "Producto destino en Inventario"
                                    } else {
                                        "Acción destino"
                                    }
                                )
                            },
                            placeholder = {
                                Text(
                                    if (selectedType == DictionaryRuleType.PRODUCT_ALIAS) {
                                        "Toca un producto abajo o escribe su nombre"
                                    } else {
                                        "Ej. VENTA, GASTO, FIADO"
                                    }
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Sugerencias rápidas según tipo
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (selectedType == DictionaryRuleType.PRODUCT_ALIAS) {
                                products.take(12).forEach { prod ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, AutoBorder),
                                        modifier = Modifier.clickable { targetText = prod.name },
                                    ) {
                                        Text(
                                            text = prod.name,
                                            fontSize = 11.sp,
                                            color = AutoNavy,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            } else {
                                CresciDictionaryEngine.actionTokenTargets.forEach { token ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, AutoBorder),
                                        modifier = Modifier.clickable { targetText = token },
                                    ) {
                                        Text(
                                            text = token,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = AutoNavy,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        CresciTactileButton(
                            text = "Guardar regla",
                            enabled = keywordText.isNotBlank() && targetText.isNotBlank(),
                            onClick = {
                                onAddRule(keywordText, selectedType, targetText)
                                keywordText = ""
                                targetText = ""
                            },
                            faceHeight = 44.dp,
                            extrusionDepth = 3.dp,
                            cornerRadius = 12.dp,
                        )
                    }
                }

                // Reglas personalizadas activas
                if (customRules.isNotEmpty()) {
                    Text(
                        text = "Tus alias y reglas activas (${customRules.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AutoNavy,
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AutoBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            customRules.forEachIndexed { idx, rule ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "\"${rule.keyword}\" → ${rule.target}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AutoNavy,
                                        )
                                        Text(
                                            text = rule.type.label,
                                            fontSize = 10.5.sp,
                                            color = AutoGreen,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteRule(rule) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Eliminar",
                                            tint = AutoRed.copy(alpha = 0.75f),
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                                if (idx < customRules.lastIndex) {
                                    HorizontalDivider(color = AutoBorder, modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                }

                // Diccionario base del sistema (comandos y código)
                Text(
                    text = "Diccionario nativo & sintaxis de código",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AutoNavy,
                )
                CresciDictionaryEngine.builtInDefinitions.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AutoBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = item.category,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AutoNavy,
                            )
                            Text(
                                text = "Palabras clave: ${item.triggers.joinToString(", ")}",
                                fontSize = 11.sp,
                                color = AutoNavy.copy(alpha = 0.68f),
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CodeBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = item.codeSyntax,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = CodeText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.example,
                                    fontSize = 11.sp,
                                    color = AutoGreen,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "Probar",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AutoTeal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            val firstEx = item.example.split("•").first().trim()
                                            onTryCommand(firstEx)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
