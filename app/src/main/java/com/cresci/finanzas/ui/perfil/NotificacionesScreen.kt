package com.cresci.finanzas.ui.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.repository.SupplierRepository
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.ui.CresciSubScreenHeader
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject
import java.util.Locale

private val NotifNavy = Color(0xFF0B3D63)
private val NotifGreen = Color(0xFF2CA547)
private val NotifBg = Color(0xFFF6F8FA)
private val NotifIconBox = Color(0xFFF1F5F9)

private enum class NotificationFilter(val label: String) {
    ALL("Todas"),
    UNREAD("Sin leer"),
    ALERTS("Alertas"),
    PAYMENTS("Pagos y plan"),
}

@Composable
fun NotificacionesScreen(
    onNavigateUp: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
    productRepository: ProductRepository = koinInject(),
    customerRepository: CustomerRepository = koinInject(),
    receivableRepository: ReceivableRepository = koinInject(),
    supplierRepository: SupplierRepository = koinInject(),
) {
    val context = LocalContext.current
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    val products by productRepository.observeAll("demo-business").collectAsState(initial = emptyList())
    val customers by customerRepository.observeAll("demo-business").collectAsState(initial = emptyList())
    val suppliers by supplierRepository.observeAll("demo-business").collectAsState(initial = emptyList())

    val customerBalances by produceState<Map<String, Long>>(initialValue = emptyMap(), customers) {
        val map = mutableMapOf<String, Long>()
        for (cust in customers) {
            val bal = runCatching { receivableRepository.observeBalance(cust.id).first().amountMinor }.getOrDefault(0L)
            if (bal > 0L) map[cust.id] = bal
        }
        value = map
    }

    var storedEvents by remember(context) {
        mutableStateOf(NotificationCenterStore.loadStoredEvents(context))
    }
    var readIds by remember(context) {
        mutableStateOf(NotificationCenterStore.getReadIds(context))
    }
    var dismissedIds by remember(context) {
        mutableStateOf(NotificationCenterStore.getDismissedIds(context))
    }
    var selectedFilter by remember { mutableStateOf(NotificationFilter.ALL) }

    val allNotifications = remember(storedEvents, products, customers, customerBalances, suppliers, readIds, dismissedIds, activeCurrency) {
        val dynamicAlerts = buildList {
            products
                .filter { !it.isArchived && it.stock <= it.minStock.coerceAtLeast(5) }
                .sortedBy { it.stock }
                .take(8)
                .forEach { prod ->
                    val id = "alert_stock_${prod.id}_${prod.stock}"
                    add(
                        CresciNotificationItem(
                            id = id,
                            title = if (prod.stock <= 0) "Producto agotado: ${prod.name}" else "Stock bajo: ${prod.name}",
                            message = "Quedan ${prod.stock} ${prod.unit} disponibles (mínimo sugerido: ${prod.minStock.coerceAtLeast(5)}).",
                            category = NotificationCategory.STOCK,
                            timestampLabel = "Alerta en vivo",
                            isRead = id in readIds,
                            isDynamicAlert = true,
                        )
                    )
                }

            customers
                .mapNotNull { c -> customerBalances[c.id]?.let { c to it } }
                .sortedByDescending { it.second }
                .take(6)
                .forEach { (cust, balMinor) ->
                    val id = "alert_fiado_${cust.id}_$balMinor"
                    val formatted = "${activeCurrency.symbol} ${String.format(Locale.US, "%,.2f", balMinor / 100.0)}"
                    add(
                        CresciNotificationItem(
                            id = id,
                            title = "Fiado por cobrar: ${cust.name}",
                            message = "Tiene un saldo pendiente de $formatted. Puedes enviar recordatorio desde Fiados y WhatsApp.",
                            category = NotificationCategory.FIADO,
                            timestampLabel = "Cuenta por cobrar",
                            isRead = id in readIds,
                            isDynamicAlert = true,
                        )
                    )
                }

            suppliers
                .filter { it.pendingOrderAmountMinor > 0L }
                .take(5)
                .forEach { sup ->
                    val id = "alert_supplier_${sup.id}_${sup.pendingOrderAmountMinor}"
                    val formatted = "${activeCurrency.symbol} ${String.format(Locale.US, "%,.2f", sup.pendingOrderAmountMinor / 100.0)}"
                    add(
                        CresciNotificationItem(
                            id = id,
                            title = "Pedido pendiente: ${sup.name}",
                            message = "Monto pendiente de $formatted (${sup.pendingOrderNote.ifBlank { "Pedido activo" }}).",
                            category = NotificationCategory.SUPPLIER,
                            timestampLabel = "Proveedores",
                            isRead = id in readIds,
                            isDynamicAlert = true,
                        )
                    )
                }
        }

        val storedItems = storedEvents.map { evt ->
            CresciNotificationItem(
                id = evt.id,
                title = evt.title,
                message = evt.message,
                category = evt.category,
                timestampLabel = NotificationCenterStore.formatTimestamp(evt.createdAtMillis),
                isRead = evt.id in readIds,
                isDynamicAlert = false,
            )
        }

        (storedItems + dynamicAlerts).filterNot { it.id in dismissedIds }
    }

    val unreadCount = remember(allNotifications) { allNotifications.count { !it.isRead } }

    val filteredNotifications = remember(allNotifications, selectedFilter) {
        when (selectedFilter) {
            NotificationFilter.ALL -> allNotifications
            NotificationFilter.UNREAD -> allNotifications.filter { !it.isRead }
            NotificationFilter.ALERTS -> allNotifications.filter {
                it.category == NotificationCategory.STOCK ||
                    it.category == NotificationCategory.FIADO ||
                    it.category == NotificationCategory.SUPPLIER
            }
            NotificationFilter.PAYMENTS -> allNotifications.filter {
                it.category == NotificationCategory.PAYMENT || it.category == NotificationCategory.SYSTEM
            }
        }
    }

    Scaffold(
        containerColor = NotifBg,
        topBar = {
            CresciSubScreenHeader(
                title = "Notificaciones",
                subtitle = if (unreadCount > 0) "$unreadCount sin leer • Actividad y alertas" else "Todo al día • Sin alertas pendientes",
                onNavigateUp = onNavigateUp,
                trailingContent = {
                    if (unreadCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.clickable {
                                readIds = NotificationCenterStore.markAsRead(
                                    context = context,
                                    ids = allNotifications.map { it.id },
                                )
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = "Marcar todo como leído",
                                tint = NotifGreen,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 14.dp,
                end = 16.dp,
                bottom = 24.dp + bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Selector segmentado limpio
            item(key = "notif_filters") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE9EFF5),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        NotificationFilter.entries.forEach { filter ->
                            val selected = selectedFilter == filter
                            val label = if (filter == NotificationFilter.UNREAD && unreadCount > 0) {
                                "${filter.label} ($unreadCount)"
                            } else {
                                filter.label
                            }
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) Color.White else Color.Transparent,
                                shadowElevation = if (selected) 1.dp else 0.dp,
                                modifier = Modifier.clickable { selectedFilter = filter },
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) NotifNavy else NotifNavy.copy(alpha = 0.62f),
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (filteredNotifications.isEmpty()) {
                item(key = "notif_empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NotifIconBox),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = null,
                                    tint = NotifNavy.copy(alpha = 0.55f),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = "Sin notificaciones aquí",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = NotifNavy,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Cuando haya movimientos de suscripción, stock bajo o saldos por cobrar aparecerán en este apartado.",
                                fontSize = 13.sp,
                                color = NotifNavy.copy(alpha = 0.62f),
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }
            } else {
                item(key = "notif_section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Actividad y alertas",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = NotifNavy,
                        )
                        if (unreadCount > 0) {
                            Text(
                                text = "Marcar todo leído",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NotifGreen,
                                modifier = Modifier.clickable {
                                    readIds = NotificationCenterStore.markAsRead(
                                        context = context,
                                        ids = allNotifications.map { it.id },
                                    )
                                },
                            )
                        }
                    }
                }

                items(filteredNotifications, key = { it.id }) { item ->
                    SwipeableNotificationItem(
                        item = item,
                        onMarkRead = {
                            readIds = NotificationCenterStore.markAsRead(context, listOf(item.id))
                        },
                        onDismiss = {
                            dismissedIds = NotificationCenterStore.dismissNotification(context, item.id)
                            storedEvents = NotificationCenterStore.loadStoredEvents(context)
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableNotificationItem(
    item: CresciNotificationItem,
    onMarkRead: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.StartToEnd ||
                direction == SwipeToDismissBoxValue.EndToStart
            ) {
                onDismiss()
            }
        },
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isSwiping = direction != SwipeToDismissBoxValue.Settled
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                SwipeToDismissBoxValue.Settled -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSwiping) Color(0xFFE53935) else Color.Transparent)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment,
            ) {
                if (isSwiping) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar notificación",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Eliminar",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
    ) {
        NotificationItemCard(
            item = item,
            onMarkRead = onMarkRead,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun NotificationItemCard(
    item: CresciNotificationItem,
    onMarkRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    val icon = notificationIcon(item.category)
    val cardColor = if (!item.isRead) Color.White else Color(0xFFF9FBFD)
    val titleColor = if (!item.isRead) Color(0xFF1E293B) else Color(0xFF64748B)
    val iconTint = if (!item.isRead) NotifNavy else Color(0xFF94A3B8)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onMarkRead),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (!item.isRead) 1.dp else 0.5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NotifIconBox),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = if (!item.isRead) FontWeight.SemiBold else FontWeight.Medium,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.message,
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B),
                    lineHeight = 17.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "${item.timestampLabel} · ${item.category.label}",
                        fontSize = 11.5.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!item.isRead) {
                        Text(
                            text = "· Nueva",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NotifGreen,
                        )
                    }
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Descartar notificación",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun notificationIcon(category: NotificationCategory): ImageVector = when (category) {
    NotificationCategory.PAYMENT -> Icons.Filled.Payments
    NotificationCategory.STOCK -> Icons.Filled.Inventory2
    NotificationCategory.FIADO -> Icons.Filled.People
    NotificationCategory.SUPPLIER -> Icons.Filled.LocalShipping
    NotificationCategory.SYSTEM -> Icons.Filled.Info
}
