package com.cresci.finanzas.core.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private object ProductImageBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(64)

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }
}

/**
 * Carga y renderiza de forma asíncrona una imagen WebP local del producto con caché LRU en memoria
 * y submuestreo para mantener desplazamiento suave a 60/120 fps.
 */
@Composable
fun LocalProductImage(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetSizePx: Int = 256,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {},
) {
    val cacheKey = "$path@$targetSizePx"
    val cachedBitmap = ProductImageBitmapCache.get(cacheKey)

    val bitmap by produceState<ImageBitmap?>(initialValue = cachedBitmap, key1 = cacheKey) {
        val fromCache = ProductImageBitmapCache.get(cacheKey)
        if (fromCache != null) {
            value = fromCache
            return@produceState
        }
        value = null
        value = withContext(Dispatchers.IO) {
            decodeSampledLocalBitmap(path, targetSizePx)?.also { decoded ->
                ProductImageBitmapCache.put(cacheKey, decoded)
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            fallback()
        }
    }
}

private fun decodeSampledLocalBitmap(path: String, targetSizePx: Int): ImageBitmap? {
    val file = File(path)
    if (!file.exists()) return null

    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)

        var sampleSize = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxSide > targetSizePx) {
            var half = maxSide / 2
            while (half / sampleSize >= targetSizePx) {
                sampleSize *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize.coerceAtLeast(1) }
        BitmapFactory.decodeFile(path, decodeOpts)?.asImageBitmap()
    }.getOrNull()
}
