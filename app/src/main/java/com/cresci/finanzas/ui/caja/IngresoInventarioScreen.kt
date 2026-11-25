package com.cresci.finanzas.ui.caja

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.ui.CresciSubScreenHeader
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.LocalProductImage
import com.cresci.finanzas.feature.caja.R as CajaR
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val CresciBrandGreen = Color(0xFF2CA547)
private val CresciBrandNavy  = Color(0xFF0B3D63)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IngresoInventarioScreen(
    onNavigateUp: () -> Unit = {},
    viewModel: IngresoInventarioViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()

    // ── Campos del formulario ──
    var nombre    by rememberSaveable { mutableStateOf("") }
    var cantidad  by rememberSaveable { mutableStateOf("") }
    var unidad    by rememberSaveable { mutableStateOf("pza") }
    var precio    by rememberSaveable { mutableStateOf("") }
    var proveedor by rememberSaveable { mutableStateOf("") }
    var stockMin  by rememberSaveable { mutableStateOf("") }

    var unidadMenuExpanded by remember { mutableStateOf(false) }
    val unidades = listOf("pza", "kg", "litro", "bolsa", "caja", "cono", "botella", "tetra", "paquete", "metro")

    // Error states
    var nombreError   by remember { mutableStateOf(false) }
    var cantidadError by remember { mutableStateOf(false) }
    var precioError   by remember { mutableStateOf(false) }

    // Image preview (long-press)
    var previewImageIndex by remember { mutableIntStateOf(-1) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled silently; user can retry */ }

    // Gallery picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.addImage(context, it) }
    }

    // Limpia el estado del ViewModel al entrar a la pantalla, para que saveSuccess=true
    // de una sesión anterior no dispare onNavigateUp() inmediatamente.
    LaunchedEffect(Unit) {
        viewModel.resetState()
    }

    // Handle save success: muestra overlay 1.2 s, navega atrás y limpia el flag.
    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            delay(1200)
            viewModel.resetState()   // limpia saveSuccess ANTES de navegar
            onNavigateUp()
        }
    }

    // Handle error messages
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        containerColor = Color(0xFFF8FAFC),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CresciSubScreenHeader(
                title = "Ingreso al Inventario",
                subtitle = "Registra un nuevo producto",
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
                            painter = painterResource(id = CajaR.drawable.inventario),
                            contentDescription = "Ingreso al Inventario",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(52.dp),
                        )
                    }
                },
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ── Sección de imágenes ──
                ImagePickerSection(
                    stagedPaths = uiState.stagedImagePaths,
                    onAddImage = {
                        // Request permission then open gallery
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES)
                        } else {
                            permissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        galleryLauncher.launch("image/*")
                    },
                    onRemoveImage = { index -> viewModel.removeImage(index) },
                    onLongPressImage = { index -> previewImageIndex = index },
                )

                // ── Card del formulario ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Datos del producto",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = CresciBrandNavy
                        )

                        // ── Nombre del producto ──
                        FormTextField(
                            value = nombre,
                            onValueChange = { nombre = it; nombreError = false },
                            label = "Nombre del producto *",
                            placeholder = "Ej: Coca Cola 600ml",
                            isError = nombreError,
                            errorMessage = "El nombre es obligatorio",
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                        )

                        // ── Cantidad inicial ──
                        FormTextField(
                            value = cantidad,
                            onValueChange = { cantidad = it; cantidadError = false },
                            label = "Cantidad inicial *",
                            placeholder = "Ej: 24",
                            isError = cantidadError,
                            errorMessage = "Ingresa una cantidad válida",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        // ── Unidad ──
                        Box {
                            OutlinedTextField(
                                value = unidad,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unidad de medida", fontSize = 12.sp) },
                                trailingIcon = {
                                    IconButton(onClick = { unidadMenuExpanded = true }) {
                                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CresciBrandGreen,
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = unidadMenuExpanded,
                                onDismissRequest = { unidadMenuExpanded = false }
                            ) {
                                unidades.forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text(u) },
                                        onClick = { unidad = u; unidadMenuExpanded = false }
                                    )
                                }
                            }
                        }

                        // ── Precio de costo ──
                        FormTextField(
                            value = precio,
                            onValueChange = { precio = it; precioError = false },
                            label = "Precio de costo *",
                            placeholder = "0.00",
                            isError = precioError,
                            errorMessage = "El precio es obligatorio",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            leadingText = activeCurrency.symbol
                        )

                        // ── Stock mínimo ──
                        FormTextField(
                            value = stockMin,
                            onValueChange = { stockMin = it },
                            label = "Stock mínimo (alerta)",
                            placeholder = "Ej: 5",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        // ── Proveedor (opcional) ──
                        FormTextField(
                            value = proveedor,
                            onValueChange = { proveedor = it },
                            label = "Proveedor (opcional)",
                            placeholder = "Nombre del proveedor",
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // ── Botón principal táctil 3D ──
                CresciTactileButton(
                    text = if (uiState.isSaving) "Guardando…" else "Registrar en Inventario",
                    onClick = {
                        nombreError   = nombre.isBlank()
                        cantidadError = cantidad.isBlank() || cantidad.toIntOrNull() == null
                        precioError   = precio.isBlank() || precio.toDoubleOrNull() == null
                        if (!nombreError && !cantidadError && !precioError && !uiState.isSaving) {
                            viewModel.saveProduct(nombre, cantidad, unidad, precio, stockMin, proveedor)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(24.dp))
            }

            // ── Éxito overlay ──
            AnimatedVisibility(
                visible = uiState.saveSuccess,
                enter = fadeIn() + slideInVertically { it / 2 },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = CresciBrandGreen,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "¡Producto registrado!",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                }
            }

            // ── Previsualización full-screen al hacer long press ──
            if (previewImageIndex >= 0 && previewImageIndex < uiState.stagedImagePaths.size) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { previewImageIndex = -1 },
                                onPress = {
                                    tryAwaitRelease()
                                    previewImageIndex = -1
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LocalProductImage(
                        path = uiState.stagedImagePaths[previewImageIndex],
                        contentDescription = "Vista previa",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        targetSizePx = 1080,
                        contentScale = ContentScale.Fit,
                    )
                    // Label index
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 32.dp)
                            .background(Color.Black.copy(0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        val label = when (previewImageIndex) {
                            0 -> "Portada"
                            1 -> "Imagen 2"
                            else -> "Imagen 3"
                        }
                        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Toca para cerrar",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ImagePickerSection(
    stagedPaths: List<String>,
    onAddImage: () -> Unit,
    onRemoveImage: (Int) -> Unit,
    onLongPressImage: (Int) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Image, contentDescription = null, tint = CresciBrandNavy, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Fotos del producto",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = CresciBrandNavy
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${stagedPaths.size}/${InventoryProduct.MAX_IMAGES}",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Mantén presionada una imagen para previsualizarla",
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                itemsIndexed(stagedPaths) { index, path ->
                    ImageSlot(
                        path = path,
                        label = when (index) { 0 -> "Portada"; 1 -> "2ª"; else -> "3ª" },
                        onRemove = { onRemoveImage(index) },
                        onLongPress = { onLongPressImage(index) }
                    )
                }
                if (stagedPaths.size < InventoryProduct.MAX_IMAGES) {
                    item {
                        AddImageSlot(onClick = onAddImage)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageSlot(
    path: String,
    label: String,
    onRemove: () -> Unit,
    onLongPress: () -> Unit,
) {
    Box(
        modifier = Modifier.size(90.dp)
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF1F5F9))
                .pointerInput(path) {
                    detectTapGestures(onLongPress = { onLongPress() })
                }
        ) {
            LocalProductImage(
                path = path,
                contentDescription = label,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)),
                targetSizePx = 256,
                contentScale = ContentScale.Crop,
                fallback = {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(32.dp))
                }
            )
        }
        // Label badge
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .background(Color.Black.copy(0.5f), RoundedCornerShape(50))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
        // Delete button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(20.dp)
                .background(Color(0xFFE53935), CircleShape)
                .pointerInput(Unit) { detectTapGestures(onTap = { onRemove() }) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Eliminar imagen", tint = Color.White, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun AddImageSlot(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(90.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FAFC))
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Add, contentDescription = "Agregar foto", tint = CresciBrandGreen, modifier = Modifier.size(28.dp))
            Text("Agregar", fontSize = 10.sp, color = CresciBrandGreen, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    errorMessage: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingText: String? = null,
) {
    val navyColor  = Color(0xFF0B3D63)
    val greenColor = Color(0xFF2CA547)

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isError) Color(0xFFE53935) else navyColor,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color(0xFFCBD5E1)) },
            isError = isError,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = keyboardOptions,
            leadingIcon = if (leadingText != null) {
                { Text(leadingText, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold) }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = greenColor,
                unfocusedBorderColor = Color(0xFFE2E8F0),
                errorBorderColor = Color(0xFFE53935)
            ),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        if (isError && errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                fontSize = 11.sp,
                color = Color(0xFFE53935),
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
    }
}
