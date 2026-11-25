package com.cresci.finanzas.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cresci.finanzas.audio.AssistantIntroPlayer
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cresci.app.ui.components.CresciBottomBar
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.ui.CajaTourStep
import com.cresci.finanzas.core.ui.LocalActiveCurrency
import com.cresci.finanzas.core.ui.TourSkipButton
import com.cresci.finanzas.feature.asistente.AsistenteScreen
import com.cresci.finanzas.feature.auth.AuthScreen
import com.cresci.finanzas.feature.caja.CajaScreen
import com.cresci.finanzas.feature.caja.CajaViewModel
import com.cresci.finanzas.feature.fiados.ClienteDetailScreen
import com.cresci.finanzas.feature.fiados.FiadosScreen
import com.cresci.finanzas.feature.fiados.FiadosViewModel
import com.cresci.finanzas.feature.inventario.InventarioScreen
import com.cresci.finanzas.feature.proveedores.ProveedoresScreen
import com.cresci.finanzas.feature.reportes.ReportesScreen
import com.cresci.finanzas.ui.caja.IngresoInventarioScreen
import com.cresci.finanzas.ui.caja.VentaProductosScreen
import com.cresci.finanzas.ui.metas.MetasScreen
import com.cresci.finanzas.ui.perfil.PerfilScreen
import com.cresci.finanzas.ui.servicios.ServiciosScreen
import org.koin.androidx.compose.koinViewModel

/** Rutas de primer nivel de la aplicación. */
sealed class AppRoute(val route: String) {
    data object Auth           : AppRoute("auth")
    data object Caja           : AppRoute("caja")
    data object Metas          : AppRoute("metas")
    data object Asistente      : AppRoute("asistente")
    data object Servicios      : AppRoute("servicios")
    data object Perfil         : AppRoute("perfil")

    // Sub-rutas accesibles desde Servicios o accesos directos
    data object Fiados         : AppRoute("fiados")
    data object ClienteDetail  : AppRoute("fiados/{customerId}") {
        fun createRoute(customerId: String) = "fiados/$customerId"
    }
    data object Inventario     : AppRoute("inventario")
    data object Proveedores    : AppRoute("proveedores")
    data object Reportes       : AppRoute("reportes")
    data object IngresoInventario : AppRoute("ingreso_inventario")
    data object VentaProductos    : AppRoute("venta_productos")
}

private enum class CajaOverlayScreen {
    INGRESO_INVENTARIO,
    VENTA_PRODUCTOS,
}

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoute.Caja.route,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()

    var isPremium by rememberSaveable { mutableStateOf(false) }
    var activeTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val visitedTabs = remember { mutableStateListOf(true, false, false, false) }
    var activeOverlay by rememberSaveable { mutableStateOf<CajaOverlayScreen?>(null) }

    val cajaViewModel: CajaViewModel = koinViewModel()
    val fiadosViewModel: FiadosViewModel = koinViewModel()

    val isOnHomeTabs = currentDestination?.route == AppRoute.Caja.route

    // El índice activo cambia en el mismo frame sin esperar reconstrucciones de Navigation Compose
    val selectedIndex = when {
        isOnHomeTabs -> activeTabIndex
        currentDestination?.hierarchy?.any {
            it.route == AppRoute.Fiados.route ||
            it.route == AppRoute.Reportes.route ||
            it.route == AppRoute.Inventario.route ||
            it.route == AppRoute.Proveedores.route
        } == true -> 2
        currentDestination?.hierarchy?.any { it.route == AppRoute.Asistente.route } == true -> -1
        currentDestination?.route == AppRoute.IngresoInventario.route -> 0
        currentDestination?.route == AppRoute.VentaProductos.route -> 0
        else -> 0
    }

    val showBottomBar = currentDestination?.route != AppRoute.Auth.route &&
            currentDestination?.route != AppRoute.ClienteDetail.route &&
            currentDestination?.route != AppRoute.IngresoInventario.route &&
            currentDestination?.route != AppRoute.VentaProductos.route

    BackHandler(enabled = activeOverlay == null && isOnHomeTabs && activeTabIndex != 0) {
        activeTabIndex = 0
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val introPlayer = remember(context) { AssistantIntroPlayer(context) }
    val introState by introPlayer.state.collectAsState()

    DisposableEffect(lifecycleOwner, introPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                introPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            introPlayer.release()
        }
    }

    LaunchedEffect(isOnHomeTabs, showBottomBar, activeOverlay) {
        if (!isOnHomeTabs || !showBottomBar || activeOverlay != null) {
            introPlayer.pause()
        } else if (!introPlayer.hasTriggeredThisSession) {
            delay(450L)
            introPlayer.startIntro()
        }
    }

    var stableHomeBottomPadding by remember { mutableStateOf(0.dp) }
    val activeTourStep = if (
        introState.isAudioMode &&
        isOnHomeTabs &&
        showBottomBar &&
        activeTabIndex == 0 &&
        activeOverlay == null
    ) {
        CajaTourStep.fromPositionMs(introState.positionMs)
    } else {
        null
    }

    CompositionLocalProvider(LocalActiveCurrency provides activeCurrency) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color(0xFFF8FAFC),
                bottomBar = {
                    if (showBottomBar) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            CresciBottomBar(
                                selectedIndex = selectedIndex,
                                onTabSelected = { index ->
                                    visitedTabs[index] = true
                                    activeTabIndex = index
                                    if (!isOnHomeTabs) {
                                        navController.popBackStack(AppRoute.Caja.route, inclusive = false)
                                    }
                                },
                                isPremium = isPremium,
                                onAssistantClick = {
                                    if (currentDestination?.route != AppRoute.Asistente.route) {
                                        navController.navigate(AppRoute.Asistente.route) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                isAudioIntroMode = introState.isAudioMode,
                                isAudioPlaying = introState.isPlaying,
                                audioProgress = introState.progress,
                                onToggleAudioPlayPause = introPlayer::togglePlayPause,
                                skipOutroEmoji = introState.wasSkipped,
                                highlightTourPulse = activeTourStep == CajaTourStep.PREMIUM_ASSISTANT,
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val topPadding = innerPadding.calculateTopPadding()
                val bottomPadding = innerPadding.calculateBottomPadding()
                if (showBottomBar && bottomPadding > 0.dp) {
                    stableHomeBottomPadding = bottomPadding
                }

                // Transiciones horizontales puras sin fadeIn/fadeOut para evitar capas saveLayer costosas
                val subscreenEnter: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition) = {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(180, easing = FastOutSlowInEasing)
                    )
                }
                val subscreenExit: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition) = {
                    slideOutHorizontally(
                        targetOffsetX = { -(it * 0.25f).toInt() },
                        animationSpec = tween(180, easing = FastOutSlowInEasing)
                    )
                }
                val subscreenPopEnter: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition) = {
                    slideInHorizontally(
                        initialOffsetX = { -(it * 0.25f).toInt() },
                        animationSpec = tween(180, easing = FastOutSlowInEasing)
                    )
                }
                val subscreenPopExit: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition) = {
                    slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(180, easing = FastOutSlowInEasing)
                    )
                }

                NavHost(
                    navController    = navController,
                    startDestination = startDestination,
                    modifier         = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding),
                    enterTransition  = { EnterTransition.None },
                    exitTransition   = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition  = { ExitTransition.None },
                ) {
                    composable(AppRoute.Auth.route) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            AuthScreen(
                                onAuthSuccess = {
                                    navController.navigate(AppRoute.Caja.route) {
                                        popUpTo(AppRoute.Auth.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }

                    // Contenedor persistente de las 4 pestañas principales (cambio instantáneo sin recrear vistas)
                    // Se extiende detrás del bottomBar para mantener la transparencia total del Canvas de ondas.
                    composable(AppRoute.Caja.route) {
                        KeepAliveMainTabs(
                            selectedIndex = activeTabIndex,
                            visited = visitedTabs,
                            tabs = listOf(
                                {
                                    CajaScreen(
                                        viewModel = cajaViewModel,
                                        bottomContentPadding = stableHomeBottomPadding,
                                        activeTourStep = activeTourStep,
                                        isTourAudioPaused = introState.isAudioMode && !introState.isPlaying,
                                        onSkipIntroTour = introPlayer::skipIntro,
                                        onNavigateToIngresoInventario = {
                                            activeOverlay = CajaOverlayScreen.INGRESO_INVENTARIO
                                        },
                                        onNavigateToVentaProductos = {
                                            activeOverlay = CajaOverlayScreen.VENTA_PRODUCTOS
                                        }
                                    )
                                },
                                {
                                    MetasScreen(
                                        bottomContentPadding = stableHomeBottomPadding
                                    )
                                },
                                {
                                    ServiciosScreen(
                                        isPremium = isPremium,
                                        onTogglePremium = { isPremium = !isPremium },
                                        bottomContentPadding = stableHomeBottomPadding,
                                        onNavigateToFiados = { navController.navigate(AppRoute.Fiados.route) },
                                        onNavigateToInventario = { navController.navigate(AppRoute.Inventario.route) },
                                        onNavigateToProveedores = { navController.navigate(AppRoute.Proveedores.route) },
                                        onNavigateToReportes = { navController.navigate(AppRoute.Reportes.route) },
                                        onNavigateToAsistente = {
                                            navController.navigate(AppRoute.Asistente.route)
                                        }
                                    )
                                },
                                {
                                    PerfilScreen(
                                        isPremium = isPremium,
                                        onTogglePremium = { isPremium = !isPremium },
                                        bottomContentPadding = stableHomeBottomPadding
                                    )
                                }
                            )
                        )
                    }

                    // Pantalla Especial: Asistente IA (Apertura vertical desde el botón flotante inferior)
                    composable(
                        route = AppRoute.Asistente.route,
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { it },
                                animationSpec = tween(200, easing = FastOutSlowInEasing)
                            )
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { it },
                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                            )
                        },
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = {
                            slideOutVertically(
                                targetOffsetY = { it },
                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                            )
                        }
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            AsistenteScreen(
                                isPremium = isPremium,
                                onTogglePremium = { isPremium = !isPremium },
                            )
                        }
                    }

                    composable(
                        route = AppRoute.Fiados.route,
                        enterTransition = subscreenEnter,
                        exitTransition = subscreenExit,
                        popEnterTransition = subscreenPopEnter,
                        popExitTransition = subscreenPopExit
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            FiadosScreen(
                                onNavigateToCliente = { customerId ->
                                    navController.navigate(AppRoute.ClienteDetail.createRoute(customerId))
                                },
                                viewModel = fiadosViewModel,
                            )
                        }
                    }

                    composable(
                        route     = AppRoute.ClienteDetail.route,
                        arguments = listOf(navArgument("customerId") { type = NavType.StringType }),
                        enterTransition = subscreenEnter,
                        exitTransition = subscreenExit,
                        popEnterTransition = subscreenPopEnter,
                        popExitTransition = subscreenPopExit
                    ) { backStackEntry ->
                        val customerId = backStackEntry.arguments?.getString("customerId") ?: return@composable
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            ClienteDetailScreen(
                                customerId    = customerId,
                                onNavigateUp  = { navController.popBackStack() },
                            )
                        }
                    }

                    composable(
                        route = AppRoute.Inventario.route,
                        enterTransition = subscreenEnter,
                        exitTransition = subscreenExit,
                        popEnterTransition = subscreenPopEnter,
                        popExitTransition = subscreenPopExit
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            InventarioScreen(
                                isPremium = isPremium,
                                onTogglePremium = { isPremium = !isPremium },
                                onNavigateUp = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = AppRoute.Proveedores.route,
                        enterTransition = subscreenEnter,
                        exitTransition = subscreenExit,
                        popEnterTransition = subscreenPopEnter,
                        popExitTransition = subscreenPopExit
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            ProveedoresScreen(
                                onNavigateUp = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = AppRoute.Reportes.route,
                        enterTransition = subscreenEnter,
                        exitTransition = subscreenExit,
                        popEnterTransition = subscreenPopEnter,
                        popExitTransition = subscreenPopExit
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            ReportesScreen()
                        }
                    }

                    // ── Subpantallas de Caja ──
                    composable(
                        route = AppRoute.IngresoInventario.route,
                        enterTransition = subscreenEnter,
                        exitTransition = subscreenExit,
                        popEnterTransition = subscreenPopEnter,
                        popExitTransition = subscreenPopExit
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            IngresoInventarioScreen(
                                onNavigateUp = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = AppRoute.VentaProductos.route,
                        enterTransition = subscreenEnter,
                        exitTransition = subscreenExit,
                        popEnterTransition = subscreenPopEnter,
                        popExitTransition = subscreenPopExit
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                            VentaProductosScreen(
                                cajaViewModel = cajaViewModel,
                                onNavigateUp = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }

            if (introState.isAudioMode && isOnHomeTabs && activeTabIndex != 0 && activeOverlay == null) {
                TourSkipButton(
                    onClick = introPlayer::skipIntro,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 12.dp, end = 16.dp),
                )
            }

            // Capa emergente sobre la barra de navegación inferior con animación tipo ola acuosa fluida.
            LiquidWaveOverlayHost(
                targetOverlay = activeOverlay,
                onDismiss = { activeOverlay = null },
                cajaViewModel = cajaViewModel,
            )
        }
    }
}

@Composable
private fun LiquidWaveOverlayHost(
    targetOverlay: CajaOverlayScreen?,
    onDismiss: () -> Unit,
    cajaViewModel: CajaViewModel,
) {
    // Siempre 0f en construcción — la animación de entrada parte desde aquí.
    val waveProgress = remember { Animatable(0f) }
    // displayedOverlay retiene cuál overlay mostrar durante entrada y salida
    var displayedOverlay by remember { mutableStateOf<CajaOverlayScreen?>(null) }

    BackHandler(enabled = targetOverlay != null) {
        onDismiss()
    }

    LaunchedEffect(targetOverlay) {
        if (targetOverlay != null) {
            waveProgress.snapTo(0f)
            displayedOverlay = targetOverlay
            // Esperar a que termine la primera composición/medición de la pantalla hija
            // (aún recortada al 100% en progress = 0f) antes de iniciar el reloj de la ola.
            withFrameNanos { }
            withFrameNanos { }
            waveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 560,
                    easing = CubicBezierEasing(0.30f, 0.08f, 0.20f, 1f)
                )
            )
        } else {
            if (displayedOverlay != null) {
                waveProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 400,
                        easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
                    )
                )
            }
            displayedOverlay = null
        }
    }

    // Sin overlay visible no montamos ningún Box ni interceptor táctil sobre la pantalla.
    val currentOverlay = displayedOverlay ?: return
    val density = LocalDensity.current
    val maxAmplitudePx = with(density) { 46.dp.toPx() }
    val outerCrestLeadPx = with(density) { 26.dp.toPx() }
    val innerCrestLeadPx = with(density) { 12.dp.toPx() }
    val settleOffsetPx = with(density) { 18.dp.toPx() }

    val outerWavePath = remember { Path() }
    val innerWavePath = remember { Path() }
    val clipWavePath = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .drawBehind {
                val p = waveProgress.value
                if (p > 0.001f && p < 0.999f) {
                    populateLiquidWavePath(
                        path = outerWavePath,
                        width = size.width,
                        height = size.height,
                        progress = p,
                        maxAmplitudePx = maxAmplitudePx,
                        extraReachPx = outerCrestLeadPx,
                        phaseShift = 0.55f,
                    )
                    drawPath(path = outerWavePath, color = Color(0x2E107F8D))

                    populateLiquidWavePath(
                        path = innerWavePath,
                        width = size.width,
                        height = size.height,
                        progress = p,
                        maxAmplitudePx = maxAmplitudePx,
                        extraReachPx = innerCrestLeadPx,
                        phaseShift = 0.25f,
                    )
                    drawPath(path = innerWavePath, color = Color(0x402CA547))
                }
            }
            .graphicsLayer {
                val p = waveProgress.value
                clip = p < 0.999f
                if (clip) {
                    shape = LiquidWaveRevealShape(
                        progress = p,
                        maxAmplitudePx = maxAmplitudePx,
                        reusablePath = clipWavePath,
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = (1f - waveProgress.value) * settleOffsetPx
                }
        ) {
            when (currentOverlay) {
                CajaOverlayScreen.INGRESO_INVENTARIO -> {
                    IngresoInventarioScreen(onNavigateUp = onDismiss)
                }
                CajaOverlayScreen.VENTA_PRODUCTOS -> {
                    VentaProductosScreen(
                        cajaViewModel = cajaViewModel,
                        onNavigateUp = onDismiss,
                    )
                }
            }
        }
    }
}

private class LiquidWaveRevealShape(
    private val progress: Float,
    private val maxAmplitudePx: Float,
    private val reusablePath: Path,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (progress >= 0.999f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }
        if (progress <= 0.001f) {
            return Outline.Rectangle(Rect(size.width, 0f, size.width, size.height))
        }
        populateLiquidWavePath(
            path = reusablePath,
            width = size.width,
            height = size.height,
            progress = progress,
            maxAmplitudePx = maxAmplitudePx,
        )
        return Outline.Generic(reusablePath)
    }

    override fun equals(other: Any?): Boolean =
        other is LiquidWaveRevealShape &&
            other.progress == progress &&
            other.maxAmplitudePx == maxAmplitudePx

    override fun hashCode(): Int = 31 * progress.hashCode() + maxAmplitudePx.hashCode()
}

private fun populateLiquidWavePath(
    path: Path,
    width: Float,
    height: Float,
    progress: Float,
    maxAmplitudePx: Float,
    extraReachPx: Float = 0f,
    phaseShift: Float = 0f,
) {
    path.rewind()
    if (width <= 0f || height <= 0f || progress <= 0.001f) return

    val clamped = progress.coerceIn(0f, 1f)
    val envelope = sin(clamped * PI).toFloat()
    val amp = maxAmplitudePx * envelope
    val frontX = (1f - clamped) * (width + 2f * amp) - amp - extraReachPx
    val phase = clamped * 2.2f * PI.toFloat() + phaseShift

    val steps = 48
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val y = t * height
        val wave = sin(t * 2.4f * PI.toFloat() - phase) * 0.72f +
            sin(t * 4.8f * PI.toFloat() + phase * 1.35f) * 0.28f
        val x = frontX + wave * amp
        if (i == 0) path.moveTo(x, 0f) else path.lineTo(x, y)
    }
    path.lineTo(width + amp * 2f + 16f, height)
    path.lineTo(width + amp * 2f + 16f, 0f)
    path.close()
}

/**
 * Mantiene las pestañas principales ya visitadas en la composición para conservar
 * estado y scroll, midiendo y dibujando únicamente la pestaña activa.
 */
@Composable
private fun KeepAliveMainTabs(
    selectedIndex: Int,
    visited: List<Boolean>,
    tabs: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier.fillMaxSize(),
        content = {
            tabs.forEachIndexed { index, tabContent ->
                Box(modifier = Modifier.fillMaxSize()) {
                    if (visited.getOrElse(index) { false } || index == selectedIndex) {
                        tabContent()
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val safeIndex = selectedIndex.coerceIn(0, measurables.lastIndex)
        val activePlaceable = measurables[safeIndex].measure(constraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            activePlaceable.placeRelative(0, 0)
        }
    }
}

