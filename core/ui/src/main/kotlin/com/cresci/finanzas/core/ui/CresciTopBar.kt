package com.cresci.finanzas.core.ui

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cresci.app.ui.components.CresciNavTab
import com.cresci.app.ui.components.CresciTopBar as AnimatedTopBar
import com.cresci.app.ui.components.CresciBottomBar as AnimatedBottomBar

/**
 * Top Bar animado con ondas, soporte para Asistente CRESCI y 5 pestañas de navegación.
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
    modifier: Modifier = Modifier,
) {
    AnimatedTopBar(
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        isPremium = isPremium,
        onAssistantClick = onAssistantClick,
        isAudioIntroMode = isAudioIntroMode,
        isAudioPlaying = isAudioPlaying,
        audioProgress = audioProgress,
        onToggleAudioPlayPause = onToggleAudioPlayPause,
        modifier = modifier,
    )
}

/**
 * Versión de barra animada con alias de BottomBar.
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
    modifier: Modifier = Modifier,
) {
    AnimatedBottomBar(
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        isPremium = isPremium,
        onAssistantClick = onAssistantClick,
        isAudioIntroMode = isAudioIntroMode,
        isAudioPlaying = isAudioPlaying,
        audioProgress = audioProgress,
        onToggleAudioPlayPause = onToggleAudioPlayPause,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CresciTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onNavigateUp: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (onNavigateUp != null) {
                IconButton(onClick = onNavigateUp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Regresar",
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}
