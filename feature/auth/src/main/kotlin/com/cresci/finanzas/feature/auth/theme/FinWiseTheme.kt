package com.cresci.finanzas.feature.auth.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object FinWiseColors {
    // Paleta oficial de CRESCI Finanzas: azul marino del logo para cabeceras y verde marca para botones de acción
    val HeaderNavy = Color(0xFF0B3D63)
    val MintPrimary = Color(0xFF2CA547)
    val MintPressed = Color(0xFF238639)
    val MintLight = Color(0xFFEAF7EE)
    val MintSoftBottom = Color(0xFFD6F2DE)
    val MintLightBorder = Color(0xFFC5E8CE)
    val FieldBlueTint = Color(0xFFEEF4F8)
    val FieldBorderBlue = Color(0xFFD5E2EC)
    val CardSurface = Color(0xFFF6F8FA)
    val PureWhite = Color(0xFFFFFFFF)
    val InkDark = Color(0xFF0B3D63)
    val InkMuted = Color(0xFF476A86)
    val ErrorRed = Color(0xFFD93025)
    val FacebookBlue = Color(0xFF1877F2)
}

private val FinWiseLightScheme = lightColorScheme(
    primary = FinWiseColors.MintPrimary,
    onPrimary = FinWiseColors.PureWhite,
    primaryContainer = FinWiseColors.MintLight,
    onPrimaryContainer = FinWiseColors.InkDark,
    background = FinWiseColors.CardSurface,
    onBackground = FinWiseColors.InkDark,
    surface = FinWiseColors.CardSurface,
    onSurface = FinWiseColors.InkDark,
    surfaceVariant = FinWiseColors.MintLight,
    onSurfaceVariant = FinWiseColors.InkMuted,
    error = FinWiseColors.ErrorRed,
)

private val FinWiseTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
)

@Composable
fun FinWiseAuthTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FinWiseLightScheme,
        typography = FinWiseTypography,
        content = content,
    )
}
