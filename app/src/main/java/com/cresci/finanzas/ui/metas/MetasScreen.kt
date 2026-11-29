package com.cresci.finanzas.ui.metas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cresci.app.ui.components.CresciGreen
import com.cresci.app.ui.components.CresciNavy
import com.cresci.app.ui.components.CresciTeal
import com.cresci.app.ui.components.CresciWhite
import com.cresci.finanzas.core.model.CurrencyConfig
import com.cresci.finanzas.core.ui.CresciTabHeader

data class MetaItem(
    val id: String,
    val title: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val dateLimit: String,
    val category: String
)

@Composable
fun MetasScreen(
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val activeCurrency by CurrencyConfig.currentCurrencyFlow.collectAsState()

    val goals = remember {
        mutableStateListOf(
            MetaItem("1", "Fondo de Emergencia", 20000.0, 15000.0, "31 Dic 2026", "Seguridad"),
            MetaItem("2", "Renovación de Stock", 10000.0, 8200.0, "15 Ene 2027", "Inventario"),
            MetaItem("3", "Refrigerador Nuevo", 50000.0, 5000.0, "30 Jun 2027", "Equipamiento")
        )
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newTarget by remember { mutableStateOf("") }

    val totalTarget = goals.sumOf { it.targetAmount }
    val totalCurrent = goals.sumOf { it.currentAmount }
    val overallProgress = if (totalTarget > 0) (totalCurrent / totalTarget).toFloat() else 0f

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFFF6F8FA),
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = CresciGreen,
                contentColor = CresciWhite,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = bottomContentPadding)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Nueva Meta")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = bottomContentPadding + 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                CresciTabHeader(
                    eyebrow = "Planificación CRESCI",
                    title = "Metas de Ahorro",
                    subtitle = "Fija objetivos y supervisa tu progreso",
                    imageRes = com.cresci.finanzas.core.ui.R.drawable.imagen_cabecera_metas,
                    imageDescription = "Metas de Ahorro",
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Tarjeta de Resumen General
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CresciNavy),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progreso Global de Metas",
                                color = CresciWhite.copy(alpha = 0.8f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Box(
                                modifier = Modifier
                                    .background(CresciGreen.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${(overallProgress * 100).toInt()}% Alcanzado",
                                    color = CresciGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${activeCurrency.symbol} %,.0f".format(totalCurrent),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CresciWhite
                                )
                                Text(
                                    text = "de ${activeCurrency.symbol} %,.0f ${activeCurrency.code} acumulado".format(totalTarget),
                                    fontSize = 12.sp,
                                    color = CresciWhite.copy(alpha = 0.7f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Savings,
                                contentDescription = null,
                                tint = CresciGreen,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { overallProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CresciGreen,
                            trackColor = CresciWhite.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            // Consejo Inteligente
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CresciTeal,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Asistente CRESCI: Separar el 5% de tus ventas diarias en efectivo te permitirá completar la meta de Stock 2 semanas antes.",
                            fontSize = 12.5.sp,
                            color = CresciNavy,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Metas Activas (${goals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CresciNavy,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            items(goals, key = { it.id }) { goal ->
                val progress = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat() else 0f
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CresciWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = goal.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CresciNavy
                                )
                                Text(
                                    text = "Límite: ${goal.dateLimit} • ${goal.category}",
                                    fontSize = 12.sp,
                                    color = CresciNavy.copy(alpha = 0.65f)
                                )
                            }
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = CresciGreen
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = CresciGreen,
                            trackColor = Color(0xFFE2E8F0),
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Ahorrado: ${activeCurrency.symbol} %,.0f".format(goal.currentAmount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CresciNavy
                            )
                            Text(
                                text = "Meta: ${activeCurrency.symbol} %,.0f ${activeCurrency.code}".format(goal.targetAmount),
                                fontSize = 12.sp,
                                color = CresciNavy.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showCreateDialog) {
        com.cresci.finanzas.core.ui.CresciModalBottomSheet(
            onDismiss = { showCreateDialog = false },
        ) { dismissSmoothly ->
            Text(
                text = "Crear Nueva Meta",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CresciNavy,
            )
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text("Nombre de la meta") },
                placeholder = { Text("Ej: Ahorro para aguinaldos") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = newTarget,
                onValueChange = { newTarget = it },
                label = { Text("Monto objetivo (${activeCurrency.code})") },
                placeholder = { Text("15000") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            val amount = newTarget.toDoubleOrNull() ?: 0.0
            val canCreate = newTitle.isNotBlank() && amount > 0.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Cancelar",
                    onClick = dismissSmoothly,
                    surfaceGradient = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralGradient,
                    extrusionColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralExtrusion,
                    textColor = com.cresci.finanzas.core.ui.CresciTactileDefaults.NeutralText,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
                com.cresci.finanzas.core.ui.CresciTactileButton(
                    text = "Crear Meta",
                    enabled = canCreate,
                    onClick = {
                        if (canCreate) {
                            goals.add(
                                MetaItem(
                                    id = System.currentTimeMillis().toString(),
                                    title = newTitle.trim(),
                                    targetAmount = amount,
                                    currentAmount = 0.0,
                                    dateLimit = "Próximo semestre",
                                    category = "General",
                                )
                            )
                            newTitle = ""
                            newTarget = ""
                            dismissSmoothly()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = true,
                )
            }
        }
    }
}
