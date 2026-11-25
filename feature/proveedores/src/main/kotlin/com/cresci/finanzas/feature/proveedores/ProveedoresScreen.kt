package com.cresci.finanzas.feature.proveedores

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cresci.finanzas.core.ui.CresciTopBar
import com.cresci.finanzas.core.ui.EmptyState

@Composable
fun ProveedoresScreen(
    onNavigateUp: (() -> Unit)? = null,
) {
    Scaffold(
        topBar = {
            CresciTopBar(
                title = "Proveedores",
                onNavigateUp = onNavigateUp,
            )
        }
    ) { innerPadding ->
        EmptyState(
            icon = Icons.Filled.LocalShipping,
            title = "Módulo de Proveedores",
            subtitle = "Próximamente disponible en la siguiente actualización",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}
