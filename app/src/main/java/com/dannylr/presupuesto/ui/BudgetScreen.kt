package com.dannylr.presupuesto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import com.dannylr.presupuesto.data.AccountEntity
import com.dannylr.presupuesto.data.BudgetUiState
import com.dannylr.presupuesto.data.CategoryEntity
import com.dannylr.presupuesto.data.ExpenseEntity
import com.dannylr.presupuesto.data.ParsedExpense
import com.dannylr.presupuesto.data.RecurringExpenseEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatQ(value: Double, symbol: String = "Q"): String = "$symbol%.2f".format(value)

fun parseHexColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) {
    Color.Gray
}

@Composable
fun BudgetScreen(viewModel: BudgetViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { IncomeCard(state, viewModel) }
        item { CategoriesCard(state, viewModel) }
        item { NotificationPasteCard(viewModel) }
        item { ManualExpenseCard(state, viewModel) }
        item { RecurringExpensesCard(state, viewModel) }
        item { ExpensesCard(state, viewModel) }
    }
}

@Composable
private fun IncomeCard(state: BudgetUiState, viewModel: BudgetViewModel) {
    var text by remember(state.income) { mutableStateOf(if (state.income > 0) state.income.toString() else "") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "INGRESO MENSUAL",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    it.toFloatOrNull()?.let { v -> viewModel.setIncome(v) }
                },
                prefix = { Text(state.mainCurrencySymbol) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TotalBlock("Presupuestado", formatQ(state.income.toDouble(), state.mainCurrencySymbol))
                TotalBlock("Gastado", formatQ(state.totalSpent, state.mainCurrencySymbol))
                TotalBlock("Disponible", formatQ(state.totalLeft, state.mainCurrencySymbol))
            }
        }
    }
}

@Composable
private fun TotalBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun CategoriesCard(state: BudgetUiState, viewModel: BudgetViewModel) {
    var newCatName by remember { mutableStateOf("") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "CATEGORÍAS Y PORCENTAJES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(10.dp))

            state.categories.forEach { cat ->
                CategoryRow(cat, state, viewModel)
                Spacer(Modifier.height(10.dp))
            }

            val totalPct = state.totalPct
            Text(
                if (totalPct == 100) "✓ Tus porcentajes suman 100%" else "⚠ Tus porcentajes suman $totalPct% (deberían sumar 100%)",
                style = MaterialTheme.typography.bodySmall,
                color = if (totalPct == 100) Color(0xFF4ADE80) else Color(0xFFFBBF24)
            )

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    placeholder = { Text("Nueva categoría") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(Modifier.height(0.dp))
                TextButton(onClick = {
                    viewModel.addCategory(newCatName.trim())
                    newCatName = ""
                }) { Text("+ Agregar") }
            }
        }
    }
}

@Composable
private fun CategoryRow(cat: CategoryEntity, state: BudgetUiState, viewModel: BudgetViewModel) {
    val budgeted = state.budgetFor(cat)
    val spent = state.spentFor(cat.id)
    var sliderValue by remember(cat.pct) { mutableStateOf(cat.pct.toFloat()) }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(parseHexColor(cat.colorHex))
                )
                Text(cat.name, style = MaterialTheme.typography.titleSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${sliderValue.toInt()}%", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { viewModel.removeCategory(cat) }) { Text("✕") }
            }
        }
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { viewModel.updateCategoryPct(cat, sliderValue.toInt()) },
            valueRange = 0f..100f,
            steps = 99
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Gastado: ${formatQ(spent, state.mainCurrencySymbol)}", style = MaterialTheme.typography.labelSmall)
            Text("Presupuesto: ${formatQ(budgeted, state.mainCurrencySymbol)}", style = MaterialTheme.typography.labelSmall)
            val left = budgeted - spent
            Text(
                if (left < 0) "⚠️ excedido" else "${formatQ(left, state.mainCurrencySymbol)} libre",
                style = MaterialTheme.typography.labelSmall,
                color = if (left < 0) Color(0xFFF87171) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun NotificationPasteCard(viewModel: BudgetViewModel) {
    var text by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<ParsedExpense?>(null) }
    var selectedCatId by remember { mutableStateOf<String?>(null) }
    val state by viewModel.uiState.collectAsState()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "REGISTRAR GASTO DESDE NOTIFICACIÓN",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Si tienes el acceso a notificaciones activado (pestaña Ajustes), los gastos del banco se detectan solos. Aquí también podés pegar el texto a mano para probar el análisis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Pega el texto de la notificación aquí...") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                parsed = viewModel.parseNotificationText(text)
                selectedCatId = parsed?.guessedCategoryId
            }) { Text("Analizar notificación") }

            parsed?.let { p ->
                Spacer(Modifier.height(10.dp))
                Text("Detecté: ${formatQ(p.amount, state.mainCurrencySymbol)}" + (p.merchant?.let { " en $it" } ?: ""))
                Spacer(Modifier.height(6.dp))
                CategoryDropdown(
                    categories = state.categories,
                    selectedId = selectedCatId ?: p.guessedCategoryId,
                    onSelected = { selectedCatId = it }
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    viewModel.confirmParsedExpense(p, selectedCatId ?: p.guessedCategoryId)
                    text = ""
                    parsed = null
                }) { Text("✓ Confirmar y agregar") }
            }
        }
    }
}

@Composable
private fun ManualExpenseCard(state: BudgetUiState, viewModel: BudgetViewModel) {
    var amount by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var catId by remember(state.categories) { mutableStateOf(state.categories.firstOrNull()?.id) }
    var accountId by remember { mutableStateOf<Long?>(null) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "O REGISTRA UN GASTO MANUAL",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                placeholder = { Text("Monto ${state.mainCurrencySymbol}") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            CategoryDropdown(
                categories = state.categories,
                selectedId = catId,
                onSelected = { catId = it }
            )
            if (state.accounts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                AccountDropdown(
                    accounts = state.accounts,
                    selectedId = accountId,
                    onSelected = { accountId = it }
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                placeholder = { Text("Descripción (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                if (amt != null && amt > 0 && catId != null) {
                    viewModel.addManualExpense(amt, catId!!, desc, accountId)
                    amount = ""
                    desc = ""
                }
            }) { Text("Agregar gasto") }
        }
    }
}

@Composable
private fun AccountDropdown(
    accounts: List<AccountEntity>,
    selectedId: Long?,
    onSelected: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = accounts.firstOrNull { it.id == selectedId }?.name ?: "Sin cuenta (opcional)"

    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(selectedName) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Sin cuenta") }, onClick = {
                onSelected(null)
                expanded = false
            })
            accounts.forEach { acc ->
                DropdownMenuItem(text = { Text(acc.name) }, onClick = {
                    onSelected(acc.id)
                    expanded = false
                })
            }
        }
    }
}

@Composable
private fun RecurringExpensesCard(state: BudgetUiState, viewModel: BudgetViewModel) {
    var showAddDialog by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "GASTOS RECURRENTES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Suscripciones o pagos fijos (Netflix, renta, etc.) que se agregan solos cada mes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(10.dp))

            if (state.recurringExpenses.isEmpty()) {
                Text(
                    "No tenés gastos recurrentes configurados",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            } else {
                state.recurringExpenses.forEach { item ->
                    RecurringExpenseRow(item, state, viewModel)
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { showAddDialog = true }) { Text("+ Agregar recurrente") }
        }
    }

    if (showAddDialog) {
        AddRecurringDialog(
            categories = state.categories,
            symbol = state.mainCurrencySymbol,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, amount, catId, day ->
                viewModel.addRecurringExpense(name, amount, catId, day)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RecurringExpenseRow(item: RecurringExpenseEntity, state: BudgetUiState, viewModel: BudgetViewModel) {
    val cat = state.categories.firstOrNull { it.id == item.categoryId }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(item.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${cat?.name ?: "Otro"} · día ${item.dayOfMonth} · ${formatQ(item.amount, state.mainCurrencySymbol)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Switch(
                checked = item.active,
                onCheckedChange = { viewModel.setRecurringActive(item, it) }
            )
            TextButton(onClick = { viewModel.deleteRecurringExpense(item) }) { Text("✕") }
        }
    }
}

@Composable
private fun AddRecurringDialog(
    categories: List<CategoryEntity>,
    symbol: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, amount: Double, categoryId: String, day: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var day by remember { mutableStateOf("1") }
    var catId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "") }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo gasto recurrente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, placeholder = { Text("Nombre (ej. Netflix)") }, singleLine = true)
                OutlinedTextField(value = amount, onValueChange = { amount = it }, placeholder = { Text("Monto $symbol") }, singleLine = true)
                OutlinedTextField(value = day, onValueChange = { day = it }, placeholder = { Text("Día del mes (1-28)") }, singleLine = true)
                CategoryDropdown(categories = categories, selectedId = catId, onSelected = { catId = it })
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                val dayInt = day.toIntOrNull() ?: 1
                if (name.isNotBlank() && amt > 0 && catId.isNotBlank()) {
                    onConfirm(name.trim(), amt, catId, dayInt)
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun CategoryDropdown(
    categories: List<CategoryEntity>,
    selectedId: String?,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = categories.firstOrNull { it.id == selectedId }?.name ?: "Selecciona categoría"

    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(selectedName) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            categories.forEach { cat ->
                DropdownMenuItem(text = { Text(cat.name) }, onClick = {
                    onSelected(cat.id)
                    expanded = false
                })
            }
        }
    }
}

@Composable
private fun ExpensesCard(state: BudgetUiState, viewModel: BudgetViewModel) {
    val dateFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale("es", "GT")) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "GASTOS DEL MES",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Tocá un gasto para editarlo o borrarlo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(10.dp))

            if (state.expenses.isEmpty()) {
                Text(
                    "Sin gastos registrados este mes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            } else {
                state.expenses.forEach { exp ->
                    ExpenseRow(exp, state, dateFormat, onClick = { editingExpense = exp })
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.startNewMonth() }) { Text("🗓️ Mes nuevo") }
                OutlinedButton(onClick = { viewModel.resetAll() }) { Text("⚠️ Borrar todo") }
            }
        }
    }

    editingExpense?.let { exp ->
        EditExpenseDialog(
            expense = exp,
            categories = state.categories,
            accounts = state.accounts,
            symbol = state.mainCurrencySymbol,
            onDismiss = { editingExpense = null },
            onSave = { amount, categoryId, desc, accountId ->
                viewModel.updateExpense(exp, amount, categoryId, desc, accountId)
                editingExpense = null
            },
            onDelete = {
                viewModel.removeExpense(exp)
                editingExpense = null
            }
        )
    }
}

@Composable
private fun ExpenseRow(
    exp: ExpenseEntity,
    state: BudgetUiState,
    dateFormat: SimpleDateFormat,
    onClick: () -> Unit
) {
    val cat = state.categories.firstOrNull { it.id == exp.categoryId }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(exp.desc.ifBlank { cat?.name ?: "Otro" }, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${cat?.name ?: "Otro"} · ${dateFormat.format(Date(exp.timestamp))}" + if (exp.fromNotification) " · auto" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Text(formatQ(exp.amount, state.mainCurrencySymbol), style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun EditExpenseDialog(
    expense: ExpenseEntity,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    symbol: String,
    onDismiss: () -> Unit,
    onSave: (amount: Double, categoryId: String, desc: String, accountId: Long?) -> Unit,
    onDelete: () -> Unit
) {
    var amount by remember { mutableStateOf(expense.amount.toString()) }
    var desc by remember { mutableStateOf(expense.desc) }
    var catId by remember { mutableStateOf(expense.categoryId) }
    var accountId by remember { mutableStateOf(expense.accountId) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar gasto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it }, placeholder = { Text("Monto $symbol") }, singleLine = true)
                CategoryDropdown(categories = categories, selectedId = catId, onSelected = { catId = it })
                if (accounts.isNotEmpty()) {
                    AccountDropdown(accounts = accounts, selectedId = accountId, onSelected = { accountId = it })
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, placeholder = { Text("Descripción") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull()
                if (amt != null && amt > 0) onSave(amt, catId, desc, accountId)
            }) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Borrar", color = Color(0xFFF87171)) }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
}
