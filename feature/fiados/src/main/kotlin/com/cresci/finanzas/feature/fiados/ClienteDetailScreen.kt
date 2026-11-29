package com.cresci.finanzas.feature.fiados

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableEntry
import com.cresci.finanzas.core.model.ReceivableType
import com.cresci.finanzas.core.ui.CresciSubScreenHeader
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.core.ui.MoneyText
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private enum class EntryFilter(val label: String) {
    ALL("Todos"),
    CHARGES("Cargos"),
    PAYMENTS("Abonos"),
}

@Composable
fun ClienteDetailScreen(
    customerId: String,
    onNavigateUp: () -> Unit,
    viewModel: CustomerDetailViewModel = koinViewModel(parameters = { parametersOf(customerId) }),
) {
    val context = LocalContext.current
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    val customer by viewModel.customer.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val balance by viewModel.balance.collectAsState()

    var dialogType by remember { mutableStateOf<ReceivableType?>(null) }
    var showEditCustomer by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(EntryFilter.ALL) }

    val totalCharged = remember(entries) {
        Money(entries.filter { it.type == ReceivableType.CHARGE }.sumOf { it.amount.amountMinor })
    }
    val totalPaid = remember(entries) {
        Money(entries.filter { it.type == ReceivableType.PAYMENT }.sumOf { it.amount.amountMinor })
    }
    val filteredEntries = remember(entries, selectedFilter) {
        when (selectedFilter) {
            EntryFilter.ALL -> entries
            EntryFilter.CHARGES -> entries.filter { it.type == ReceivableType.CHARGE }
            EntryFilter.PAYMENTS -> entries.filter { it.type == ReceivableType.PAYMENT }
        }
    }

    val hasDebt = balance.amountMinor > 0L

    Scaffold(
        containerColor = FiadosBg,
        topBar = {
            CresciSubScreenHeader(
                title = customer?.name ?: "Estado de Cuenta",
                subtitle = customer?.phone?.takeIf { it.isNotBlank() } ?: "Detalle de cargos y abonos",
                onNavigateUp = onNavigateUp,
                trailingContent = {
                    val currentCustomer = customer
                    if (currentCustomer != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailHeaderIconCircle(
                                icon = Icons.Filled.Edit,
                                contentDescription = "Editar cliente",
                                tint = FiadosNavy,
                                onClick = { showEditCustomer = true },
                            )
                            DetailHeaderIconCircle(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Enviar WhatsApp",
                                tint = FiadosWhatsAppGreen,
                                onClick = {
                                    openWhatsAppReminder(
                                        context = context,
                                        customer = currentCustomer,
                                        balance = balance,
                                        currency = activeCurrency,
                                    )
                                },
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Tarjeta principal de saldo del cliente
            item(key = "balance_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, FiadosCardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (hasDebt) FiadosRed.copy(alpha = 0.1f) else FiadosGreen.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = if (hasDebt) "SALDO PENDIENTE" else "CUENTA AL DÍA",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = if (hasDebt) FiadosRed else FiadosGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }

                            Text(
                                text = "${entries.size} movimientos",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FiadosNavy.copy(alpha = 0.55f),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Saldo actual",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FiadosNavy.copy(alpha = 0.62f),
                            )
                            MoneyText(
                                money = balance,
                                style = TextStyle(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = if (hasDebt) FiadosRed else FiadosGreen,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FiadosSummaryMetricTile(
                                icon = Icons.Filled.ArrowUpward,
                                iconTint = FiadosRed,
                                label = "Total fiado",
                                money = totalCharged,
                                valueColor = FiadosRed,
                                modifier = Modifier.weight(1f),
                            )
                            FiadosSummaryMetricTile(
                                icon = Icons.Filled.ArrowDownward,
                                iconTint = FiadosGreen,
                                label = "Total abonado",
                                money = totalPaid,
                                valueColor = FiadosGreen,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CresciTactileButton(
                                text = "Cargar",
                                onClick = { dialogType = ReceivableType.CHARGE },
                                surfaceGradient = CresciTactileDefaults.RedGradient,
                                extrusionColor = CresciTactileDefaults.RedExtrusion,
                                faceHeight = 46.dp,
                                extrusionDepth = 4.dp,
                                cornerRadius = 14.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Cargar",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                    )
                                }
                            }

                            CresciTactileButton(
                                text = "Abonar",
                                onClick = { dialogType = ReceivableType.PAYMENT },
                                surfaceGradient = CresciTactileDefaults.GreenGradient,
                                extrusionColor = CresciTactileDefaults.GreenExtrusion,
                                faceHeight = 46.dp,
                                extrusionDepth = 4.dp,
                                cornerRadius = 14.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.Remove,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Abonar",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        }

                        val currentCustomer = customer
                        if (currentCustomer != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF25D366).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        openWhatsAppReminder(
                                            context = context,
                                            customer = currentCustomer,
                                            balance = balance,
                                            currency = activeCurrency,
                                        )
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        tint = FiadosWhatsAppGreen,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (hasDebt) {
                                            "Enviar recordatorio por WhatsApp"
                                        } else {
                                            "Enviar mensaje por WhatsApp"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FiadosWhatsAppGreen,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Encabezado del historial con filtros rápidos
            item(key = "history_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Movimientos",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiadosNavy,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EntryFilter.entries.forEach { filter ->
                            val isSelected = selectedFilter == filter
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { selectedFilter = filter }
                                    .background(
                                        color = if (isSelected) FiadosNavy else Color.White,
                                        shape = RoundedCornerShape(20.dp),
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) FiadosNavy else FiadosCardBorder,
                                        shape = RoundedCornerShape(20.dp),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = filter.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else FiadosNavy.copy(alpha = 0.65f),
                                )
                            }
                        }
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item(key = "history_empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, FiadosCardBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 30.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = FiadosNavy.copy(alpha = 0.4f),
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = if (entries.isEmpty()) "Sin movimientos" else "Sin movimientos en este filtro",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = FiadosNavy,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (entries.isEmpty()) {
                                    "Usa los botones de arriba para registrar una compra a crédito o un abono"
                                } else {
                                    "Cambia el filtro superior para ver todo el historial del cliente"
                                },
                                fontSize = 12.5.sp,
                                color = FiadosNavy.copy(alpha = 0.62f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    ReceivableEntryItem(entry = entry)
                }
            }
        }
    }

    dialogType?.let { type ->
        RecordReceivableDialog(
            type = type,
            customerName = customer?.name,
            onDismiss = { dialogType = null },
            onConfirm = { amountStr, note ->
                val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                if (type == ReceivableType.CHARGE) {
                    viewModel.charge(amountStr, note, today)
                } else {
                    viewModel.pay(amountStr, note, today)
                }
                dialogType = null
            },
        )
    }

    if (showEditCustomer && customer != null) {
        AddCustomerDialog(
            initialCustomer = customer,
            onDismiss = { showEditCustomer = false },
            onConfirm = { name, phone ->
                viewModel.updateCustomer(name, phone)
                showEditCustomer = false
            },
        )
    }
}

@Composable
private fun DetailHeaderIconCircle(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.88f))
            .border(1.dp, Color(0xFFCBEAD4), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun ReceivableEntryItem(entry: ReceivableEntry) {
    val isCharge = entry.type == ReceivableType.CHARGE
    val formattedDate = remember(entry.id, entry.date) {
        formatFiadosDate(entry.date)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FiadosCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                    .clip(CircleShape)
                    .background(if (isCharge) Color(0xFFFEE2E2) else Color(0xFFEAF7EE)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isCharge) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                    contentDescription = null,
                    tint = if (isCharge) FiadosRed else FiadosGreen,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (entry.note.isNotBlank()) entry.note else if (isCharge) "Cargo (Fiado)" else "Abono (Pago)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FiadosNavy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$formattedDate • ${if (isCharge) "Deuda +" else "Pago -"}",
                    fontSize = 12.sp,
                    color = FiadosNavy.copy(alpha = 0.58f),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            MoneyText(
                money = entry.amount,
                style = TextStyle(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = if (isCharge) FiadosRed else FiadosGreen,
            )
        }
    }
}
