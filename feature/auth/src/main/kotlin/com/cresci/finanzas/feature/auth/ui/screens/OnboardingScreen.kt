package com.cresci.finanzas.feature.auth.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cresci.finanzas.feature.auth.theme.FinWiseColors
import com.cresci.finanzas.feature.auth.ui.FinWisePrimaryButton
import com.cresci.finanzas.feature.auth.ui.HandReceivingCoinsIllustration
import com.cresci.finanzas.feature.auth.ui.SmartphoneCheckIllustration
import kotlinx.coroutines.launch

/**
 * 2 - Onboarding (2 pantallas deslizables con HorizontalPager):
 * 2-A: "Bienvenido a FinWise" / Gestor de Gastos + mano recibiendo monedas.
 * 2-B: "¿Listo para tomar el control de tus finanzas?" + smartphone con check verde.
 */
@Composable
fun FinWiseOnboardingScreen(
    onFinishedToSignUp: () -> Unit,
    onGoToLogin: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    val headerTitles = listOf(
        "Bienvenido a\nGestor de Gastos CRESCI",
        "¿Listo para tomar el control\nde tus finanzas?",
    )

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
                .padding(horizontal = 24.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = headerTitles[pagerState.currentPage],
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FinWiseColors.InkDark,
                textAlign = TextAlign.Center,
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { page ->
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (page == 0) {
                            HandReceivingCoinsIllustration()
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "Organiza ingresos y gastos diarios",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FinWiseColors.InkDark,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Visualiza cada movimiento de tu dinero de forma clara, rápida y sin complicaciones.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FinWiseColors.InkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        } else {
                            SmartphoneCheckIllustration()
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "Tu información protegida en tu teléfono",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FinWiseColors.InkDark,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Crea tu cuenta en segundos y protege tu primer acceso con huella digital o código PIN.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FinWiseColors.InkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FinWisePrimaryButton(
                        text = "Siguiente",
                        onClick = {
                            if (pagerState.currentPage == 0) {
                                scope.launch { pagerState.animateScrollToPage(1) }
                            } else {
                                onFinishedToSignUp()
                            }
                        },
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Puntos indicadores de página
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(2) { idx ->
                            val isSelected = pagerState.currentPage == idx
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 22.dp else 8.dp,
                                label = "dot_width",
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isSelected) FinWiseColors.MintPrimary else FinWiseColors.MintLightBorder,
                                label = "dot_color",
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onGoToLogin) {
                        Text(
                            text = "¿Ya tienes una cuenta? Inicia sesión",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FinWiseColors.InkMuted,
                        )
                    }
                }
            }
        }
    }
}
