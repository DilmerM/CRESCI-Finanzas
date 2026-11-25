package com.cresci.finanzas.feature.inventario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.cresci.finanzas.core.ui.R as CoreUiR
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.ui.CresciTopBar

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
) {
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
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

    Scaffold(
        topBar = {
            CresciTopBar(
                title = "Inventario",
                onNavigateUp = onNavigateUp,
            )
        },
        containerColor = Color(0xFFF6F8FA)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Row
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = NavyColor,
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
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == index) NavyColor else NavyColor.copy(alpha = 0.6f)
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    // TAB 1: Existencias (Gratis)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Catálogo de Existencias",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = NavyColor
                                )
                                Text(
                                    text = "${sampleProducts.size} productos",
                                    fontSize = 12.sp,
                                    color = NavyColor.copy(alpha = 0.6f)
                                )
                            }
                        }

                        items(sampleProducts, key = { it.id }) { product ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = product.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = NavyColor
                                        )
                                        Text(
                                            text = "Precio: ${activeCurrency.symbol} %,.2f ${activeCurrency.code} / %s".format(product.price, product.unit),
                                            fontSize = 12.sp,
                                            color = NavyColor.copy(alpha = 0.7f)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        val isLow = product.stock <= product.minStock
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    if (isLow) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${product.stock} ${product.unit}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isLow) Color(0xFFC62828) else GreenColor
                                            )
                                        }
                                        if (isLow) {
                                            Text(
                                                text = "Stock bajo (mín: ${product.minStock})",
                                                fontSize = 10.sp,
                                                color = Color(0xFFC62828)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }

                1 -> {
                    // TAB 2: Entradas y Salidas (Gratis)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Historial de Entradas y Salidas",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = NavyColor
                            )
                        }

                        items(sampleMovements, key = { it.id }) { movement ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                if (movement.isEntry) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (movement.isEntry) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                            contentDescription = null,
                                            tint = if (movement.isEntry) GreenColor else Color(0xFFC62828),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = movement.productName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = NavyColor
                                        )
                                        Text(
                                            text = "${movement.reason} • ${movement.date}",
                                            fontSize = 11.5.sp,
                                            color = NavyColor.copy(alpha = 0.65f)
                                        )
                                    }

                                    Text(
                                        text = (if (movement.isEntry) "+" else "-") + "${movement.quantity}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = if (movement.isEntry) GreenColor else Color(0xFFC62828)
                                    )
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }

                2 -> {
                    // TAB 3: CARDEX (Mejora Premium dentro de la misma pantalla)
                    if (isPremium) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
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
                                            text = "Valuación Total de Inventario: ${activeCurrency.symbol} 14,890.00 ${activeCurrency.code}",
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

                                    Button(
                                        onClick = onTogglePremium,
                                        colors = ButtonDefaults.buttonColors(containerColor = GreenColor),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Desbloquear con Plan Premium", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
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
                                Button(
                                    onClick = { },
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyColor),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Escanear Código", color = Color.White)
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

                                    Button(
                                        onClick = onTogglePremium,
                                        colors = ButtonDefaults.buttonColors(containerColor = GreenColor),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Desbloquear con Plan Premium", fontWeight = FontWeight.Bold, color = Color.White)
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
