package com.cresci.finanzas.feature.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.finanzas.core.ui.CresciTactileButton
import com.cresci.finanzas.core.ui.CresciTactileDefaults
import com.cresci.finanzas.feature.auth.R
import com.cresci.finanzas.feature.auth.theme.FinWiseColors

/**
 * Logotipo oficial de la aplicación CRESCI Finanzas (imagen logo_cresci).
 */
@Composable
fun FinWiseLogo(
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
    withWhiteContainer: Boolean = false,
) {
    if (withWhiteContainer) {
        Surface(
            modifier = modifier.size(size + 24.dp),
            shape = CircleShape,
            color = FinWiseColors.PureWhite,
            shadowElevation = 6.dp,
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.logo_cresci),
                    contentDescription = "CRESCI Finanzas",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(size),
                )
            }
        }
    } else {
        Image(
            painter = painterResource(id = R.drawable.logo_cresci),
            contentDescription = "CRESCI Finanzas",
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    }
}

/**
 * Diseño unificado con la cabecera de Caja Registradora: fondo suave en verde menta con
 * título en azul marino y contenedor inferior claro con esquinas superiores grandes redondeadas.
 */
@Composable
fun FinWiseSplitScreenScaffold(
    title: String,
    onBackClick: (() -> Unit)? = null,
    headerTopPadding: Dp = 20.dp,
    headerBottomPadding: Dp = 28.dp,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        FinWiseColors.MintLight,
                        FinWiseColors.MintSoftBottom,
                    )
                )
            )
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = headerTopPadding, bottom = headerBottomPadding, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (onBackClick != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(FinWiseColors.PureWhite.copy(alpha = 0.88f))
                        .border(1.dp, FinWiseColors.MintLightBorder, CircleShape)
                        .clickable(onClick = onBackClick),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = FinWiseColors.InkDark,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FinWiseColors.InkDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = if (onBackClick != null) 48.dp else 8.dp),
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp),
            color = FinWiseColors.CardSurface,
            shadowElevation = 2.dp,
        ) {
            val baseModifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .then(
                    if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
                )
                .padding(horizontal = 24.dp, vertical = 28.dp)

            Column(
                modifier = baseModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

@Composable
fun FinWiseLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = FinWiseColors.InkDark,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    color = FinWiseColors.InkMuted.copy(alpha = 0.65f),
                    fontSize = 14.sp,
                )
            },
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = if (passwordVisible) {
                                "Ocultar contraseña"
                            } else {
                                "Mostrar contraseña"
                            },
                            tint = FinWiseColors.InkMuted,
                        )
                    }
                }
            } else {
                null
            },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = FinWiseColors.FieldBlueTint,
                unfocusedContainerColor = FinWiseColors.FieldBlueTint,
                focusedBorderColor = FinWiseColors.MintPrimary,
                unfocusedBorderColor = FinWiseColors.FieldBorderBlue,
                focusedTextColor = FinWiseColors.InkDark,
                unfocusedTextColor = FinWiseColors.InkDark,
                cursorColor = FinWiseColors.MintPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun FinWisePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    CresciTactileButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        surfaceGradient = CresciTactileDefaults.GreenGradient,
        extrusionColor = CresciTactileDefaults.GreenExtrusion,
        faceHeight = 50.dp,
        extrusionDepth = 5.dp,
        cornerRadius = 18.dp,
        fillMaxWidth = true,
        modifier = modifier,
    )
}

@Composable
fun FinWiseSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CresciTactileButton(
        text = text,
        onClick = onClick,
        surfaceGradient = CresciTactileDefaults.NeutralGradient,
        extrusionColor = CresciTactileDefaults.NeutralExtrusion,
        textColor = CresciTactileDefaults.NeutralText,
        faceHeight = 50.dp,
        extrusionDepth = 4.dp,
        cornerRadius = 18.dp,
        fillMaxWidth = true,
        modifier = modifier,
    )
}

@Composable
fun AuthErrorBanner(message: String?) {
    if (message.isNullOrBlank()) return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(14.dp),
        color = FinWiseColors.ErrorRed.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, FinWiseColors.ErrorRed.copy(alpha = 0.35f)),
    ) {
        Text(
            text = message,
            color = FinWiseColors.ErrorRed,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun AuthInfoBanner(message: String?) {
    if (message.isNullOrBlank()) return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(14.dp),
        color = FinWiseColors.MintLight,
        border = BorderStroke(1.dp, FinWiseColors.MintPrimary.copy(alpha = 0.45f)),
    ) {
        Text(
            text = message,
            color = FinWiseColors.InkDark,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SocialAuthSection(
    label: String,
    onFacebookClick: () -> Unit,
    onGoogleClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = FinWiseColors.InkMuted,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Botón Facebook (modo demo)
            Surface(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onFacebookClick),
                shape = CircleShape,
                color = FinWiseColors.PureWhite,
                border = BorderStroke(1.dp, FinWiseColors.MintLightBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "f",
                        color = FinWiseColors.FacebookBlue,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }

            // Botón Google (modo demo)
            Surface(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onGoogleClick),
                shape = CircleShape,
                color = FinWiseColors.PureWhite,
                border = BorderStroke(1.dp, FinWiseColors.MintLightBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "G",
                        color = Color(0xFFDB4437),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
fun SixDigitPinInput(
    pin: String,
    onPinChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        value = pin,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(6)
            onPinChange(digits)
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = modifier.fillMaxWidth(),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(6) { index ->
                    val char = pin.getOrNull(index)
                    val isFocused = index == pin.length
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(FinWiseColors.PureWhite)
                            .border(
                                width = if (isFocused) 2.dp else 1.5.dp,
                                color = if (char != null || isFocused) {
                                    FinWiseColors.MintPrimary
                                } else {
                                    FinWiseColors.MintLightBorder
                                },
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = char?.toString() ?: "",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = FinWiseColors.InkDark,
                        )
                    }
                }
            }
        },
    )
}

/**
 * Ilustración Onboarding 2-A: Mano recibiendo monedas.
 */
@Composable
fun HandReceivingCoinsIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(220.dp)
            .clip(CircleShape)
            .background(FinWiseColors.MintLight),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.onboarding_monedas),
            contentDescription = "Mano recibiendo monedas",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(196.dp)
                .padding(8.dp),
        )
    }
}

/**
 * Ilustración Onboarding 2-B: Smartphone con manos interactuando y check verde.
 */
@Composable
fun SmartphoneCheckIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(220.dp)
            .clip(CircleShape)
            .background(FinWiseColors.MintLight),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.onboarding_telefono_check),
            contentDescription = "Teléfono con verificación verde",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(196.dp)
                .padding(8.dp),
        )
    }
}
