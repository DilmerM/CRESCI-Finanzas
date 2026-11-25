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
    onTogglePremium: () -> Unit,
    onNavigateToFiados: () -> Unit,
    onNavigateToInventario: () -> Unit,
    onNavigateToProveedores: () -> Unit,
    onNavigateToReportes: () -> Unit,
    onNavigateToAsistente: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    var lockedDialogFeature by remember { mutableStateOf<String?>(null) }
    var showFacturacionDemoDialog by remember { mutableStateOf(false) }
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
                    showFacturacionDemoDialog = true
                } else {
                    lockedDialogFeature = "Facturación Electrónica CFDI 4.0"
                }
            },
        ),
        ServiceGridItem(
            id = "ia",
            title = "Automatización IA",
            planType = PlanType.PREMIUM,
            description = "Predicción de ventas futuras, planificación de abastecimiento, apoyo en talento humano y asistente operativo 24/7.",
            imageRes = R.drawable.automatizacion_ia,
            fallbackIcon = Icons.Default.AutoAwesome,
            cardAccentBg = if (isPremium) Color(0xFFE0F7FA) else Color(0xFFF1F5F9),
            fallbackTint = if (isPremium) CresciTeal else Color(0xFF64748B),
            isLocked = !isPremium,
            actionLabel = if (isPremium) "Abrir Asistente IA" else "Desbloquear",
            onAction = {
                if (isPremium) {
                    onNavigateToAsistente()
                } else {
                    lockedDialogFeature = "Automatización con Inteligencia Artificial"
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
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Banner del Plan Actual con botón de prueba interactiva
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPremium) CresciNavy else Color(0xFFEBF3F5)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            color = if (isPremium) CresciGreen else Color(0xFFFFA000),
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPremium) "PLAN PREMIUM ACTIVO" else "PLAN BÁSICO",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = if (isPremium) CresciGreen else CresciNavy
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isPremium)
                                    "Todas las funciones desbloqueadas sin límites"
                                else
                                    "4 servicios gratuitos activos • 2 funciones premium",
                                fontSize = 13.sp,
                                color = if (isPremium) CresciWhite.copy(alpha = 0.85f) else CresciNavy.copy(alpha = 0.8f)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Button(
                            onClick = onTogglePremium,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPremium) CresciGreen else CresciNavy
                            ),
                            contentPadding = PaddingValues(
                                horizontal = 12.dp,
                                vertical = 8.dp
                            )
                        ) {
                            Text(
                                text = if (isPremium) "Modo Básico" else "Activar Demo",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CresciWhite
                            )
                        }
                    }
                }
            }

            // Indicación discreta de mantener presionado
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = CresciGreen,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Mantén presionada una tarjeta para ver qué hace el servicio",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = CresciNavy.copy(alpha = 0.65f),
                    )
                }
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
        AlertDialog(
            onDismissRequest = { inspectedService = null },
            icon = {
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
            },
            title = {
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CresciNavy,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = service.description,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Color(0xFF334155),
                    )
                    if (!service.extraNote.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF1F5F9),
                        ) {
                            Text(
                                text = service.extraNote,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = CresciNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val action = service.onAction
                        inspectedService = null
                        action()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (service.isLocked) CresciNavy else CresciGreen,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = service.actionLabel,
                        fontWeight = FontWeight.Bold,
                        color = CresciWhite,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedService = null }) {
                    Text("Cerrar", color = CresciNavy)
                }
            },
        )
    }

    // Modal de función bloqueada
    lockedDialogFeature?.let { featureName ->
        AlertDialog(
            onDismissRequest = { lockedDialogFeature = null },
            icon = {
                Image(
                    painter = painterResource(id = R.drawable.candado),
                    contentDescription = "Premium bloqueado",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(56.dp)
                )
            },
            title = {
                Text(
                    text = "Función Exclusiva Premium",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CresciNavy
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "«$featureName» está disponible exclusivamente en el Plan Premium de CRESCI.",
                        fontSize = 14.sp,
                        color = Color(0xFF424242)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Beneficios del Plan Premium:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = CresciNavy
                    )
                    BulletBenefit("Facturación electrónica ilimitada CFDI 4.0")
                    BulletBenefit("Automatización con IA para talento humano y planificación")
                    BulletBenefit("Lector de código de barras y CARDEX de inventario")
                    BulletBenefit("Asistente CRESCI integrado con consultas ilimitadas")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTogglePremium()
                        lockedDialogFeature = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CresciGreen),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Activar Plan Premium", fontWeight = FontWeight.Bold, color = CresciWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { lockedDialogFeature = null }) {
                    Text("Más tarde", color = CresciNavy)
                }
            }
        )
    }

    if (showFacturacionDemoDialog) {
        AlertDialog(
            onDismissRequest = { showFacturacionDemoDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = CresciNavy,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Módulo de Facturación CFDI",
                    fontWeight = FontWeight.Bold,
                    color = CresciNavy
                )
            },
            text = {
                Text(
                    text = "Tu Plan Premium está activo. Puedes emitir facturas electrónicas timbradas con validez fiscal del SAT directamente desde las ventas de Caja.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showFacturacionDemoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CresciNavy)
                ) {
                    Text("Entendido", color = CresciWhite)
                }
            }
        )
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
