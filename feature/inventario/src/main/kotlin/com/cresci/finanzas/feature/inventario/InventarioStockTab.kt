package com.cresci.finanzas.feature.inventario

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.model.CurrencyInfo
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.core.ui.LocalProductImage
import com.cresci.finanzas.core.ui.shareProductViaWhatsApp
import com.cresci.finanzas.core.ui.R as CoreUiR
import androidx.compose.foundation.basicMarquee
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val StockNavy = Color(0xFF0B3D63)
private val StockGreen = Color(0xFF2CA547)
private val StockAmber = Color(0xFFF57F17)
private val StockRed = Color(0xFFE53935)

private enum class StockStatusFilter(val label: String) {
    ALL("Todos"),
    AVAILABLE("Disponible"),
    LOW("Stock Bajo"),
    OUT("Agotado"),
    ARCHIVED("Archivados"),
}

private enum class StockSortOption(val label: String) {
    NAME_ASC("Nombre A-Z"),
    NAME_DESC("Nombre Z-A"),
    PRICE_DESC("Precio Mayor"),
    PRICE_ASC("Precio Menor"),
    STOCK_DESC("Stock Mayor"),
    STOCK_ASC("Stock Menor"),
}

private val DefaultCategories = listOf(
    "General",
    "Bebidas",
    "Abarrotes",
    "Lácteos",
    "Cuidado Personal",
    "Limpieza",
    "Snacks",
)

private val UnitOptions = listOf(
    "Unidad",
    "Kilogramo",
    "Litro",
    "Caja",
    "Paquete",
    "Metro",
)

@Composable
fun InventarioStockTab(
    allProducts: List<InventoryProduct>,
    productRepository: ProductRepository,
    activeCurrency: CurrencyInfo,
    isPremium: Boolean,
    onTogglePremium: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()

    // Búsqueda con debounce de 200ms
    var rawQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(rawQuery) {
        delay(200)
        debouncedQuery = rawQuery.trim()
    }

    var isGridView by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf(StockStatusFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(StockSortOption.NAME_ASC) }
    var showSortMenu by remember { mutableStateOf(false) }

    var editingProduct by remember { mutableStateOf<InventoryProduct?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var showPremiumScannerDialog by remember { mutableStateOf(false) }

    val availableCategories = remember(allProducts) {
        (DefaultCategories + allProducts.map { it.category }.filter { it.isNotBlank() }).distinct()
    }

    val filteredProducts = remember(allProducts, debouncedQuery, statusFilter, selectedCategory, sortOption) {
        val base = allProducts.filter { p ->
            val matchesArchive = when (statusFilter) {
                StockStatusFilter.ARCHIVED -> p.isArchived
                else -> !p.isArchived
            }
            if (!matchesArchive) return@filter false

            val matchesStatus = when (statusFilter) {
                StockStatusFilter.ALL, StockStatusFilter.ARCHIVED -> true
                StockStatusFilter.AVAILABLE -> p.stock > p.minStock
                StockStatusFilter.LOW -> p.stock in 1..p.minStock
                StockStatusFilter.OUT -> p.stock <= 0
            }
            if (!matchesStatus) return@filter false

            if (selectedCategory != null && !p.category.equals(selectedCategory, ignoreCase = true)) {
                return@filter false
            }

            if (debouncedQuery.isNotEmpty()) {
                val q = debouncedQuery.lowercase()
                p.name.lowercase().contains(q) ||
                    p.sku.lowercase().contains(q) ||
                    p.category.lowercase().contains(q)
            } else {
                true
            }
        }

        when (sortOption) {
            StockSortOption.NAME_ASC -> base.sortedBy { it.name.lowercase() }
            StockSortOption.NAME_DESC -> base.sortedByDescending { it.name.lowercase() }
            StockSortOption.PRICE_DESC -> base.sortedByDescending { it.unitPrice.amountMinor }
            StockSortOption.PRICE_ASC -> base.sortedBy { it.unitPrice.amountMinor }
            StockSortOption.STOCK_DESC -> base.sortedByDescending { it.stock }
            StockSortOption.STOCK_ASC -> base.sortedBy { it.stock }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        // Barra de búsqueda + conmutador Lista/Cuadrícula + Ordenamiento + Nuevo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = rawQuery,
                    onValueChange = { rawQuery = it },
                    placeholder = {
                        Text(
                            "Buscar producto o SKU...",
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = StockNavy.copy(alpha = 0.45f),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = StockNavy.copy(alpha = 0.55f),
                            modifier = Modifier.size(19.dp),
                        )
                    },
                    trailingIcon = {
                        if (rawQuery.isNotEmpty()) {
                            IconButton(onClick = { rawQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF3F6F9),
                        unfocusedContainerColor = Color(0xFFF3F6F9),
                        focusedBorderColor = StockGreen,
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                    ),
                    modifier = Modifier.weight(1f),
                )

                // Conmutador Lista / Cuadrícula
                IconButton(
                    onClick = { isGridView = !isGridView },
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp)),
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = if (isGridView) "Vista Lista" else "Vista Cuadrícula",
                        tint = StockNavy,
                    )
                }

                // Ordenamiento
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Ordenar",
                            tint = StockNavy,
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                    ) {
                        StockSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sortOption == option) StockGreen else StockNavy,
                                    )
                                },
                                onClick = {
                                    sortOption = option
                                    showSortMenu = false
                                },
                            )
                        }
                    }
                }
            }

            // Barra compacta de 3 acciones: [Estado ▾ | Categorías ▾ | + Nuevo]
            var showStatusMenu by remember { mutableStateOf(false) }
            var showCategoryFilterMenu by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 1. Desplegable de Estado (Todos, Disponible, Stock Bajo, Agotado, Archivados)
                Box(modifier = Modifier.weight(1f)) {
                    val statusActive = statusFilter != StockStatusFilter.ALL
                    Surface(
                        onClick = { showStatusMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (statusActive) StockNavy else Color(0xFFF3F6F9),
                        border = BorderStroke(1.dp, if (statusActive) StockNavy else Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (statusActive) statusFilter.label else "Estado",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (statusActive) Color.White else StockNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (statusActive) Color.White else StockNavy.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false },
                    ) {
                        StockStatusFilter.entries.forEach { filter ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = filter.label,
                                        fontWeight = if (statusFilter == filter) FontWeight.Bold else FontWeight.Normal,
                                        color = if (statusFilter == filter) StockGreen else StockNavy,
                                    )
                                },
                                onClick = {
                                    statusFilter = filter
                                    showStatusMenu = false
                                },
                            )
                        }
                    }
                }

                // 2. Desplegable de Categorías
                Box(modifier = Modifier.weight(1f)) {
                    val catActive = selectedCategory != null
                    Surface(
                        onClick = { showCategoryFilterMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (catActive) StockGreen.copy(alpha = 0.14f) else Color(0xFFF3F6F9),
                        border = BorderStroke(1.dp, if (catActive) StockGreen else Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = selectedCategory ?: "Categorías",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (catActive) StockGreen else StockNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (catActive) StockGreen else StockNavy.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showCategoryFilterMenu,
                        onDismissRequest = { showCategoryFilterMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Todas",
                                    fontWeight = if (selectedCategory == null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedCategory == null) StockGreen else StockNavy,
                                )
                            },
                            onClick = {
                                selectedCategory = null
                                showCategoryFilterMenu = false
                            },
                        )
                        availableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = cat,
                                        fontWeight = if (selectedCategory == cat) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedCategory == cat) StockGreen else StockNavy,
                                    )
                                },
                                onClick = {
                                    selectedCategory = cat
                                    showCategoryFilterMenu = false
                                },
                            )
                        }
                    }
                }

                // 3. Botón Nuevo
                CresciTactileButton(
                    text = "Nuevo",
                    onClick = {
                        editingProduct = null
                        isCreatingNew = true
                    },
                    surfaceGradient = CresciTactileDefaults.GreenGradient,
                    extrusionColor = CresciTactileDefaults.GreenExtrusion,
                    faceHeight = 36.dp,
                    extrusionDepth = 3.dp,
                    cornerRadius = 12.dp,
                    fillMaxWidth = false,
                    horizontalPadding = 12.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Nuevo",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = StockNavy.copy(alpha = 0.25f),
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No hay productos que coincidan",
                        fontWeight = FontWeight.Bold,
                        color = StockNavy.copy(alpha = 0.7f),
                    )
                }
            }
        } else if (isGridView) {
            val gridState = rememberLazyGridState()
            val targetGridHintIndex by remember(filteredProducts.size) {
                derivedStateOf {
                    (gridState.firstVisibleItemIndex + 1).coerceAtMost((filteredProducts.size - 1).coerceAtLeast(0))
                }
            }
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 24.dp + bottomContentPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(filteredProducts, key = { _, p -> p.id }) { index, product ->
                    ProductGridCard(
                        product = product,
                        currencySymbol = activeCurrency.symbol,
                        showWhatsAppHint = index == targetGridHintIndex,
                        onClick = {
                            isCreatingNew = false
                            editingProduct = product
                        },
                    )
                }
            }
        } else {
            val listState = rememberLazyListState()
            val targetListHintIndex by remember(filteredProducts.size) {
                derivedStateOf {
                    (listState.firstVisibleItemIndex + 1).coerceAtMost((filteredProducts.size - 1).coerceAtLeast(0))
                }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 24.dp + bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(filteredProducts, key = { _, p -> p.id }) { index, product ->
                    ProductListRow(
                        product = product,
                        currencySymbol = activeCurrency.symbol,
                        showWhatsAppHint = index == targetListHintIndex,
                        onAdjustStock = { delta ->
                            scope.launch { productRepository.adjustStock(product.id, delta) }
                        },
                        onClick = {
                            isCreatingNew = false
                            editingProduct = product
                        },
                    )
                }
            }
        }
        }

        val isEditorVisible = isCreatingNew || editingProduct != null
        var editorTargetProduct by remember { mutableStateOf<InventoryProduct?>(null) }
        var editorWasNew by remember { mutableStateOf(false) }
        if (isEditorVisible) {
            editorTargetProduct = editingProduct
            editorWasNew = isCreatingNew
        }

        AnimatedVisibility(
            visible = isEditorVisible,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(180, easing = FastOutSlowInEasing),
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(180, easing = FastOutSlowInEasing),
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            ProductEditorScreen(
                initialProduct = if (editorWasNew) null else editorTargetProduct,
                existingProducts = allProducts,
                categories = availableCategories,
                isPremium = isPremium,
                onRequestPremiumScanner = { showPremiumScannerDialog = true },
                onDismiss = {
                    isCreatingNew = false
                    editingProduct = null
                },
                onSave = { saved ->
                    scope.launch {
                        productRepository.saveProduct(saved)
                        isCreatingNew = false
                        editingProduct = null
                    }
                },
                onToggleArchive = { product ->
                    scope.launch {
                        productRepository.setArchived(product.id, !product.isArchived)
                        editingProduct = null
                    }
                },
                onDeleteConfirmed = { product ->
                    scope.launch {
                        productRepository.deleteProduct(product.id)
                        editingProduct = null
                    }
                },
            )
        }
    }

    if (showPremiumScannerDialog) {
        com.cresci.finanzas.core.ui.CresciModalBottomSheet(
            onDismiss = { showPremiumScannerDialog = false },
        ) { dismissSmoothly ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(id = CoreUiR.drawable.candado),
                    contentDescription = "Premium bloqueado",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(64.dp),
                )
                Text(
                    text = "Escáner de Código de Barras",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = StockNavy,
                )
                Text(
                    text = "El escaneo directo con la cámara (EAN-13, Code 128, QR y UPC) es una función exclusiva del Plan Premium.",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = StockNavy.copy(alpha = 0.78f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CresciTactileButton(
                    text = "Cerrar",
                    onClick = dismissSmoothly,
                    surfaceGradient = CresciTactileDefaults.NeutralGradient,
                    extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                    textColor = CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                CresciTactileButton(
                    text = "Activar Premium",
                    onClick = {
                        dismissSmoothly()
                        onTogglePremium()
                    },
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WhatsAppLongPressHint(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "waHint")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "waHintAlpha",
    )
    Text(
        text = "Mantén presionado para compartir por WhatsApp",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Medium,
        color = StockGreen.copy(alpha = alpha),
        maxLines = 1,
        modifier = modifier.basicMarquee(iterations = Int.MAX_VALUE),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProductListRow(
    product: InventoryProduct,
    currencySymbol: String,
    showWhatsAppHint: Boolean = false,
    onAdjustStock: (Int) -> Unit,
    onClick: () -> Unit,
) {
    val statusColor = when {
        product.stock <= 0 -> StockRed
        product.stock <= product.minStock -> StockAmber
        else -> StockGreen
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val priceFormatted = String.format("%.2f", product.unitPrice.amountMinor / 100.0)
    val avatarColor = remember(product.category) {
        when (product.category.lowercase()) {
            "bebidas" -> Color(0xFF0288D1)
            "abarrotes" -> Color(0xFF2CA547)
            "lácteos", "lacteos" -> Color(0xFF00897B)
            "cuidado personal" -> Color(0xFF7B1FA2)
            "limpieza" -> Color(0xFF00ACC1)
            "snacks" -> Color(0xFFF57C00)
            else -> StockNavy
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    shareProductViaWhatsApp(context, product, currencySymbol)
                },
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE6ECF2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Miniatura 44x44 con foto real o avatar estilizado con inicial
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(avatarColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                val cover = product.coverImagePath
                if (cover != null) {
                    LocalProductImage(
                        path = cover,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = product.name.firstOrNull()?.uppercase() ?: "P",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = avatarColor,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = product.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = StockNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        )
                        Text(
                            text = "$currencySymbol$priceFormatted / ${product.unit}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StockGreen,
                            maxLines = 1,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Controles rápidos +/- con área táctil amplia (36dp) para evitar errores al tocar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            onClick = { if (product.stock > 0) onAdjustStock(-1) },
                            enabled = product.stock > 0,
                            shape = RoundedCornerShape(10.dp),
                            color = if (product.stock > 0) Color(0xFFF1F5F9) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = "Restar",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (product.stock > 0) StockNavy else StockNavy.copy(alpha = 0.25f),
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .background(statusColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${product.stock}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = statusColor,
                            )
                        }

                        Surface(
                            onClick = { onAdjustStock(1) },
                            shape = RoundedCornerShape(10.dp),
                            color = StockGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StockGreen.copy(alpha = 0.35f)),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Sumar",
                                    modifier = Modifier.size(18.dp),
                                    tint = StockGreen,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = avatarColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = product.category,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = avatarColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    if (product.sku.isNotBlank()) {
                        Text(
                            text = product.sku,
                            fontSize = 10.5.sp,
                            color = StockNavy.copy(alpha = 0.45f),
                            maxLines = 1,
                        )
                    }
                    if (showWhatsAppHint) {
                        WhatsAppLongPressHint(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProductGridCard(
    product: InventoryProduct,
    currencySymbol: String,
    showWhatsAppHint: Boolean = false,
    onClick: () -> Unit,
) {
    val (statusLabel, statusColor) = when {
        product.stock <= 0 -> "Agotado" to StockRed
        product.stock <= product.minStock -> "Bajo (${product.stock})" to StockAmber
        else -> "Stock: ${product.stock}" to StockGreen
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val priceFormatted = String.format("%.2f", product.unitPrice.amountMinor / 100.0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    shareProductViaWhatsApp(context, product, currencySymbol)
                },
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center,
            ) {
                val cover = product.coverImagePath
                if (cover != null) {
                    LocalProductImage(
                        path = cover,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = StockNavy.copy(alpha = 0.35f),
                        modifier = Modifier.size(40.dp),
                    )
                }

                Surface(
                    color = statusColor,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = statusLabel,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = product.name,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = StockNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
            )

            Text(
                text = "$currencySymbol$priceFormatted",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = StockGreen,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (showWhatsAppHint) {
                    WhatsAppLongPressHint(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ProductEditorScreen(
    initialProduct: InventoryProduct?,
    existingProducts: List<InventoryProduct>,
    categories: List<String>,
    isPremium: Boolean,
    onRequestPremiumScanner: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (InventoryProduct) -> Unit,
    onToggleArchive: (InventoryProduct) -> Unit,
    onDeleteConfirmed: (InventoryProduct) -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var name by remember(initialProduct?.id) { mutableStateOf(initialProduct?.name ?: "") }
    var description by remember(initialProduct?.id) { mutableStateOf(initialProduct?.description ?: "") }
    var sku by remember(initialProduct?.id) { mutableStateOf(initialProduct?.sku ?: "") }
    var category by remember(initialProduct?.id) { mutableStateOf(initialProduct?.category ?: "General") }
    var costPriceText by remember(initialProduct?.id) {
        mutableStateOf(
            if (initialProduct != null && initialProduct.costPrice.amountMinor > 0) {
                String.format("%.2f", initialProduct.costPrice.amountMinor / 100.0)
            } else ""
        )
    }
    var salePriceText by remember(initialProduct?.id) {
        mutableStateOf(
            if (initialProduct != null) {
                String.format("%.2f", initialProduct.unitPrice.amountMinor / 100.0)
            } else ""
        )
    }
    var stockText by remember(initialProduct?.id) { mutableStateOf(initialProduct?.stock?.toString() ?: "0") }
    var minStockText by remember(initialProduct?.id) { mutableStateOf(initialProduct?.minStock?.toString() ?: "5") }
    var unit by remember(initialProduct?.id) { mutableStateOf(InventoryNlpEngine.standardizeUnit(initialProduct?.unit ?: "Unidad")) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val customRules = remember { InventoryNlpEngine.loadCustomRules(context) }
    val similarProducts = remember(name, existingProducts, initialProduct) {
        if (initialProduct == null) InventoryNlpEngine.findSimilarProducts(name, existingProducts) else emptyList()
    }
    val suggestedCategory = remember(name, description, isPremium, customRules) {
        if (isPremium) InventoryNlpEngine.suggestCategory(name, description, customRules) else null
    }
    LaunchedEffect(suggestedCategory) {
        if (isPremium && initialProduct == null && suggestedCategory != null && category == "General") {
            category = suggestedCategory
        }
    }

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showUnitMenu by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Cover image crop state
    var imagePaths by remember(initialProduct?.id) { mutableStateOf(initialProduct?.imagePaths ?: emptyList()) }
    var showCropDialog by remember { mutableStateOf(false) }
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            val saved = copyGalleryUriToLocalWebp(context, uri)
            if (saved != null) {
                imagePaths = listOf(saved) + imagePaths.drop(1)
                showCropDialog = true
            }
        }
    }

    val performSave = {
        val trimmedName = name.trim()
        val saleMinor = ((salePriceText.toDoubleOrNull() ?: 0.0) * 100).toLong()
        val costMinor = ((costPriceText.toDoubleOrNull() ?: 0.0) * 100).toLong()
        if (trimmedName.isNotEmpty() && saleMinor >= 0L) {
            val base = initialProduct ?: InventoryProduct(
                name = trimmedName,
                stock = 0,
                unitPrice = Money(saleMinor),
                unit = unit,
            )
            onSave(
                base.copy(
                    name = trimmedName,
                    description = description.trim(),
                    sku = sku.trim(),
                    category = category.trim().ifEmpty { "General" },
                    costPrice = Money(costMinor),
                    unitPrice = Money(saleMinor),
                    stock = stockText.toIntOrNull() ?: 0,
                    minStock = minStockText.toIntOrNull() ?: 0,
                    unit = unit,
                    imagePaths = imagePaths.ifEmpty { base.imagePaths },
                )
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF8FAFC),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar de la interfaz de edición
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = StockNavy,
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (initialProduct == null) "Nuevo Producto" else "Editar Producto",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = StockNavy,
                        )
                    }
                    CresciTactileButton(
                        text = "Guardar",
                        onClick = performSave,
                        enabled = name.trim().isNotEmpty(),
                        surfaceGradient = CresciTactileDefaults.GreenGradient,
                        extrusionColor = CresciTactileDefaults.GreenExtrusion,
                        faceHeight = 36.dp,
                        extrusionDepth = 3.dp,
                        cornerRadius = 12.dp,
                        fillMaxWidth = false,
                        horizontalPadding = 14.dp,
                    ) {
                        Text(
                            text = "Guardar",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = Color.White,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val coverPath = imagePaths.firstOrNull() ?: initialProduct?.coverImagePath
                if (coverPath != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .aspectRatio(1f)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFE2E8F0))
                            .clickable { showCropDialog = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        LocalProductImage(
                            path = coverPath,
                            contentDescription = initialProduct?.name,
                            targetSizePx = 512,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Toca para ver en grande / recortar",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showCropDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp),
                        ) {
                            Text("Ver / Recortar", fontSize = 12.sp, color = StockNavy)
                        }
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp),
                        ) {
                            Text("Cambiar foto", fontSize = 12.sp, color = StockGreen)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = StockGreen)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Agregar foto del producto", fontSize = 12.5.sp, color = StockNavy)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it },
                    label = { Text("Nombre del producto *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (similarProducts.isNotEmpty()) {
                    Text(
                        text = "⚠ Posible duplicado: «${similarProducts.first().name}»",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StockAmber,
                    )
                }

                if (isPremium && suggestedCategory != null) {
                    Text(
                        text = "✨ Categoría sugerida por IA: $suggestedCategory",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StockGreen,
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU / Código de Barras") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (!isPremium) {
                                onRequestPremiumScanner()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, StockNavy.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Escanear", tint = StockNavy)
                            if (!isPremium) {
                                Image(
                                    painter = painterResource(id = CoreUiR.drawable.candado),
                                    contentDescription = "Premium",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.TopEnd),
                                )
                            }
                        }
                    }
                }

                // Categoría con catálogo + creación directa
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Categoría") },
                        trailingIcon = {
                            TextButton(onClick = { showCategoryMenu = true }) {
                                Text("Elegir", fontSize = 12.sp)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false },
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    showCategoryMenu = false
                                },
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costPriceText,
                        onValueChange = { costPriceText = it },
                        label = { Text("Costo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = salePriceText,
                        onValueChange = { salePriceText = it },
                        label = { Text("Precio Venta *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Stock Actual") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = minStockText,
                        onValueChange = { minStockText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Stock Mínimo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Unidad de medida desplegable
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Unidad de Medida") },
                        trailingIcon = {
                            TextButton(onClick = { showUnitMenu = true }) {
                                Text("Cambiar", fontSize = 12.sp)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = showUnitMenu,
                        onDismissRequest = { showUnitMenu = false },
                    ) {
                        UnitOptions.forEach { u ->
                            DropdownMenuItem(
                                text = { Text(u) },
                                onClick = {
                                    unit = u
                                    showUnitMenu = false
                                },
                            )
                        }
                    }
                }

                if (initialProduct != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CresciTactileButton(
                            text = if (initialProduct.isArchived) "Restaurar" else "Archivar",
                            onClick = { onToggleArchive(initialProduct) },
                            surfaceGradient = CresciTactileDefaults.NavyGradient,
                            extrusionColor = CresciTactileDefaults.NavyExtrusion,
                            faceHeight = 46.dp,
                            extrusionDepth = 4.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (initialProduct.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (initialProduct.isArchived) "Restaurar" else "Archivar",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        CresciTactileButton(
                            text = "Eliminar",
                            onClick = { showDeleteConfirmDialog = true },
                            surfaceGradient = listOf(Color(0xFFEF5350), Color(0xFFE53935)),
                            extrusionColor = Color(0xFFB71C1C),
                            faceHeight = 46.dp,
                            extrusionDepth = 4.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Eliminar",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                CresciTactileButton(
                    text = if (initialProduct == null) "Crear Producto" else "Guardar Cambios",
                    onClick = performSave,
                    enabled = name.trim().isNotEmpty(),
                    surfaceGradient = listOf(Color(0xFF38C158), Color(0xFF2CA547)),
                    extrusionColor = Color(0xFF1E7E34),
                    faceHeight = 52.dp,
                    extrusionDepth = 5.dp,
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showDeleteConfirmDialog && initialProduct != null) {
        ProductDeleteConfirmDialog(
            productName = initialProduct.name,
            onDismiss = { showDeleteConfirmDialog = false },
            onConfirmDelete = {
                showDeleteConfirmDialog = false
                onDeleteConfirmed(initialProduct)
            },
        )
    }

    val activeCoverPath = imagePaths.firstOrNull() ?: initialProduct?.coverImagePath
    if (showCropDialog && activeCoverPath != null) {
        ProductImageCropDialog(
            imagePath = activeCoverPath,
            productName = name.ifBlank { initialProduct?.name ?: "Producto" },
            onDismiss = { showCropDialog = false },
            onCroppedSaved = { croppedPath ->
                val updated = listOf(croppedPath) + imagePaths.drop(1)
                imagePaths = updated
                showCropDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDeleteConfirmDialog(
    productName: String,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    var isDeletingAnim by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }
    val deleteProgress = remember { Animatable(0f) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !isDeletingAnim },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(isDeletingAnim) {
        if (isDeletingAnim) {
            deleteProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
            )
            try {
                sheetState.hide()
            } finally {
                onConfirmDelete()
            }
        }
    }

    val dismissSmoothly: () -> Unit = {
        if (!isDeletingAnim && !isClosing) {
            isClosing = true
            scope.launch {
                try {
                    sheetState.hide()
                } finally {
                    onDismiss()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isDeletingAnim && !isClosing) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.36f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .background(
                            color = StockNavy.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedTrashCanIcon(
                progress = deleteProgress.value,
                modifier = Modifier.size(54.dp),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isDeletingAnim) "Eliminando..." else "¿Eliminar producto?",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = StockNavy,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, StockNavy.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = productName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = StockNavy,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Se quitará permanentemente de tu inventario y no podrás recuperarlo.",
                fontSize = 13.5.sp,
                color = StockNavy.copy(alpha = 0.68f),
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CresciTactileButton(
                    text = "Cancelar",
                    onClick = dismissSmoothly,
                    enabled = !isDeletingAnim && !isClosing,
                    surfaceGradient = CresciTactileDefaults.NeutralGradient,
                    extrusionColor = CresciTactileDefaults.NeutralExtrusion,
                    textColor = CresciTactileDefaults.NeutralText,
                    faceHeight = 48.dp,
                    extrusionDepth = 4.dp,
                    cornerRadius = 15.dp,
                    modifier = Modifier.weight(1f),
                )

                CresciTactileButton(
                    text = if (isDeletingAnim) "Eliminando" else "Sí, eliminar",
                    onClick = { isDeletingAnim = true },
                    enabled = !isDeletingAnim && !isClosing,
                    surfaceGradient = CresciTactileDefaults.RedGradient,
                    extrusionColor = CresciTactileDefaults.RedExtrusion,
                    textColor = Color.White,
                    faceHeight = 48.dp,
                    extrusionDepth = 4.dp,
                    cornerRadius = 15.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AnimatedTrashCanIcon(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    // 0..0.25: tapa se abre | 0.15..0.72: partículas caen dentro | 0.72..1.0: tapa cierra con rebote
    val lidAngle = when {
        progress <= 0f -> 0f
        progress < 0.25f -> -36f * (progress / 0.25f)
        progress < 0.72f -> -36f
        progress < 0.90f -> -36f * (1f - (progress - 0.72f) / 0.18f)
        else -> 0f
    }
    val binBounceScaleY = when {
        progress in 0.78f..0.90f -> 1f - 0.10f * kotlin.math.sin(((progress - 0.78f) / 0.12f) * Math.PI).toFloat()
        else -> 1f
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            scaleY = binBounceScaleY
            scaleX = if (binBounceScaleY < 1f) 1f + (1f - binBounceScaleY) * 0.5f else 1f
        }
    ) {
        val w = size.width
        val h = size.height
        val binColor = StockRed

        // Partículas de basura cayendo al bote mientras la tapa está abierta
        if (progress in 0.12f..0.74f) {
            val particleColors = listOf(Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFF0B3D63))
            for (i in 0..2) {
                val localT = ((progress - 0.12f - i * 0.08f) / 0.45f).coerceIn(0f, 1f)
                if (localT > 0f && localT < 1f) {
                    val startX = w * (0.34f + i * 0.16f)
                    val endX = w * 0.5f
                    val x = startX + (endX - startX) * localT
                    val y = h * (0.04f + 0.46f * localT * localT)
                    val radius = (w * 0.07f) * (1f - localT * 0.45f)
                    drawCircle(
                        color = particleColors[i].copy(alpha = 1f - localT * 0.35f),
                        radius = radius,
                        center = Offset(x, y),
                    )
                }
            }
        }

        // Cuerpo del basurero
        val bodyLeft = w * 0.24f
        val bodyTop = h * 0.34f
        val bodyW = w * 0.52f
        val bodyH = h * 0.54f
        drawRoundRect(
            color = binColor,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )

        // Líneas verticales interiores del basurero
        val lineColor = Color.White.copy(alpha = 0.85f)
        val strokeW = w * 0.055f
        for (xFrac in listOf(0.39f, 0.50f, 0.61f)) {
            drawLine(
                color = lineColor,
                start = Offset(w * xFrac, bodyTop + bodyH * 0.20f),
                end = Offset(w * xFrac, bodyTop + bodyH * 0.80f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }

        // Tapa con bisagra a la izquierda
        val hingePivot = Offset(w * 0.18f, h * 0.28f)
        rotate(degrees = lidAngle, pivot = hingePivot) {
            // Barra principal de la tapa
            drawRoundRect(
                color = binColor,
                topLeft = Offset(w * 0.17f, h * 0.23f),
                size = Size(w * 0.66f, h * 0.085f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            )
            // Asa superior de la tapa
            drawRoundRect(
                color = binColor,
                topLeft = Offset(w * 0.39f, h * 0.14f),
                size = Size(w * 0.22f, h * 0.09f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            )
        }
    }
}
