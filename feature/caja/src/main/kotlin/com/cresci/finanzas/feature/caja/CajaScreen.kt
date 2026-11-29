package com.cresci.finanzas.feature.caja

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.Transaction
import com.cresci.finanzas.core.model.TransactionType
import com.cresci.finanzas.core.ui.CajaIntroTourOverlay
import com.cresci.finanzas.core.ui.CajaTourStep
import com.cresci.finanzas.core.ui.CajaTourTarget
import com.cresci.finanzas.core.ui.CresciCashFlowProgressBar
import com.cresci.finanzas.core.ui.CresciTopBar
import com.cresci.finanzas.core.ui.EmptyState
import com.cresci.finanzas.core.ui.MoneyText
import com.cresci.finanzas.core.ui.rememberTactilePressState
import kotlinx.datetime.LocalDate
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private object MovementDateTimeFormatter {
    private val esHnLocale = Locale("es", "HN")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", esHnLocale)
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", esHnLocale)

    fun format(date: LocalDate, createdAtMillis: Long?): String {
        val localDate = java.time.LocalDate.of(date.year, date.monthNumber, date.dayOfMonth)
        val formattedDate = localDate.format(dateFormatter)
        if (createdAtMillis == null) return formattedDate
        val localTime = Instant.ofEpochMilli(createdAtMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
        return "$formattedDate • ${localTime.format(timeFormatter)}"
    }
}

// ── Paleta de Colores Unificada CRESCI (Consistencia de Marca) ──
private val CresciBrandGreen = Color(0xFF2CA547)
private val CresciDarkGreenExtrusion = Color(0xFF1E7E34)
private val CresciBrandNavy = Color(0xFF0B3D63)
private val CresciBrandRed = Color(0xFFE53935)
private val CresciDarkRedExtrusion = Color(0xFFB71C1C)
private val CresciSlateGray = Color(0xFF64748B)

/** Generador de saludos dinámicos profesionales según la hora del día (sin emojis) */
private object GreetingHelper {
    fun getDynamicGreeting(name: String): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val greetings = when (hour) {
            in 5..11 -> listOf(
                "¡Buenos días, $name!",
                "¡Hola, $name!",
                "Bienvenido, $name",
                "Excelente jornada, $name",
                "Listo para vender, $name"
            )
            in 12..18 -> listOf(
                "¡Buenas tardes, $name!",
                "¡Hola, $name!",
                "Bienvenido, $name",
                "Sigamos sumando, $name",
                "Control de ventas, $name"
            )
            else -> listOf(
                "¡Buenas noches, $name!",
                "¡Hola, $name!",
                "Bienvenido, $name",
                "Cierre de jornada, $name",
                "Cuadre de caja, $name"
            )
        }
        return greetings.random()
    }
}

@Composable
fun CajaScreen(
    viewModel: CajaViewModel = koinViewModel(),
    bottomContentPadding: Dp = 0.dp,
    activeTourStep: CajaTourStep? = null,
    isTourAudioPaused: Boolean = false,
    onSkipIntroTour: () -> Unit = {},
    onNavigateToIngresoInventario: () -> Unit = {},
    onNavigateToVentaProductos: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val rawTargetRects = remember { mutableStateMapOf<CajaTourTarget, Rect>() }
    var overlayRootOffset by remember { mutableStateOf(Offset.Zero) }

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE) }
    var userName by remember { mutableStateOf(prefs.getString("user_name", "Dilmer") ?: "Dilmer") }
    var greeting by rememberSaveable(userName) { mutableStateOf(GreetingHelper.getDynamicGreeting(userName)) }

    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "user_name") {
                val updated = sp.getString("user_name", "Dilmer") ?: "Dilmer"
                userName = updated
                greeting = GreetingHelper.getDynamicGreeting(updated)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    var dialogType by remember { mutableStateOf<TransactionType?>(null) }
    var transactionToDelete by remember { mutableStateOf<Transaction?>(null) }
    var deletingTxId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(deletingTxId) {
        val id = deletingTxId ?: return@LaunchedEffect
        kotlinx.coroutines.delay(240)
        viewModel.deleteTransaction(id)
        deletingTxId = null
    }

    LaunchedEffect(activeTourStep) {
        when (activeTourStep) {
            CajaTourStep.MOVIMIENTOS_LIST,
            CajaTourStep.MOVIMIENTOS_FILTERS -> {
                listState.animateScrollToItem(index = 2)
            }
            CajaTourStep.WELCOME,
            CajaTourStep.BALANCE_AMOUNT,
            CajaTourStep.OUTRO_ESSENTIALS -> {
                listState.animateScrollToItem(index = 0)
            }
            else -> Unit
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomContentPadding)
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { coords ->
                    overlayRootOffset = coords.positionInRoot()
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 0.dp,
                    bottom = bottomContentPadding + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // 0. Cabecera compacta desplazable con saludo integrado (no sticky)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFEAF7EE),
                                    Color(0xFFD6F2DE)
                                )
                            ),
                            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                        )
                        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                    ) {
                        // Bloque tipográfico integrado: Saludo -> Título -> Subtítulo sin saltos ni espacios excesivos
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 20.dp, end = 6.dp)
                                .fillMaxWidth(0.53f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = greeting,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CresciBrandNavy.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Caja Registradora",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = CresciBrandNavy,
                                letterSpacing = (-0.5).sp,
                                lineHeight = 25.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Control de cobros y pagos",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = CresciBrandGreen,
                                maxLines = 1
                            )
                        }

                        Image(
                            painter = painterResource(id = R.drawable.imagen_cabecera_caja),
                            contentDescription = "Caja Registradora",
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(width = 168.dp, height = 112.dp)
                                .offset(x = 6.dp, y = 0.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 1. Tarjetas de balance con Progress Bar dual de Ingresos vs Gastos
            item {
                BalanceCards(
                    balance = uiState.balance,
                    totalIncome = uiState.totalIncome,
                    totalExpense = uiState.totalExpense,
                    onRegisterTarget = { target, rect -> rawTargetRects[target] = rect },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // 2. Fila 1: Botones de Acción Táctiles 3D INGRESO RÁPIDO y GASTO RÁPIDO
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .onGloballyPositioned { rawTargetRects[CajaTourTarget.QUICK_ACTIONS_ROW] = it.boundsInRoot() },
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Tactile3DActionButton(
                        title = "INGRESO RÁPIDO",
                        subtitle = "Cobro directo",
                        imageRes = R.drawable.ingreso,
                        imageDescription = "Ingreso Rápido",
                        surfaceGradient = listOf(Color(0xFF38C158), CresciBrandGreen),
                        extrusionColor = CresciDarkGreenExtrusion,
                        onClick = { dialogType = TransactionType.INCOME },
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { rawTargetRects[CajaTourTarget.QUICK_INCOME] = it.boundsInRoot() }
                    )

                    Tactile3DActionButton(
                        title = "GASTO RÁPIDO",
                        subtitle = "Compras o pago",
                        imageRes = R.drawable.gasto,
                        imageDescription = "Gasto Rápido",
                        surfaceGradient = listOf(Color(0xFFEF5350), CresciBrandRed),
                        extrusionColor = CresciDarkRedExtrusion,
                        onClick = { dialogType = TransactionType.EXPENSE },
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { rawTargetRects[CajaTourTarget.QUICK_EXPENSE] = it.boundsInRoot() }
                    )
                }
            }

            // 3. Fila 2: Botones Táctiles 3D INVENTARIO y VENTA
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Tactile3DActionButton(
                        title = "INVENTARIO",
                        subtitle = "Ingreso stock",
                        imageRes = R.drawable.inventario,
                        imageDescription = "Ingreso al Inventario",
                        surfaceGradient = listOf(Color(0xFF1E6F9F), Color(0xFF0D4671)),
                        extrusionColor = Color(0xFF082E4D),
                        onClick = onNavigateToIngresoInventario,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { rawTargetRects[CajaTourTarget.INVENTARIO] = it.boundsInRoot() }
                    )

                    Tactile3DActionButton(
                        title = "VENTA",
                        subtitle = "Venta de productos",
                        imageRes = R.drawable.ventas,
                        imageDescription = "Venta de Productos",
                        surfaceGradient = listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)),
                        extrusionColor = Color(0xFF4C1D95),
                        onClick = onNavigateToVentaProductos,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { rawTargetRects[CajaTourTarget.VENTA] = it.boundsInRoot() }
                    )
                }
            }

            // 4. Encabezado de Movimientos con filtros
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .onGloballyPositioned { rawTargetRects[CajaTourTarget.MOVIMIENTOS_HEADER] = it.boundsInRoot() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Movimientos",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CresciBrandNavy,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.onGloballyPositioned {
                            rawTargetRects[CajaTourTarget.MOVIMIENTOS_FILTERS] = it.boundsInRoot()
                        }
                    ) {
                        MovementFilter.entries.forEach { filter ->
                            val isSelected = filter == uiState.selectedFilter
                            Box(
                                modifier = Modifier
                                    .clickable { viewModel.selectFilter(filter) }
                                    .background(
                                        color = if (isSelected) CresciBrandNavy else Color.Transparent,
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) CresciBrandNavy else Color(0xFFCBD5E1),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else CresciSlateGray
                                )
                            }
                        }
                    }
                }
            }

            // 5. Contenido de Movimientos (Loading, Vacío o Lista paginada desde Room)
            if (uiState.isLoading && uiState.transactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 40.dp)
                            .onGloballyPositioned { rawTargetRects[CajaTourTarget.MOVIMIENTOS_FIRST_ITEM] = it.boundsInRoot() },
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CresciBrandGreen)
                    }
                }
            } else if (uiState.transactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.PointOfSale,
                        title = "Sin movimientos",
                        subtitle = when (uiState.selectedFilter) {
                            MovementFilter.HOY -> "No hay movimientos de hoy"
                            MovementFilter.SEMANA -> "No hay movimientos esta semana"
                            MovementFilter.MES -> "No hay movimientos este mes"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 32.dp)
                            .onGloballyPositioned { rawTargetRects[CajaTourTarget.MOVIMIENTOS_FIRST_ITEM] = it.boundsInRoot() },
                    )
                }
            } else {
                itemsIndexed(uiState.transactions, key = { _, tx -> tx.id }) { index, tx ->
                    val isDeleting = deletingTxId == tx.id
                    val itemScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (isDeleting) 0.80f else 1f,
                        animationSpec = androidx.compose.animation.core.tween(durationMillis = 240),
                        label = "txDeleteScale"
                    )
                    val itemAlpha by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (isDeleting) 0f else 1f,
                        animationSpec = androidx.compose.animation.core.tween(durationMillis = 240),
                        label = "txDeleteAlpha"
                    )
                    TransactionItem(
                        transaction = tx,
                        onDeleteClick = { transactionToDelete = tx },
                        modifier = Modifier
                            .animateItem(
                                placementSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.82f,
                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                )
                            )
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                                alpha = itemAlpha
                            }
                            .padding(horizontal = 16.dp)
                            .then(
                                if (index == 0) {
                                    Modifier.onGloballyPositioned {
                                        rawTargetRects[CajaTourTarget.MOVIMIENTOS_FIRST_ITEM] = it.boundsInRoot()
                                    }
                                } else {
                                    Modifier
                                }
                            ),
                    )
                }

                if (uiState.hasMoreTransactions) {
                    item(key = "load_more_movements") {
                        OutlinedButton(
                            onClick = viewModel::loadMoreMovements,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CresciBrandNavy.copy(alpha = 0.25f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = CresciBrandNavy,
                            ),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Listar más movimientos",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

            // Capa de recorrido guiado sincronizado con la voz introductoria de Cresi
            val translatedTargets = if (activeTourStep != null) {
                rawTargetRects.mapValues { (_, rect) -> rect.translate(-overlayRootOffset) }
            } else {
                emptyMap()
            }
            CajaIntroTourOverlay(
                step = activeTourStep,
                targetRects = translatedTargets,
                bottomContentPadding = bottomContentPadding,
                isAudioPaused = isTourAudioPaused,
                onSkipTour = onSkipIntroTour,
            )
        }
    }

    dialogType?.let { type ->
        RecordTransactionDialog(
            type = type,
            onDismiss = { dialogType = null },
            onConfirm = { amount, note ->
                viewModel.recordMovement(type = type, amountText = amount, note = note)
                dialogType = null
            }
        )
    }

    transactionToDelete?.let { tx ->
        DeleteTransactionBottomSheet(
            amountLabel = "${tx.amount}",
            onConfirm = {
                deletingTxId = tx.id
                transactionToDelete = null
            },
            onDismiss = { transactionToDelete = null }
        )
    }
}

/**
 * Botón de Acción Táctil 3D con borde inferior (extrusión física) y respuesta animada al presionar.
 * La base inicia 5dp más abajo de la cara superior, por lo que NUNCA aparece ningún borde superior
 * cuando el botón se hunde.
 */
@Composable
private fun Tactile3DActionButton(
    title: String,
    subtitle: String,
    imageRes: Int,
    imageDescription: String,
    surfaceGradient: List<Color>,
    extrusionColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val (touchModifier, pressOffsetY) = rememberTactilePressState(maxOffset = 4.dp)

    val shape = remember { RoundedCornerShape(18.dp) }
    val surfaceBrush = remember(surfaceGradient) { Brush.verticalGradient(colors = surfaceGradient) }
    val buttonHeight = 68.dp
    val extrusionDepth = 5.dp

    Box(
        modifier = modifier
            .then(touchModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // 1. Capa base 3D inferior (El borde inferior extruido):
        // Inicia en y = 14dp + extrusionDepth (19dp), de modo que la cara superior
        // (que se mueve de 14dp a 18dp) siempre cubre el inicio de la base.
        // NUNCA se asoma ningún borde superior al hundirse.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp + extrusionDepth)
                .height(buttonHeight)
                .background(color = extrusionColor, shape = shape)
        )

        // 2. Capa superior presionable: La cara del botón que se hunde al presionar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .offset { IntOffset(0, pressOffsetY.roundToPx()) }
                .height(buttonHeight)
                .background(
                    brush = surfaceBrush,
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.32f),
                    shape = shape
                )
        ) {
            // Fondo con suave halo circular detrás de la ilustración para darle profundidad 3D
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .offset(x = 6.dp, y = 8.dp)
                    .background(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
            )

            // Texto alineado a la derecha, con tamaño uniforme entre los 4 botones
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 58.dp, end = 6.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 9.sp,
                        maxFontSize = 11.5.sp,
                        stepSize = 0.5.sp,
                    ),
                    letterSpacing = 0.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.94f),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
            }
        }

        // 3. Ilustración 3D flotante que sobresale del botón y acompaña el movimiento de presión
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = imageDescription,
            modifier = Modifier
                .size(62.dp)
                .offset { IntOffset((-4).dp.roundToPx(), (pressOffsetY - 2.dp).roundToPx()) }
                .zIndex(5f),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun BalanceCards(
    balance: Money,
    totalIncome: Money,
    totalExpense: Money,
    onRegisterTarget: (CajaTourTarget, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val totalVolume = totalIncome.amountMinor + totalExpense.amountMinor
    val incomeRatio = if (totalVolume > 0L) totalIncome.amountMinor.toFloat() / totalVolume.toFloat() else 0f
    val expenseRatio = if (totalVolume > 0L) totalExpense.amountMinor.toFloat() / totalVolume.toFloat() else 0f

    val incomePercent = if (totalVolume > 0L) (incomeRatio * 100f).roundToInt() else 0
    val expensePercent = if (totalVolume > 0L) 100 - incomePercent else 0

    val animatedIncomeRatio by animateFloatAsState(
        targetValue = incomeRatio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "incomeRatio"
    )
    val animatedExpenseRatio by animateFloatAsState(
        targetValue = expenseRatio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "expenseRatio"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { onRegisterTarget(CajaTourTarget.BALANCE_AMOUNT, it.boundsInRoot()) },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Saldo en Caja",
                        style = MaterialTheme.typography.labelMedium,
                        color = CresciSlateGray,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MoneyText(
                        money = balance,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = CresciBrandNavy
                    )
                }
                // ── Logo animado (giro de moneda cada 4 s) ──────────────────
                val coinRotationY = remember { Animatable(0f) }
                val coinScope = rememberCoroutineScope()
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(8_000L)                        // pausa entre giros
                        coinScope.launch {
                            // Primera mitad: 0 → 90 (logo "desaparece")
                            coinRotationY.animateTo(
                                targetValue = 90f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            )
                            // Segunda mitad: -90 → 0 (logo "aparece desde el otro lado")
                            coinRotationY.snapTo(-90f)
                            coinRotationY.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                }
                Image(
                    painter = painterResource(id = R.drawable.logo_cresi),
                    contentDescription = "CRESCI",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            rotationY = coinRotationY.value
                            cameraDistance = 8f * density   // perspectiva 3D natural
                        },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { onRegisterTarget(CajaTourTarget.BALANCE_CHART, it.boundsInRoot()) }
            ) {
                // ── Barra de Progreso Dual Cápsula Redondeada (Ingresos vs Gastos) ──
                CresciCashFlowProgressBar(
                    incomeRatio = animatedIncomeRatio,
                    incomePercent = incomePercent,
                    expensePercent = expensePercent,
                    hasIncome = totalIncome.amountMinor > 0L,
                    hasExpense = totalExpense.amountMinor > 0L,
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Ingresos y Gastos con porcentajes exactos calculados
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Ingresos",
                                style = MaterialTheme.typography.bodySmall,
                                color = CresciSlateGray,
                                fontWeight = FontWeight.Medium
                            )
                            if (totalVolume > 0L) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "(${incomePercent}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CresciBrandGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        MoneyText(
                            money = totalIncome,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CresciBrandGreen,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (totalVolume > 0L) {
                                Text(
                                    text = "(${expensePercent}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CresciBrandRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = "Gastos",
                                style = MaterialTheme.typography.bodySmall,
                                color = CresciSlateGray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        MoneyText(
                            money = totalExpense,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CresciBrandRed,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionItem(
    transaction: Transaction,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isIncome = transaction.type == TransactionType.INCOME
    val isCorrection = transaction.reversesId != null
    val formattedDateTime = remember(transaction.id, transaction.date, isCorrection) {
        val baseDateTime = MovementDateTimeFormatter.format(
            date = transaction.date,
            createdAtMillis = transaction.createdAtMillis(),
        )
        if (isCorrection) "$baseDateTime (Corrección)" else baseDateTime
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isIncome) Color(0xFFEAF7EE) else Color(0xFFFEE2E2)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                    contentDescription = null,
                    tint = if (isIncome) CresciBrandGreen else CresciBrandRed,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (transaction.note.isNotBlank()) transaction.note else if (isIncome) "Ingreso" else "Gasto",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF1E293B),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDateTime,
                    style = MaterialTheme.typography.bodySmall,
                    color = CresciSlateGray,
                )
            }

            MoneyText(
                money = transaction.amount,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isIncome) CresciBrandGreen else CresciBrandRed,
            )

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Eliminar",
                    tint = Color(0xFF94A3B8),
                )
            }
        }
    }
}
