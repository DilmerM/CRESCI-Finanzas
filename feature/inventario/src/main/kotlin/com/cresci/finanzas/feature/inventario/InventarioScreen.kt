package com.cresci.finanzas.feature.inventario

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.core.ui.R as CoreUiR
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.domain.repository.StockMovementRepository
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.ui.CresciTopBar
import org.koin.compose.koinInject

private val NavyColor = Color(0xFF0B3D63)
private val GreenColor = Color(0xFF2CA547)

data class InventoryProduct(
    val id: String,
    val name: String,
    val stock: Int,
    val minStock: Int,
    val price: Double,
    val unit: String
)

data class StockMovement(
    val id: String,
    val productName: String,
    val quantity: Int,
    val isEntry: Boolean,
    val date: String,
    val reason: String
)

@Composable
fun InventarioScreen(
    isPremium: Boolean = false,
    onTogglePremium: () -> Unit = {},
    onNavigateUp: (() -> Unit)? = null,
    bottomContentPadding: Dp = 0.dp,
) {
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    val productRepository: ProductRepository = koinInject()
    val stockMovementRepository: StockMovementRepository = koinInject()
    val realProducts by productRepository.observeAll().collectAsState(initial = emptyList())
    val realMovements by stockMovementRepository.observeAll().collectAsState(initial = emptyList())
    androidx.compose.runtime.LaunchedEffect(Unit) {
        productRepository.ensureSeeded()
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val visitedTabs = remember { androidx.compose.runtime.mutableStateListOf(true, false, false, false) }
    val tabs = listOf("Existencias", "Movimientos", "CARDEX ★", "Escáner Barcode ★")

    val sampleProducts = remember {
        listOf(
            InventoryProduct("1", "Coca Cola 600ml", 48, 12, 18.0, "pza"),
            InventoryProduct("2", "Arroz Blanco 1kg", 25, 10, 24.5, "bolsa"),
            InventoryProduct("3", "Aceite Vegetal 1L", 14, 8, 42.0, "botella"),
            InventoryProduct("4", "Huevo Blanco 30 pzas", 6, 8, 85.0, "cono"),
            InventoryProduct("5", "Leche Entera 1L", 32, 10, 26.0, "tetra")
        )
    }

    val sampleMovements = remember {
        listOf(
            StockMovement("m1", "Coca Cola 600ml", 24, true, "Hoy 10:30 am", "Compra a proveedor"),
            StockMovement("m2", "Aceite Vegetal 1L", 2, false, "Hoy 12:15 pm", "Venta en mostrador"),
            StockMovement("m3", "Arroz Blanco 1kg", 10, true, "Ayer 04:00 pm", "Reabastecimiento"),
            StockMovement("m4", "Leche Entera 1L", 4, false, "Ayer 06:20 pm", "Venta en mostrador")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FA))
    ) {
        // Cabecera con estilo idéntico a Caja Registradora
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
                        .fillMaxWidth(0.62f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onNavigateUp != null) {
                        IconButton(onClick = onNavigateUp) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Regresar",
                                tint = NavyColor,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = "Gestión de productos",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NavyColor.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "Inventario",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            color = NavyColor,
                            letterSpacing = (-0.5).sp,
                            lineHeight = 25.sp,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "Control de stock y precios",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = GreenColor,
                            maxLines = 1,
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.inventario),
                    contentDescription = "Inventario",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(width = 128.dp, height = 96.dp)
                        .offset(x = (-6).dp, y = 4.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Tab Row (scrollable sin wrapping de texto para evitar relayouts)
            androidx.compose.material3.ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = NavyColor,
                edgePadding = 8.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = GreenColor
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            visitedTabs[index] = true
                            selectedTab = index
                        },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == index) NavyColor else NavyColor.copy(alpha = 0.6f)
                            )
                        }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (visitedTabs[0]) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (selectedTab == 0) 1f else 0f)
                            .graphicsLayer {
                                alpha = if (selectedTab == 0) 1f else 0f
                            }
                    ) {
                        InventarioStockTab(
                            allProducts = realProducts,
                            productRepository = productRepository,
                            activeCurrency = activeCurrency,
                            isPremium = isPremium,
                            onTogglePremium = onTogglePremium,
                            bottomContentPadding = bottomContentPadding,
                        )
                    }
                }

                if (visitedTabs[1]) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (selectedTab == 1) 1f else 0f)
                            .graphicsLayer {
                                alpha = if (selectedTab == 1) 1f else 0f
                            }
                    ) {
                        InventarioMovementsTab(
                            products = realProducts,
                            movements = realMovements,
                            productRepository = productRepository,
                            stockMovementRepository = stockMovementRepository,
                            activeCurrency = activeCurrency,
                            isPremium = isPremium,
                            onTogglePremium = onTogglePremium,
                            bottomContentPadding = bottomContentPadding,
                        )
                    }
                }

                if (selectedTab == 2) {
                    // TAB 3: CARDEX (Mejora Premium dentro de la misma pantalla)
                    if (isPremium) {
                        val activeCardexProducts = remember(realProducts) {
                            realProducts.filter { !it.isArchived }
                        }
                        val totalValuation = remember(activeCardexProducts, sampleProducts) {
                            if (activeCardexProducts.isNotEmpty()) {
                                activeCardexProducts.sumOf { prod ->
                                    val unitCost = if (prod.costPrice.amountMinor > 0L) {
                                        prod.costPrice.amountMinor / 100.0
                                    } else {
                                        (prod.unitPrice.amountMinor / 100.0) * 0.75
                                    }
                                    prod.stock * unitCost
                                }
                            } else {
                                sampleProducts.sumOf { it.stock * it.price * 0.75 }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 16.dp,
                                end = 16.dp,
                                bottom = 28.dp + bottomContentPadding,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = NavyColor),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFFFD54F),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "CARDEX VALORIZADO PREMIUM",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color(0xFFFFD54F)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Valuación Total de Inventario: ${activeCurrency.symbol} %,.2f ${activeCurrency.code}".format(totalValuation),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Método de Costeo: Promedio Ponderado en Tiempo Real",
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Movimientos de Valuación",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = NavyColor
                                )
                            }

                            if (activeCardexProducts.isNotEmpty()) {
                                items(activeCardexProducts) { prod ->
                                    val unitCost = if (prod.costPrice.amountMinor > 0L) {
                                        prod.costPrice.amountMinor / 100.0
                                    } else {
                                        (prod.unitPrice.amountMinor / 100.0) * 0.75
                                    }
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NavyColor)
                                                Text(text = "${prod.stock} ${prod.unit} en almacén", fontSize = 12.sp, color = NavyColor.copy(alpha = 0.65f))
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(text = "${activeCurrency.symbol} %,.2f".format(prod.stock * unitCost), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GreenColor)
                                                Text(text = "Costo Valuado", fontSize = 10.sp, color = NavyColor.copy(alpha = 0.5f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(sampleProducts) { prod ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NavyColor)
                                                Text(text = "${prod.stock} ${prod.unit} en almacén", fontSize = 12.sp, color = NavyColor.copy(alpha = 0.65f))
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(text = "${activeCurrency.symbol} %,.2f".format(prod.stock * prod.price * 0.75), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GreenColor)
                                                Text(text = "Costo Valuado", fontSize = 10.sp, color = NavyColor.copy(alpha = 0.5f))
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                val ctx = androidx.compose.ui.platform.LocalContext.current
                                var selectedReportKind by remember { androidx.compose.runtime.mutableStateOf(InventoryReportKind.GENERAL) }

                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Exportar Reportes Locales",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = NavyColor
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            InventoryReportKind.entries.forEach { kind ->
                                                val active = selectedReportKind == kind
                                                Button(
                                                    onClick = { selectedReportKind = kind },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (active) NavyColor else Color(0xFFF1F5F9),
                                                        contentColor = if (active) Color.White else NavyColor
                                                    ),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = when (kind) {
                                                            InventoryReportKind.GENERAL -> "General"
                                                            InventoryReportKind.VALUED -> "Valor"
                                                            InventoryReportKind.MOVEMENTS -> "Movs"
                                                            InventoryReportKind.CRITICAL -> "Críticos"
                                                        },
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ReportExportFormat.entries.forEach { format ->
                                                val label = when (format) {
                                                    ReportExportFormat.CSV -> "CSV"
                                                    ReportExportFormat.PDF -> "PDF"
                                                    ReportExportFormat.XLSX -> "Excel"
                                                }
                                                CresciTactileButton(
                                                    text = label,
                                                    onClick = {
                                                        InventoryReportExporter.exportAndShare(
                                                            context = ctx,
                                                            kind = selectedReportKind,
                                                            format = format,
                                                            products = realProducts,
                                                            movements = realMovements,
                                                            currency = activeCurrency
                                                        )
                                                    },
                                                    surfaceGradient = CresciTactileDefaults.GreenGradient,
                                                    extrusionColor = CresciTactileDefaults.GreenExtrusion,
                                                    faceHeight = 40.dp,
                                                    extrusionDepth = 3.5.dp,
                                                    cornerRadius = 11.dp,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.White,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Bloqueado en Plan Básico
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        painter = painterResource(id = CoreUiR.drawable.candado),
                                        contentDescription = "Premium bloqueado",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(72.dp)
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = "CARDEX Valorizado",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = NavyColor
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "La función de CARDEX te permite auditar el costo histórico de entradas y salidas, valuación por PEPS y promedio ponderado fiscal. Está disponible como mejora en el Plan Premium.",
                                        fontSize = 13.sp,
                                        color = NavyColor.copy(alpha = 0.7f),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        lineHeight = 18.sp
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))

                                    CresciTactileButton(
                                        text = "Desbloquear con Plan Premium",
                                        onClick = onTogglePremium,
                                        surfaceGradient = CresciTactileDefaults.GreenGradient,
                                        extrusionColor = CresciTactileDefaults.GreenExtrusion,
                                        faceHeight = 46.dp,
                                        extrusionDepth = 4.dp,
                                        cornerRadius = 14.dp,
                                    ) {
                                        Text(
                                            "Desbloquear con Plan Premium",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.5.sp,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedTab == 3) {
                    // TAB 4: Escáner Barcode (Mejora Premium dentro de la misma pantalla)
                    if (isPremium) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .background(Color(0xFFE0F2F1), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = null,
                                        tint = GreenColor,
                                        modifier = Modifier.size(54.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Lector de Código de Barras Activo",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = NavyColor
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Apunta la cámara del dispositivo al código de barras EAN-13 o UPC del producto para buscarlo o añadirlo al carrito.",
                                    fontSize = 13.sp,
                                    color = NavyColor.copy(alpha = 0.7f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                CresciTactileButton(
                                    text = "Escanear Código",
                                    onClick = { },
                                    surfaceGradient = CresciTactileDefaults.NavyGradient,
                                    extrusionColor = CresciTactileDefaults.NavyExtrusion,
                                    faceHeight = 46.dp,
                                    extrusionDepth = 4.dp,
                                    cornerRadius = 14.dp,
                                    fillMaxWidth = false,
                                    horizontalPadding = 18.dp,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Escanear Código",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Bloqueado en Plan Básico
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        painter = painterResource(id = CoreUiR.drawable.candado),
                                        contentDescription = "Premium bloqueado",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(72.dp)
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = "Lector de Códigos de Barras",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = NavyColor
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "Acelera las ventas y cobros en el mostrador escaneando códigos de barra al instante con la cámara de tu teléfono móvil.",
                                        fontSize = 13.sp,
                                        color = NavyColor.copy(alpha = 0.7f),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        lineHeight = 18.sp
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))

                                    CresciTactileButton(
                                        text = "Desbloquear con Plan Premium",
                                        onClick = onTogglePremium,
                                        surfaceGradient = CresciTactileDefaults.GreenGradient,
                                        extrusionColor = CresciTactileDefaults.GreenExtrusion,
                                        faceHeight = 46.dp,
                                        extrusionDepth = 4.dp,
                                        cornerRadius = 14.dp,
                                    ) {
                                        Text(
                                            "Desbloquear con Plan Premium",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.5.sp,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
