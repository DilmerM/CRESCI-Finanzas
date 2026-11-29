package com.cresci.finanzas.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HeaderNavy = Color(0xFF0B3D63)
private val HeaderGreen = Color(0xFF2CA547)

/**
 * Cabecera unificada de subpantallas CRESCI con la misma identidad visual suave en verde menta,
 * bordes inferiores redondeados (24.dp), título en azul marino y subtítulo en verde marca
 * usada en la pantalla principal de Caja Registradora.
 */
@Composable
fun CresciSubScreenHeader(
    title: String,
    subtitle: String,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(headerShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEAF7EE),
                        Color(0xFFD6F2DE),
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color(0xFFC6EAD0),
                shape = headerShape,
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                // Botón regresar en cápsula circular limpia
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                        .border(1.dp, Color(0xFFCBEAD4), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onNavigateUp,
                        ),
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val stroke = 2.2.dp.toPx()
                        val cy = size.height / 2f
                        val arrowPath = Path().apply {
                            moveTo(size.width * 0.50f, size.height * 0.20f)
                            lineTo(size.width * 0.18f, cy)
                            lineTo(size.width * 0.50f, size.height * 0.80f)
                        }
                        drawPath(
                            path = arrowPath,
                            color = HeaderNavy,
                            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        drawLine(
                            color = HeaderNavy,
                            start = Offset(size.width * 0.22f, cy),
                            end = Offset(size.width * 0.84f, cy),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = HeaderNavy,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HeaderGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(10.dp))
                trailingContent()
            }
        }
    }
}

/**
 * Cabecera unificada de pestañas principales CRESCI (Servicios, Metas, Perfil, Caja)
 * alineada con la identidad visual de Caja Registradora: fondo menta degradado,
 * esquinas inferiores redondeadas (24.dp), altura compacta (112.dp) con texto al inicio
 * e imagen/ilustración alineada al final inferior o contenido posterior.
 */
@Composable
fun CresciTabHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    imageRes: Int? = null,
    imageDescription: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEAF7EE),
                        Color(0xFFD6F2DE),
                    )
                ),
                shape = headerShape,
            )
            .clip(headerShape),
    ) {
        if (imageRes != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 20.dp, end = 6.dp)
                        .fillMaxWidth(0.53f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = eyebrow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HeaderNavy.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        color = HeaderNavy,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 25.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = HeaderGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = imageRes),
                    contentDescription = imageDescription ?: title,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(width = 168.dp, height = 112.dp)
                        .offset(x = 6.dp, y = 0.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = eyebrow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HeaderNavy.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        color = HeaderNavy,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 25.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = HeaderGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    trailingContent()
                }
            }
        }
    }
}
