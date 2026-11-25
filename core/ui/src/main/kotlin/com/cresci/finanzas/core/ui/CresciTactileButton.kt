package com.cresci.finanzas.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Controla el desplazamiento vertical inmediato de botones táctiles 3D incluso dentro de
 * listas con scroll (`LazyColumn` / `verticalScroll`), evitando el retardo de 100 ms de `clickable`.
 */
@Composable
fun rememberTactilePressState(
    enabled: Boolean = true,
    maxOffset: Dp = 4.dp,
): Pair<Modifier, Dp> {
    var isTouching by remember { mutableStateOf(false) }
    var holdPulseActive by remember { mutableStateOf(false) }
    val pressStartedAtMs = remember { mutableLongStateOf(0L) }
    var pulseJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    val isVisuallyPressed = enabled && (isTouching || holdPulseActive)
    val pressOffsetY by animateDpAsState(
        targetValue = if (isVisuallyPressed) maxOffset else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isVisuallyPressed) Spring.StiffnessHigh else Spring.StiffnessMedium,
        ),
        label = "cresciTactilePressOffset",
    )

    val touchModifier = Modifier.pointerInput(enabled) {
        if (!enabled) {
            isTouching = false
            holdPulseActive = false
            pulseJob?.cancel()
            return@pointerInput
        }
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            // requireUnconsumed=false → recibimos el DOWN aunque clickable ya lo haya consumido
            val down = awaitFirstDown(requireUnconsumed = false)
            val downPos = down.position
            pressStartedAtMs.longValue = System.currentTimeMillis()
            pulseJob?.cancel()
            holdPulseActive = false
            isTouching = true
            var cancelledByDrag = false

            while (true) {
                // Usamos Initial (antes de que clickable consuma) para leer posición y pressed
                // sin que isConsumed nos cancele el efecto visual de hundimiento.
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                    ?: event.changes.firstOrNull()
                if (change == null) {
                    cancelledByDrag = true
                    break
                }
                // Solo cancelamos por drag real (dedo se movió) o por finger-up
                if (!change.pressed) {
                    break
                }
                val dx = change.position.x - downPos.x
                val dy = change.position.y - downPos.y
                if (dx * dx + dy * dy > touchSlop * touchSlop * 2.25f) {
                    cancelledByDrag = true
                    break
                }
            }

            isTouching = false
            if (!cancelledByDrag) {
                val elapsed = System.currentTimeMillis() - pressStartedAtMs.longValue
                val remainingMs = (95L - elapsed).coerceAtLeast(0L)
                if (remainingMs > 0L) {
                    pulseJob?.cancel()
                    pulseJob = scope.launch {
                        holdPulseActive = true
                        delay(remainingMs)
                        holdPulseActive = false
                    }
                }
            }
        }
    }

    return touchModifier to pressOffsetY
}

/**
 * Botón táctil 3D oficial de CRESCI con base extruida, borde superior traslúcido
 * y hundimiento físico inmediato por resorte al presionarse.
 */
@Composable
fun CresciTactileButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    surfaceGradient: List<Color> = listOf(Color(0xFF38C158), Color(0xFF2CA547)),
    extrusionColor: Color = Color(0xFF1E7E34),
    borderColor: Color = Color.White.copy(alpha = 0.32f),
    textColor: Color = Color.White,
    faceHeight: Dp = 52.dp,
    extrusionDepth: Dp = 5.dp,
    cornerRadius: Dp = 18.dp,
    content: (@Composable BoxScope.() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val (touchModifier, pressOffsetY) = rememberTactilePressState(enabled = enabled)

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val surfaceBrush = remember(surfaceGradient, enabled) {
        val colors = if (enabled) {
            surfaceGradient
        } else {
            surfaceGradient.map { it.copy(alpha = 0.55f) }
        }
        Brush.verticalGradient(colors = colors)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(touchModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
    ) {
        // Base 3D inferior extruida (permanece fija mientras la cara superior se hunde al presionar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = extrusionDepth)
                .height(faceHeight)
                .background(
                    color = if (enabled) extrusionColor else extrusionColor.copy(alpha = 0.55f),
                    shape = shape,
                )
        )

        // Cara superior presionable con borde luminoso idéntico a los botones de Caja
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, pressOffsetY.roundToPx()) }
                .height(faceHeight)
                .background(brush = surfaceBrush, shape = shape)
                .border(
                    width = 1.dp,
                    color = borderColor,
                    shape = shape,
                )
        ) {
            if (content != null) {
                content()
            } else {
                Text(
                    text = text,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    letterSpacing = 0.3.sp,
                    color = textColor,
                    maxLines = 1,
                )
            }
        }
    }
}
