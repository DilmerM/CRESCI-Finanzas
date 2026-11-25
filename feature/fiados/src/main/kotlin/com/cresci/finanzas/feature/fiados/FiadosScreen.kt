package com.cresci.finanzas.feature.fiados

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cresci.finanzas.core.model.Money
import com.cresci.finanzas.core.ui.CresciTopBar
import com.cresci.finanzas.core.ui.EmptyState
import com.cresci.finanzas.core.ui.MoneyText
import org.koin.androidx.compose.koinViewModel

@Composable
fun FiadosScreen(
    onNavigateToCliente: (customerId: String) -> Unit,
    viewModel: FiadosViewModel = koinViewModel(),
) {
    val customersWithBalance by viewModel.customers.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    val totalPending = remember(customersWithBalance) {
        Money(customersWithBalance.sumOf { it.balance.amountMinor })
    }

    Scaffold(
        topBar = {
            CresciTopBar(title = "Clientes Fiados")
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Nuevo Cliente")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Nuevo Cliente")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {
            // Resumen de total por cobrar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Total por cobrar",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MoneyText(
                        money = totalPending,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = "${customersWithBalance.size} clientes registrados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (customersWithBalance.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.People,
                    title = "Sin clientes fiados",
                    subtitle = "Registra a tus clientes habituales para llevar control de lo que te deben",
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(customersWithBalance, key = { it.customer.id }) { item ->
                        CustomerItem(
                            customerWithBalance = item,
                            onClick = { onNavigateToCliente(item.customer.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomerDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, phone ->
                viewModel.addCustomer(name, phone)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun CustomerItem(
    customerWithBalance: CustomerWithBalance,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val customer = customerWithBalance.customer
    val balance = customerWithBalance.balance
    val hasDebt = balance.amountMinor > 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (customer.phone.isNotBlank()) {
                    Text(
                        text = customer.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (hasDebt) "Debe" else "Al día",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasDebt) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                )
                MoneyText(
                    money = balance,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasDebt) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                )
            }

            if (customer.phone.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val cleanPhone = customer.phone.replace("+", "").replace(" ", "").replace("-", "")
                        val uri = Uri.parse("https://wa.me/$cleanPhone")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        context.startActivity(intent)
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "WhatsApp",
                        tint = Color(0xFF25D366),
                    )
                }
            }
        }
    }
}
