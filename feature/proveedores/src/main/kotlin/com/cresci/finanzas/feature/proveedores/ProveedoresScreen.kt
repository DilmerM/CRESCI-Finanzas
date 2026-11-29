package com.cresci.finanzas.feature.proveedores

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.model.Supplier
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.core.ui.MoneyText
import org.koin.androidx.compose.koinViewModel

private val ProvNavy = Color(0xFF0B3D63)
private val ProvGreen = Color(0xFF2CA547)
private val ProvAmber = Color(0xFFD97706)
private val ProvRed = Color(0xFFE53935)
private val ProvCardBorder = Color(0xFFE2E8F0)

@Composable
fun ProveedoresScreen(
    viewModel: ProveedoresViewModel = koinViewModel(),
    onNavigateUp: (() -> Unit)? = null,
    bottomContentPadding: Dp = 0.dp,
) {
    val uiState by viewModel.uiState.collectAsState()
    var showFormSheet by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var prefillName by remember { mutableStateOf("") }
    var supplierToDelete by remember { mutableStateOf<Supplier?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F8FA)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Cabecera CRESCI consistente con Reportes, Caja e Inventario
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
                                    tint = ProvNavy,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(14.dp))
                        }
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = "Red de abastecimiento",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProvNavy.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Proveedores",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = ProvNavy,
                                letterSpacing = (-0.5).sp,
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Contactos, pedidos e inversión",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ProvGreen,
                                maxLines = 1,
                            )
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.proveedores),
                        contentDescription = "Proveedores",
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
                    CircularProgressIndicator(color = ProvGreen)
                }
            } else {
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
                        SupplierSummaryCard(uiState = uiState)
                    }

                    item(key = "search_and_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = viewModel::onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = "Buscar proveedor, contacto o categoría...",
                                        fontSize = 13.5.sp,
                                        color = ProvNavy.copy(alpha = 0.45f),
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = ProvNavy.copy(alpha = 0.55f),
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Limpiar búsqueda",
                                                tint = ProvNavy.copy(alpha = 0.55f),
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ProvGreen,
                                    unfocusedBorderColor = ProvCardBorder,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    cursorColor = ProvGreen,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SupplierFilter.entries.forEach { filter ->
                                    val selected = uiState.selectedFilter == filter
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) ProvNavy else Color.White,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) ProvNavy else ProvCardBorder,
                                        ),
                                        modifier = Modifier.clickable { viewModel.onFilterChange(filter) },
                                    ) {
                                        Text(
                                            text = filter.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else ProvNavy,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.unregisteredInventorySuppliers.isNotEmpty()) {
                        item(key = "detected_inventory_suppliers") {
                            DetectedInventorySuppliersCard(
                                names = uiState.unregisteredInventorySuppliers,
                                onRegisterClick = { name ->
                                    editingSupplier = null
                                    prefillName = name
                                    showFormSheet = true
                                },
                            )
                        }
                    }

                    if (uiState.suppliers.isEmpty()) {
                        item(key = "empty_state") {
                            SupplierEmptyCard(
                                hasAnySuppliers = uiState.totalSuppliers > 0,
                                onAddClick = {
                                    editingSupplier = null
                                    prefillName = ""
                                    showFormSheet = true
                                },
                            )
                        }
                    } else {
                        items(
                            items = uiState.suppliers,
                            key = { it.supplier.id },
                        ) { item ->
                            SupplierCard(
                                item = item,
                                onEdit = {
                                    editingSupplier = item.supplier
                                    prefillName = ""
                                    showFormSheet = true
                                },
                                onMarkOrderPaid = {
                                    viewModel.markOrderPaid(item.supplier)
                                },
                                onDelete = {
                                    supplierToDelete = item.supplier
                                },
                            )
                        }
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
                            Color(0xFFF6F8FA).copy(alpha = 0f),
                            Color(0xFFF6F8FA).copy(alpha = 0.92f),
                            Color(0xFFF6F8FA),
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
                text = "Nuevo Proveedor",
                onClick = {
                    editingSupplier = null
                    prefillName = ""
                    showFormSheet = true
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
                            text = "Nuevo Proveedor",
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

    if (showFormSheet) {
        SupplierFormBottomSheet(
            initialSupplier = editingSupplier,
            prefillName = prefillName,
            onDismiss = {
                showFormSheet = false
                editingSupplier = null
                prefillName = ""
            },
            onConfirm = { name, contactName, phone, category, notes, pendingMinor, pendingNote ->
                viewModel.saveSupplier(
                    existingId = editingSupplier?.id,
                    existingCreatedAt = editingSupplier?.createdAtEpochMs,
                    name = name,
                    contactName = contactName,
                    phone = phone,
                    category = category,
                    notes = notes,
                    pendingOrderAmountMinor = pendingMinor,
                    pendingOrderNote = pendingNote,
                )
                showFormSheet = false
                editingSupplier = null
                prefillName = ""
            },
        )
    }

    supplierToDelete?.let { target ->
        com.cresci.finanzas.core.ui.ConfirmDialog(
            title = "Eliminar proveedor",
            message = "¿Deseas eliminar a \"${target.name}\" de tu directorio de proveedores?",
            confirmLabel = "Eliminar",
            dismissLabel = "Cancelar",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteSupplier(target.id)
                supplierToDelete = null
            },
            onDismiss = { supplierToDelete = null },
        )
    }
}

@Composable
private fun SupplierSummaryCard(uiState: ProveedoresUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ProvCardBorder),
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
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = ProvNavy,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Resumen de Proveedores",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProvNavy,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ProvGreen.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "${uiState.totalSuppliers} activos",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProvGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = ProvCardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SummaryMetricTile(
                    icon = Icons.Filled.Schedule,
                    iconTint = ProvAmber,
                    label = "Pedidos pendientes (${uiState.pendingOrdersCount})",
                    money = uiState.totalPendingAmount,
                    valueColor = if (uiState.totalPendingAmount.amountMinor > 0L) ProvAmber else ProvNavy,
                    modifier = Modifier.weight(1f),
                )
                SummaryMetricTile(
                    icon = Icons.Filled.ShoppingBag,
                    iconTint = ProvGreen,
                    label = "Compras en inventario",
                    money = uiState.totalSupplyInvestment,
                    valueColor = ProvNavy,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    money: Money,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, ProvCardBorder),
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ProvNavy.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MoneyText(
                money = money,
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = valueColor,
            )
        }
    }
}

@Composable
private fun DetectedInventorySuppliersCard(
    names: List<String>,
    onRegisterClick: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF7EE)),
        border = BorderStroke(1.dp, ProvGreen.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = ProvGreen,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Detectados en tu Inventario",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProvNavy,
                )
            }
            Text(
                text = "Toca un nombre para completar su ficha de contacto:",
                fontSize = 12.sp,
                color = ProvNavy.copy(alpha = 0.7f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                names.forEach { supplierName ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, ProvGreen.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { onRegisterClick(supplierName) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = ProvGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = supplierName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProvNavy,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplierCard(
    item: SupplierUiItem,
    onEdit: () -> Unit,
    onMarkOrderPaid: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val supplier = item.supplier
    val hasPendingOrder = supplier.pendingOrderAmountMinor > 0L || supplier.pendingOrderNote.isNotBlank()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ProvCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Fila superior: icono plano + nombre + categoría + editar/eliminar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = ProvNavy,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = supplier.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProvNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ProvNavy.copy(alpha = 0.08f),
                        ) {
                            Text(
                                text = supplier.category,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProvNavy,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Editar",
                            tint = ProvNavy.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar",
                            tint = ProvRed.copy(alpha = 0.75f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Datos de contacto
            if (supplier.contactName.isNotBlank() || supplier.phone.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (supplier.contactName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = ProvNavy.copy(alpha = 0.55f),
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = supplier.contactName,
                                fontSize = 12.5.sp,
                                color = ProvNavy.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (supplier.phone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = ProvGreen,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = supplier.phone,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ProvNavy,
                            )
                        }
                    }
                }
            }

            // Productos vinculados en Inventario
            if (item.linkedProductCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, ProvCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = ProvNavy.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp),
                            )
                            val previewNames = item.linkedProductNames.take(2).joinToString(", ")
                            val extra = if (item.linkedProductCount > 2) " +${item.linkedProductCount - 2}" else ""
                            Text(
                                text = "${item.linkedProductCount} prod.: $previewNames$extra",
                                fontSize = 12.sp,
                                color = ProvNavy.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (item.totalRestockCost.amountMinor > 0L) {
                            MoneyText(
                                money = item.totalRestockCost,
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ProvGreen,
                            )
                        }
                    }
                }
            }

            // Pedido pendiente
            if (hasPendingOrder) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF8EC),
                    border = BorderStroke(1.dp, ProvAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = ProvAmber,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Pedido pendiente",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ProvAmber,
                                )
                            }
                            if (supplier.pendingOrderNote.isNotBlank()) {
                                Text(
                                    text = supplier.pendingOrderNote,
                                    fontSize = 12.sp,
                                    color = ProvNavy.copy(alpha = 0.8f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (supplier.pendingOrderAmountMinor > 0L) {
                                MoneyText(
                                    money = Money(supplier.pendingOrderAmountMinor),
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = ProvNavy,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ProvGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ProvGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable(onClick = onMarkOrderPaid),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = ProvGreen,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Pagado",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ProvGreen,
                                )
                            }
                        }
                    }
                }
            }

            if (supplier.notes.isNotBlank()) {
                Text(
                    text = supplier.notes,
                    fontSize = 12.sp,
                    color = ProvNavy.copy(alpha = 0.65f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Acciones rápidas de contacto si hay teléfono
            if (supplier.phone.isNotBlank()) {
                val cleanPhone = supplier.phone.replace(Regex("[^0-9+]"), "")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ProvGreen.copy(alpha = 0.1f),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val waUrl = "https://wa.me/$cleanPhone"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)))
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = ProvGreen,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "WhatsApp",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProvGreen,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ProvNavy.copy(alpha = 0.08f),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")))
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                tint = ProvNavy,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Llamar",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProvNavy,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplierEmptyCard(
    hasAnySuppliers: Boolean,
    onAddClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ProvCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.LocalShipping,
                contentDescription = null,
                tint = ProvNavy.copy(alpha = 0.45f),
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = if (hasAnySuppliers) "Sin resultados" else "Sin proveedores registrados",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ProvNavy,
            )
            Text(
                text = if (hasAnySuppliers) {
                    "Prueba cambiando el filtro o los términos de búsqueda"
                } else {
                    "Guarda tus distribuidores, contactos de WhatsApp y pedidos pendientes por pagar"
                },
                fontSize = 13.sp,
                color = ProvNavy.copy(alpha = 0.65f),
            )
            if (!hasAnySuppliers) {
                Spacer(modifier = Modifier.height(6.dp))
                CresciTactileButton(
                    text = "Agregar Proveedor",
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
                                text = "Agregar Proveedor",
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
