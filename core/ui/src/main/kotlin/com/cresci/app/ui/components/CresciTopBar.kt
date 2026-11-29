package com.cresci.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Paleta de colores oficial CRESCI
val CresciNavy = Color(0xFF0B3D63)       // Azul marino principal
val CresciGreen = Color(0xFF2CA547)      // Verde vibrante de la referencia (#2CA547 / #30A64A)
val CresciTeal = Color(0xFF107F8D)       // Verde azulado
val CresciIceCyan = Color(0xFFE1F7FF)    // Fondo circular suave de los íconos no seleccionados
val CresciWhite = Color(0xFFFFFFFF)      // Fondo principal

/**
 * Representa las 5 pestañas de navegación del Top / Bottom Bar.
 */
enum class CresciNavTab(val label: String) {
    CAJA("Caja"),
    METAS("Metas"),
    SERVICIOS("Servicios"),
    PERFIL("Perfil")
}

/**
 * Top Bar animado oficial de CRESCI con dos estados:
 * - Estado 1 (isPremium = false): Barra redondeada sin elementos de IA.
 * - Estado 2 (isPremium = true): Barrido horizontal de la onda blanca seguido de la
 *   emergencia vertical del bloque verde azulado "Asistente CRESCI" y la insignia "NEW".
 *
 * @param selectedIndex Índice de la pestaña actualmente seleccionada (0..4).
 * @param onTabSelected Callback al tocar cualquiera de los 5 iconos.
 * @param isPremium Controla si el usuario tiene el Plan Premium activo.
 * @param onAssistantClick Callback al tocar el botón "Asistente CRESCI".
 * @param modifier Modificador opcional de Compose.
 */
@Composable
fun CresciTopBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    isPremium: Boolean = false,
    onAssistantClick: () -> Unit = {},
    isAudioIntroMode: Boolean = false,
    isAudioPlaying: Boolean = false,
    audioProgress: Float = 0f,
    onToggleAudioPlayPause: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    CresciBottomBar(
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        isPremium = isPremium,
        onAssistantClick = onAssistantClick,
        isAudioIntroMode = isAudioIntroMode,
        isAudioPlaying = isAudioPlaying,
        audioProgress = audioProgress,
        onToggleAudioPlayPause = onToggleAudioPlayPause,
        modifier = modifier.statusBarsPadding()
    )
}

/**
 * Barra de navegación inferior oficial de CRESCI.
 * Incluye la onda animada superior con el botón "Asistente CRESCI" cuando el Plan Premium está activo,
 * un segundo estado interactivo de bienvenida por voz en el primer ingreso,
 * y 4 pestañas de navegación directa en la base inferior (Caja, Metas, Servicios, Perfil).
 *
 * @param selectedIndex Índice de la pestaña actualmente seleccionada (0..3).
 * @param onTabSelected Callback al tocar cualquiera de los 4 iconos.
 * @param isPremium Controla si se despliega la onda animada del Asistente CRESCI.
 * @param onAssistantClick Callback al tocar el botón de onda "Asistente CRESCI".
 * @param isAudioIntroMode Muestra el segundo estado de audio/voz hablando sobre la cresta verde.
 * @param isAudioPlaying Indica si la voz de bienvenida se está reproduciendo actualmente.
 * @param audioProgress Progreso normalizado (0f..1f) de la reproducción del audio introductorio.
 * @param onToggleAudioPlayPause Callback para pausar o reanudar la reproducción del audio.
 * @param modifier Modificador opcional de Compose.
 */
@Composable
fun CresciBottomBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    isPremium: Boolean = false,
    onAssistantClick: () -> Unit = {},
    isAudioIntroMode: Boolean = false,
    isAudioPlaying: Boolean = false,
    audioProgress: Float = 0f,
    onToggleAudioPlayPause: () -> Unit = {},
    skipOutroEmoji: Boolean = false,
    highlightTourPulse: Boolean = false,
    showNewBadge: Boolean = true,
    isVoiceListening: Boolean = false,
    onStopVoiceListening: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // La cresta verde aparece tanto en Plan Premium como durante la voz de bienvenida.
    val showAssistantWave = isPremium || isAudioIntroMode
    val isWaveAnimatedMode = if (isPremium) (isAudioIntroMode || isVoiceListening) else true

    // ── Animaciones de altura y geometría ──
    val waveContainerHeight by animateDpAsState(
        targetValue = if (showAssistantWave) 40.dp else 0.dp,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "waveContainerHeight"
    )

    val navTopCornerRadius by animateDpAsState(
        targetValue = if (showAssistantWave) 0.dp else 24.dp,
        animationSpec = tween(durationMillis = 300),
        label = "navTopCornerRadius"
    )

    // ── Animables secuenciales ──
    val whiteWaveSweepProgress = remember { Animatable(if (showAssistantWave) 1f else 0f) }
    val greenBlockOffsetY = remember { Animatable(if (showAssistantWave) 0f else 150f) }
    val greenBlockAlpha = remember { Animatable(if (showAssistantWave) 1f else 0f) }
    val newBadgeScale = remember { Animatable(if (showAssistantWave) 1f else 0.5f) }
    val newBadgeOffsetY = remember { Animatable(if (showAssistantWave) 0f else 45f) }
    val newBadgeAlpha = remember { Animatable(if (showAssistantWave) 1f else 0f) }

    var previousShowAssistantWave by remember { mutableStateOf(showAssistantWave) }

    LaunchedEffect(showAssistantWave) {
        if (showAssistantWave == previousShowAssistantWave) return@LaunchedEffect
        previousShowAssistantWave = showAssistantWave

        if (showAssistantWave) {
            // 1. Barrido de izquierda a derecha de la onda blanca
            launch {
                whiteWaveSweepProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
            // 2. Subida del bloque verde + "Asistente CRESCI"
            delay(260)
            launch { greenBlockAlpha.animateTo(1f, tween(durationMillis = 200)) }
            launch {
                greenBlockOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.68f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            // 3. Aparición con rebote de la etiqueta "NEW" o botón Play/Pause
            delay(200)
            launch { newBadgeAlpha.animateTo(1f, tween(durationMillis = 180)) }
            launch {
                newBadgeOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
                )
            }
            launch {
                newBadgeScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium)
                )
            }
        } else {
            launch {
                newBadgeAlpha.animateTo(0f, tween(durationMillis = 140))
                newBadgeScale.snapTo(0.5f)
                newBadgeOffsetY.snapTo(45f)
            }
            launch {
                greenBlockOffsetY.animateTo(150f, tween(durationMillis = 240))
                greenBlockAlpha.snapTo(0f)
            }
            delay(100)
            launch {
                whiteWaveSweepProgress.animateTo(0f, tween(durationMillis = 320))
            }
        }
    }

    // ── Animación de despedida del Emoji SVG (salta como pelota, rebota, guiña y se esconde) ──
    var showEmojiOutro by remember { mutableStateOf(false) }
    var previousIsAudioMode by remember { mutableStateOf(isAudioIntroMode) }
    val emojiOffsetYDp = remember { Animatable(14f) }
    val emojiScaleX = remember { Animatable(1f) }
    val emojiScaleY = remember { Animatable(1f) }
    val emojiRotation = remember { Animatable(0f) }
    val emojiAlpha = remember { Animatable(0f) }
    val emojiWinkProgress = remember { Animatable(0f) }

    LaunchedEffect(isAudioIntroMode, skipOutroEmoji) {
        val wasAudioMode = previousIsAudioMode
        previousIsAudioMode = isAudioIntroMode
        if (wasAudioMode && !isAudioIntroMode && !skipOutroEmoji) {
            showEmojiOutro = true
            val apexDp = if (isPremium) -144f else -118f
            val restDp = if (isPremium) -86f else -49f
            val bounceDp = if (isPremium) -106f else -74f
            val riseEasing = CubicBezierEasing(0.18f, 0.88f, 0.32f, 1f)
            val gravityEasing = CubicBezierEasing(0.55f, 0f, 1f, 0.7f)

            emojiOffsetYDp.snapTo(14f)
            emojiScaleX.snapTo(0.75f)
            emojiScaleY.snapTo(1.22f)
            emojiRotation.snapTo(-10f)
            emojiAlpha.snapTo(1f)
            emojiWinkProgress.snapTo(0f)

            // 1. Disparo hacia arriba como pelota
            launch {
                emojiScaleX.animateTo(1.04f, tween(220, easing = FastOutSlowInEasing))
                emojiScaleX.animateTo(1f, tween(120))
            }
            launch {
                emojiScaleY.animateTo(0.96f, tween(220, easing = FastOutSlowInEasing))
                emojiScaleY.animateTo(1f, tween(120))
            }
            launch {
                emojiRotation.animateTo(8f, tween(340, easing = FastOutSlowInEasing))
            }
            emojiOffsetYDp.animateTo(
                targetValue = apexDp,
                animationSpec = tween(durationMillis = 340, easing = riseEasing)
            )

            // 2. Primera caída con gravedad hasta el borde superior de la barra
            launch {
                emojiRotation.animateTo(0f, tween(260, easing = LinearEasing))
            }
            emojiOffsetYDp.animateTo(
                targetValue = restDp,
                animationSpec = tween(durationMillis = 260, easing = gravityEasing)
            )

            // Aplastamiento de pelota al impactar
            launch { emojiScaleX.animateTo(1.22f, tween(70)) }
            launch { emojiScaleY.animateTo(0.78f, tween(70)) }
            delay(70)

            // 3. Primer rebote de pelota hacia arriba
            launch { emojiScaleX.animateTo(0.94f, tween(150, easing = riseEasing)) }
            launch { emojiScaleY.animateTo(1.08f, tween(150, easing = riseEasing)) }
            emojiOffsetYDp.animateTo(
                targetValue = bounceDp,
                animationSpec = tween(durationMillis = 170, easing = riseEasing)
            )

            // Segunda caída y asentamiento suave
            emojiOffsetYDp.animateTo(
                targetValue = restDp,
                animationSpec = tween(durationMillis = 160, easing = gravityEasing)
            )
            launch { emojiScaleX.animateTo(1.10f, tween(55)) }
            launch { emojiScaleY.animateTo(0.90f, tween(55)) }
            delay(55)
            launch { emojiScaleX.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)) }
            launch { emojiScaleY.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)) }
            delay(80)

            // 4. Guiño animado del ojo con inclinación coqueta
            launch { emojiRotation.animateTo(-7f, tween(140, easing = FastOutSlowInEasing)) }
            emojiWinkProgress.animateTo(1f, tween(120, easing = FastOutSlowInEasing))
            delay(360)
            emojiWinkProgress.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
            launch { emojiRotation.animateTo(0f, tween(130, easing = FastOutSlowInEasing)) }
            delay(130)

            // 5. Pequeño salto y caída detrás de la barra inferior para esconderse
            emojiOffsetYDp.animateTo(
                targetValue = restDp - 10f,
                animationSpec = tween(90, easing = riseEasing)
            )
            launch {
                emojiScaleX.animateTo(0.84f, tween(230, easing = gravityEasing))
            }
            launch {
                emojiScaleY.animateTo(1.14f, tween(230, easing = gravityEasing))
            }
            launch {
                delay(140)
                emojiAlpha.animateTo(0f, tween(90))
            }
            emojiOffsetYDp.animateTo(
                targetValue = 16f,
                animationSpec = tween(durationMillis = 230, easing = gravityEasing)
            )

            showEmojiOutro = false
        }
    }

    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        // ── 1. Contenido base: Columna con Onda y Barra de pestañas ──
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // ── Área de la onda (sólo en Premium) ──
            if (waveContainerHeight > 0.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(waveContainerHeight)
                ) {
                    // CAPA 1: Onda verde + botón "Asistente CRESCI"
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                            .offset { IntOffset(0, greenBlockOffsetY.value.roundToInt()) }
                            .alpha(greenBlockAlpha.value)
                    ) {
                        Spacer(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val sx = size.width / 400f
                                    val sy = size.height / 40f
                                    val greenPath = Path().apply {
                                        moveTo(85f * sx, 22f * sy)
                                        cubicTo(175f * sx, -5.0f * sy, 295f * sx, -4.5f * sy, 400f * sx, 16f * sy)
                                        lineTo(400f * sx, size.height)
                                        lineTo(85f * sx, size.height)
                                        close()
                                    }
                                    onDrawBehind {
                                        drawPath(path = greenPath, color = CresciGreen)
                                    }
                                }
                        )

                        // Contenido de la onda verde:
                        // Estado 1 (normal): [Robot] "Asistente CRESCI"
                        // Estado 2 (audio intro): [Robot hablando] + [Ondas animadas de voz]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 6.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .offset(x = 96.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = showAssistantWave,
                                        onClick = {
                                            when {
                                                isAudioIntroMode -> onToggleAudioPlayPause()
                                                isVoiceListening -> onStopVoiceListening()
                                                isPremium -> onAssistantClick()
                                            }
                                        }
                                    )
                            ) {
                                Spacer(modifier = Modifier.weight(1f))
                                AnimatedContent(
                                    targetState = isWaveAnimatedMode,
                                    transitionSpec = {
                                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)))
                                            .togetherWith(
                                                fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180))
                                            )
                                    },
                                    label = "assistantWaveMode"
                                ) { audioMode ->
                                    if (audioMode) {
                                        val isSpeakingOrListening = if (isAudioIntroMode) isAudioPlaying else isVoiceListening
                                        val waveProgress = if (isAudioIntroMode) audioProgress else 1f
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            RobotAiIcon(
                                                modifier = Modifier.size(19.dp),
                                                tint = CresciWhite,
                                                isSpeaking = isSpeakingOrListening,
                                            )
                                            SpeakingVoiceWaveform(
                                                isPlaying = isSpeakingOrListening,
                                                progress = waveProgress,
                                                modifier = Modifier
                                                    .width(106.dp)
                                                    .height(20.dp),
                                            )
                                            // Espacio reservado para el botón Play/Pause o Parar en la capa zIndex(10f)
                                            Spacer(modifier = Modifier.width(31.dp))
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            RobotAiIcon(
                                                modifier = Modifier.size(19.dp),
                                                tint = CresciWhite
                                            )
                                            Text(
                                                text = "Asistente CRESCI",
                                                color = CresciWhite,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = (-0.2).sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // CAPA 2: Onda blanca con barrido de izquierda a derecha
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(2f)
                            .drawWithCache {
                                val sx = size.width / 400f
                                val sy = size.height / 40f
                                val whitePath = Path().apply {
                                    moveTo(0f, 21f * sy)
                                    cubicTo(75f * sx, 3f * sy, 145f * sx, 31f * sy, 232f * sx, 36f * sy)
                                    cubicTo(300f * sx, 41f * sy, 355f * sx, 27f * sy, 400f * sx, 16f * sy)
                                    lineTo(400f * sx, size.height)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                onDrawBehind {
                                    val sweep = whiteWaveSweepProgress.value
                                    if (sweep >= 0.999f) {
                                        drawPath(path = whitePath, color = CresciWhite)
                                    } else if (sweep > 0.001f) {
                                        clipRect(right = size.width * sweep) {
                                            drawPath(path = whitePath, color = CresciWhite)
                                        }
                                    }
                                }
                            }
                    )
                }
            }

            // ── Fila de los 4 ítems de navegación + ancla del Emoji de despedida ──
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (showEmojiOutro) {
                    val density = LocalDensity.current
                    EmojiCresciOutro(
                        winkProgress = emojiWinkProgress.value,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(0f)
                            .graphicsLayer {
                                translationY = with(density) { emojiOffsetYDp.value.dp.toPx() }
                                scaleX = emojiScaleX.value
                                scaleY = emojiScaleY.value
                                rotationZ = emojiRotation.value
                                alpha = emojiAlpha.value
                            }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                        .then(
                            if (!showAssistantWave) {
                                Modifier.shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(
                                        topStart = navTopCornerRadius,
                                        topEnd = navTopCornerRadius
                                    ),
                                    ambientColor = CresciNavy.copy(alpha = 0.16f),
                                    spotColor = CresciNavy.copy(alpha = 0.18f)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(
                            RoundedCornerShape(
                                topStart = navTopCornerRadius,
                                topEnd = navTopCornerRadius
                            )
                        )
                        .background(CresciWhite)
                        .navigationBarsPadding()
                        .padding(
                            start = 4.dp,
                            end = 4.dp,
                            top = if (showAssistantWave) 0.dp else 12.dp,
                            bottom = 6.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CresciNavTab.entries.forEachIndexed { index, tab ->
                        val isTourFocusTab = highlightTourPulse && tab == CresciNavTab.SERVICIOS
                        CresciNavItemButton(
                            tab = tab,
                            isSelected = selectedIndex == index,
                            onClick = { onTabSelected(index) },
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (isTourFocusTab) {
                                        Modifier
                                            .border(2.dp, CresciGreen, RoundedCornerShape(12.dp))
                                            .background(CresciGreen.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }
            }
        }

        // ── 2. Etiqueta "NEW" o control Play/Pause: Capa flotante superior sobre la cresta verde ──
        if (showAssistantWave || newBadgeAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(waveContainerHeight)
                    .zIndex(10f)
                    .offset { IntOffset(0, greenBlockOffsetY.value.roundToInt()) }
                    .alpha(newBadgeAlpha.value)
                    .padding(top = if (isWaveAnimatedMode) 2.dp else 6.dp),
                contentAlignment = Alignment.TopStart
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .offset(x = 96.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    AnimatedContent(
                        targetState = Triple(isWaveAnimatedMode, isVoiceListening, showNewBadge),
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(initialScale = 0.85f, animationSpec = tween(240)))
                                .togetherWith(
                                    fadeOut(tween(180)) + scaleOut(targetScale = 0.85f, animationSpec = tween(180))
                                )
                        },
                        label = "assistantBadgeOrPlay"
                    ) { (animatedMode, listeningMode, badgeVisible) ->
                        if (animatedMode) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Alineado al espacio exacto tras [Robot(19) + 7 + Wave(106) + 10]
                                Spacer(modifier = Modifier.width(142.dp))
                                if (listeningMode && !isAudioIntroMode) {
                                    VoiceStopControl(onClick = onStopVoiceListening)
                                } else {
                                    AudioPlayPauseControl(
                                        isPlaying = isAudioPlaying,
                                        progress = audioProgress,
                                        onClick = onToggleAudioPlayPause,
                                    )
                                }
                            }
                        } else if (badgeVisible) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Espacio equivalente al bloque central [Icono Robot (19dp) + Espacio (6dp) + Texto "Asistente CRESCI" (~135dp)]
                                Spacer(modifier = Modifier.width(162.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                // Etiqueta NEW ubicada exactamente a la derecha del texto, sobre la cresta verde
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .offset { IntOffset(0, newBadgeOffsetY.value.roundToInt()) }
                                        .scale(newBadgeScale.value)
                                        .background(color = CresciNavy, shape = CircleShape)
                                        .border(1.dp, CresciWhite.copy(alpha = 0.35f), CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "NEW",
                                        color = CresciWhite,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Elemento individual de navegación con indicador circular en Verde (#2CA547) al activarse
 * y etiqueta de texto centrada debajo.
 * Todo el botón (ícono + texto) es táctil con un target amplio (>70dp ancho x ~60dp alto)
 * para garantizar cero fallos de pulsación con los dedos.
 */
@Composable
private fun CresciNavItemButton(
    tab: CresciNavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconColor = if (isSelected) CresciWhite else CresciNavy
    val textColor = if (isSelected) CresciWhite else CresciNavy.copy(alpha = 0.75f)
    val tabShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 0.dp, bottomEnd = 0.dp)

    val tabTranslationY by animateDpAsState(
        targetValue = if (isSelected) 0.dp else 48.dp,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tabTranslationY"
    )
    val tabBgAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "tabBgAlpha"
    )

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .clip(tabShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        // Fondo verde animado que entra de abajo hacia arriba
        Box(
            modifier = Modifier
                .width(62.dp)
                .height(68.dp)
                .graphicsLayer {
                    translationY = tabTranslationY.toPx()
                    alpha = tabBgAlpha
                }
                .clip(tabShape)
                .background(color = CresciGreen, shape = tabShape)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(62.dp)
                .padding(top = 12.dp, bottom = 10.dp)
        ) {
            // Contenedor suave/alargado del icono cuando está inactivo; limpio sobre el fondo verde cuando está activo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(width = 44.dp, height = 28.dp)
            ) {
                if (!isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                color = Color(0xFFE2F1F8).copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp)
                            )
                    )
                }

                // Icono vectorial personalizado
                Canvas(modifier = Modifier.size(20.dp)) {
                    when (tab) {
                        CresciNavTab.CAJA -> drawCajaRegistradoraIcon(iconColor)
                        CresciNavTab.METAS -> drawMetasIcon(iconColor)
                        CresciNavTab.SERVICIOS -> drawServiciosIcon(iconColor)
                        CresciNavTab.PERFIL -> drawPerfilIcon(iconColor)
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Nombre de la sección abajo del icono
            Text(
                text = tab.label,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                letterSpacing = (-0.3).sp
            )
        }
    }
}

/**
 * Icono vectorial del Robot de Asistente IA.
 * Cuando [isSpeaking] es verdadero, anima la boca, la antena y un ligero movimiento orgánico.
 */
@Composable
private fun RobotAiIcon(
    modifier: Modifier = Modifier,
    tint: Color = CresciWhite,
    isSpeaking: Boolean = false,
) {
    val speechPhase = rememberSpeechPhase(active = isSpeaking)
    val mouthOpenness by animateFloatAsState(
        targetValue = if (isSpeaking) {
            (0.25f + 0.75f * ((0.5f + 0.5f * sin(speechPhase * 4f)) * (0.55f + 0.45f * cos(speechPhase * 3f + 0.7f))))
                .coerceIn(0f, 1f)
        } else {
            0f
        },
        animationSpec = tween(durationMillis = if (isSpeaking) 70 else 220),
        label = "robotMouthOpenness"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            if (isSpeaking) {
                translationY = -mouthOpenness * 1.1.dp.toPx()
            }
        }
    ) {
        val s = size.width / 24f
        val stroke = Stroke(width = 1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Antena superior (brilla suavemente mientras habla)
        drawLine(tint, Offset(12f * s, 3f * s), Offset(12f * s, 6f * s), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
        if (mouthOpenness > 0.05f) {
            drawCircle(
                color = tint.copy(alpha = 0.28f * mouthOpenness),
                radius = (2.1f + 0.9f * mouthOpenness) * s,
                center = Offset(12f * s, 2.5f * s)
            )
        }
        drawCircle(
            color = tint,
            radius = (1.1f + 0.35f * mouthOpenness) * s,
            center = Offset(12f * s, 2.5f * s)
        )

        // Cabeza redondeada
        drawRoundRect(
            color = tint,
            topLeft = Offset(5f * s, 6f * s),
            size = Size(14f * s, 12f * s),
            cornerRadius = CornerRadius(5.5f * s, 5.5f * s),
            style = stroke
        )

        // Orejas laterales
        drawLine(tint, Offset(3f * s, 10.5f * s), Offset(3f * s, 13.5f * s), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
        drawLine(tint, Offset(21f * s, 10.5f * s), Offset(21f * s, 13.5f * s), strokeWidth = 1.9f * s, cap = StrokeCap.Round)

        // Ojos y boca (línea calma en reposo, cápsula modulada al hablar)
        drawCircle(tint, radius = 1.1f * s, center = Offset(9.5f * s, 11.5f * s))
        drawCircle(tint, radius = 1.1f * s, center = Offset(14.5f * s, 11.5f * s))
        if (mouthOpenness > 0.08f) {
            val mouthHeight = (1.6f + mouthOpenness * 2.1f) * s
            val mouthWidth = (5.0f - mouthOpenness * 0.9f) * s
            drawRoundRect(
                color = tint,
                topLeft = Offset(12f * s - mouthWidth / 2f, 15f * s - mouthHeight / 2f),
                size = Size(mouthWidth, mouthHeight),
                cornerRadius = CornerRadius(mouthHeight / 2f, mouthHeight / 2f),
            )
        } else {
            drawLine(tint, Offset(9.5f * s, 15f * s), Offset(14.5f * s, 15f * s), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
        }
    }
}

/**
 * Ecualizador de voz continuo en Canvas (cero recomposiciones por barra) que simula la cadencia del habla.
 */
@Composable
private fun SpeakingVoiceWaveform(
    isPlaying: Boolean,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val speechPhase = rememberSpeechPhase(active = isPlaying)
    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.16f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "waveformEnergy"
    )

    Canvas(modifier = modifier) {
        val barCount = 14
        val barWidth = 2.6.dp.toPx()
        val totalBarsWidth = barWidth * barCount
        val spacing = ((size.width - totalBarsWidth) / (barCount - 1)).coerceAtLeast(1.dp.toPx())
        val minBarHeight = 3.2.dp.toPx()
        val maxBarHeight = size.height * 0.88f
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normIndex = i / (barCount - 1).toFloat()
            val edgeEnvelope = sin(((i + 0.85f) / (barCount + 0.7f)) * PI).toFloat()
            val primarySyllable = 0.5f + 0.5f * sin(2f * speechPhase - i * 0.52f) *
                cos(3f * speechPhase + i * 0.31f)
            val secondaryHarmonic = 0.5f + 0.5f * sin(5f * speechPhase + i * 0.88f)
            val dynamicLevel = (0.58f * primarySyllable + 0.42f * secondaryHarmonic) * edgeEnvelope
            val barHeight = minBarHeight + (maxBarHeight - minBarHeight) * (0.14f + 0.86f * dynamicLevel) * energy

            val x = i * (barWidth + spacing)
            val passed = normIndex <= progress
            drawRoundRect(
                color = if (passed || isPlaying) {
                    CresciWhite.copy(alpha = if (passed) 0.98f else 0.72f)
                } else {
                    CresciWhite.copy(alpha = 0.55f)
                },
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = corner,
            )
        }
    }
}

/**
 * Botón circular de Reproducir / Pausar para la voz de bienvenida del Asistente CRESCI.
 */
@Composable
private fun AudioPlayPauseControl(
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseScale = if (!isPlaying) {
        val transition = rememberInfiniteTransition(label = "playInvitePulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "playInviteScale",
        )
        value
    } else {
        1f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(31.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
    ) {
        Canvas(
            modifier = Modifier
                .size(24.dp)
                .scale(pulseScale)
        ) {
            val radius = size.minDimension / 2f
            drawCircle(color = CresciNavy, radius = radius)

            val strokeWidth = 1.6.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = CresciWhite.copy(alpha = 0.28f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth),
            )
            if (progress > 0.005f) {
                drawArc(
                    color = CresciWhite,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            val cx = size.width / 2f
            val cy = size.height / 2f
            if (isPlaying) {
                // Barras de pausa centradas
                val barW = 2.1.dp.toPx()
                val barH = 8.4.dp.toPx()
                val gap = 2.4.dp.toPx()
                val corner = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                drawRoundRect(
                    color = CresciWhite,
                    topLeft = Offset(cx - gap / 2f - barW, cy - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = CresciWhite,
                    topLeft = Offset(cx + gap / 2f, cy - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = corner,
                )
            } else {
                // Triángulo de reproducción con compensación óptica hacia la derecha
                val r = 4.5.dp.toPx()
                val shiftX = 0.9.dp.toPx()
                val playPath = Path().apply {
                    moveTo(cx - r * 0.62f + shiftX, cy - r * 0.92f)
                    lineTo(cx + r * 0.98f + shiftX, cy)
                    lineTo(cx - r * 0.62f + shiftX, cy + r * 0.92f)
                    close()
                }
                drawPath(path = playPath, color = CresciWhite)
            }
        }
    }
}

/**
 * Botón circular rojo de Parar para detener el dictado por voz desde la barra verde.
 */
@Composable
private fun VoiceStopControl(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "voiceStopPulse")
    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "voiceStopScale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(31.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
    ) {
        Canvas(
            modifier = Modifier
                .size(24.dp)
                .scale(pulseScale)
        ) {
            val radius = size.minDimension / 2f
            drawCircle(color = Color(0xFFE53935), radius = radius)
            drawCircle(
                color = CresciWhite.copy(alpha = 0.75f),
                radius = radius - 0.8.dp.toPx(),
                style = Stroke(width = 1.4.dp.toPx()),
            )
            val squareSize = 8.5.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawRoundRect(
                color = CresciWhite,
                topLeft = Offset(cx - squareSize / 2f, cy - squareSize / 2f),
                size = Size(squareSize, squareSize),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun rememberSpeechPhase(active: Boolean): Float {
    if (!active) return 0f
    val transition = rememberInfiniteTransition(label = "assistantSpeechTransition")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "assistantSpeechPhase",
    )
    return phase
}

/**
 * Ilustración vectorial animada (estilo SVG) del emoji que salta tras concluir
 * la bienvenida del asistente, rebota como pelota, guiña un ojo y vuelve a esconderse.
 */
@Composable
private fun EmojiCresciOutro(
    winkProgress: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(46.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.44f
        val ink = Color(0xFF2B1B12)

        // Sombra suave detrás de la esfera
        drawCircle(
            color = CresciNavy.copy(alpha = 0.14f),
            radius = r * 1.06f,
            center = Offset(cx, cy + r * 0.10f)
        )

        // Esfera base con sombreado radial 3D
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFEE58),
                    Color(0xFFFFCA28),
                    Color(0xFFFFA000)
                ),
                center = Offset(cx - r * 0.28f, cy - r * 0.30f),
                radius = r * 1.45f
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Contorno limpio estilo SVG
        drawCircle(
            color = Color(0xFFD98200),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = r * 0.065f)
        )

        // Brillo especular superior izquierdo
        drawOval(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(cx - r * 0.56f, cy - r * 0.72f),
            size = Size(r * 0.52f, r * 0.28f)
        )

        // Mejillas rosadas
        drawOval(
            color = Color(0xFFFF7043).copy(alpha = 0.34f),
            topLeft = Offset(cx - r * 0.68f, cy + r * 0.06f),
            size = Size(r * 0.32f, r * 0.19f)
        )
        drawOval(
            color = Color(0xFFFF7043).copy(alpha = 0.34f),
            topLeft = Offset(cx + r * 0.36f, cy + r * 0.06f),
            size = Size(r * 0.32f, r * 0.19f)
        )

        // Ojo izquierdo abierto con destello blanco
        val leftEyeCenter = Offset(cx - r * 0.31f, cy - r * 0.14f)
        drawOval(
            color = ink,
            topLeft = Offset(leftEyeCenter.x - r * 0.11f, leftEyeCenter.y - r * 0.15f),
            size = Size(r * 0.22f, r * 0.30f)
        )
        drawCircle(
            color = Color.White,
            radius = r * 0.045f,
            center = Offset(leftEyeCenter.x - r * 0.03f, leftEyeCenter.y - r * 0.06f)
        )

        // Ojo derecho animado (abierto -> guiño curvado feliz + destello)
        val rightEyeCenter = Offset(cx + r * 0.31f, cy - r * 0.14f)
        val wink = winkProgress.coerceIn(0f, 1f)
        if (wink < 0.38f) {
            val openFactor = 1f - (wink / 0.38f)
            val eyeH = (r * 0.30f * openFactor).coerceAtLeast(r * 0.05f)
            drawOval(
                color = ink,
                topLeft = Offset(rightEyeCenter.x - r * 0.11f, rightEyeCenter.y - eyeH / 2f),
                size = Size(r * 0.22f, eyeH)
            )
            if (openFactor > 0.45f) {
                drawCircle(
                    color = Color.White.copy(alpha = openFactor),
                    radius = r * 0.045f,
                    center = Offset(rightEyeCenter.x - r * 0.03f, rightEyeCenter.y - eyeH * 0.2f)
                )
            }
        } else {
            val archT = ((wink - 0.38f) / 0.62f).coerceIn(0f, 1f)
            val winkPath = Path().apply {
                moveTo(rightEyeCenter.x - r * 0.17f, rightEyeCenter.y + r * 0.02f)
                quadraticTo(
                    rightEyeCenter.x,
                    rightEyeCenter.y - r * (0.04f + 0.14f * archT),
                    rightEyeCenter.x + r * 0.17f,
                    rightEyeCenter.y + r * 0.02f
                )
            }
            drawPath(
                path = winkPath,
                color = ink,
                style = Stroke(width = r * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Pequeño destello estrella junto al guiño
            val starAlpha = archT
            val sx = cx + r * 0.78f
            val sy = cy - r * 0.52f
            val sr = r * 0.16f * (0.6f + 0.4f * archT)
            val starPath = Path().apply {
                moveTo(sx, sy - sr)
                lineTo(sx + sr * 0.32f, sy - sr * 0.32f)
                lineTo(sx + sr, sy)
                lineTo(sx + sr * 0.32f, sy + sr * 0.32f)
                lineTo(sx, sy + sr)
                lineTo(sx - sr * 0.32f, sy + sr * 0.32f)
                lineTo(sx - sr, sy)
                lineTo(sx - sr * 0.32f, sy - sr * 0.32f)
                close()
            }
            drawPath(starPath, color = Color(0xFFFFF59D).copy(alpha = starAlpha))
            drawPath(
                starPath,
                color = Color(0xFFF59E0B).copy(alpha = starAlpha * 0.85f),
                style = Stroke(width = r * 0.025f, join = StrokeJoin.Round)
            )
        }

        // Sonrisa alegre expresiva (se acentúa levemente durante el guiño)
        val extraSmile = r * 0.05f * wink
        val smilePath = Path().apply {
            moveTo(cx - r * 0.38f - extraSmile * 0.4f, cy + r * 0.22f)
            quadraticTo(
                cx,
                cy + r * (0.58f + 0.08f * wink),
                cx + r * 0.38f + extraSmile * 0.4f,
                cy + r * 0.22f
            )
        }
        drawPath(
            path = smilePath,
            color = ink,
            style = Stroke(width = r * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

// --- Funciones de dibujo vectorial para los 5 iconos (escala 24x24) ---

private fun DrawScope.drawCajaRegistradoraIcon(color: Color) {
    val s = size.width / 24f
    val stroke = Stroke(width = 1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // 1. Visor / pantalla digital superior
    drawRoundRect(
        color = color,
        topLeft = Offset(7.5f * s, 3f * s),
        size = Size(9f * s, 4.5f * s),
        cornerRadius = CornerRadius(1.2f * s, 1.2f * s),
        style = stroke
    )
    // Lectura de pantalla
    drawLine(
        color = color,
        start = Offset(9.5f * s, 5.25f * s),
        end = Offset(14.5f * s, 5.25f * s),
        strokeWidth = 1.4f * s,
        cap = StrokeCap.Round
    )
    // Soporte hacia el cuerpo
    drawLine(
        color = color,
        start = Offset(12f * s, 7.5f * s),
        end = Offset(12f * s, 9f * s),
        strokeWidth = 1.9f * s,
        cap = StrokeCap.Round
    )

    // 2. Cuerpo del teclado inclinado (trapecio)
    val bodyPath = Path().apply {
        moveTo(6f * s, 9f * s)
        lineTo(18f * s, 9f * s)
        lineTo(20.5f * s, 16.5f * s)
        lineTo(3.5f * s, 16.5f * s)
        close()
    }
    drawPath(bodyPath, color = color, style = stroke)

    // Teclas del teclado
    drawCircle(color = color, radius = 0.75f * s, center = Offset(7.5f * s, 12f * s))
    drawCircle(color = color, radius = 0.75f * s, center = Offset(11f * s, 12f * s))
    drawCircle(color = color, radius = 0.75f * s, center = Offset(14.5f * s, 12f * s))
    drawLine(color = color, start = Offset(17.5f * s, 11.5f * s), end = Offset(17.5f * s, 14.5f * s), strokeWidth = 1.4f * s, cap = StrokeCap.Round)

    drawCircle(color = color, radius = 0.75f * s, center = Offset(7.5f * s, 14.5f * s))
    drawCircle(color = color, radius = 0.75f * s, center = Offset(11f * s, 14.5f * s))
    drawCircle(color = color, radius = 0.75f * s, center = Offset(14.5f * s, 14.5f * s))

    // 3. Gaveta inferior / cajón de dinero (Cash drawer)
    drawRoundRect(
        color = color,
        topLeft = Offset(3f * s, 16.5f * s),
        size = Size(18f * s, 4.5f * s),
        cornerRadius = CornerRadius(1.2f * s, 1.2f * s),
        style = stroke
    )
    // Ranura / tirador de la gaveta
    drawLine(
        color = color,
        start = Offset(9.5f * s, 18.8f * s),
        end = Offset(14.5f * s, 18.8f * s),
        strokeWidth = 1.6f * s,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawMetasIcon(color: Color) {
    val s = size.width / 24f
    val stroke = Stroke(width = 1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Asta vertical de la bandera de meta
    drawLine(
        color = color,
        start = Offset(7f * s, 3.5f * s),
        end = Offset(7f * s, 20.5f * s),
        strokeWidth = 2.1f * s,
        cap = StrokeCap.Round
    )

    // Base de apoyo del asta
    drawLine(
        color = color,
        start = Offset(4f * s, 20.5f * s),
        end = Offset(10f * s, 20.5f * s),
        strokeWidth = 2.1f * s,
        cap = StrokeCap.Round
    )

    // Bandera ondeando (banderín de meta financiera)
    val flagPath = Path().apply {
        moveTo(7f * s, 4.2f * s)
        cubicTo(10.5f * s, 3f * s, 14.5f * s, 6.5f * s, 19f * s, 5f * s)
        lineTo(19f * s, 12.5f * s)
        cubicTo(14.5f * s, 14f * s, 10.5f * s, 10.5f * s, 7f * s, 12.2f * s)
        close()
    }
    drawPath(flagPath, color = color, style = stroke)

    // Estrella o detalle de objetivo cumplido en la bandera
    drawCircle(
        color = color,
        radius = 1.25f * s,
        center = Offset(13f * s, 8.8f * s)
    )
}

private fun DrawScope.drawRobotAiIcon(color: Color) {
    val s = size.width / 24f
    val stroke = Stroke(width = 1.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Antena superior
    drawLine(color, Offset(12f * s, 3f * s), Offset(12f * s, 6f * s), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
    drawCircle(color, radius = 1.1f * s, center = Offset(12f * s, 2.5f * s))

    // Cabeza redondeada
    drawRoundRect(
        color = color,
        topLeft = Offset(5f * s, 6f * s),
        size = Size(14f * s, 12f * s),
        cornerRadius = CornerRadius(5.5f * s, 5.5f * s),
        style = stroke
    )

    // Orejas laterales
    drawLine(color, Offset(3.2f * s, 10.5f * s), Offset(3.2f * s, 13.5f * s), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
    drawLine(color, Offset(20.8f * s, 10.5f * s), Offset(20.8f * s, 13.5f * s), strokeWidth = 1.8f * s, cap = StrokeCap.Round)

    // Ojos y sonrisa
    drawCircle(color, radius = 1.2f * s, center = Offset(9.5f * s, 11.5f * s))
    drawCircle(color, radius = 1.2f * s, center = Offset(14.5f * s, 11.5f * s))
    drawLine(color, Offset(9.8f * s, 15f * s), Offset(14.2f * s, 15f * s), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
}

private fun DrawScope.drawServiciosIcon(color: Color) {
    val s = size.width / 24f
    val stroke = Stroke(width = 1.8f * s)
    val r = 2.2f * s
    val boxSize = Size(6.5f * s, 6.5f * s)

    drawRoundRect(
        color = color,
        topLeft = Offset(3.5f * s, 3.5f * s),
        size = boxSize,
        cornerRadius = CornerRadius(r, r),
        style = stroke
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(14f * s, 3.5f * s),
        size = boxSize,
        cornerRadius = CornerRadius(r, r),
        style = stroke
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(3.5f * s, 14f * s),
        size = boxSize,
        cornerRadius = CornerRadius(r, r),
        style = stroke
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(14f * s, 14f * s),
        size = boxSize,
        cornerRadius = CornerRadius(r, r),
        style = stroke
    )
}

private fun DrawScope.drawPerfilIcon(color: Color) {
    val s = size.width / 24f
    val stroke = Stroke(width = 1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Cabeza
    drawCircle(
        color = color,
        radius = 3.8f * s,
        center = Offset(12f * s, 7.5f * s),
        style = stroke
    )

    // Hombros / torso redondeado
    val bodyPath = Path().apply {
        moveTo(4.5f * s, 20.5f * s)
        cubicTo(
            4.5f * s, 15f * s,
            8.5f * s, 14f * s,
            12f * s, 14f * s
        )
        cubicTo(
            15.5f * s, 14f * s,
            19.5f * s, 15f * s,
            19.5f * s, 20.5f * s
        )
    }
    drawPath(bodyPath, color = color, style = stroke)
}

/**
 * Pantalla de ejemplo interactiva lista para probar en Android Studio Preview o en tu App.
 */
@Preview(showBackground = true, backgroundColor = 0xFFF1F5F9)
@Composable
fun CresciBottomBarPreview() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var isPremium by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Button(
            onClick = { isPremium = !isPremium },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isPremium) CresciTeal else CresciNavy
            ),
            shape = CircleShape
        ) {
            Text(
                text = if (isPremium) "Volver a Plan Básico" else "Suscribirse a Plan Premium",
                color = CresciWhite,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isPremium) "Estado: Plan Premium (Asistente CRESCI)" else "Estado: Plan Básico",
            color = CresciNavy,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(48.dp))

        CresciTopBar(
            selectedIndex = selectedTab,
            onTabSelected = { selectedTab = it },
            isPremium = isPremium,
            onAssistantClick = {
                // Al tocar "Asistente CRESCI" selecciona la pestaña de Asistente (índice 2)
                selectedTab = 2
            }
        )
    }
}
