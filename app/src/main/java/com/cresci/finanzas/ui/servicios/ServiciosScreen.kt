package com.cresci.finanzas.ui.servicios

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShowChart
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.app.ui.components.CresciGreen
import com.cresci.app.ui.components.CresciNavy
import com.cresci.app.ui.components.CresciTeal
import com.cresci.app.ui.components.CresciWhite
import com.cresci.finanzas.R
import com.cresci.finanzas.core.ui.CresciTabHeader
import com.cresci.finanzas.feature.caja.R as CajaR

private data class ServiceGridItem(
    val id: String,
    val title: String,
    val planType: PlanType,
    val description: String,
    val extraNote: String? = null,
    @DrawableRes val imageRes: Int? = null,
    val fallbackIcon: ImageVector,
    val cardAccentBg: Color,
    val fallbackTint: Color,
    val isLocked: Boolean = false,
    val actionLabel: String,
    val onAction: () -> Unit,
)

@Composable
fun ServiciosScreen(
    isPremium: Boolean,
    onNavigateToFiados: () -> Unit,
    onNavigateToInventario: () -> Unit,
    onNavigateToProveedores: () -> Unit,
    onNavigateToReportes: () -> Unit,
    onNavigateToFacturacion: () -> Unit,
    onNavigateToAsistente: () -> Unit,
    onNavigateToSubscription: () -> Unit = {},
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    var lockedDialogFeature by remember { mutableStateOf<String?>(null) }
    var inspectedService by remember { mutableStateOf<ServiceGridItem?>(null) }
    val haptic = LocalHapticFeedback.current

    val services = listOf(
        ServiceGridItem(
            id = "fiados",
            title = "Fiados y WhatsApp",
            planType = PlanType.GRATIS,
            description = "Control de crédito a clientes, saldo de deudas pendientes y recordatorios automáticos enviados por WhatsApp con un solo toque.",
            imageRes = R.drawable.fiados_whatsaap,
            fallbackIcon = Icons.Default.People,
            cardAccentBg = Color(0xFFEAF7EE),
            fallbackTint = CresciGreen,
            actionLabel = "Gestionar Fiados",
            onAction = onNavigateToFiados,
        ),
        ServiceGridItem(
            id = "inventario",
            title = "Inventario",
            planType = PlanType.GRATIS_CON_MEJORAS,
            description = "Registro de entradas, existencias y salidas en tiempo real. Incluye catálogo con fotos y control de existencias mínimas.",
            extraNote = if (isPremium) {
                "CARDEX y código de barras desbloqueados."
            } else {
                "Existencias gratis • CARDEX y código de barras en Premium."
            },
            imageRes = CajaR.drawable.inventario,
            fallbackIcon = Icons.Default.Inventory2,
            cardAccentBg = Color(0xFFE6F4FA),
            fallbackTint = CresciNavy,
            actionLabel = "Abrir Inventario",
            onAction = onNavigateToInventario,
        ),
        ServiceGridItem(
            id = "proveedores",
            title = "Proveedores",
            planType = PlanType.GRATIS,
            description = "Directorio de proveedores, registro de contactos clave, costos de abastecimiento y seguimiento de pedidos pendientes.",
            imageRes = R.drawable.proveedores,
            fallbackIcon = Icons.Default.LocalShipping,
            cardAccentBg = Color(0xFFF1ECFD),
            fallbackTint = Color(0xFF5E35B1),
            actionLabel = "Ver Proveedores",
            onAction = onNavigateToProveedores,
        ),
        ServiceGridItem(
            id = "reportes",
            title = "Reportes",
            planType = PlanType.GRATIS,
            description = "Resumen de flujo de efectivo, balance de ingresos y gastos, ganancias operativas y estado de resultados.",
            imageRes = R.drawable.reportes,
            fallbackIcon = Icons.Default.ShowChart,
            cardAccentBg = Color(0xFFE3F5F3),
            fallbackTint = CresciTeal,
            actionLabel = "Ver Reportes",
            onAction = onNavigateToReportes,
        ),
        ServiceGridItem(
            id = "facturacion",
            title = "Facturación",
            planType = PlanType.PREMIUM,
            description = "Emisión de facturas fiscales CFDI 4.0, timbrado automático, generación de PDF/XML y envío directo por correo o WhatsApp.",
            imageRes = R.drawable.facturacion,
            fallbackIcon = Icons.Default.ReceiptLong,
            cardAccentBg = if (isPremium) Color(0xFFFFF8E1) else Color(0xFFF1F5F9),
            fallbackTint = if (isPremium) Color(0xFFF57F17) else Color(0xFF64748B),
            isLocked = !isPremium,
            actionLabel = if (isPremium) "Emitir Factura" else "Desbloquear",
            onAction = {
                if (isPremium) {
                    onNavigateToFacturacion()
                } else {
                    lockedDialogFeature = "Facturación Electrónica CFDI 4.0"
                }
            },
        ),
        ServiceGridItem(
            id = "ia",
            title = "Cresci Automatic",
            planType = PlanType.PREMIUM,
            description = "Diccionario de datos operativo, acciones por código, voz rápida y modo agéntico para ventas, caja e inventario.",
            imageRes = R.drawable.automatizacion_ia,
            fallbackIcon = Icons.Default.AutoAwesome,
            cardAccentBg = if (isPremium) Color(0xFFE0F7FA) else Color(0xFFF1F5F9),
            fallbackTint = if (isPremium) CresciTeal else Color(0xFF64748B),
            isLocked = !isPremium,
            actionLabel = if (isPremium) "Abrir Cresci Automatic" else "Desbloquear",
            onAction = {
                if (isPremium) {
                    onNavigateToAsistente()
                } else {
                    lockedDialogFeature = "Cresci Automatic"
                }
            },
        ),
    )

    val serviceRows = remember(services) { services.chunked(2) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cabecera unificada idéntica a Caja Registradora
            item {
                CresciTabHeader(
                    eyebrow = "Módulos CRESCI",
                    title = "Servicios del Negocio",
                    subtitle = "Herramientas para potenciar tu administración",
                    imageRes = com.cresci.finanzas.core.ui.R.drawable.imagen_cabecera_servicios,
                    imageDescription = "Servicios del Negocio",
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Cuadrícula de servicios (2 columnas limpias con imagen + título)
            items(serviceRows) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { service ->
                        ServiceGridCard(
                            service = service,
                            onClick = service.onAction,
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                inspectedService = service
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Modal de explicación breve al mantener presionada una tarjeta
    inspectedService?.let { service ->
        com.cresci.finanzas.core.ui.CresciModalBottomSheet(
            onDismiss = { inspectedService = null },
        ) { dismissSmoothly ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(service.cardAccentBg),
                ) {
                    if (service.imageRes != null) {
                        Image(
                            painter = painterResource(id = service.imageRes),
                            contentDescription = service.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(56.dp),
                        )
                    } else {
                        Icon(
                            imageVector = service.fallbackIcon,
                            contentDescription = null,
                            tint = service.fallbackTint,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = CresciNavy,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = service.description,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = Color(0xFF334155),
            )
            if (!service.extraNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = service.extraNote,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = CresciNavy,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Cerrar",
                    onClick = dismissSmoothly,
                    surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                    extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                    textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = service.actionLabel,
                    onClick = {
                        val action = service.onAction
                        dismissSmoothly()
                        action()
                    },
                    surfaceGradient = if (service.isLocked) {
                        com.cresci.finanzas.core.ui.CresciTactileDefaults.NavyGradient
                    } else {
                        com.cresci.finanzas.core.ui.CresciTactileDefaults.GreenGradient
                    },
                    extrusionColor = if (service.isLocked) {
                        com.cresci.finanzas.core.ui.CresciTactileDefaults.NavyExtrusion
                    } else {
                        com.cresci.finanzas.core.ui.CresciTactileDefaults.GreenExtrusion
                    },
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }
        }
    }

    // Modal de función bloqueada
    lockedDialogFeature?.let { featureName ->
        com.cresci.finanzas.core.ui.CresciModalBottomSheet(
            onDismiss = { lockedDialogFeature = null },
        ) { dismissSmoothly ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.candado),
                    contentDescription = "Premium bloqueado",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(64.dp),
                )
                Text(
                    text = "Función Exclusiva Premium",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = CresciNavy,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = "«$featureName» está disponible exclusivamente en el Plan Premium de CRESCI.",
                fontSize = 14.sp,
                color = Color(0xFF424242),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Beneficios del Plan Premium:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = CresciNavy,
                )
                BulletBenefit("Facturación electrónica ilimitada CFDI 4.0")
                BulletBenefit("Cresci Automatic: comandos por voz, código y modo agéntico")
                BulletBenefit("Lector de código de barras y CARDEX de inventario")
                BulletBenefit("Asistente CRESCI integrado con consultas ilimitadas")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Más tarde",
                    onClick = dismissSmoothly,
                    surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                    extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                    textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Ir a Suscripción",
                    onClick = {
                        dismissSmoothly()
                        onNavigateToSubscription()
                    },
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }
        }
    }
}

enum class PlanType {
    GRATIS,
    GRATIS_CON_MEJORAS,
    PREMIUM
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServiceGridCard(
    service: ServiceGridItem,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CresciWhite),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0).copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (service.isLocked) 1.dp else 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .alpha(if (service.isLocked) 0.88f else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Área visual limpia y protagonista con la ilustración del servicio
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                service.cardAccentBg,
                                service.cardAccentBg.copy(alpha = 0.55f),
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (service.imageRes != null) {
                    Image(
                        painter = painterResource(id = service.imageRes),
                        contentDescription = service.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(94.dp)
                            .offset(y = (-10).dp),
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(60.dp)
                            .offset(y = (-8).dp)
                            .background(Color.White.copy(alpha = 0.85f), CircleShape)
                            .border(1.dp, service.fallbackTint.copy(alpha = 0.16f), CircleShape),
                    ) {
                        Icon(
                            imageVector = service.fallbackIcon,
                            contentDescription = service.title,
                            tint = service.fallbackTint,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                if (service.isLocked) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.candado),
                            contentDescription = "Premium",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = service.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CresciNavy,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BulletBenefit(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = CresciGreen,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, fontSize = 12.5.sp, color = CresciNavy)
    }
}
