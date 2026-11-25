package com.cresci.finanzas.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TourNavy = Color(0xFF0B3D63)
private val TourGreen = Color(0xFF2CA547)
private val TourBrightGreen = Color(0xFF4ADE80)

/**
 * Elementos de la pantalla de Caja que pueden ser enfocados durante el recorrido guiado por voz.
 */
enum class CajaTourTarget {
    BALANCE_AMOUNT,
    BALANCE_CHART,
    QUICK_ACTIONS_ROW,
    QUICK_INCOME,
    QUICK_EXPENSE,
    INVENTARIO,
    VENTA,
    MOVIMIENTOS_HEADER,
    MOVIMIENTOS_FIRST_ITEM,
    MOVIMIENTOS_FILTERS,
}

/**
 * Pasos del recorrido interactivo sincronizados con las marcas de tiempo reales del audio
 * `cresci_introduccion.mp3` (v2, ~71.65 s).
 */
enum class CajaTourStep(
    val startMs: Long,
    val endMs: Long,
    val title: String,
    val caption: String,
    val stepIndex: Int,
    val showStepNumber: Boolean = true,
) {
    WELCOME(
        startMs = 0L,
        endMs = 12_450L,
        title = "¡Hola! Soy Cresi",
        caption = "Hagamos un recorrido rápido por tu pantalla para que veas cómo funciona todo.",
        stepIndex = 1,
        showStepNumber = false,
    ),
    BALANCE_AMOUNT(
        startMs = 12_450L,
        endMs = 17_600L,
        title = "Saldo en Caja",
        caption = "Lo que has cobrado menos lo que has gastado.",
        stepIndex = 1,
    ),
    BALANCE_CHART(
        startMs = 17_600L,
        endMs = 26_350L,
        title = "Ingresos vs. Gastos",
        caption = "Muestra en porcentaje cómo está respirando tu negocio de un vistazo.",
        stepIndex = 2,
    ),
    QUICK_ACTIONS_INTRO(
        startMs = 26_350L,
        endMs = 30_100L,
        title = "Registra con un toque",
        caption = "Para anotar cualquier movimiento, solo toca un botón.",
        stepIndex = 3,
    ),
    QUICK_INCOME(
        startMs = 30_100L,
        endMs = 33_450L,
        title = "Ingreso rápido",
        caption = "Anota al instante un cobro, sin vueltas ni hojas complicadas.",
        stepIndex = 4,
    ),
    QUICK_EXPENSE(
        startMs = 33_450L,
        endMs = 39_400L,
        title = "Gasto rápido",
        caption = "Registra una compra o un pago en segundos.",
        stepIndex = 5,
    ),
    INVENTARIO(
        startMs = 39_400L,
        endMs = 44_050L,
        title = "Inventario",
        caption = "Registra el stock que va entrando para mantener todo en orden.",
        stepIndex = 6,
    ),
    VENTA(
        startMs = 44_050L,
        endMs = 48_300L,
        title = "Productos (Venta)",
        caption = "Tu catálogo listo para vender más rápido.",
        stepIndex = 7,
    ),
    MOVIMIENTOS_LIST(
        startMs = 48_300L,
        endMs = 51_050L,
        title = "Tus movimientos",
        caption = "Revisa el detalle y observa cómo evoluciona tu operación.",
        stepIndex = 8,
    ),
    MOVIMIENTOS_FILTERS(
        startMs = 51_050L,
        endMs = 58_300L,
        title = "Filtros por período",
        caption = "Filtra fácilmente por Hoy, Semana o Mes.",
        stepIndex = 9,
    ),
    OUTRO_ESSENTIALS(
        startMs = 58_300L,
        endMs = 61_400L,
        title = "Lo esencial listo",
        caption = "Con esto ya tienes todo para arrancar.",
        stepIndex = 10,
        showStepNumber = false,
    ),
    PREMIUM_ASSISTANT(
        startMs = 61_400L,
        endMs = 70_350L,
        title = "Plan Premium y Asistente",
        caption = "Activa el plan Premium cuando quieras desbloquear herramientas avanzadas.",
        stepIndex = 10,
    ),
    FINALE(
        startMs = 70_350L,
        endMs = Long.MAX_VALUE,
        title = "¡Vamos a empezar!",
        caption = "Tu negocio, claro y al día.",
        stepIndex = 10,
        showStepNumber = false,
    );

    companion object {
        const val TOTAL_STEPS = 10

        fun fromPositionMs(positionMs: Long): CajaTourStep {
            val pos = positionMs.coerceAtLeast(0L)
            return entries.firstOrNull { pos in it.startMs until it.endMs } ?: FINALE
        }
    }
}

/**
 * Calcula el rectángulo de recorte iluminado para un paso dado del recorrido.
 */
fun resolveTourHighlightRect(
    step: CajaTourStep,
    targetRects: Map<CajaTourTarget, Rect>,
): Rect? = when (step) {
    CajaTourStep.WELCOME,
    CajaTourStep.OUTRO_ESSENTIALS,
    CajaTourStep.PREMIUM_ASSISTANT,
    CajaTourStep.FINALE -> null

    CajaTourStep.BALANCE_AMOUNT -> targetRects[CajaTourTarget.BALANCE_AMOUNT]
    CajaTourStep.BALANCE_CHART -> targetRects[CajaTourTarget.BALANCE_CHART]
    CajaTourStep.QUICK_ACTIONS_INTRO -> targetRects[CajaTourTarget.QUICK_ACTIONS_ROW]
    CajaTourStep.QUICK_INCOME -> targetRects[CajaTourTarget.QUICK_INCOME]
    CajaTourStep.QUICK_EXPENSE -> targetRects[CajaTourTarget.QUICK_EXPENSE]
    CajaTourStep.INVENTARIO -> targetRects[CajaTourTarget.INVENTARIO]
    CajaTourStep.VENTA -> targetRects[CajaTourTarget.VENTA]
    CajaTourStep.MOVIMIENTOS_LIST -> {
        val header = targetRects[CajaTourTarget.MOVIMIENTOS_HEADER]
        val first = targetRects[CajaTourTarget.MOVIMIENTOS_FIRST_ITEM]
        when {
            header != null && first != null -> Rect(
                left = minOf(header.left, first.left),
                top = header.top,
                right = maxOf(header.right, first.right),
                bottom = first.bottom,
            )
            else -> header ?: first
        }
    }
    CajaTourStep.MOVIMIENTOS_FILTERS -> targetRects[CajaTourTarget.MOVIMIENTOS_FILTERS]
}

/**
 * Capa visual de recorrido guiado (coachmark / spotlight) sincronizada con la voz de Cresi.
 * No bloquea el scroll ni la barra inferior y ofrece siempre el botón "Omitir".
 */
@Composable
fun CajaIntroTourOverlay(
    step: CajaTourStep?,
    targetRects: Map<CajaTourTarget, Rect>,
    bottomContentPadding: Dp,
    isAudioPaused: Boolean,
    onSkipTour: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = step != null,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(240)),
        modifier = modifier,
    ) {
        val currentStep = step ?: return@AnimatedVisibility
        val density = LocalDensity.current
        val padPx = with(density) { 8.dp.toPx() }
        val cornerPx = with(density) { 18.dp.toPx() }

        val rawRect = resolveTourHighlightRect(currentStep, targetRects)
        val paddedRect = rawRect?.let {
            Rect(
                left = (it.left - padPx).coerceAtLeast(0f),
                top = (it.top - padPx).coerceAtLeast(0f),
                right = it.right + padPx,
                bottom = it.bottom + padPx,
            )
        }

        val animatedRect by animateRectAsState(
            targetValue = paddedRect ?: Rect.Zero,
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "tourSpotlightRect",
        )

        val pulseTransition = rememberInfiniteTransition(label = "tourPulse")
        val pulseFactor by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "tourPulseFactor",
        )

        val hasSpotlight = paddedRect != null && animatedRect.width > 12f && animatedRect.height > 12f

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val containerHeightPx = with(density) { maxHeight.toPx() }

            // 1. Velo oscuro con ventana recortada (BlendMode.Clear) y halo pulsante alrededor
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
            ) {
                val scrimAlpha = when (currentStep) {
                    CajaTourStep.WELCOME,
                    CajaTourStep.OUTRO_ESSENTIALS,
                    CajaTourStep.FINALE -> 0.42f
                    CajaTourStep.PREMIUM_ASSISTANT -> 0.56f
                    else -> 0.58f
                }
                drawRect(color = Color(0xFF061E33).copy(alpha = scrimAlpha))

                if (hasSpotlight) {
                    val topLeft = Offset(animatedRect.left, animatedRect.top)
                    val boxSize = Size(animatedRect.width, animatedRect.height)
                    val radius = CornerRadius(cornerPx, cornerPx)

                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = radius,
                        blendMode = BlendMode.Clear,
                    )

                    val outerExpand = with(density) { (3f + 4f * pulseFactor).dp.toPx() }
                    drawRoundRect(
                        color = TourBrightGreen.copy(alpha = 0.34f - 0.16f * pulseFactor),
                        topLeft = Offset(animatedRect.left - outerExpand, animatedRect.top - outerExpand),
                        size = Size(animatedRect.width + outerExpand * 2f, animatedRect.height + outerExpand * 2f),
                        cornerRadius = CornerRadius(cornerPx + outerExpand, cornerPx + outerExpand),
                        style = Stroke(width = with(density) { 3.dp.toPx() }),
                    )

                    drawRoundRect(
                        color = TourBrightGreen,
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = radius,
                        style = Stroke(width = with(density) { 2.4.dp.toPx() }),
                    )
                }
            }

            // 2. Botón fijo "Omitir" en la esquina superior derecha
            TourSkipButton(
                onClick = onSkipTour,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 16.dp),
            )

            // 3. Tarjeta flotante con el guion sincronizado (ubicada donde no tape el foco actual)
            val placeCardAtTop = when {
                currentStep == CajaTourStep.PREMIUM_ASSISTANT -> false
                paddedRect != null -> paddedRect.center.y > containerHeightPx * 0.50f
                else -> false
            }

            val cardAlignment = if (placeCardAtTop) Alignment.TopCenter else Alignment.BottomCenter
            val cardModifier = if (placeCardAtTop) {
                Modifier
                    .align(cardAlignment)
                    .statusBarsPadding()
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
            } else {
                Modifier
                    .align(cardAlignment)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = bottomContentPadding + 14.dp,
                    )
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                        .togetherWith(
                            fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150))
                        )
                },
                label = "tourCaptionCard",
                modifier = cardModifier,
            ) { stepItem ->
                TourCaptionCard(
                    step = stepItem,
                    isAudioPaused = isAudioPaused,
                    pointDownToBottom = stepItem == CajaTourStep.PREMIUM_ASSISTANT,
                )
            }
        }
    }
}

/**
 * Botón flotante para omitir el recorrido guiado de bienvenida en cualquier momento.
 */
@Composable
fun TourSkipButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.95f),
        shadowElevation = 6.dp,
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, TourNavy.copy(alpha = 0.14f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Canvas(modifier = Modifier.size(11.dp)) {
                val stroke = 1.8.dp.toPx()
                drawLine(TourNavy, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(TourNavy, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Omitir",
                color = TourNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun TourCaptionCard(
    step: CajaTourStep,
    isAudioPaused: Boolean,
    pointDownToBottom: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.97f),
        shadowElevation = 10.dp,
        modifier = Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .border(1.2.dp, TourGreen.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .background(TourGreen.copy(alpha = 0.14f), CircleShape)
                    ) {
                        Canvas(modifier = Modifier.size(12.dp)) {
                            val w = 2.dp.toPx()
                            val r = CornerRadius(w / 2f, w / 2f)
                            drawRoundRect(TourGreen, Offset(1f * size.width / 12f, 4f * size.height / 12f), Size(w, 4f * size.height / 12f), r)
                            drawRoundRect(TourGreen, Offset(5f * size.width / 12f, 1.5f * size.height / 12f), Size(w, 9f * size.height / 12f), r)
                            drawRoundRect(TourGreen, Offset(9f * size.width / 12f, 3f * size.height / 12f), Size(w, 6f * size.height / 12f), r)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAudioPaused) "Cresi (en pausa)" else "Cresi te guía",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TourGreen,
                    )
                }

                if (step.showStepNumber) {
                    Box(
                        modifier = Modifier
                            .background(TourNavy.copy(alpha = 0.08f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${step.stepIndex}/${CajaTourStep.TOTAL_STEPS}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TourNavy,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = step.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TourNavy,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = step.caption,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = Color(0xFF475569),
            )

            if (pointDownToBottom) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val stroke = 1.9.dp.toPx()
                        val cx = size.width / 2f
                        drawLine(TourGreen, Offset(cx, 1.dp.toPx()), Offset(cx, size.height - 2.dp.toPx()), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(TourGreen, Offset(cx - 4.dp.toPx(), size.height - 6.dp.toPx()), Offset(cx, size.height - 1.5.dp.toPx()), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(TourGreen, Offset(cx + 4.dp.toPx(), size.height - 6.dp.toPx()), Offset(cx, size.height - 1.5.dp.toPx()), strokeWidth = stroke, cap = StrokeCap.Round)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Servicios / Asistente CRESCI aquí abajo",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TourGreen,
                    )
                }
            }
        }
    }
}
