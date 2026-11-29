package com.cresci.finanzas.ui.caja

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.TransactionType
import com.cresci.finanzas.core.model.UuidV7
import com.cresci.finanzas.core.ui.CresciModalBottomSheet
import com.cresci.finanzas.core.ui.CresciSubScreenHeader
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.core.ui.LocalProductImage
import com.cresci.finanzas.core.ui.shareProductViaWhatsApp
import com.cresci.finanzas.feature.caja.CajaViewModel
import com.cresci.finanzas.feature.caja.R as CajaR
import com.cresci.finanzas.ui.facturacion.InvoiceLineItem
import com.cresci.finanzas.ui.facturacion.InvoiceLocalStore
import com.cresci.finanzas.ui.facturacion.InvoicePdfExporter
import com.cresci.finanzas.ui.facturacion.InvoiceRecord
import com.cresci.finanzas.ui.facturacion.InvoiceStatus
import java.util.UUID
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

private data class SaleCartItem(
    val product: InventoryProduct,
    val quantity: Int,
)

@Composable
fun VentaProductosScreen(
    cajaViewModel: CajaViewModel,
    isPremium: Boolean = false,
    onNavigateUp: () -> Unit = {},
    ventaViewModel: VentaProductosViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("cresci_prefs", Context.MODE_PRIVATE) }
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()
    val products by ventaViewModel.products.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var isGridView by rememberSaveable { mutableStateOf(prefs.getBoolean(PREF_KEY_GRID_MODE, true)) }
    val cartItems = remember { mutableStateListOf<SaleCartItem>() }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var emitQuickInvoice by rememberSaveable { mutableStateOf(false) }
    var quickInvoiceCustomer by rememberSaveable { mutableStateOf("") }
    var quickInvoiceTaxId by rememberSaveable { mutableStateOf("") }
    var quickInvoicePhone by rememberSaveable { mutableStateOf("") }
    var quickInvoiceAddress by rememberSaveable { mutableStateOf("") }
    var quickInvoiceShippingText by rememberSaveable { mutableStateOf("") }
    var emittedInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }
    var soldSummaryText by remember { mutableStateOf("") }
    var soldTotalAmount by remember { mutableStateOf(0.0) }
    var showSuccess by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val productosFiltrados = remember(query, products) {
        if (query.isBlank()) products
        else products.filter {
            it.name.contains(query, ignoreCase = true)
        }
    }

    val totalCartItemsCount = cartItems.sumOf { it.quantity }
    val totalCartMinor = cartItems.sumOf { it.product.unitPrice.amountMinor * it.quantity.toLong() }
    val totalVenta = totalCartMinor / 100.0
    val shippingMinor = if (isPremium && emitQuickInvoice) {
        quickInvoiceShippingText
            .replace(",", ".")
            .toDoubleOrNull()
            ?.let { (it * 100.0).roundToLong() }
            ?.coerceAtLeast(0L) ?: 0L
    } else {
        0L
    }
    val totalWithShippingMinor = totalCartMinor + shippingMinor
    val totalWithShipping = totalWithShippingMinor / 100.0

    val showStyledAlert: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val addProductToCart: (InventoryProduct) -> Unit = { producto ->
        if (producto.stock <= 0) {
            showStyledAlert("Sin stock disponible para ${producto.name}")
        } else {
            val idx = cartItems.indexOfFirst { it.product.id == producto.id }
            if (idx >= 0) {
                val current = cartItems[idx]
                if (current.quantity < producto.stock) {
                    cartItems[idx] = current.copy(quantity = current.quantity + 1)
                } else {
                    showStyledAlert("Stock máximo alcanzado (${producto.stock})")
                }
            } else {
                cartItems.add(SaleCartItem(product = producto, quantity = 1))
            }
        }
    }

    val decrementProductFromCart: (InventoryProduct) -> Unit = { producto ->
        val idx = cartItems.indexOfFirst { it.product.id == producto.id }
        if (idx >= 0) {
            val current = cartItems[idx]
            if (current.quantity > 1) {
                cartItems[idx] = current.copy(quantity = current.quantity - 1)
            } else {
                cartItems.removeAt(idx)
            }
        }
    }

    val removeProductFromCart: (InventoryProduct) -> Unit = { producto ->
        cartItems.removeAll { it.product.id == producto.id }
    }

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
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
        },
        modifier = Modifier.imePadding(),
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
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
                        color = CresciBrandNavy,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = soldSummaryText,
                        fontSize = 14.5.sp,
                        color = CresciBrandGreen,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Total: ${activeCurrency.symbol}${"%.2f".format(soldTotalAmount)}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = CresciBrandNavy,
                        textAlign = TextAlign.Center,
                    )
                    emittedInvoice?.let { inv ->
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEAF7EE),
                            border = BorderStroke(1.dp, CresciBrandGreen.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = CresciBrandGreen,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Factura ${inv.folio} timbrada",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CresciBrandNavy,
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CresciTactileButton(
                                text = "PDF",
                                onClick = {
                                    val bizName = prefs.getString("user_name", "Mi Negocio CRESCI") ?: "Mi Negocio CRESCI"
                                    InvoicePdfExporter.exportAndShare(
                                        context = context,
                                        invoice = inv,
                                        businessName = bizName,
                                        currency = activeCurrency,
                                    )
                                },
                                surfaceGradient = listOf(Color(0xFF1E6F9F), Color(0xFF0D4671)),
                                extrusionColor = Color(0xFF082E4D),
                                faceHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                                content = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PictureAsPdf,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Compartir PDF",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = Color.White,
                                        )
                                    }
                                },
                            )
                            CresciTactileButton(
                                text = "Listo",
                                onClick = onNavigateUp,
                                faceHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        if (!showSuccess) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // ── Buscador + selector de vista ──
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Buscar producto...", color = Color(0xFF94A3B8), fontSize = 14.sp) },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, null, tint = CresciBrandGreen)
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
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

                        VentaCatalogViewToggle(
                            isGridView = isGridView,
                            onSelectGrid = { selectedGrid ->
                                isGridView = selectedGrid
                                prefs.edit().putBoolean(PREF_KEY_GRID_MODE, selectedGrid).apply()
                            },
                        )
                    }

                    // ── Catálogo ──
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
                                    contentPadding = PaddingValues(
                                        top = 2.dp,
                                        bottom = if (totalCartItemsCount > 0) 90.dp else 20.dp,
                                    ),
                                ) {
                                    items(productosFiltrados, key = { it.id }) { producto ->
                                        val inCart = cartItems.firstOrNull { it.product.id == producto.id }
                                        ProductoGridCard(
                                            producto = producto,
                                            currencySymbol = activeCurrency.symbol,
                                            cartQuantity = inCart?.quantity ?: 0,
                                            onClick = { addProductToCart(producto) },
                                            onDecrement = { decrementProductFromCart(producto) },
                                            onRemove = { removeProductFromCart(producto) },
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                    contentPadding = PaddingValues(
                                        top = 2.dp,
                                        bottom = if (totalCartItemsCount > 0) 90.dp else 20.dp,
                                    ),
                                ) {
                                    items(productosFiltrados, key = { it.id }) { producto ->
                                        val inCart = cartItems.firstOrNull { it.product.id == producto.id }
                                        ProductoListCard(
                                            producto = producto,
                                            currencySymbol = activeCurrency.symbol,
                                            cartQuantity = inCart?.quantity ?: 0,
                                            onClick = { addProductToCart(producto) },
                                            onDecrement = { decrementProductFromCart(producto) },
                                            onRemove = { removeProductFromCart(producto) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Notificación superior estilizada (no tapa la barra del carrito) ──
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) { data ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CresciBrandNavy,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFFFEE2E2).copy(alpha = 0.16f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Text(
                                text = data.visuals.message,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar aviso",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { data.dismiss() },
                            )
                        }
                    }
                }

                // ── Barra flotante del carrito ──
                AnimatedVisibility(
                    visible = totalCartItemsCount > 0,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CresciBrandNavy,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCheckoutSheet = true },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = CresciBrandGreen,
                                ) {
                                    Text(
                                        text = "$totalCartItemsCount",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Ver carrito",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                            Text(
                                text = "${activeCurrency.symbol}${"%.2f".format(totalVenta)}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = CresciBrandGreen,
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Checkout Bottom Sheet ──
    if (showCheckoutSheet && cartItems.isNotEmpty()) {
        CresciModalBottomSheet(
            onDismiss = { showCheckoutSheet = false },
            scrollable = false,
        ) { dismissSmoothly ->
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Carrito de Venta",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CresciBrandNavy,
                        )
                        Text(
                            text = "$totalCartItemsCount producto${if (totalCartItemsCount != 1) "s" else ""}",
                            fontSize = 12.5.sp,
                            color = CresciBrandNavy.copy(alpha = 0.6f),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CresciBrandRed.copy(alpha = 0.1f),
                        modifier = Modifier.clickable {
                            cartItems.clear()
                            showCheckoutSheet = false
                        },
                    ) {
                        Text(
                            text = "Vaciar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CresciBrandRed,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Cart items list
                    cartItems.forEachIndexed { idx, item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Product image
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CresciBrandGreen.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (item.product.coverImagePath != null) {
                                        LocalProductImage(
                                            path = item.product.coverImagePath!!,
                                            contentDescription = item.product.name,
                                            modifier = Modifier.fillMaxSize(),
                                            targetSizePx = 128,
                                            contentScale = ContentScale.Crop,
                                            fallback = {
                                                Icon(
                                                    imageVector = Icons.Filled.Inventory2,
                                                    contentDescription = null,
                                                    tint = CresciBrandGreen,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            },
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Inventory2,
                                            contentDescription = null,
                                            tint = CresciBrandGreen,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                Spacer(Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.product.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        lineHeight = 16.sp,
                                        color = CresciBrandNavy,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val lineTotal = item.product.unitPrice.amountMinor * item.quantity.toLong() / 100.0
                                    Text(
                                        text = "${activeCurrency.symbol}${"%.2f".format(lineTotal)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CresciBrandGreen,
                                    )
                                }

                                Spacer(Modifier.width(6.dp))

                                // Botón cuadrado para quitar solo este producto
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CresciBrandRed.copy(alpha = 0.10f),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            cartItems.removeAt(idx)
                                            if (cartItems.isEmpty()) {
                                                showCheckoutSheet = false
                                            }
                                        },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                    ) {
                                        Text(
                                            text = "Quitar",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CresciBrandRed,
                                        )
                                    }
                                }

                                Spacer(Modifier.width(8.dp))

                                // Stepper con botones más grandes y cómodos
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    val canDecrement = item.quantity > 1
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color(0xFFF1F5F9))
                                            .clickable(enabled = canDecrement) {
                                                cartItems[idx] = item.copy(quantity = item.quantity - 1)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Disminuir",
                                            tint = if (canDecrement) CresciBrandNavy else CresciBrandNavy.copy(alpha = 0.28f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }

                                    Text(
                                        text = "${item.quantity}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = CresciBrandNavy,
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(CresciBrandGreen.copy(alpha = 0.15f))
                                            .clickable {
                                                if (item.quantity < item.product.stock) {
                                                    cartItems[idx] = item.copy(quantity = item.quantity + 1)
                                                } else {
                                                    showStyledAlert("Stock máximo (${item.product.stock})")
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Aumentar",
                                            tint = CresciBrandGreen,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Total card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CresciBrandNavy),
                        elevation = CardDefaults.cardElevation(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Total a cobrar", fontSize = 12.sp, color = Color.White.copy(0.72f))
                                Text(
                                    text = "${activeCurrency.symbol}${"%.2f".format(totalWithShipping)}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    color = Color.White,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "$totalCartItemsCount artículo${if (totalCartItemsCount != 1) "s" else ""}",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(0.72f),
                                )
                                if (shippingMinor > 0L) {
                                    Text(
                                        "+ envío ${activeCurrency.symbol}${"%.2f".format(shippingMinor / 100.0)}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CresciBrandGreen,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // ── Quick Invoice (Premium only) ──
                    if (isPremium) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(
                                1.dp,
                                if (emitQuickInvoice) CresciBrandGreen else Color(0xFFE2E8F0),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                            contentDescription = null,
                                            tint = if (emitQuickInvoice) CresciBrandGreen else CresciBrandNavy,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column {
                                            Text(
                                                text = "Emitir factura rápida",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CresciBrandNavy,
                                            )
                                            Text(
                                                text = "Genera folio y PDF al instante",
                                                fontSize = 11.sp,
                                                color = CresciBrandNavy.copy(alpha = 0.6f),
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = emitQuickInvoice,
                                        onCheckedChange = { emitQuickInvoice = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = CresciBrandGreen,
                                        ),
                                    )
                                }
                                if (emitQuickInvoice) {
                                    val invoiceFieldColors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CresciBrandGreen,
                                        focusedLabelColor = CresciBrandGreen,
                                        unfocusedBorderColor = Color(0xFFE2E8F0),
                                    )
                                    OutlinedTextField(
                                        value = quickInvoiceCustomer,
                                        onValueChange = { quickInvoiceCustomer = it },
                                        label = { Text("Cliente (opcional)") },
                                        placeholder = { Text("Consumidor Final") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = invoiceFieldColors,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedTextField(
                                            value = quickInvoiceTaxId,
                                            onValueChange = { quickInvoiceTaxId = it.uppercase() },
                                            label = { Text("RTN / RFC") },
                                            placeholder = { Text("Opcional") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = invoiceFieldColors,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = quickInvoicePhone,
                                            onValueChange = { quickInvoicePhone = it },
                                            label = { Text("Teléfono") },
                                            placeholder = { Text("Opcional") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = invoiceFieldColors,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    OutlinedTextField(
                                        value = quickInvoiceAddress,
                                        onValueChange = { quickInvoiceAddress = it },
                                        label = { Text("Ubicación / Dirección de envío") },
                                        placeholder = { Text("Opcional (ej. Col. Kennedy / WhatsApp)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = invoiceFieldColors,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = quickInvoiceShippingText,
                                        onValueChange = { input ->
                                            if (input.isEmpty() || input.matches(Regex("^\\d*([.,]\\d{0,2})?$"))) {
                                                quickInvoiceShippingText = input
                                            }
                                        },
                                        label = { Text("Costo de envío (opcional)") },
                                        placeholder = { Text("0.00") },
                                        prefix = { Text("${activeCurrency.symbol} ") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = invoiceFieldColors,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = CresciBrandNavy.copy(alpha = 0.55f),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Facturación rápida disponible en Plan Premium",
                                    fontSize = 12.sp,
                                    color = CresciBrandNavy.copy(alpha = 0.65f),
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // ── Action buttons ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CresciTactileButton(
                        text = "Seguir",
                        onClick = dismissSmoothly,
                        surfaceGradient = CresciTactileDefaults.NeutralGradient,
                        extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                        textColor = CresciTactileDefaults.NeutralText,
                        faceHeight = 50.dp,
                        horizontalPadding = 8.dp,
                        modifier = Modifier.weight(1f),
                    )

                    CresciTactileButton(
                        text = if (isPremium && emitQuickInvoice) "Cobrar y Facturar" else "Confirmar venta",
                        onClick = {
                            // Gather all items and confirm sale
                            val summaryParts = cartItems.map { "${it.product.name} (x${it.quantity})" }
                            val summaryText = summaryParts.joinToString(", ")
                            val totalAmount = totalWithShipping
                            val montoTexto = String.format(java.util.Locale.US, "%.2f", totalAmount)

                            val folioOrNull = if (isPremium && emitQuickInvoice) {
                                InvoiceLocalStore.nextFolio(context)
                            } else {
                                null
                            }
                            val nota = if (folioOrNull != null) {
                                "Factura $folioOrNull: $summaryText"
                            } else {
                                "Venta: $summaryText"
                            }

                            // Record income
                            cajaViewModel.recordMovement(
                                type = TransactionType.INCOME,
                                amountText = montoTexto,
                                note = nota,
                            )

                            // Decrement stock for each cart item
                            cartItems.forEach { item ->
                                scope.launch {
                                    ventaViewModel.decrementStock(item.product.id, item.quantity)
                                }
                            }

                            // If quick invoice
                            if (folioOrNull != null) {
                                val invoiceItems = buildList {
                                    cartItems.forEach { item ->
                                        add(
                                            InvoiceLineItem(
                                                description = item.product.name,
                                                quantity = item.quantity,
                                                unitPriceMinor = item.product.unitPrice.amountMinor,
                                            )
                                        )
                                    }
                                    if (shippingMinor > 0L) {
                                        add(
                                            InvoiceLineItem(
                                                description = "Envío / Entrega a domicilio",
                                                quantity = 1,
                                                unitPriceMinor = shippingMinor,
                                            )
                                        )
                                    }
                                }
                                val inv = InvoiceRecord(
                                    id = UuidV7.generate(),
                                    folio = folioOrNull,
                                    fiscalUuid = UUID.randomUUID().toString().uppercase(),
                                    customerName = quickInvoiceCustomer.trim().ifBlank { "Consumidor Final" },
                                    customerTaxId = quickInvoiceTaxId.trim(),
                                    customerPhone = quickInvoicePhone.trim(),
                                    customerAddress = quickInvoiceAddress.trim(),
                                    items = invoiceItems,
                                    taxRatePercent = 0,
                                    subtotalMinor = totalWithShippingMinor,
                                    taxMinor = 0L,
                                    totalMinor = totalWithShippingMinor,
                                    status = InvoiceStatus.ISSUED,
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                                val current = InvoiceLocalStore.loadAll(context)
                                InvoiceLocalStore.saveAll(context, listOf(inv) + current)
                                emittedInvoice = inv
                            } else {
                                emittedInvoice = null
                            }

                            soldSummaryText = summaryText
                            soldTotalAmount = totalAmount
                            quickInvoiceCustomer = ""
                            quickInvoiceTaxId = ""
                            quickInvoicePhone = ""
                            quickInvoiceAddress = ""
                            quickInvoiceShippingText = ""
                            cartItems.clear()
                            showCheckoutSheet = false
                            showSuccess = true

                            if (folioOrNull == null) {
                                scope.launch {
                                    delay(1800)
                                    onNavigateUp()
                                }
                            }
                        },
                        faceHeight = 50.dp,
                        modifier = Modifier.weight(1.85f),
                    )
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
                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProductoGridCard(
    producto: InventoryProduct,
    currencySymbol: String,
    cartQuantity: Int = 0,
    onClick: () -> Unit,
    onDecrement: () -> Unit = {},
    onRemove: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val precioCosto = producto.unitPrice.amountMinor / 100.0
    val lowStockThreshold = producto.minStock.coerceAtLeast(5)
    val isLowStock = producto.stock <= lowStockThreshold

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    shareProductViaWhatsApp(context, producto, currencySymbol)
                },
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            1.dp,
            if (cartQuantity > 0) CresciBrandGreen.copy(alpha = 0.6f)
            else Color(0xFFE2E8F0).copy(alpha = 0.85f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cabecera visual de la tarjeta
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

                // Píldora flotante de stock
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

                // Indicador de galería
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
                if (cartQuantity > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$currencySymbol${"%.2f".format(precioCosto)}",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.5.sp,
                            color = CresciBrandNavy,
                            maxLines = 1,
                        )
                        Text(
                            text = "por ${producto.unit}",
                            fontSize = 10.5.sp,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    CartQuickAdjustBar(
                        cartQuantity = cartQuantity,
                        onIncrement = onClick,
                        onDecrement = onDecrement,
                        onRemove = onRemove,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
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
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CresciBrandGreen.copy(alpha = 0.14f))
                                .clickable(onClick = onClick),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Agregar",
                                tint = CresciBrandGreen,
                                modifier = Modifier.size(18.dp),
                            )
                        }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProductoListCard(
    producto: InventoryProduct,
    currencySymbol: String = "$",
    cartQuantity: Int = 0,
    onClick: () -> Unit,
    onDecrement: () -> Unit = {},
    onRemove: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val precioCosto = producto.unitPrice.amountMinor / 100.0
    val lowStockThreshold = producto.minStock.coerceAtLeast(5)
    val isLowStock = producto.stock <= lowStockThreshold

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    shareProductViaWhatsApp(context, producto, currencySymbol)
                },
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            1.dp,
            if (cartQuantity > 0) CresciBrandGreen.copy(alpha = 0.5f)
            else Color(0xFFE2E8F0).copy(alpha = 0.85f),
        ),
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
                if (cartQuantity > 0) {
                    Spacer(Modifier.height(8.dp))
                    CartQuickAdjustBar(
                        cartQuantity = cartQuantity,
                        onIncrement = onClick,
                        onDecrement = onDecrement,
                        onRemove = onRemove,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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

@Composable
private fun CartQuickAdjustBar(
    cartQuantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, CresciBrandGreen.copy(alpha = 0.35f)),
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(4.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFFEF2F2))
                    .clickable(onClick = onRemove),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Quitar producto",
                    tint = CresciBrandRed,
                    modifier = Modifier.size(16.dp),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFE2E8F0).copy(alpha = 0.65f))
                    .clickable(onClick = onDecrement),
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Restar uno",
                    tint = CresciBrandNavy,
                    modifier = Modifier.size(17.dp),
                )
            }
            Text(
                text = "$cartQuantity",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black,
                color = CresciBrandNavy,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f, fill = true)
                    .padding(horizontal = 4.dp),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(CresciBrandGreen)
                    .clickable(onClick = onIncrement),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Sumar uno",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}
