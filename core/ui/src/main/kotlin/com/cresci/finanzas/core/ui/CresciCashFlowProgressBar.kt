package com.cresci.finanzas.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Barra de progreso dual estilo cápsula redondeada (Ingresos vs Gastos)
 * con extremos y unión interna completamente redondeados y porcentajes integrados.
 */
@Composable
fun CresciCashFlowProgressBar(
    incomeRatio: Float,
    incomePercent: Int,
    expensePercent: Int,
    hasIncome: Boolean,
    hasExpense: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 26.dp,
) {
    val greenBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF38C158), Color(0xFF2CA547)),
    )
    val redColor = Color(0xFFE53935)
    val trackColor = Color(0xFFF1F5F9)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
        contentAlignment = Alignment.CenterStart,
    ) {
        val totalWidth = maxWidth

        when {
            !hasIncome && !hasExpense -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "0%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                    )
                }
            }

            hasIncome && !hasExpense -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(brush = greenBrush, shape = CircleShape)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "$incomePercent%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }

            !hasIncome && hasExpense -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = redColor, shape = CircleShape)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "$expensePercent%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }

            else -> {
                val minPillWidth = 46.dp
                val clampedRatio = incomeRatio.coerceIn(0f, 1f)
                val maxIncomeWidth = (totalWidth - minPillWidth).coerceAtLeast(minPillWidth)
                val incomeWidth = (totalWidth * clampedRatio).coerceIn(minPillWidth, maxIncomeWidth)

                // Fondo completo derecho en rojo redondeado
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = redColor, shape = CircleShape)
                        .padding(end = 12.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "$expensePercent%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }

                // Cápsula izquierda verde superpuesta con extremo derecho redondeado hacia el rojo
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(incomeWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(brush = greenBrush, shape = CircleShape)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "$incomePercent%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
