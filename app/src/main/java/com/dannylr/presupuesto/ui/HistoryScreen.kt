package com.dannylr.presupuesto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dannylr.presupuesto.data.CsvExporter

@Composable
fun HistoryScreen(viewModel: BudgetViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val monthly = state.spentByMonth(6)

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "GASTO TOTAL POR MES",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(12.dp))
                    if (monthly.isEmpty()) {
                        Text(
                            "Todavía no hay suficiente historial",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        MonthlyBarChart(monthly, state.mainCurrencySymbol)
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "GASTO POR CATEGORÍA ESTE MES",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(10.dp))
                    val total = state.totalSpent
                    if (total <= 0) {
                        Text(
                            "Sin gastos este mes todavía",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        state.categories.forEach { cat ->
                            val spent = state.spentFor(cat.id)
                            if (spent > 0) {
                                CategoryBreakdownRow(cat.name, spent, total, parseHexColor(cat.colorHex), state.mainCurrencySymbol)
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "RESPALDAR / EXPORTAR",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Genera un archivo CSV con todo tu historial de gastos para guardarlo o abrirlo en Excel/Sheets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        val intent = CsvExporter.buildShareIntent(
                            context = context,
                            expenses = state.allExpenses,
                            categories = state.categories,
                            accounts = state.accounts
                        )
                        context.startActivity(android.content.Intent.createChooser(intent, "Compartir CSV"))
                    }) { Text("Exportar y compartir CSV") }
                }
            }
        }
    }
}

@Composable
private fun MonthlyBarChart(data: List<Pair<String, Double>>, symbol: String) {
    val maxValue = (data.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    val barColor = Color(0xFF60A5FA)

    Row(modifier = Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        data.forEach { (monthKey, amount) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    formatQShort(amount, symbol),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(4.dp))
                Canvas(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp)) {
                    val barHeight = (amount / maxValue).toFloat() * size.height
                    drawRect(
                        color = barColor,
                        topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - barHeight),
                        size = androidx.compose.ui.geometry.Size(size.width, barHeight)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    monthLabel(monthKey),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRow(name: String, spent: Double, total: Double, color: Color, symbol: String) {
    val pct = if (total > 0) (spent / total * 100).toInt() else 0
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyMedium)
            Text("${formatQ(spent, symbol)} · $pct%", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.LinearProgressIndicator(
            progress = { (spent / total).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = color
        )
    }
}

private fun formatQShort(value: Double, symbol: String): String =
    if (value >= 1000) "$symbol%.1fk".format(value / 1000) else "$symbol%.0f".format(value)

private fun monthLabel(monthKey: String): String {
    val meses = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
    val parts = monthKey.split("-")
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return monthKey
    return meses.getOrElse(m - 1) { monthKey }
}
