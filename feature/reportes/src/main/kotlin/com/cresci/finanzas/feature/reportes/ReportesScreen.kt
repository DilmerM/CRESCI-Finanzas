package com.cresci.finanzas.feature.reportes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.ui.CresciCashFlowProgressBar
import com.cresci.finanzas.core.ui.MoneyText
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

private val ReportesNavy = Color(0xFF0B3D63)
private val ReportesGreen = Color(0xFF2CA547)
private val ReportesRed = Color(0xFFE53935)
private val ReportesAmber = Color(0xFFF57F17)
private val ReportesCardBorder = Color(0xFFE2E8F0)

@Composable
fun ReportesScreen(
    viewModel: ReportesViewModel = koinViewModel(),
    onNavigateUp: (() -> Unit)? = null,
    bottomContentPadding: Dp = 0.dp,
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FA)),
    ) {
        // Cabecera CRESCI consistente con Caja e Inventario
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
                                tint = ReportesNavy,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = "Análisis de negocio",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ReportesNavy.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "Reportes y Finanzas",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = ReportesNavy,
                            letterSpacing = (-0.5).sp,
                            lineHeight = 24.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "Indicadores y rendimiento real",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = ReportesGreen,
                            maxLines = 1,
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.reportes),
                    contentDescription = "Reportes",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(width = 124.dp, height = 94.dp)
                        .offset(x = (-6).dp, y = 4.dp),
                )
            }
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ReportesGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 28.dp + bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionHeader(title = "Resumen Financiero Global")
                }

                item {
                    ReportCard(
                        title = "Balance Neto Actual",
                        money = uiState.balance,
                        icon = Icons.Filled.AccountBalanceWallet,
                        iconTint = if (uiState.balance.amountMinor >= 0L) ReportesGreen else ReportesRed,
                    )
                }

                item {
                    ReportCard(
                        title = "Total de Ingresos",
                        money = uiState.totalIncome,
                        icon = Icons.Filled.ArrowUpward,
                        iconTint = ReportesGreen,
                    )
                }

                item {
                    ReportCard(
                        title = "Total de Gastos",
                        money = uiState.totalExpense,
                        icon = Icons.Filled.ArrowDownward,
                        iconTint = ReportesRed,
                    )
                }

                item {
                    ReportCard(
                        title = "Cuentas por Cobrar (Fiados)",
                        money = uiState.totalReceivables,
                        icon = Icons.Filled.Schedule,
                        iconTint = ReportesAmber,
                    )
                }

                item {
                    CashFlowHealthCard(uiState = uiState)
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(
                        title = "Top 5 Productos Más Vendidos",
                        subtitle = if (uiState.totalProductSalesUnits > 0) {
                            "${uiState.totalProductSalesUnits} uds vendidas en total"
                        } else {
                            null
                        },
                    )
                }

                item {
                    TopSellingProductsCard(products = uiState.topSellingProducts)
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(title = "Estado del Inventario")
                }

                item {
                    InventoryOverviewCard(uiState = uiState)
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(title = "Actividad del Negocio")
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CountCard(
                            title = "Movimientos",
                            count = uiState.transactionCount.toString(),
                            icon = Icons.Filled.PointOfSale,
                            iconTint = ReportesGreen,
                            modifier = Modifier.weight(1f),
                        )

                        CountCard(
                            title = "Fiados",
                            count = uiState.clientCount.toString(),
                            icon = Icons.Filled.People,
                            iconTint = ReportesNavy,
                            modifier = Modifier.weight(1f),
                        )

                        CountCard(
                            title = "Uds. Vendidas",
                            count = uiState.totalProductSalesUnits.toString(),
                            icon = Icons.Filled.ShoppingBag,
                            iconTint = ReportesAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    Text(
                        text = "Datos calculados en tiempo real con almacenamiento 100% local (Offline-First).",
                        fontSize = 12.sp,
                        color = ReportesNavy.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = ReportesNavy,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = ReportesGreen,
            )
        }
    }
}

@Composable
private fun ReportCard(
    title: String,
    money: Money,
    icon: ImageVector,
    iconTint: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ReportesCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp),
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = ReportesNavy.copy(alpha = 0.68f),
                )
                Spacer(modifier = Modifier.height(2.dp))
                MoneyText(
                    money = money,
                    style = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp),
                    color = iconTint,
                )
            }
        }
    }
}

@Composable
private fun CashFlowHealthCard(uiState: ReportesUiState) {
    val incomePct = (uiState.incomeShareRatio * 100f).toInt().coerceIn(0, 100)
    val expensePct = (100 - incomePct).coerceIn(0, 100)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ReportesCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Flujo de Caja (Ingresos vs Gastos)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = ReportesNavy,
                )
                Text(
                    text = "Margen ${String.format(Locale.US, "%.1f", uiState.operatingMarginPct)}%",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    color = if (uiState.operatingMarginPct >= 0f) ReportesGreen else ReportesRed,
                )
            }

            // Barra proporcional Ingresos / Gastos estilo cápsula redondeada
            CresciCashFlowProgressBar(
                incomeRatio = uiState.incomeShareRatio,
                incomePercent = incomePct,
                expensePercent = expensePct,
                hasIncome = uiState.totalIncome.amountMinor > 0L,
                hasExpense = uiState.totalExpense.amountMinor > 0L,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Ingresos $incomePct% (${uiState.incomeCount})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ReportesGreen,
                )
                Text(
                    text = "Gastos $expensePct% (${uiState.expenseCount})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ReportesRed,
                )
            }

            HorizontalDivider(color = ReportesCardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ticket promedio por ingreso",
                    fontSize = 12.5.sp,
                    color = ReportesNavy.copy(alpha = 0.68f),
                )
                MoneyText(
                    money = uiState.averageIncomeTicket,
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = ReportesNavy,
                )
            }
        }
    }
}

@Composable
private fun TopSellingProductsCard(products: List<TopSellingProduct>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ReportesCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        if (products.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.ShoppingBag,
                    contentDescription = null,
                    tint = ReportesNavy.copy(alpha = 0.28f),
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = "Aún no hay ventas de productos registradas",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = ReportesNavy,
                )
                Text(
                    text = "Cuando registres ventas desde Caja o Inventario verás aquí tu Top 5 de productos más vendidos.",
                    fontSize = 12.sp,
                    color = ReportesNavy.copy(alpha = 0.6f),
                )
            }
        } else {
            val maxUnits = (products.maxOfOrNull { it.unitsSold } ?: 1).coerceAtLeast(1)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                products.forEachIndexed { index, item ->
                    val ratio = (item.unitsSold.toFloat() / maxUnits.toFloat()).coerceIn(0.08f, 1f)
                    val rankColor = when (index) {
                        0 -> ReportesGreen
                        1 -> ReportesNavy
                        else -> ReportesNavy.copy(alpha = 0.72f)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = rankColor,
                                    modifier = Modifier.width(26.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = ReportesNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val stockText = item.currentStock?.let {
                                        if (it <= 0) "Agotado" else "Stock actual: $it ${item.unit}"
                                    } ?: "${item.unitsSold} ${item.unit} vendidos"
                                    Text(
                                        text = stockText,
                                        fontSize = 11.5.sp,
                                        color = if (item.currentStock != null && item.currentStock <= 0) {
                                            ReportesRed
                                        } else {
                                            ReportesNavy.copy(alpha = 0.58f)
                                        },
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.unitsSold} vend.",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = rankColor,
                                )
                                if (item.revenue.amountMinor > 0L) {
                                    MoneyText(
                                        money = item.revenue,
                                        style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                                        color = ReportesNavy.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFF1F5F9)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (index == 0) ReportesGreen else ReportesNavy.copy(alpha = 0.72f)),
                            )
                        }
                    }

                    if (index < products.lastIndex) {
                        HorizontalDivider(color = ReportesCardBorder.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryOverviewCard(uiState: ReportesUiState) {
    val hasAlerts = uiState.outOfStockCount + uiState.lowStockCount > 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ReportesCardBorder),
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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Inventory2,
                        contentDescription = null,
                        tint = ReportesNavy,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${uiState.activeProductsCount} productos activos",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = ReportesNavy,
                        )
                        Text(
                            text = "${uiState.totalStockUnits} unidades en almacén",
                            fontSize = 12.sp,
                            color = ReportesNavy.copy(alpha = 0.62f),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasAlerts) ReportesRed.copy(alpha = 0.10f) else ReportesGreen.copy(alpha = 0.12f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (hasAlerts) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = ReportesRed,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = if (hasAlerts) {
                                "${uiState.outOfStockCount} agot. · ${uiState.lowStockCount} bajos"
                            } else {
                                "Stock saludable"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasAlerts) ReportesRed else ReportesGreen,
                        )
                    }
                }
            }

            HorizontalDivider(color = ReportesCardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Valor potencial de venta",
                        fontSize = 12.sp,
                        color = ReportesNavy.copy(alpha = 0.62f),
                    )
                    MoneyText(
                        money = uiState.inventorySaleValue,
                        style = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
                        color = ReportesGreen,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Inversión en costo",
                        fontSize = 12.sp,
                        color = ReportesNavy.copy(alpha = 0.62f),
                    )
                    MoneyText(
                        money = uiState.inventoryCostValue,
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                        color = ReportesNavy,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountCard(
    title: String,
    count: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ReportesCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = ReportesNavy,
            )
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = ReportesNavy.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
