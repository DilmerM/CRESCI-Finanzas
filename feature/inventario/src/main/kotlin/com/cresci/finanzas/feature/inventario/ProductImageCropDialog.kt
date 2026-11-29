package com.cresci.finanzas.feature.inventario

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

private val CropNavy = Color(0xFF0B3D63)
private val CropGreen = Color(0xFF2CA547)

/**
 * Visor en grande y editor de recorte 1:1 para imágenes de productos (100% local, guarda en WebP máx 800x800).
 */
@Composable
fun ProductImageCropDialog(
    imagePath: String,
    productName: String,
    onDismiss: () -> Unit,
    onCroppedSaved: (String) -> Unit,
) {
    val context = LocalContext.current
    val bitmap = remember(imagePath) {
        runCatching { BitmapFactory.decodeFile(imagePath) }.getOrNull()
    }

    var isCropMode by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(20.dp)),
            color = Color(0xFF0F172A),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isCropMode) "Recortar imagen (1:1)" else productName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (bitmap == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No se pudo cargar la imagen", color = Color.White.copy(alpha = 0.7f))
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                            .onSizeChanged { boxSize = it }
                            .then(
                                if (isCropMode) {
                                    Modifier.pointerInput(Unit) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                                            scale = newScale
                                            val maxOffset = (boxSize.width * (newScale - 1f)) / 2f + boxSize.width * 0.25f
                                            offset = Offset(
                                                x = (offset.x + pan.x).coerceIn(-maxOffset, maxOffset),
                                                y = (offset.y + pan.y).coerceIn(-maxOffset, maxOffset),
                                            )
                                        }
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = productName,
                            contentScale = if (isCropMode) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (isCropMode) {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offset.x
                                        translationY = offset.y
                                    }
                                },
                        )

                        if (isCropMode) {
                            // Guías visuales de recorte (regla de tercios)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val lineColor = Color.White.copy(alpha = 0.45f)
                                drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), 1.5f)
                                drawLine(lineColor, Offset(2 * w / 3f, 0f), Offset(2 * w / 3f, h), 1.5f)
                                drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), 1.5f)
                                drawLine(lineColor, Offset(0f, 2 * h / 3f), Offset(w, 2 * h / 3f), 1.5f)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(2.dp, CropGreen, RoundedCornerShape(14.dp)),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isCropMode) {
                        Text(
                            text = "Pellizca para hacer zoom y arrastra para encuadrar",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Centrar", fontSize = 12.sp)
                            }
                            CresciTactileButton(
                                text = "Guardar recorte",
                                onClick = {
                                    val savedPath = saveCroppedSquareWebp(
                                        context = context,
                                        source = bitmap,
                                        boxSize = boxSize,
                                        scale = scale,
                                        offset = offset,
                                    )
                                    if (savedPath != null) {
                                        onCroppedSaved(savedPath)
                                    }
                                },
                                surfaceGradient = CresciTactileDefaults.GreenGradient,
                                extrusionColor = CresciTactileDefaults.GreenExtrusion,
                                faceHeight = 42.dp,
                                extrusionDepth = 3.5.dp,
                                cornerRadius = 12.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        "Guardar recorte",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    } else {
                        CresciTactileButton(
                            text = "Recortar y ajustar imagen",
                            onClick = { isCropMode = true },
                            surfaceGradient = CresciTactileDefaults.GreenGradient,
                            extrusionColor = CresciTactileDefaults.GreenExtrusion,
                            faceHeight = 46.dp,
                            extrusionDepth = 4.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    Icons.Default.Crop,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    "Recortar y ajustar imagen",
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
}

private fun saveCroppedSquareWebp(
    context: Context,
    source: Bitmap,
    boxSize: IntSize,
    scale: Float,
    offset: Offset,
): String? {
    return runCatching {
        val bw = source.width.toFloat()
        val bh = source.height.toFloat()
        val viewW = boxSize.width.coerceAtLeast(1).toFloat()
        val baseScale = maxOf(viewW / bw, viewW / bh)
        val totalScale = baseScale * scale

        val cropSizeInBitmap = (viewW / totalScale).coerceAtMost(min(bw, bh))
        val centerX = (bw / 2f) - (offset.x / totalScale)
        val centerY = (bh / 2f) - (offset.y / totalScale)

        val left = (centerX - cropSizeInBitmap / 2f).roundToInt().coerceIn(0, (source.width - 1).coerceAtLeast(0))
        val top = (centerY - cropSizeInBitmap / 2f).roundToInt().coerceIn(0, (source.height - 1).coerceAtLeast(0))
        val sizePx = cropSizeInBitmap.roundToInt().coerceIn(1, min(source.width - left, source.height - top))

        val cropped = Bitmap.createBitmap(source, left, top, sizePx, sizePx)
        val targetSize = sizePx.coerceAtMost(800)
        val scaled = if (sizePx > 800) Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true) else cropped

        val outDir = File(context.filesDir, "product_images").apply { mkdirs() }
        val outFile = File(outDir, "crop_${System.currentTimeMillis()}.webp")
        FileOutputStream(outFile).use { fos ->
            @Suppress("DEPRECATION")
            scaled.compress(Bitmap.CompressFormat.WEBP, 85, fos)
        }
        if (scaled !== cropped) scaled.recycle()
        if (cropped !== source) cropped.recycle()
        outFile.absolutePath
    }.getOrNull()
}

fun copyGalleryUriToLocalWebp(context: Context, uri: Uri): String? {
    return runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxSide = maxOf(decoded.width, decoded.height)
        val finalBitmap = if (maxSide > 800) {
            val ratio = 800f / maxSide
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).roundToInt().coerceAtLeast(1),
                (decoded.height * ratio).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }
        val outDir = File(context.filesDir, "product_images").apply { mkdirs() }
        val outFile = File(outDir, "prod_${System.currentTimeMillis()}.webp")
        FileOutputStream(outFile).use { fos ->
            @Suppress("DEPRECATION")
            finalBitmap.compress(Bitmap.CompressFormat.WEBP, 85, fos)
        }
        if (finalBitmap !== decoded) finalBitmap.recycle()
        decoded.recycle()
        outFile.absolutePath
    }.getOrNull()
}
