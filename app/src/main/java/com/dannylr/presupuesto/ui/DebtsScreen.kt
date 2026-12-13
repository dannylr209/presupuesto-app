package com.dannylr.presupuesto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dannylr.presupuesto.data.DebtEntity

@Composable
fun DebtsScreen(viewModel: BudgetViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var payingDebt by remember { mutableStateOf<DebtEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "TOTAL EN DEUDAS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(formatQ(state.totalDebtRemaining, state.mainCurrencySymbol), style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { showAddDialog = true }) { Text("+ Agregar deuda") }
                }
            }
        }

        if (state.debts.isEmpty()) {
            item {
                Text(
                    "Todavía no registraste ninguna deuda",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            items(state.debts) { debt ->
                DebtCard(
                    debt = debt,
                    symbol = state.mainCurrencySymbol,
                    onPay = { payingDebt = debt },
                    onDelete = { viewModel.deleteDebt(debt) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddDebtDialog(
            symbol = state.mainCurrencySymbol,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, total, monthly, dueDay, notes ->
                viewModel.addDebt(name, total, monthly, dueDay, notes)
                showAddDialog = false
            }
        )
    }

    payingDebt?.let { debt ->
        PayDebtDialog(
            debt = debt,
            symbol = state.mainCurrencySymbol,
            onDismiss = { payingDebt = null },
            onConfirm = { amount, logExpense ->
                viewModel.registerDebtPayment(debt, amount, logExpense)
                payingDebt = null
            }
        )
    }
}

@Composable
private fun DebtCard(debt: DebtEntity, symbol: String, onPay: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(debt.name, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onDelete) { Text("✕") }
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { debt.progressPct },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = if (debt.isPaidOff) Color(0xFF4ADE80) else Color(0xFF60A5FA)
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pagado: ${formatQ(debt.paidAmount, symbol)}", style = MaterialTheme.typography.labelSmall)
                Text("Total: ${formatQ(debt.totalAmount, symbol)}", style = MaterialTheme.typography.labelSmall)
            }
            if (debt.monthlyPayment > 0) {
                Text(
                    "Cuota sugerida: ${formatQ(debt.monthlyPayment, symbol)}" +
                        if (debt.dueDay > 0) " · vence día ${debt.dueDay}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            if (debt.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(debt.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            Spacer(Modifier.height(10.dp))
            if (debt.isPaidOff) {
                Text("✓ Pagada por completo", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4ADE80))
            } else {
                OutlinedButton(onClick = onPay) { Text("Registrar abono") }
            }
        }
    }
}

@Composable
private fun AddDebtDialog(
    symbol: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, total: Double, monthly: Double, dueDay: Int, notes: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva deuda") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, placeholder = { Text("Nombre (ej. Tarjeta BI)") }, singleLine = true)
                OutlinedTextField(value = total, onValueChange = { total = it }, placeholder = { Text("Monto total $symbol") }, singleLine = true)
                OutlinedTextField(value = monthly, onValueChange = { monthly = it }, placeholder = { Text("Cuota mensual $symbol (opcional)") }, singleLine = true)
                OutlinedTextField(value = dueDay, onValueChange = { dueDay = it }, placeholder = { Text("Día de pago, 1-31 (opcional)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, placeholder = { Text("Notas (opcional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                val totalAmt = total.toDoubleOrNull() ?: 0.0
                val monthlyAmt = monthly.toDoubleOrNull() ?: 0.0
                val day = dueDay.toIntOrNull() ?: 0
                if (name.isNotBlank() && totalAmt > 0) {
                    onConfirm(name.trim(), totalAmt, monthlyAmt, day, notes.trim())
                }
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PayDebtDialog(
    debt: DebtEntity,
    symbol: String,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, logAsExpense: Boolean) -> Unit
) {
    var amount by remember { mutableStateOf(if (debt.monthlyPayment > 0) debt.monthlyPayment.toString() else "") }
    var logAsExpense by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Abonar a ${debt.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pendiente: ${formatQ(debt.remaining, symbol)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = amount, onValueChange = { amount = it }, placeholder = { Text("Monto a abonar $symbol") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = logAsExpense, onCheckedChange = { logAsExpense = it })
                    Text("También registrarlo como gasto del mes", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (amt > 0) onConfirm(amt, logAsExpense)
            }) { Text("Confirmar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
