package com.cresci.finanzas.feature.fiados

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.ReceivableType
import com.cresci.finanzas.core.ui.CresciModalBottomSheet
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.core.ui.MoneyText
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.androidx.compose.koinViewModel

private enum class CustomerFilter(val label: String) {
    ALL("Todos"),
    WITH_DEBT("Con deuda"),
    SETTLED("Al día"),
}

private data class QuickEntryTarget(
    val customer: Customer,
    val type: ReceivableType,
)

@Composable
fun FiadosScreen(
    onNavigateToCliente: (customerId: String) -> Unit,
    onNavigateUp: (() -> Unit)? = null,
    bottomContentPadding: Dp = 0.dp,
    viewModel: FiadosViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    val customersWithBalance by viewModel.customers.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(CustomerFilter.ALL) }
    var showCustomerForm by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var quickEntryTarget by remember { mutableStateOf<QuickEntryTarget?>(null) }
    var showBulkRemindersSheet by remember { mutableStateOf(false) }

    val debtorsWithBalance = remember(customersWithBalance) {
        customersWithBalance
            .filter { it.balance.amountMinor > 0L }
            .sortedByDescending { it.balance.amountMinor }
    }
    val totalPending = remember(customersWithBalance) {
        Money(customersWithBalance.sumOf { it.balance.amountMinor.coerceAtLeast(0L) })
    }
    val debtorsCount = debtorsWithBalance.size
    val settledCount = remember(customersWithBalance) {
        customersWithBalance.count { it.balance.amountMinor <= 0L }
    }

    val filteredCustomers = remember(customersWithBalance, searchQuery, selectedFilter) {
        customersWithBalance.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.customer.name.contains(searchQuery, ignoreCase = true) ||
                item.customer.phone.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                CustomerFilter.ALL -> true
                CustomerFilter.WITH_DEBT -> item.balance.amountMinor > 0L
                CustomerFilter.SETTLED -> item.balance.amountMinor <= 0L
            }
            matchesQuery && matchesFilter
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FiadosBg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Cabecera CRESCI consistente con Reportes, Proveedores, Facturación e Inventario
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFEAF7EE),
                                Color(0xFFD6F2DE),
                            )
                        ),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    )
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp, end = 6.dp)
                            .fillMaxWidth(0.64f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onNavigateUp != null) {
                            IconButton(onClick = onNavigateUp) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Regresar",
                                    tint = FiadosNavy,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(14.dp))
                        }
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = "Créditos y cobranza",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FiadosNavy.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Fiados y WhatsApp",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = FiadosNavy,
                                letterSpacing = (-0.5).sp,
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Saldos, abonos y recordatorios",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = FiadosGreen,
                                maxLines = 1,
                            )
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.fiados_whatsaap),
                        contentDescription = "Fiados y WhatsApp",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(width = 124.dp, height = 94.dp)
                            .offset(x = (-6).dp, y = 4.dp),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 96.dp + bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "kpi_summary") {
                    FiadosSummaryCard(
                        totalPending = totalPending,
                        totalCustomers = customersWithBalance.size,
                        debtorsCount = debtorsCount,
                        settledCount = settledCount,
                        onSendAllRemindersClick = {
                            if (debtorsWithBalance.isEmpty()) {
                                Toast.makeText(
                                    context,
                                    "No hay clientes con saldo pendiente por recordar",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                showBulkRemindersSheet = true
                            }
                        },
                    )
                }

                item(key = "search_and_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Buscar cliente o teléfono...",
                                    fontSize = 13.5.sp,
                                    color = FiadosNavy.copy(alpha = 0.45f),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = FiadosNavy.copy(alpha = 0.55f),
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Limpiar búsqueda",
                                            tint = FiadosNavy.copy(alpha = 0.55f),
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FiadosGreen,
                                unfocusedBorderColor = FiadosCardBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                cursorColor = FiadosGreen,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CustomerFilter.entries.forEach { filter ->
                                val count = when (filter) {
                                    CustomerFilter.ALL -> customersWithBalance.size
                                    CustomerFilter.WITH_DEBT -> debtorsCount
                                    CustomerFilter.SETTLED -> settledCount
                                }
                                val selected = selectedFilter == filter
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) FiadosNavy else Color.White,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) FiadosNavy else FiadosCardBorder,
                                    ),
                                    modifier = Modifier.clickable { selectedFilter = filter },
                                ) {
                                    Text(
                                        text = "${filter.label} ($count)",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else FiadosNavy,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredCustomers.isEmpty()) {
                    item(key = "empty_state") {
                        FiadosEmptyCard(
                            hasAnyCustomers = customersWithBalance.isNotEmpty(),
                            onAddClick = {
                                editingCustomer = null
                                showCustomerForm = true
                            },
                        )
                    }
                } else {
                    items(
                        items = filteredCustomers,
                        key = { it.customer.id },
                    ) { item ->
                        CustomerCard(
                            customerWithBalance = item,
                            onOpenDetail = { onNavigateToCliente(item.customer.id) },
                            onEdit = {
                                editingCustomer = item.customer
                                showCustomerForm = true
                            },
                            onQuickCharge = {
                                quickEntryTarget = QuickEntryTarget(item.customer, ReceivableType.CHARGE)
                            },
                            onQuickPay = {
                                quickEntryTarget = QuickEntryTarget(item.customer, ReceivableType.PAYMENT)
                            },
                            onWhatsAppClick = {
                                openWhatsAppReminder(
                                    context = context,
                                    customer = item.customer,
                                    balance = item.balance,
                                    currency = activeCurrency,
                                )
                            },
                        )
                    }
                }
            }
        }

        // Botón táctil flotante inferior acorde al proyecto
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            FiadosBg.copy(alpha = 0f),
                            FiadosBg.copy(alpha = 0.92f),
                            FiadosBg,
                        )
                    )
                )
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 14.dp + bottomContentPadding,
                ),
        ) {
            CresciTactileButton(
                text = "Nuevo Cliente",
                onClick = {
                    editingCustomer = null
                    showCustomerForm = true
                },
                fillMaxWidth = true,
                content = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Nuevo Cliente",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            letterSpacing = 0.3.sp,
                            color = Color.White,
                        )
                    }
                },
            )
        }
    }

    if (showCustomerForm) {
        AddCustomerDialog(
            initialCustomer = editingCustomer,
            onDismiss = {
                showCustomerForm = false
                editingCustomer = null
            },
            onConfirm = { name, phone ->
                val target = editingCustomer
                if (target == null) {
                    viewModel.addCustomer(name, phone)
                } else {
                    viewModel.updateCustomer(target, name, phone)
                }
                showCustomerForm = false
                editingCustomer = null
            },
        )
    }

    quickEntryTarget?.let { target ->
        RecordReceivableDialog(
            type = target.type,
            customerName = target.customer.name,
            onDismiss = { quickEntryTarget = null },
            onConfirm = { amountStr, note ->
                val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                if (target.type == ReceivableType.CHARGE) {
                    viewModel.charge(target.customer.id, amountStr, note, today)
                } else {
                    viewModel.pay(target.customer.id, amountStr, note, today)
                }
                quickEntryTarget = null
            },
        )
    }

    if (showBulkRemindersSheet && debtorsWithBalance.isNotEmpty()) {
        BulkRemindersBottomSheet(
            debtors = debtorsWithBalance,
            totalPending = totalPending,
            currency = activeCurrency,
            onDismiss = { showBulkRemindersSheet = false },
        )
    }
}

@Composable
private fun FiadosSummaryCard(
    totalPending: Money,
    totalCustomers: Int,
    debtorsCount: Int,
    settledCount: Int,
    onSendAllRemindersClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FiadosCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = FiadosNavy,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Resumen de Fiados",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiadosNavy,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FiadosGreen.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "$totalCustomers clientes",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiadosGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = FiadosCardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FiadosSummaryMetricTile(
                    icon = Icons.Filled.AccountBalanceWallet,
                    iconTint = if (totalPending.amountMinor > 0L) FiadosRed else FiadosGreen,
                    label = "Total por cobrar",
                    money = totalPending,
                    valueColor = if (totalPending.amountMinor > 0L) FiadosRed else FiadosNavy,
                    modifier = Modifier.weight(1f),
                )

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, FiadosCardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircleOutline,
                                contentDescription = null,
                                tint = FiadosTeal,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Estado de cuentas",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FiadosNavy.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "$debtorsCount con deuda • $settledCount al día",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = FiadosNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            CresciTactileButton(
                text = if (debtorsCount > 0) {
                    "Enviar recordatorio a todos ($debtorsCount)"
                } else {
                    "Enviar recordatorio a todos"
                },
                onClick = onSendAllRemindersClick,
                surfaceGradient = if (debtorsCount > 0) {
                    CresciTactileDefaults.GreenGradient
                } else {
                    CresciTactileDefaults.NeutralGradient
                },
                extrusionColor = if (debtorsCount > 0) {
                    CresciTactileDefaults.GreenExtrusion
                } else {
                    CresciTactileDefaults.NeutralExtrusion
                },
                textColor = if (debtorsCount > 0) Color.White else CresciTactileDefaults.NeutralText,
                faceHeight = 44.dp,
                extrusionDepth = 4.dp,
                cornerRadius = 13.dp,
                fillMaxWidth = true,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = if (debtorsCount > 0) Color.White else CresciTactileDefaults.NeutralText,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = if (debtorsCount > 0) {
                            "Enviar recordatorio a todos ($debtorsCount)"
                        } else {
                            "Enviar recordatorio a todos"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = if (debtorsCount > 0) Color.White else CresciTactileDefaults.NeutralText,
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerCard(
    customerWithBalance: CustomerWithBalance,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onQuickCharge: () -> Unit,
    onQuickPay: () -> Unit,
    onWhatsAppClick: () -> Unit,
) {
    val customer = customerWithBalance.customer
    val balance = customerWithBalance.balance
    val hasDebt = balance.amountMinor > 0L
    val initials = remember(customer.name) { customerInitials(customer.name) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FiadosCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (hasDebt) Color(0xFFFEE2E2) else Color(0xFFEAF7EE)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initials,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasDebt) FiadosRed else FiadosGreen,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = customer.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = FiadosNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Editar cliente",
                                tint = FiadosNavy.copy(alpha = 0.5f),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    if (customer.phone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = FiadosGreen,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = customer.phone,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = FiadosNavy.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = "Sin teléfono registrado",
                            fontSize = 12.sp,
                            color = FiadosNavy.copy(alpha = 0.42f),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (hasDebt) FiadosRed.copy(alpha = 0.1f) else FiadosGreen.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = if (hasDebt) "Debe" else "Al día",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasDebt) FiadosRed else FiadosGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    MoneyText(
                        money = balance,
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = if (hasDebt) FiadosRed else FiadosGreen,
                    )
                }
            }

            // Acciones rápidas: Cargar, Abonar y Recordatorio por WhatsApp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickCustomerActionPill(
                    icon = Icons.Filled.Add,
                    label = "Cargar",
                    tint = FiadosRed,
                    containerColor = Color(0xFFFEF2F2),
                    borderColor = FiadosRed.copy(alpha = 0.25f),
                    onClick = onQuickCharge,
                    modifier = Modifier.weight(1f),
                )

                QuickCustomerActionPill(
                    icon = Icons.Filled.Remove,
                    label = "Abonar",
                    tint = FiadosGreen,
                    containerColor = Color(0xFFEAF7EE),
                    borderColor = FiadosGreen.copy(alpha = 0.28f),
                    onClick = onQuickPay,
                    modifier = Modifier.weight(1f),
                )

                QuickCustomerActionPill(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    label = "Recordar",
                    tint = FiadosWhatsAppGreen,
                    containerColor = Color(0xFF25D366).copy(alpha = 0.12f),
                    borderColor = Color(0xFF25D366).copy(alpha = 0.35f),
                    onClick = onWhatsAppClick,
                    modifier = Modifier.weight(1.15f),
                )
            }
        }
    }
}

@Composable
private fun QuickCustomerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FiadosEmptyCard(
    hasAnyCustomers: Boolean,
    onAddClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, FiadosCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.People,
                contentDescription = null,
                tint = FiadosNavy.copy(alpha = 0.45f),
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = if (hasAnyCustomers) "Sin resultados" else "Sin clientes fiados",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FiadosNavy,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (hasAnyCustomers) {
                    "Prueba cambiando el filtro o los términos de búsqueda"
                } else {
                    "Registra a tus clientes habituales para controlar sus créditos y enviar cobros por WhatsApp"
                },
                fontSize = 13.sp,
                color = FiadosNavy.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
            )
            if (!hasAnyCustomers) {
                Spacer(modifier = Modifier.height(6.dp))
                CresciTactileButton(
                    text = "Agregar Cliente",
                    onClick = onAddClick,
                    fillMaxWidth = false,
                    horizontalPadding = 22.dp,
                    content = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = "Agregar Cliente",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                letterSpacing = 0.3.sp,
                                color = Color.White,
                            )
                        }
                    },
                )
            }
        }
    }
}

private enum class GreetingOption(val label: String, val greetingValue: String?) {
    AUTO("Automático", null),
    MORNING("Buenos días", "buenos días"),
    AFTERNOON("Buenas tardes", "buenas tardes"),
    EVENING("Buenas noches", "buenas noches"),
}

@Composable
private fun BulkRemindersBottomSheet(
    debtors: List<CustomerWithBalance>,
    totalPending: Money,
    currency: CurrencyInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val businessName = remember(context) { resolveBusinessName(context) }
    var selectedGreeting by remember { mutableStateOf(GreetingOption.AFTERNOON) }
    var sentIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val activeGreeting = selectedGreeting.greetingValue ?: currentDayGreeting()
    val nextPending = remember(debtors, sentIds) {
        debtors.firstOrNull { it.customer.id !in sentIds } ?: debtors.firstOrNull()
    }
    val remainingCount = debtors.count { it.customer.id !in sentIds }

    CresciModalBottomSheet(onDismiss = onDismiss) { dismissSmoothly ->
        Surface(
            shape = RoundedCornerShape(50),
            color = FiadosWhatsAppGreen.copy(alpha = 0.12f),
        ) {
            Text(
                text = "RECORDATORIOS DE FIADO",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                color = FiadosWhatsAppGreen,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Enviar recordatorio a todos",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = FiadosNavy,
            )
            Text(
                text = "${debtors.size} clientes con cuenta pendiente · Total ${formatReminderLempiras(totalPending, currency)}",
                fontSize = 13.sp,
                color = FiadosNavy.copy(alpha = 0.65f),
            )
        }

        // Selector rápido de saludo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GreetingOption.entries.forEach { option ->
                val selected = selectedGreeting == option
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) FiadosNavy else Color(0xFFF1F5F9),
                    border = BorderStroke(
                        1.dp,
                        if (selected) FiadosNavy else FiadosCardBorder,
                    ),
                    modifier = Modifier.clickable { selectedGreeting = option },
                ) {
                    Text(
                        text = option.label,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else FiadosNavy,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Vista previa del mensaje amable en Lempiras
        nextPending?.let { sample ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFEAF7EE),
                border = BorderStroke(1.dp, FiadosGreen.copy(alpha = 0.25f)),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Vista previa para ${sample.customer.name}:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiadosWhatsAppGreen,
                    )
                    Text(
                        text = buildFiadoReminderMessage(
                            customerName = sample.customer.name,
                            balance = sample.balance,
                            businessName = businessName,
                            currency = currency,
                            greeting = activeGreeting,
                        ),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = FiadosNavy,
                    )
                }
            }
        }

        // Lista individual con estado de envío
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            debtors.forEach { item ->
                val isSent = item.customer.id in sentIds
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSent) Color(0xFFF8FAFC) else Color.White,
                    border = BorderStroke(
                        1.dp,
                        if (isSent) FiadosGreen.copy(alpha = 0.35f) else FiadosCardBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.customer.name,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = FiadosNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Debe ${formatReminderLempiras(item.balance, currency)} · " +
                                    item.customer.phone.ifBlank { "Elegir en WhatsApp" },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = FiadosRed,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSent) {
                                FiadosGreen.copy(alpha = 0.14f)
                            } else {
                                Color(0xFF25D366).copy(alpha = 0.14f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSent) {
                                    FiadosGreen.copy(alpha = 0.35f)
                                } else {
                                    Color(0xFF25D366).copy(alpha = 0.4f)
                                },
                            ),
                            modifier = Modifier.clickable {
                                sentIds = sentIds + item.customer.id
                                openWhatsAppReminder(
                                    context = context,
                                    customer = item.customer,
                                    balance = item.balance,
                                    currency = currency,
                                    greetingOverride = activeGreeting,
                                )
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isSent) Icons.Filled.Check else Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    tint = FiadosWhatsAppGreen,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (isSent) "Enviado" else "Enviar",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiadosWhatsAppGreen,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Botón principal: envío secuencial uno por uno sin salir de la lista
        CresciTactileButton(
            text = if (remainingCount > 0) {
                "Enviar siguiente por WhatsApp ($remainingCount)"
            } else {
                "Volver a enviar a todos"
            },
            onClick = {
                val target = if (remainingCount > 0) {
                    debtors.first { it.customer.id !in sentIds }
                } else {
                    sentIds = emptySet()
                    debtors.first()
                }
                sentIds = sentIds + target.customer.id
                openWhatsAppReminder(
                    context = context,
                    customer = target.customer,
                    balance = target.balance,
                    currency = currency,
                    greetingOverride = activeGreeting,
                )
            },
            surfaceGradient = CresciTactileDefaults.GreenGradient,
            extrusionColor = CresciTactileDefaults.GreenExtrusion,
            fillMaxWidth = true,
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (remainingCount > 0) {
                            "Enviar siguiente por WhatsApp ($remainingCount)"
                        } else {
                            "Volver a enviar a todos"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = Color.White,
                    )
                }
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CresciTactileButton(
                text = "Cerrar",
                onClick = dismissSmoothly,
                surfaceGradient = CresciTactileDefaults.NeutralGradient,
                extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                textColor = CresciTactileDefaults.NeutralText,
                modifier = Modifier.weight(0.8f),
                fillMaxWidth = true,
            )

            CresciTactileButton(
                text = "Enviar grupal",
                onClick = {
                    val bulkMessage = buildBulkFiadoSummaryMessage(
                        debtors = debtors,
                        businessName = businessName,
                        currency = currency,
                        greeting = activeGreeting,
                    )
                    shareTextViaWhatsAppOrChooser(context, bulkMessage)
                },
                surfaceGradient = CresciTactileDefaults.NavyGradient,
                extrusionColor = CresciTactileDefaults.NavyExtrusion,
                modifier = Modifier.weight(1.2f),
                fillMaxWidth = true,
                content = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = "Enviar grupal",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color.White,
                        )
                    }
                },
            )
        }
    }
}
