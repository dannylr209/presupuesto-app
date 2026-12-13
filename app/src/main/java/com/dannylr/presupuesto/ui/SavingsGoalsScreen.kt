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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dannylr.presupuesto.data.SavingsGoalEntity

@Composable
fun SavingsGoalsScreen(viewModel: BudgetViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var depositingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "METAS DE AHORRO",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Separadas del % de la categoría Ahorro: son metas puntuales, como un viaje o un fondo de emergencia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { showAddDialog = true }) { Text("+ Nueva meta") }
                }
            }
        }

        if (state.savingsGoals.isEmpty()) {
            item {
                Text(
                    "Todavía no tenés metas de ahorro",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            items(state.savingsGoals) { goal ->
                GoalCard(
                    goal = goal,
                    symbol = state.mainCurrencySymbol,
                    onDeposit = { depositingGoal = goal },
                    onDelete = { viewModel.deleteSavingsGoal(goal) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddGoalDialog(
            symbol = state.mainCurrencySymbol,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, target ->
                viewModel.addSavingsGoal(name, target)
                showAddDialog = false
            }
        )
    }

    depositingGoal?.let { goal ->
        DepositDialog(
            goal = goal,
            symbol = state.mainCurrencySymbol,
            onDismiss = { depositingGoal = null },
            onConfirm = { amount ->
                viewModel.registerGoalDeposit(goal, amount)
                depositingGoal = null
            }
        )
    }
}

@Composable
private fun GoalCard(goal: SavingsGoalEntity, symbol: String, onDeposit: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(goal.name, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onDelete) { Text("✕") }
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { goal.progressPct },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = if (goal.isComplete) Color(0xFF4ADE80) else Color(0xFF34D399)
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Ahorrado: ${formatQ(goal.savedAmount, symbol)}", style = MaterialTheme.typography.labelSmall)
                Text("Meta: ${formatQ(goal.targetAmount, symbol)}", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(10.dp))
            if (goal.isComplete) {
                Text("✓ ¡Meta alcanzada!", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4ADE80))
            } else {
                OutlinedButton(onClick = onDeposit) { Text("Agregar ahorro") }
            }
        }
    }
}

@Composable
private fun AddGoalDialog(symbol: String, onDismiss: () -> Unit, onConfirm: (name: String, target: Double) -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva meta de ahorro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, placeholder = { Text("Nombre (ej. Viaje a Cali)") }, singleLine = true)
                OutlinedTextField(value = target, onValueChange = { target = it }, placeholder = { Text("Meta en $symbol") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = target.toDoubleOrNull() ?: 0.0
                if (name.isNotBlank() && amt > 0) onConfirm(name.trim(), amt)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun DepositDialog(goal: SavingsGoalEntity, symbol: String, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var amount by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ahorrar para ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Falta: ${formatQ(goal.remaining, symbol)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = amount, onValueChange = { amount = it }, placeholder = { Text("Monto $symbol") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (amt > 0) onConfirm(amt)
            }) { Text("Confirmar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
