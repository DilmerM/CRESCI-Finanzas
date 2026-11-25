package com.cresci.finanzas.ui.caja

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.media.ProductImageStorage
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** Estado de UI de la pantalla de ingreso al inventario */
data class IngresoInventarioUiState(
    val stagedImagePaths: List<String> = emptyList(), // rutas WebP temporales (staging)
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val errorMessage: String? = null,
)

class IngresoInventarioViewModel(
    private val productRepository: ProductRepository,
    private val productImageStorage: ProductImageStorage,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IngresoInventarioUiState())
    val uiState: StateFlow<IngresoInventarioUiState> = _uiState.asStateFlow()

    /**
     * Optimiza la imagen seleccionada (URI galería/cámara) a WebP en staging y la agrega al listado.
     * Máximo 3 imágenes por producto ([InventoryProduct.MAX_IMAGES]).
     */
    fun addImage(context: Context, uri: Uri) {
        if (_uiState.value.stagedImagePaths.size >= InventoryProduct.MAX_IMAGES) return
        viewModelScope.launch {
            productImageStorage.optimizeUriToStagingWebP(uri)
                .onSuccess { stagedPath ->
                    _uiState.update { it.copy(stagedImagePaths = it.stagedImagePaths + stagedPath) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = "Error procesando imagen: ${e.message}") }
                }
        }
    }

    /** Elimina la imagen en la posición [index] del listado de staged. */
    fun removeImage(index: Int) {
        val current = _uiState.value.stagedImagePaths
        if (index !in current.indices) return
        val pathToDelete = current[index]
        viewModelScope.launch {
            productImageStorage.deleteLocalFile(pathToDelete)
        }
        _uiState.update { it.copy(stagedImagePaths = current.toMutableList().also { l -> l.removeAt(index) }) }
    }

    /** Mueve la imagen de [fromIndex] a [toIndex] para reordenar. */
    fun reorderImages(fromIndex: Int, toIndex: Int) {
        val list = _uiState.value.stagedImagePaths.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _uiState.update { it.copy(stagedImagePaths = list) }
    }

    /**
     * Guarda el producto en Room:
     * 1. Llama a [ProductImageStorage.commitProductImages] para mover los WebP de staging a permanente.
     * 2. Persiste en Room mediante [ProductRepository.saveProduct].
     */
    fun saveProduct(
        nombre: String,
        cantidad: String,
        unidad: String,
        precio: String,
        stockMin: String,
        proveedor: String,
    ) {
        val cantidadInt = cantidad.toIntOrNull() ?: return
        val precioDouble = precio.toDoubleOrNull() ?: return
        val priceMinor = (precioDouble * 100).toLong()

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                val productId = UUID.randomUUID().toString()
                // Commit staged WebP images to permanent local storage
                // TODO(Negocio-Suscripcion): Pasar hasSubscription=true cuando el plan de nube esté listo
                val committedPaths = productImageStorage.commitProductImages(
                    productId = productId,
                    orderedPaths = _uiState.value.stagedImagePaths,
                    hasSubscription = false,
                )
                val product = InventoryProduct(
                    id = productId,
                    businessId = "demo-business",
                    name = nombre.trim(),
                    stock = cantidadInt,
                    minStock = stockMin.toIntOrNull() ?: 0,
                    unitPrice = Money(priceMinor),
                    unit = unidad,
                    supplier = proveedor.trim().ifBlank { null },
                    imagePaths = committedPaths,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
                productRepository.saveProduct(product)
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, saveSuccess = true, stagedImagePaths = emptyList()) }
            }.onFailure { e ->
                _uiState.update { it.copy(isSaving = false, errorMessage = "Error guardando: ${e.message}") }
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    /**
     * Reinicia el estado al entrar a la pantalla.
     * Necesario porque el ViewModel es un singleton de Koin y conserva
     * [IngresoInventarioUiState.saveSuccess] = true de la sesión anterior.
     */
    fun resetState() = _uiState.update {
        IngresoInventarioUiState()
    }
}
