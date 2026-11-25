package com.cresci.finanzas.ui.perfil

import android.content.Context
import com.cresci.finanzas.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.app.ui.components.CresciGreen
import com.cresci.app.ui.components.CresciNavy
import com.cresci.app.ui.components.CresciWhite
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.ui.CresciTabHeader

@Composable
fun PerfilScreen(
    isPremium: Boolean,
    onTogglePremium: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE) }
    var userName by remember { mutableStateOf(prefs.getString("user_name", "Dilmer") ?: "Dilmer") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FA))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottomContentPadding + 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                CresciTabHeader(
                    eyebrow = "Configuración CRESCI",
                    title = "Perfil del Negocio",
                    subtitle = "Preferencias, moneda y plan activo",
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Encabezado de Usuario / Comercio
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { showNameDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CresciWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(CresciNavy, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userName.take(1).uppercase().ifBlank { "C" },
                                color = CresciWhite,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = userName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = CresciNavy
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar nombre",
                                    tint = CresciGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "Toca para cambiar nombre • Negocio Verificado",
                                fontSize = 12.sp,
                                color = CresciNavy.copy(alpha = 0.65f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isPremium) CresciGreen.copy(alpha = 0.15f) else Color(0xFFE2E8F0),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isPremium) "Plan Premium Activo ★" else "Plan Básico Gratuito",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPremium) CresciGreen else CresciNavy
                                )
                            }
                        }
                    }
                }
            }

            // Switch Interactivo de Plan Básico vs Premium (Para testeo y demostración inmediata)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onTogglePremium() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPremium) CresciNavy else Color(0xFFF0F4F8)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isPremium) CresciGreen else Color(0xFFCFD8DC),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isPremium) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = CresciWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.candado),
                                        contentDescription = "Bloqueado",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = if (isPremium) "Suscripción Premium" else "Activar Plan Premium",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = if (isPremium) CresciWhite else CresciNavy
                                )
                                Text(
                                    text = if (isPremium)
                                        "Onda animada, Asistente IA y Facturación activos"
                                    else
                                        "Bloquea funciones premium para simular usuario básico",
                                    fontSize = 12.sp,
                                    color = if (isPremium) CresciWhite.copy(alpha = 0.75f) else CresciNavy.copy(alpha = 0.7f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = isPremium,
                            onCheckedChange = { onTogglePremium() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CresciWhite,
                                checkedTrackColor = CresciGreen,
                                uncheckedThumbColor = Color(0xFF90A4AE),
                                uncheckedTrackColor = Color(0xFFCFD8DC)
                            )
                        )
                    }
                }
            }

            // Opciones de Configuración
            item {
                Text(
                    text = "Preferencias del Sistema",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CresciNavy,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CresciWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingRow(
                            icon = Icons.Default.Payments,
                            title = "Moneda del Negocio",
                            subtitle = "${activeCurrency.flagEmoji} ${activeCurrency.name} (${activeCurrency.code} ${activeCurrency.symbol})",
                            onClick = { showCurrencyDialog = true }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                        SettingRow(
                            icon = Icons.Default.CloudSync,
                            title = "Modo Fuera de Línea (Offline)",
                            subtitle = "Room DB + Sincronización automática de Outbox"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                        SettingRow(
                            icon = Icons.Default.Security,
                            title = "Seguridad y Datos",
                            subtitle = "Almacenamiento seguro local cifrado"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                        SettingRow(
                            icon = Icons.Default.SupportAgent,
                            title = "Soporte WhatsApp CRESCI",
                            subtitle = "Atención directa de lunes a sábado"
                        )
                    }
                }
            }

            // Acerca de
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEBF3F5))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = CresciNavy,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "CRESCI Finanzas v1.0.0",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = CresciNavy
                            )
                            Text(
                                text = "Clean Architecture • Kotlin 2 • Jetpack Compose",
                                fontSize = 11.5.sp,
                                color = CresciNavy.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Modal de edición del nombre del usuario/negocio
    if (showNameDialog) {
        var tempName by remember { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = {
                Text(
                    text = "Nombre del Negocio o Titular",
                    fontWeight = FontWeight.Bold,
                    color = CresciNavy
                )
            },
            text = {
                Column {
                    Text(
                        text = "Este nombre aparecerá en tus saludos personalizados diarios en la Caja Registradora.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CresciNavy.copy(alpha = 0.75f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        singleLine = true,
                        label = { Text("Tu nombre") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = tempName.trim().ifBlank { "Dilmer" }
                        userName = clean
                        prefs.edit().putString("user_name", clean).apply()
                        showNameDialog = false
                    }
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold, color = CresciGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancelar", color = CresciNavy.copy(alpha = 0.7f))
                }
            }
        )
    }

    // Modal de selección de divisa / moneda
    if (showCurrencyDialog) {
        SelectCurrencyDialog(
            currentSelectedCode = activeCurrency.code,
            onSelectCurrency = { selected ->
                CurrencyConfig.setCurrencyByCode(selected.code)
                runCatching {
                    context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putString("currency_code", selected.code)
                        .apply()
                }
                showCurrencyDialog = false
            },
            onDismiss = { showCurrencyDialog = false }
        )
    }
}

@Composable
private fun SelectCurrencyDialog(
    currentSelectedCode: String,
    onSelectCurrency: (CurrencyInfo) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Seleccionar Moneda del Negocio",
                fontWeight = FontWeight.Bold,
                color = CresciNavy,
                fontSize = 18.sp
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CurrencyConfig.AVAILABLE_CURRENCIES, key = { it.code }) { curr ->
                    val isSelected = curr.code.equals(currentSelectedCode, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) CresciGreen.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onSelectCurrency(curr) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = curr.flagEmoji, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = curr.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (isSelected) CresciNavy else Color(0xFF263238)
                            )
                            Text(
                                text = "${curr.country} • ${curr.code} (${curr.symbol})",
                                fontSize = 12.sp,
                                color = Color(0xFF78909C)
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Seleccionado",
                                tint = CresciGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = CresciNavy, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CresciNavy,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = CresciNavy
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = CresciNavy.copy(alpha = 0.65f)
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = Color(0xFFB0BEC5),
            modifier = Modifier.size(16.dp)
        )
    }
}
