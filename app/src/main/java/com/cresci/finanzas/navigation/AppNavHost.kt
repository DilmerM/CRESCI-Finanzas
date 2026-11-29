package com.cresci.finanzas.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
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
import com.cresci.finanzas.audio.CresciVoiceAssistantController
import com.cresci.finanzas.audio.VoiceCommandConfirmSheet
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
import com.cresci.finanzas.feature.asistente.AgentScreenDestination
import com.cresci.finanzas.feature.asistente.AsistenteScreen
import com.cresci.finanzas.feature.asistente.AsistenteViewModel
import com.cresci.finanzas.feature.auth.AuthScreen
import com.cresci.finanzas.feature.auth.viewmodel.AuthSessionViewModel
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
import com.cresci.finanzas.ui.facturacion.FacturacionScreen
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
    SERVICIO_FIADOS,
    SERVICIO_INVENTARIO,
    SERVICIO_PROVEEDORES,
    SERVICIO_REPORTES,
    SERVICIO_FACTURACION,
    SERVICIO_ASISTENTE,
    SERVICIO_NOTIFICACIONES,
}

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoute.Caja.route,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(context) {
        context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE)
    }

    var isPremium by remember { mutableStateOf(prefs.getBoolean("is_premium_active", false)) }
    var openPixelPayFromExternal by remember { mutableStateOf(false) }
    var activeTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val visitedTabs = remember { mutableStateListOf(true, false, false, false) }
    var activeOverlay by rememberSaveable { mutableStateOf<CajaOverlayScreen?>(null) }

    val setPremiumActive: (Boolean) -> Unit = { active ->
        isPremium = active
        prefs.edit().putBoolean("is_premium_active", active).apply()
    }

    val cajaViewModel: CajaViewModel = koinViewModel()
    val fiadosViewModel: FiadosViewModel = koinViewModel()
    val asistenteViewModel: AsistenteViewModel = koinViewModel()
    val authViewModel: AuthSessionViewModel = koinViewModel()
    val authSession by authViewModel.sessionState.collectAsState()
    val isAuthUnlocked = authSession.isLoggedIn && authSession.isBiometricCompletedForCurrentSession
    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var skipSplashOnAuth by remember { mutableStateOf(false) }
    val showAuthFlow = !isAuthUnlocked || !splashCompleted

    val isOnHomeTabs = currentDestination?.route == AppRoute.Caja.route

    val navigateToSubscriptionCheckout: () -> Unit = {
        activeOverlay = null
        visitedTabs[3] = true
        activeTabIndex = 3
        if (!isOnHomeTabs) {
            navController.popBackStack(AppRoute.Caja.route, inclusive = false)
        }
        openPixelPayFromExternal = true
    }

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

    val showBottomBar = !showAuthFlow &&
            currentDestination?.route != AppRoute.Auth.route &&
            currentDestination?.route != AppRoute.ClienteDetail.route &&
            currentDestination?.route != AppRoute.IngresoInventario.route &&
            currentDestination?.route != AppRoute.VentaProductos.route

    BackHandler(enabled = activeOverlay == null && isOnHomeTabs && activeTabIndex != 0) {
        activeTabIndex = 0
    }
    val introPlayer = remember(context) { AssistantIntroPlayer(context) }
    val introState by introPlayer.state.collectAsState()

    var showVoiceNewBadge by remember {
        mutableStateOf(!prefs.getBoolean("voice_assistant_used", false))
    }
    val voiceController = remember(context) {
        CresciVoiceAssistantController(
            context = context,
            onRecognized = { recognized ->
                asistenteViewModel.submitVoiceCommand(recognized)
            },
        )
    }
    val voiceState by voiceController.state.collectAsState()
    val activeVoiceSpokenText by asistenteViewModel.activeVoiceSpokenText.collectAsState()
    val activeVoiceMessage by asistenteViewModel.activeVoiceMessage.collectAsState()
    val agentCart by asistenteViewModel.agentCart.collectAsState()
    val isAgentSpeaking by asistenteViewModel.isSpeaking.collectAsState()
    val isTtsEnabled by asistenteViewModel.isTtsEnabled.collectAsState()
    val isAudioFirstMode by asistenteViewModel.isAudioFirstMode.collectAsState()
    val autoListenAfterSpeech by asistenteViewModel.autoListenAfterSpeech.collectAsState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showVoiceNewBadge = false
            prefs.edit().putBoolean("voice_assistant_used", true).apply()
            voiceController.startListening()
        }
    }

    val startOrStopVoice: () -> Unit = {
        asistenteViewModel.stopSpeaking()
        if (voiceState.isListening) {
            voiceController.stopListening()
        } else {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMicPermission) {
                showVoiceNewBadge = false
                prefs.edit().putBoolean("voice_assistant_used", true).apply()
                voiceController.startListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(asistenteViewModel) {
        asistenteViewModel.voiceFollowUpTrigger.collect {
            delay(350)
            if (asistenteViewModel.activeVoiceSpokenText.value != null && !voiceController.state.value.isListening) {
                val hasMicPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMicPermission) {
                    voiceController.startListening()
                }
            }
        }
    }

    LaunchedEffect(asistenteViewModel) {
        asistenteViewModel.navigationEvents.collect { dest ->
            asistenteViewModel.dismissVoiceOverlayUiOnly()
            if (currentDestination?.route != AppRoute.Caja.route) {
                navController.popBackStack(AppRoute.Caja.route, inclusive = false)
            }
            when (dest) {
                AgentScreenDestination.CAJA -> {
                    activeOverlay = null
                    visitedTabs[0] = true
                    activeTabIndex = 0
                }
                AgentScreenDestination.METAS -> {
                    activeOverlay = null
                    visitedTabs[1] = true
                    activeTabIndex = 1
                }
                AgentScreenDestination.SERVICIOS -> {
                    activeOverlay = null
                    visitedTabs[2] = true
                    activeTabIndex = 2
                }
                AgentScreenDestination.PERFIL -> {
                    activeOverlay = null
                    visitedTabs[3] = true
                    activeTabIndex = 3
                }
                AgentScreenDestination.FIADOS -> {
                    visitedTabs[2] = true
                    activeTabIndex = 2
                    activeOverlay = CajaOverlayScreen.SERVICIO_FIADOS
                }
                AgentScreenDestination.INVENTARIO -> {
                    visitedTabs[2] = true
                    activeTabIndex = 2
                    activeOverlay = CajaOverlayScreen.SERVICIO_INVENTARIO
                }
                AgentScreenDestination.PROVEEDORES -> {
                    visitedTabs[2] = true
                    activeTabIndex = 2
                    activeOverlay = CajaOverlayScreen.SERVICIO_PROVEEDORES
                }
                AgentScreenDestination.REPORTES -> {
                    visitedTabs[2] = true
                    activeTabIndex = 2
                    activeOverlay = CajaOverlayScreen.SERVICIO_REPORTES
                }
                AgentScreenDestination.FACTURACION -> {
                    visitedTabs[2] = true
                    activeTabIndex = 2
                    activeOverlay = CajaOverlayScreen.SERVICIO_FACTURACION
                }
                AgentScreenDestination.NOTIFICACIONES -> {
                    visitedTabs[3] = true
                    activeTabIndex = 3
                    activeOverlay = CajaOverlayScreen.SERVICIO_NOTIFICACIONES
                }
                AgentScreenDestination.INGRESO_INVENTARIO -> {
                    visitedTabs[0] = true
                    activeTabIndex = 0
                    activeOverlay = CajaOverlayScreen.INGRESO_INVENTARIO
                }
                AgentScreenDestination.VENTA_RAPIDA -> {
                    visitedTabs[0] = true
                    activeTabIndex = 0
                    activeOverlay = CajaOverlayScreen.VENTA_PRODUCTOS
                }
            }
        }
    }

    DisposableEffect(voiceController) {
        onDispose {
            voiceController.release()
        }
    }

    var previousIsPremium by remember { mutableStateOf(isPremium) }
    LaunchedEffect(isPremium) {
        val wasPremium = previousIsPremium
        previousIsPremium = isPremium
        if (!wasPremium && isPremium) {
            val alreadyPlayedPremium = prefs.getBoolean("premium_audio_played_once", false)
            if (!alreadyPlayedPremium) {
                prefs.edit().putBoolean("premium_audio_played_once", true).apply()
                introPlayer.startCustomAudio(
                    rawResId = com.cresci.finanzas.R.raw.voz_bienvenido_cresci_premium,
                    enableTour = false,
                )
            }
        }
    }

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

    LaunchedEffect(isOnHomeTabs, showBottomBar, activeOverlay, showAuthFlow) {
        if (showAuthFlow || !isOnHomeTabs || !showBottomBar || activeOverlay != null) {
            introPlayer.pause()
        } else if (!introPlayer.hasTriggeredThisSession) {
            val alreadyPlayedIntro = prefs.getBoolean("intro_audio_played_once", false)
            if (!alreadyPlayedIntro) {
                delay(450L)
                prefs.edit().putBoolean("intro_audio_played_once", true).apply()
                introPlayer.startIntro()
            }
        }
    }

    var stableHomeBottomPadding by remember { mutableStateOf(0.dp) }
    val activeTourStep = if (
        introState.isAudioMode &&
        introState.isTourEnabled &&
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
        if (showAuthFlow) {
            AuthScreen(
                skipSplashToWelcome = skipSplashOnAuth,
                viewModel = authViewModel,
                onAuthSuccess = {
                    skipSplashOnAuth = false
                    splashCompleted = true
                },
            )
        } else {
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
                                onAssistantClick = { startOrStopVoice() },
                                isAudioIntroMode = introState.isAudioMode,
                                isAudioPlaying = introState.isPlaying,
                                audioProgress = introState.progress,
                                onToggleAudioPlayPause = introPlayer::togglePlayPause,
                                skipOutroEmoji = introState.wasSkipped,
                                highlightTourPulse = activeTourStep == CajaTourStep.PREMIUM_ASSISTANT,
                                showNewBadge = showVoiceNewBadge,
                                isVoiceListening = voiceState.isListening,
                                onStopVoiceListening = voiceController::stopListening,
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
                        Box(modifier = Modifier.fillMaxSize()) {
                            AuthScreen(
                                skipSplashToWelcome = skipSplashOnAuth,
                                viewModel = authViewModel,
                                onAuthSuccess = {
                                    skipSplashOnAuth = false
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
                                        bottomContentPadding = stableHomeBottomPadding,
                                        onNavigateToFiados = { activeOverlay = CajaOverlayScreen.SERVICIO_FIADOS },
                                        onNavigateToInventario = { activeOverlay = CajaOverlayScreen.SERVICIO_INVENTARIO },
                                        onNavigateToProveedores = { activeOverlay = CajaOverlayScreen.SERVICIO_PROVEEDORES },
                                        onNavigateToReportes = { activeOverlay = CajaOverlayScreen.SERVICIO_REPORTES },
                                        onNavigateToFacturacion = { activeOverlay = CajaOverlayScreen.SERVICIO_FACTURACION },
                                        onNavigateToAsistente = { activeOverlay = CajaOverlayScreen.SERVICIO_ASISTENTE },
                                        onNavigateToSubscription = navigateToSubscriptionCheckout,
                                    )
                                },
                                {
                                    PerfilScreen(
                                        isPremium = isPremium,
                                        onActivatePremium = { setPremiumActive(true) },
                                        onCancelPremium = { setPremiumActive(false) },
                                        onNavigateToNotificaciones = { activeOverlay = CajaOverlayScreen.SERVICIO_NOTIFICACIONES },
                                        onLogout = {
                                            authViewModel.logout()
                                            activeOverlay = null
                                            activeTabIndex = 0
                                            skipSplashOnAuth = true
                                        },
                                        openPixelPayImmediately = openPixelPayFromExternal,
                                        onPixelPaySheetConsumed = { openPixelPayFromExternal = false },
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
                                onTogglePremium = navigateToSubscriptionCheckout,
                                isVoiceListening = voiceState.isListening,
                                onVoiceButtonClick = startOrStopVoice,
                                viewModel = asistenteViewModel,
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
                                onNavigateUp = { navController.popBackStack() },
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
                                onTogglePremium = navigateToSubscriptionCheckout,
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
                            ReportesScreen(
                                onNavigateUp = { navController.popBackStack() },
                            )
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

            if (introState.isAudioMode && introState.isTourEnabled && isOnHomeTabs && activeTabIndex != 0 && activeOverlay == null) {
                TourSkipButton(
                    onClick = introPlayer::skipIntro,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 12.dp, end = 16.dp),
                )
            }

            if (showBottomBar && (voiceState.isListening || voiceState.errorMessage != null)) {
                val isListeningNow = voiceState.isListening
                val pillText = if (isListeningNow) {
                    voiceState.partialText.ifBlank { "Escuchando... di ej. \"vender 20 botellas de agua\"" }
                } else {
                    voiceState.errorMessage.orEmpty()
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isListeningNow) Color(0xFF0B3D63) else Color(0xFFFEF2F2),
                    border = BorderStroke(
                        1.dp,
                        if (isListeningNow) Color(0xFF2CA547).copy(alpha = 0.7f) else Color(0xFFE53935).copy(alpha = 0.4f),
                    ),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            bottom = stableHomeBottomPadding + 8.dp,
                        )
                        .clickable {
                            if (isListeningNow) {
                                voiceController.stopListening()
                            } else {
                                voiceController.clearError()
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isListeningNow) Icons.Filled.Mic else Icons.Filled.Close,
                            contentDescription = null,
                            tint = if (isListeningNow) Color(0xFF38C158) else Color(0xFFE53935),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = pillText,
                            color = if (isListeningNow) Color.White else Color(0xFFE53935),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }

            // Capa emergente sobre la barra de navegación inferior con animación tipo ola acuosa fluida.
            LiquidWaveOverlayHost(
                targetOverlay = activeOverlay,
                onDismiss = { activeOverlay = null },
                cajaViewModel = cajaViewModel,
                fiadosViewModel = fiadosViewModel,
                asistenteViewModel = asistenteViewModel,
                isVoiceListening = voiceState.isListening,
                onVoiceButtonClick = startOrStopVoice,
                isPremium = isPremium,
                onTogglePremium = navigateToSubscriptionCheckout,
                onNavigateToCliente = { customerId ->
                    activeOverlay = null
                    navController.navigate(AppRoute.ClienteDetail.createRoute(customerId))
                },
            )

            activeVoiceSpokenText?.let { spoken ->
                VoiceCommandConfirmSheet(
                    spokenText = spoken,
                    message = activeVoiceMessage,
                    agentCart = agentCart,
                    isSpeaking = isAgentSpeaking,
                    isVoiceListening = voiceState.isListening,
                    isTtsEnabled = isTtsEnabled,
                    isAudioFirstMode = isAudioFirstMode,
                    autoListenAfterSpeech = autoListenAfterSpeech,
                    onToggleTts = { asistenteViewModel.toggleTtsEnabled() },
                    onToggleAudioFirstMode = { asistenteViewModel.toggleAudioFirstMode() },
                    onToggleAutoListen = { asistenteViewModel.toggleAutoListenAfterSpeech() },
                    onStopSpeaking = { asistenteViewModel.stopSpeaking() },
                    onReplayVoice = { asistenteViewModel.replayActiveVoiceMessage() },
                    onConfirm = { msgId -> asistenteViewModel.confirmAction(msgId) },
                    onRemoveCartItem = { prodId -> asistenteViewModel.removeFromAgentCart(prodId) },
                    onCheckoutCart = { asistenteViewModel.checkoutAgentCart() },
                    onClearCart = { asistenteViewModel.clearAgentCart() },
                    onRetryVoice = {
                        asistenteViewModel.stopSpeaking()
                        startOrStopVoice()
                    },
                    onSelectSuggestion = { suggestion ->
                        asistenteViewModel.submitVoiceCommand(suggestion)
                    },
                    onOpenFullAssistant = {
                        asistenteViewModel.dismissVoiceOverlay()
                        if (activeOverlay != null) {
                            activeOverlay = CajaOverlayScreen.SERVICIO_ASISTENTE
                        } else if (currentDestination?.route != AppRoute.Asistente.route) {
                            navController.navigate(AppRoute.Asistente.route) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onDismiss = {
                        if (voiceState.isListening) voiceController.stopListening()
                        asistenteViewModel.dismissVoiceOverlay()
                    },
                )
            }
            }
        }
    }
}

@Composable
private fun LiquidWaveOverlayHost(
    targetOverlay: CajaOverlayScreen?,
    onDismiss: () -> Unit,
    cajaViewModel: CajaViewModel,
    fiadosViewModel: FiadosViewModel,
    asistenteViewModel: AsistenteViewModel,
    isVoiceListening: Boolean,
    onVoiceButtonClick: () -> Unit,
    isPremium: Boolean,
    onTogglePremium: () -> Unit,
    onNavigateToCliente: (String) -> Unit,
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
            // Esperar a que termine la composición, medición e hidratación inicial de la pantalla hija
            // (aún recortada al 100% en progress = 0f) antes de iniciar el reloj de la ola.
            repeat(3) { withFrameNanos { } }
            waveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 600,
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
                        isPremium = isPremium,
                        onNavigateUp = onDismiss,
                    )
                }
                CajaOverlayScreen.SERVICIO_FIADOS -> {
                    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF6F8FA))
                            .statusBarsPadding(),
                    ) {
                        FiadosScreen(
                            onNavigateToCliente = onNavigateToCliente,
                            onNavigateUp = onDismiss,
                            bottomContentPadding = navBottomPadding,
                            viewModel = fiadosViewModel,
                        )
                    }
                }
                CajaOverlayScreen.SERVICIO_INVENTARIO -> {
                    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF6F8FA))
                            .statusBarsPadding(),
                    ) {
                        InventarioScreen(
                            isPremium = isPremium,
                            onTogglePremium = onTogglePremium,
                            onNavigateUp = onDismiss,
                            bottomContentPadding = navBottomPadding,
                        )
                    }
                }
                CajaOverlayScreen.SERVICIO_PROVEEDORES -> {
                    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF6F8FA))
                            .statusBarsPadding(),
                    ) {
                        ProveedoresScreen(
                            onNavigateUp = onDismiss,
                            bottomContentPadding = navBottomPadding,
                        )
                    }
                }
                CajaOverlayScreen.SERVICIO_REPORTES -> {
                    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF6F8FA))
                            .statusBarsPadding(),
                    ) {
                        ReportesScreen(
                            onNavigateUp = onDismiss,
                            bottomContentPadding = navBottomPadding,
                        )
                    }
                }
                CajaOverlayScreen.SERVICIO_FACTURACION -> {
                    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF6F8FA))
                            .statusBarsPadding(),
                    ) {
                        FacturacionScreen(
                            onNavigateUp = onDismiss,
                            bottomContentPadding = navBottomPadding,
                            onRecordIncomeInCaja = { amount, note ->
                                cajaViewModel.recordMovement(
                                    type = com.cresci.finanzas.core.model.TransactionType.INCOME,
                                    amountText = String.format(java.util.Locale.US, "%.2f", amount.amountMinor / 100.0),
                                    note = note,
                                )
                            },
                        )
                    }
                }
                CajaOverlayScreen.SERVICIO_ASISTENTE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF6F8FA))
                            .navigationBarsPadding(),
                    ) {
                        AsistenteScreen(
                            onNavigateUp = onDismiss,
                            isPremium = isPremium,
                            onTogglePremium = onTogglePremium,
                            isVoiceListening = isVoiceListening,
                            onVoiceButtonClick = onVoiceButtonClick,
                            viewModel = asistenteViewModel,
                        )
                    }
                }
                CajaOverlayScreen.SERVICIO_NOTIFICACIONES -> {
                    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF6F8FA))
                            .statusBarsPadding(),
                    ) {
                        com.cresci.finanzas.ui.perfil.NotificacionesScreen(
                            onNavigateUp = onDismiss,
                            bottomContentPadding = navBottomPadding,
                        )
                    }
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

