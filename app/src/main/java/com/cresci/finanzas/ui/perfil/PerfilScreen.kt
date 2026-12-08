package com.cresci.finanzas.ui.perfil

import android.content.Context
import android.content.SharedPreferences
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
    onActivatePremium: () -> Unit,
    onCancelPremium: () -> Unit,
    onNavigateToNotificaciones: () -> Unit = {},
    onLogout: () -> Unit = {},
    openPixelPayImmediately: Boolean = false,
    onPixelPaySheetConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showProfileEditSheet by remember { mutableStateOf(false) }
    var showPixelPaySheet by remember { mutableStateOf(false) }
    var showCancelSubscriptionSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE) }
    var userName by remember { mutableStateOf(prefs.getString("user_name", "Dilmer") ?: "Dilmer") }
    var userBirthDate by remember { mutableStateOf(prefs.getString("user_birth_date", "") ?: "") }
    var userEmail by remember { mutableStateOf(prefs.getString("user_email", "") ?: "") }
    var userPassword by remember { mutableStateOf(prefs.getString("user_password", "") ?: "") }
    var userPhone by remember { mutableStateOf(prefs.getString("user_phone", "") ?: "") }
    var lastPixelPayTxId by remember { mutableStateOf(prefs.getString("pixelpay_last_tx_id", null)) }
    var lastPixelPayLast4 by remember { mutableStateOf(prefs.getString("pixelpay_last_last4", null)) }
    var unreadNotificationsCount by remember(context) {
        mutableIntStateOf(NotificationCenterStore.countUnreadStoredEvents(context))
    }

    DisposableEffect(prefs, context) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            unreadNotificationsCount = NotificationCenterStore.countUnreadStoredEvents(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    LaunchedEffect(openPixelPayImmediately, isPremium) {
        if (openPixelPayImmediately) {
            if (!isPremium) {
                showPixelPaySheet = true
            }
            onPixelPaySheetConsumed()
        }
    }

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
                    imageRes = com.cresci.finanzas.core.ui.R.drawable.imagen_cabecera_perfil,
                    imageDescription = "Perfil del Negocio",
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Encabezado de Usuario / Comercio
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { showProfileEditSheet = true },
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
                                text = "Toca para editar información personal • Negocio Verificado",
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

            // Suscripción CRESCI — Único punto de pago/cancelación con PixelPay
            item {
                val premiumPriceLabel = "${activeCurrency.symbol} 150.00"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CresciWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    if (isPremium) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Payments,
                                    contentDescription = null,
                                    tint = CresciNavy,
                                    modifier = Modifier.size(19.dp),
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Suscripción Premium",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = CresciNavy,
                                )
                                Text(
                                    text = if (!lastPixelPayLast4.isNullOrBlank()) {
                                        "Tarjeta •••• $lastPixelPayLast4 · $premiumPriceLabel/mes"
                                    } else {
                                        "Plan activo · $premiumPriceLabel/mes"
                                    },
                                    fontSize = 12.sp,
                                    color = CresciNavy.copy(alpha = 0.62f),
                                )
                            }

                            com.cresci.finanzas.core.ui.CresciTactileButton(
                                text = "Cancelar",
                                onClick = { showCancelSubscriptionSheet = true },
                                surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                                extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                                textColor = Color(0xFFE53935),
                                faceHeight = 36.dp,
                                extrusionDepth = 3.dp,
                                cornerRadius = 10.dp,
                                fillMaxWidth = false,
                                horizontalPadding = 14.dp,
                            ) {
                                Text(
                                    text = "Cancelar",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE53935),
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Payments,
                                    contentDescription = null,
                                    tint = CresciNavy,
                                    modifier = Modifier.size(19.dp),
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Plan Premium",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = CresciNavy,
                                )
                                Text(
                                    text = "$premiumPriceLabel/mes · Pago con PixelPay",
                                    fontSize = 12.sp,
                                    color = CresciNavy.copy(alpha = 0.62f),
                                )
                            }

                            com.cresci.finanzas.core.ui.CresciTactileButton(
                                text = "Suscribirme",
                                onClick = { showPixelPaySheet = true },
                                surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NavyGradient,
                                extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NavyExtrusion,
                                faceHeight = 36.dp,
                                extrusionDepth = 3.dp,
                                cornerRadius = 10.dp,
                                fillMaxWidth = false,
                                horizontalPadding = 14.dp,
                            ) {
                                Text(
                                    text = "Suscribirme",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CresciWhite,
                                )
                            }
                        }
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
                            icon = Icons.Default.Notifications,
                            title = "Notificaciones",
                            subtitle = if (unreadNotificationsCount > 0) {
                                "$unreadNotificationsCount sin leer • Alertas de negocio y pagos"
                            } else {
                                "Alertas de stock, fiados, pagos y más"
                            },
                            badgeCount = unreadNotificationsCount,
                            onClick = onNavigateToNotificaciones
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                        SettingRow(
                            icon = Icons.Default.Payments,
                            title = "Moneda del Negocio",
                            subtitle = "${activeCurrency.flagEmoji} ${activeCurrency.name} (${activeCurrency.code} ${activeCurrency.symbol})",
                            onClick = { showCurrencyDialog = true }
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

            item {
                OutlinedButton(
                    onClick = {
                        android.widget.Toast.makeText(
                            context,
                            "Sesión cerrada",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        onLogout()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFFEF2F2),
                        contentColor = Color(0xFFDC2626),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Cerrar sesión",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cerrar sesión",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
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

    // Modal de edición de información personal del perfil
    if (showProfileEditSheet) {
        var tempName by remember { mutableStateOf(userName) }
        var tempBirthDate by remember { mutableStateOf(userBirthDate) }
        var tempEmail by remember { mutableStateOf(userEmail) }
        var tempPassword by remember { mutableStateOf(userPassword) }
        var tempPhone by remember { mutableStateOf(userPhone) }
        var passwordVisible by remember { mutableStateOf(false) }

        com.cresci.finanzas.core.ui.CresciModalBottomSheet(
            onDismiss = { showProfileEditSheet = false },
        ) { dismissSmoothly ->
            Text(
                text = "Información Personal",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CresciNavy,
            )
            Text(
                text = "Actualiza tus datos personales y de contacto.",
                style = MaterialTheme.typography.bodySmall,
                color = CresciNavy.copy(alpha = 0.75f),
            )
            OutlinedTextField(
                value = tempName,
                onValueChange = { tempName = it },
                singleLine = true,
                label = { Text("Nombre") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tempBirthDate,
                onValueChange = { tempBirthDate = it },
                singleLine = true,
                label = { Text("Fecha de cumpleaños") },
                placeholder = { Text("DD/MM/AAAA") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tempEmail,
                onValueChange = { tempEmail = it },
                singleLine = true,
                label = { Text("Correo electrónico") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Email
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tempPassword,
                onValueChange = { tempPassword = it },
                singleLine = true,
                label = { Text("Contraseña") },
                visualTransformation = if (passwordVisible) {
                    androidx.compose.ui.text.input.VisualTransformation.None
                } else {
                    androidx.compose.ui.text.input.PasswordVisualTransformation()
                },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                ),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            },
                            contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tempPhone,
                onValueChange = { tempPhone = it },
                singleLine = true,
                label = { Text("Número de teléfono") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Cancelar",
                    onClick = dismissSmoothly,
                    surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                    extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                    textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Guardar",
                    onClick = {
                        val cleanName = tempName.trim().ifBlank { "Dilmer" }
                        val cleanBirthDate = tempBirthDate.trim()
                        val cleanEmail = tempEmail.trim()
                        val cleanPassword = tempPassword
                        val cleanPhone = tempPhone.trim()

                        userName = cleanName
                        userBirthDate = cleanBirthDate
                        userEmail = cleanEmail
                        userPassword = cleanPassword
                        userPhone = cleanPhone

                        prefs.edit()
                            .putString("user_name", cleanName)
                            .putString("user_birth_date", cleanBirthDate)
                            .putString("user_email", cleanEmail)
                            .putString("user_password", cleanPassword)
                            .putString("user_phone", cleanPhone)
                            .apply()
                        dismissSmoothly()
                    },
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }
        }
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

    if (showPixelPaySheet) {
        PixelPaySandboxBottomSheet(
            defaultHolderName = userName,
            amountLabel = "${activeCurrency.symbol} 150.00",
            onDismiss = { showPixelPaySheet = false },
            onPaymentSuccess = { receipt ->
                lastPixelPayTxId = receipt.transactionId
                lastPixelPayLast4 = receipt.last4
                prefs.edit()
                    .putString("pixelpay_last_tx_id", receipt.transactionId)
                    .putString("pixelpay_last_last4", receipt.last4)
                    .apply()
                showPixelPaySheet = false
                onActivatePremium()
                NotificationCenterStore.recordEvent(
                    context = context,
                    title = "Pago PixelPay exitoso",
                    message = "Se procesó el pago ${receipt.transactionId} con tarjeta •••• ${receipt.last4 ?: "4242"}. Tu Plan Premium ha sido activado.",
                    category = NotificationCategory.PAYMENT,
                )
            },
        )
    }

    if (showCancelSubscriptionSheet) {
        com.cresci.finanzas.core.ui.CresciModalBottomSheet(
            onDismiss = { showCancelSubscriptionSheet = false },
        ) { dismissSmoothly ->
            Text(
                text = "¿Cancelar Plan Premium?",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CresciNavy,
            )
            Text(
                text = "Si cancelas tu suscripción volverás al Plan Básico Gratuito y perderás acceso a Facturación CFDI, Cresci Automatic, CARDEX y Lector de códigos hasta que vuelvas a suscribirte con PixelPay.",
                style = MaterialTheme.typography.bodySmall,
                color = CresciNavy.copy(alpha = 0.78f),
                lineHeight = 18.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Mantener Plan",
                    onClick = dismissSmoothly,
                    surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                    extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                    textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Confirmar Cancelación",
                    onClick = {
                        lastPixelPayTxId = null
                        lastPixelPayLast4 = null
                        prefs.edit()
                            .remove("pixelpay_last_tx_id")
                            .remove("pixelpay_last_last4")
                            .apply()
                        onCancelPremium()
                        NotificationCenterStore.recordEvent(
                            context = context,
                            title = "Suscripción Premium cancelada",
                            message = "Tu plan volvió a Plan Básico Gratuito. Puedes reactivarlo cuando gustes desde la Pasarela PixelPay.",
                            category = NotificationCategory.PAYMENT,
                        )
                        dismissSmoothly()
                    },
                    surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                    extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                    textColor = Color(0xFFE53935),
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }
        }
    }
}

@Composable
private fun SelectCurrencyDialog(
    currentSelectedCode: String,
    onSelectCurrency: (CurrencyInfo) -> Unit,
    onDismiss: () -> Unit
) {
    com.cresci.finanzas.core.ui.CresciModalBottomSheet(
        onDismiss = onDismiss,
        scrollable = false,
    ) { dismissSmoothly ->
        Text(
            text = "Seleccionar Moneda del Negocio",
            fontWeight = FontWeight.ExtraBold,
            color = CresciNavy,
            fontSize = 19.sp,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CurrencyConfig.AVAILABLE_CURRENCIES, key = { it.code }) { curr ->
                val isSelected = curr.code.equals(currentSelectedCode, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CresciGreen.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable {
                            onSelectCurrency(curr)
                            dismissSmoothly()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = curr.flagEmoji, fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = curr.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp,
                            color = if (isSelected) CresciNavy else Color(0xFF263238),
                        )
                        Text(
                            text = "${curr.country} • ${curr.code} (${curr.symbol})",
                            fontSize = 12.sp,
                            color = Color(0xFF78909C),
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Seleccionado",
                            tint = CresciGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        com.cresci.finanzas.core.ui.CresciTactileButton(
            text = "Cerrar",
            onClick = dismissSmoothly,
            surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
            extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
            textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
            fillMaxWidth = true,
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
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

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(24.dp)
                    .background(CresciGreen, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = CresciWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = Color(0xFFB0BEC5),
            modifier = Modifier.size(16.dp)
        )
    }
}
