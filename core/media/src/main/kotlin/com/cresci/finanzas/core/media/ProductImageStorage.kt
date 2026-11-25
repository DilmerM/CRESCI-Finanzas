package com.cresci.finanzas.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.ProductStorageMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Optimiza (redimensiona + corrige orientación EXIF + convierte a WebP) y almacena localmente
 * las imágenes de productos del inventario.
 *
 * REGLA DE NEGOCIO (Plan Normal vs. Suscripción):
 * - Plan Normal (básico): Por optimización y ahorro de espacio en el dispositivo, TODAS las
 *   imágenes deben convertirse a WebP antes de guardarse localmente en el teléfono.
 * - Plan con Suscripción (futura fase): Podrá optar entre guardar únicamente en el teléfono
 *   ([ProductStorageMode.LOCAL_ONLY]) o respaldar/subir a la nube ([ProductStorageMode.CLOUD_SYNC]).
 * - En la etapa actual toda persistencia opera en almacenamiento local del teléfono.
 *
 * TODO(Negocio-Suscripcion): Cuando se implemente el módulo Cloud para suscriptores:
 *  1. Evaluar si el usuario con suscripción activa habilitó almacenamiento en la nube.
 *  2. En caso afirmativo, retornar [ProductStorageMode.CLOUD_SYNC] en [resolveStorageMode],
 *     subir los archivos WebP a almacenamiento remoto (R2 / MinIO vía `AttachmentEntity`)
 *     y conservar copia local optimizada como caché.
 */
class ProductImageStorage(context: Context) {

    private val appContext = context.applicationContext
    private val stagingDir: File get() = File(appContext.cacheDir, STAGING_DIR_NAME).apply { mkdirs() }
    private val permanentDir: File get() = File(appContext.filesDir, PERMANENT_DIR_NAME).apply { mkdirs() }

    /**
     * Determina el modo de almacenamiento aplicable al producto.
     * De momento siempre devuelve [ProductStorageMode.LOCAL_ONLY]; cuando exista nube para
     * suscriptores, aquí se evaluará `hasSubscription && userCloudPreferenceEnabled`.
     */
    fun resolveStorageMode(
        hasSubscription: Boolean,
        preferCloudWhenSubscribed: Boolean = false,
    ): ProductStorageMode {
        // TODO(Negocio-Suscripcion): Habilitar ProductStorageMode.CLOUD_SYNC cuando el backend/nube esté listo.
        if (hasSubscription && preferCloudWhenSubscribed) {
            return ProductStorageMode.LOCAL_ONLY
        }
        return ProductStorageMode.LOCAL_ONLY
    }

    /**
     * Decodifica una imagen seleccionada desde galería/cámara, la redimensiona a un máximo de
     * [MAX_IMAGE_DIMENSION_PX], corrige su orientación EXIF y la guarda optimizada en formato
     * WebP en el directorio temporal de la app antes de su guardado final.
     */
    suspend fun optimizeUriToStagingWebP(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            // Paso 1: solo leer dimensiones. decodeStream con inJustDecodeBounds=true SIEMPRE
            // retorna null (por diseño de Android) — solo rellena outWidth/outHeight en bounds.
            // Separamos la apertura del stream de su valor de retorno para no caer en falso error.
            val boundsStream = resolver.openInputStream(uri)
                ?: error("No se pudo abrir el URI de la imagen")
            boundsStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0) error("No se pudo leer la imagen seleccionada")

            val exifRotation = readExifRotationDegrees(uri)
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION_PX)

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampledBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Error decodificando imagen")

            val normalizedBitmap = normalizeBitmap(sampledBitmap, exifRotation)
            try {
                val outFile = File(stagingDir, "stage_${UUID.randomUUID()}.webp")
                FileOutputStream(outFile).use { fos ->
                    val format = webpFormat()
                    val ok = normalizedBitmap.compress(format, WEBP_QUALITY, fos)
                    check(ok) { "Falló la compresión a WebP" }
                }
                outFile.absolutePath
            } finally {
                normalizedBitmap.recycle()
            }
        }
    }

    /**
     * Consolida en almacenamiento local permanente las imágenes WebP ya ordenadas (máximo 3,
     * índice 0 = portada).
     *
     * @return Lista ordenada de rutas permanentes en almacenamiento interno.
     */
    suspend fun commitProductImages(
        productId: String,
        orderedPaths: List<String>,
        hasSubscription: Boolean,
    ): List<String> = withContext(Dispatchers.IO) {
        val storageMode = resolveStorageMode(hasSubscription = hasSubscription)
        val productFolder = File(permanentDir, productId).apply { mkdirs() }
        val resultPaths = mutableListOf<String>()

        orderedPaths
            .take(InventoryProduct.MAX_IMAGES)
            .forEachIndexed { index, sourcePath ->
                val srcFile = File(sourcePath)
                if (!srcFile.exists()) return@forEachIndexed

                val slotName = if (index == 0) "00_cover.webp" else String.format("%02d.webp", index)
                val destFile = File(productFolder, slotName)
                if (srcFile.absolutePath != destFile.absolutePath) {
                    srcFile.copyTo(destFile, overwrite = true)
                    if (srcFile.parentFile?.name == STAGING_DIR_NAME) {
                        srcFile.delete()
                    }
                }
                resultPaths.add(destFile.absolutePath)
            }

        // TODO(Negocio-Suscripcion): Si storageMode == ProductStorageMode.CLOUD_SYNC,
        //  registrar aquí las entradas en Outbox/AttachmentEntity para subirlas a la nube.
        @Suppress("UNUSED_VARIABLE")
        val unusedMode = storageMode

        resultPaths
    }

    /** Elimina un archivo WebP temporal o huérfano del almacenamiento local. */
    suspend fun deleteLocalFile(path: String) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    private fun readExifRotationDegrees(uri: Uri): Int = runCatching {
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    }.getOrDefault(0)

    private fun normalizeBitmap(source: Bitmap, rotationDegrees: Int): Bitmap {
        var current = source
        val maxSide = maxOf(current.width, current.height)
        if (maxSide > MAX_IMAGE_DIMENSION_PX) {
            val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxSide.toFloat()
            val targetW = (current.width * scale).toInt().coerceAtLeast(1)
            val targetH = (current.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(current, targetW, targetH, true)
            if (scaled !== current) {
                current.recycle()
                current = scaled
            }
        }

        if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            val rotated = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
            if (rotated !== current) {
                current.recycle()
                current = rotated
            }
        }
        return current
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        if (largest > maxDim) {
            var half = largest / 2
            while (half / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    @Suppress("DEPRECATION")
    private fun webpFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }

    companion object {
        private const val STAGING_DIR_NAME = "staged_product_images"
        private const val PERMANENT_DIR_NAME = "product_images"
        private const val MAX_IMAGE_DIMENSION_PX = 1080
        private const val WEBP_QUALITY = 78
    }
}
