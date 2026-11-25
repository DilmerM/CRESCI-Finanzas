package com.cresci.finanzas.ui.caja

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.TransactionType
import com.cresci.finanzas.core.ui.CresciSubScreenHeader
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.LocalProductImage
import com.cresci.finanzas.feature.caja.CajaViewModel
import com.cresci.finanzas.feature.caja.R as CajaR
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val CresciBrandGreen = Color(0xFF2CA547)
private val CresciBrandNavy  = Color(0xFF0B3D63)
private val CresciBrandRed   = Color(0xFFE53935)
private const val PREF_KEY_GRID_MODE = "venta_catalog_grid_mode"

// ── ViewModel ──────────────────────────────────────────────────────────────────
class VentaProductosViewModel(
    private val productRepository: ProductRepository,
) : ViewModel() {
    val products: StateFlow<List<InventoryProduct>> = productRepository
        .observeAll("demo-business")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun decrementStock(productId: String, quantity: Int) {
        viewModelScope.launch {
            productRepository.decrementStock(productId, quantity)
        }
    }
}

@Composable
fun VentaProductosScreen(
    cajaViewModel: CajaViewModel,
    onNavigateUp: () -> Unit = {},
    ventaViewModel: VentaProductosViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE) }
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    val products by ventaViewModel.products.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var isGridView by rememberSaveable { mutableStateOf(prefs.getBoolean(PREF_KEY_GRID_MODE, true)) }
    var productoSeleccionado by remember { mutableStateOf<InventoryProduct?>(null) }
    var cantidadVenta by rememberSaveable { mutableStateOf("1") }
    var showSuccess by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val productosFiltrados = remember(query, products) {
        if (query.isBlank()) products
        else products.filter {
            it.name.contains(query, ignoreCase = true)
        }
    }

    val productoActual = productoSeleccionado
    val cantidadNum = cantidadVenta.toIntOrNull() ?: 1
    val precioCosto = productoActual?.let { it.unitPrice.amountMinor / 100.0 } ?: 0.0
    val totalVenta  = precioCosto * cantidadNum

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CresciSubScreenHeader(
                title = "Venta de Productos",
                subtitle = "Busca y cobra desde el inventario",
                onNavigateUp = onNavigateUp,
                trailingContent = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color.White.copy(alpha = 0.65f), CircleShape),
                        )
                        Image(
                            painter = painterResource(id = CajaR.drawable.ventas),
                            contentDescription = "Venta de Productos",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(52.dp),
                        )
                    }
                },
            )
        }
    ) { innerPadding ->

        // ── Pantalla de éxito ──
        AnimatedVisibility(
            visible = showSuccess,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 4 })
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(Color(0xFFEAF7EE), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = CresciBrandGreen,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Venta registrada",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = CresciBrandNavy
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = productoActual?.name ?: "",
                        fontSize = 15.sp,
                        color = CresciBrandGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Total: ${activeCurrency.symbol}${"%.2f".format(totalVenta)}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = CresciBrandNavy
                    )
                }
            }
        }

        if (!showSuccess) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // ── Buscador + selector de vista (Cuadrícula / Lista) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            if (productoSeleccionado != null) productoSeleccionado = null
                        },
                        placeholder = { Text("Buscar producto...", color = Color(0xFF94A3B8), fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, null, tint = CresciBrandGreen)
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = ""; productoSeleccionado = null }) {
                                    Icon(Icons.Filled.Close, null, tint = Color(0xFF94A3B8))
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CresciBrandGreen,
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                        ),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    if (productoActual == null) {
                        VentaCatalogViewToggle(
                            isGridView = isGridView,
                            onSelectGrid = { selectedGrid ->
                                isGridView = selectedGrid
                                prefs.edit().putBoolean(PREF_KEY_GRID_MODE, selectedGrid).apply()
                            },
                        )
                    }
                }

                // ── Panel inferior: catálogo (cuadrícula o lista) o detalle seleccionado ──
                if (productoActual == null) {
                    if (productosFiltrados.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(Color(0xFFEAF7EE), CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = CresciBrandGreen,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Sin productos coincidentes",
                                    color = CresciBrandNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "Intenta con otro nombre o registra uno en Inventario",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    } else {
                        AnimatedContent(
                            targetState = isGridView,
                            transitionSpec = {
                                fadeIn() togetherWith fadeOut()
                            },
                            label = "ventaCatalogLayoutMode",
                            modifier = Modifier.fillMaxSize(),
                        ) { gridMode ->
                            if (gridMode) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
                                ) {
                                    items(productosFiltrados, key = { it.id }) { producto ->
                                        ProductoGridCard(
                                            producto = producto,
                                            currencySymbol = activeCurrency.symbol,
                                            onClick = {
                                                productoSeleccionado = producto
                                                cantidadVenta = "1"
                                            },
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                    contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp)
                                ) {
                                    items(productosFiltrados, key = { it.id }) { producto ->
                                        ProductoListCard(
                                            producto = producto,
                                            currencySymbol = activeCurrency.symbol,
                                            onClick = {
                                                productoSeleccionado = producto
                                                cantidadVenta = "1"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Detalle del producto seleccionado y confirmación de venta
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Tarjeta del producto seleccionado
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFD6F2DE)),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(listOf(Color(0xFFEAF7EE), Color.White)),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(CresciBrandGreen.copy(0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (productoActual.coverImagePath != null) {
                                        LocalProductImage(
                                            path = productoActual.coverImagePath!!,
                                            contentDescription = productoActual.name,
                                            modifier = Modifier.fillMaxSize(),
                                            targetSizePx = 192,
                                            contentScale = ContentScale.Crop,
                                            fallback = {
                                                Icon(
                                                    imageVector = Icons.Filled.Inventory2,
                                                    contentDescription = null,
                                                    tint = CresciBrandGreen,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                            },
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Inventory2,
                                            contentDescription = null,
                                            tint = CresciBrandGreen,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = productoActual.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = CresciBrandNavy,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Stock: ${productoActual.stock} ${productoActual.unit}",
                                        fontSize = 12.sp,
                                        color = if (productoActual.stock <= 5) CresciBrandRed else Color(0xFF64748B)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${activeCurrency.symbol}${"%.2f".format(precioCosto)}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 17.sp,
                                        color = CresciBrandNavy
                                    )
                                    Text(
                                        text = "por ${productoActual.unit}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }

                        // Selector de cantidad
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Cantidad a vender",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = CresciBrandNavy
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Botón -
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFF1F5F9))
                                            .clickable {
                                                val c = cantidadVenta.toIntOrNull() ?: 1
                                                if (c > 1) cantidadVenta = (c - 1).toString()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Remove, null, tint = CresciBrandNavy, modifier = Modifier.size(18.dp))
                                    }

                                    OutlinedTextField(
                                        value = cantidadVenta,
                                        onValueChange = { v ->
                                            if (v.length <= 4 && (v.isEmpty() || v.toIntOrNull() != null)) {
                                                cantidadVenta = v
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CresciBrandGreen,
                                            unfocusedBorderColor = Color(0xFFE2E8F0)
                                        ),
                                        modifier = Modifier.width(90.dp),
                                        singleLine = true
                                    )

                                    // Botón +
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(CresciBrandGreen.copy(0.14f))
                                            .clickable {
                                                val c = cantidadVenta.toIntOrNull() ?: 0
                                                if (c < productoActual.stock) cantidadVenta = (c + 1).toString()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Add, null, tint = CresciBrandGreen, modifier = Modifier.size(19.dp))
                                    }

                                    Text(
                                        text = productoActual.unit,
                                        fontSize = 14.sp,
                                        color = Color(0xFF64748B),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Resumen total
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = CresciBrandNavy
                            ),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Total a cobrar", fontSize = 12.sp, color = Color.White.copy(0.72f))
                                    Text(
                                        text = "${activeCurrency.symbol}${"%.2f".format(totalVenta)}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 24.sp,
                                        color = Color.White
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${cantidadNum} x ${activeCurrency.symbol}${"%.2f".format(precioCosto)}", fontSize = 12.sp, color = Color.White.copy(0.72f))
                                    Text(productoActual.unit, fontSize = 12.sp, color = CresciBrandGreen, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        // Botones de acción táctiles 3D
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CresciTactileButton(
                                text = "Cambiar",
                                onClick = { productoSeleccionado = null; query = "" },
                                surfaceGradient = listOf(Color(0xFFF8FAFC), Color(0xFFE8EEF5)),
                                extrusionColor = Color(0xFFCBD5E1),
                                borderColor = Color(0xFFDCE5F0),
                                textColor = CresciBrandNavy,
                                faceHeight = 50.dp,
                                modifier = Modifier.weight(1f),
                            )

                            CresciTactileButton(
                                text = "Confirmar venta",
                                onClick = {
                                    val cantidad = cantidadVenta.toIntOrNull() ?: 1
                                    if (cantidad > 0 && cantidad <= productoActual.stock) {
                                        val montoTexto = String.format(java.util.Locale.US, "%.2f", precioCosto * cantidad)
                                        val nota = "Venta: ${productoActual.name} (x$cantidad)"
                                        cajaViewModel.recordMovement(
                                            type       = TransactionType.INCOME,
                                            amountText = montoTexto,
                                            note       = nota
                                        )
                                        scope.launch {
                                            ventaViewModel.decrementStock(productoActual.id, cantidad)
                                        }
                                        showSuccess = true
                                        scope.launch {
                                            delay(1800)
                                            onNavigateUp()
                                        }
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Cantidad no disponible en stock")
                                        }
                                    }
                                },
                                faceHeight = 50.dp,
                                modifier = Modifier.weight(2f),
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun VentaCatalogViewToggle(
    isGridView: Boolean,
    onSelectGrid: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ViewModeChip(
                selected = isGridView,
                icon = Icons.Filled.GridView,
                contentDescription = "Vista cuadrícula",
                onClick = { onSelectGrid(true) },
            )
            ViewModeChip(
                selected = !isGridView,
                icon = Icons.Filled.FormatListBulleted,
                contentDescription = "Vista lista",
                onClick = { onSelectGrid(false) },
            )
        }
    }
}

@Composable
private fun ViewModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 38.dp, height = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CresciBrandNavy else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color.White else Color(0xFF64748B),
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun ProductoGridCard(
    producto: InventoryProduct,
    currencySymbol: String,
    onClick: () -> Unit,
) {
    val precioCosto = producto.unitPrice.amountMinor / 100.0
    val lowStockThreshold = producto.minStock.coerceAtLeast(5)
    val isLowStock = producto.stock <= lowStockThreshold

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0).copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cabecera visual de la tarjeta (foto WebP grande o placeholder menta CRESCI)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFF0FAF3), Color(0xFFE1F3E7))
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (producto.coverImagePath != null) {
                    LocalProductImage(
                        path = producto.coverImagePath!!,
                        contentDescription = producto.name,
                        modifier = Modifier.fillMaxSize(),
                        targetSizePx = 384,
                        contentScale = ContentScale.Crop,
                        fallback = {
                            GridPlaceholderIcon()
                        },
                    )
                } else {
                    GridPlaceholderIcon()
                }

                // Píldora flotante de stock en esquina superior derecha
                Surface(
                    shape = CircleShape,
                    color = if (isLowStock) Color(0xFFFEF2F2).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (isLowStock) CresciBrandRed.copy(alpha = 0.35f) else Color(0xFFD6F2DE),
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "${producto.stock} ${producto.unit}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLowStock) CresciBrandRed else CresciBrandNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                // Indicador de galería si tiene más de 1 foto
                if (producto.imagePaths.size > 1) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${producto.imagePaths.size}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Datos del producto y precio
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = producto.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    color = CresciBrandNavy,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$currencySymbol${"%.2f".format(precioCosto)}",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = CresciBrandNavy,
                            maxLines = 1,
                        )
                        Text(
                            text = "por ${producto.unit}",
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .background(CresciBrandGreen.copy(alpha = 0.14f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Seleccionar",
                            tint = CresciBrandGreen,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridPlaceholderIcon() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(50.dp)
            .background(Color.White.copy(alpha = 0.85f), CircleShape)
            .border(1.dp, Color(0xFFC8EAD2), CircleShape),
    ) {
        Icon(
            imageVector = Icons.Filled.Inventory2,
            contentDescription = null,
            tint = CresciBrandGreen,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ProductoListCard(
    producto: InventoryProduct,
    currencySymbol: String = "$",
    onClick: () -> Unit,
) {
    val precioCosto = producto.unitPrice.amountMinor / 100.0
    val lowStockThreshold = producto.minStock.coerceAtLeast(5)
    val isLowStock = producto.stock <= lowStockThreshold

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0).copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEAF7EE))
                    .border(1.dp, Color(0xFFD6F2DE), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (producto.coverImagePath != null) {
                    LocalProductImage(
                        path = producto.coverImagePath!!,
                        contentDescription = producto.name,
                        modifier = Modifier.fillMaxSize(),
                        targetSizePx = 160,
                        contentScale = ContentScale.Crop,
                        fallback = {
                            Icon(
                                imageVector = Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = CresciBrandGreen,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Inventory2,
                        contentDescription = null,
                        tint = CresciBrandGreen,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = producto.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = CresciBrandNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Stock: ${producto.stock} ${producto.unit}",
                    fontSize = 12.sp,
                    fontWeight = if (isLowStock) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isLowStock) CresciBrandRed else Color(0xFF64748B)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$currencySymbol${"%.2f".format(precioCosto)}",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = CresciBrandNavy
                )
                Text(
                    text = "por ${producto.unit}",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}
