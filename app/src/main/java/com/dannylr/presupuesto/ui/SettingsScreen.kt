package com.dannylr.presupuesto.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dannylr.presupuesto.data.DEFAULT_ACCOUNT_TYPES
import com.dannylr.presupuesto.data.AccountEntity
import com.dannylr.presupuesto.data.SUPPORTED_CURRENCIES
import com.dannylr.presupuesto.data.currencySymbolFor

data class InstalledApp(val label: String, val packageName: String)

fun isNotificationAccessGranted(context: Context): Boolean {
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    return enabled?.contains(context.packageName) == true
}

fun loadInstalledApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
    return packages
        .filter { it.packageName != context.packageName }
        .map { InstalledApp(pm.getApplicationLabel(it).toString(), it.packageName) }
        .sortedBy { it.label.lowercase() }
}

@Composable
fun SettingsScreen(viewModel: BudgetViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var granted by remember { mutableStateOf(isNotificationAccessGranted(context)) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        granted = isNotificationAccessGranted(context)
    }

    val installedApps = remember { loadInstalledApps(context) }
    val filteredApps = remember(search, installedApps) {
        if (search.isBlank()) installedApps
        else installedApps.filter { it.label.contains(search, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "ACCESO A NOTIFICACIONES",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (granted)
                            "✓ Permiso concedido. La app puede leer notificaciones de las apps que marques abajo."
                        else
                            "Falta conceder el permiso. Se abrirá la pantalla de Ajustes de Android: busca \"Presupuesto\" y actívalo.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }) {
                        Text(if (granted) "Revisar permiso" else "Activar acceso a notificaciones")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(
                                "BLOQUEO DE LA APP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                "Pedir huella o PIN al abrir la app",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = state.appLockEnabled,
                            onCheckedChange = { viewModel.setAppLockEnabled(it) }
                        )
                    }
                }
            }
        }

        item {
            var currencyMenuExpanded by remember { mutableStateOf(false) }
            val currentCurrency = SUPPORTED_CURRENCIES.firstOrNull { it.code == state.mainCurrencyCode }
                ?: SUPPORTED_CURRENCIES.first()

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "MONEDA PRINCIPAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "La que usan tu ingreso, las categorías y los gastos del mes. No convierte entre monedas: cada cuenta puede tener la suya propia abajo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Box {
                        OutlinedButton(onClick = { currencyMenuExpanded = true }) { Text(currentCurrency.label) }
                        DropdownMenu(expanded = currencyMenuExpanded, onDismissRequest = { currencyMenuExpanded = false }) {
                            SUPPORTED_CURRENCIES.forEach { currency ->
                                DropdownMenuItem(text = { Text(currency.label) }, onClick = {
                                    viewModel.setMainCurrencyCode(currency.code)
                                    currencyMenuExpanded = false
                                })
                            }
                        }
                    }
                }
            }
        }

        item {
            var newAccountName by remember { mutableStateOf("") }
            var selectedType by remember { mutableStateOf(DEFAULT_ACCOUNT_TYPES.first()) }
            var typeMenuExpanded by remember { mutableStateOf(false) }
            var selectedCurrency by remember { mutableStateOf(SUPPORTED_CURRENCIES.first()) }
            var currencyMenuExpanded by remember { mutableStateOf(false) }
            var initialBalance by remember { mutableStateOf("") }
            var editingBalanceFor by remember { mutableStateOf<AccountEntity?>(null) }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "CUENTAS (efectivo, banco, tarjeta...)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Creá tus cuentas, cada una en su propia moneda, para asignarles gastos y llevar su saldo " +
                            "(disponible en débito/efectivo, o lo que debés en una tarjeta de crédito).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(10.dp))

                    state.accounts.forEach { account ->
                        val spent = viewModel.spentByAccount()[account.id] ?: 0.0
                        val accSymbol = currencySymbolFor(account.currencyCode)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column {
                                Text(account.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${account.type} · ${account.currencyCode} · saldo ${formatQ(account.balance, accSymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Text(
                                    "Gastado este mes: ${formatQ(spent, accSymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                            Row {
                                TextButton(onClick = { editingBalanceFor = account }) { Text("Editar saldo") }
                                TextButton(onClick = { viewModel.deleteAccount(account) }) { Text("✕") }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newAccountName,
                        onValueChange = { newAccountName = it },
                        placeholder = { Text("Nombre (ej. BAM ahorro)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Box {
                            OutlinedButton(onClick = { typeMenuExpanded = true }) { Text(selectedType) }
                            DropdownMenu(expanded = typeMenuExpanded, onDismissRequest = { typeMenuExpanded = false }) {
                                DEFAULT_ACCOUNT_TYPES.forEach { type ->
                                    DropdownMenuItem(text = { Text(type) }, onClick = {
                                        selectedType = type
                                        typeMenuExpanded = false
                                    })
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Box {
                            OutlinedButton(onClick = { currencyMenuExpanded = true }) { Text(selectedCurrency.code) }
                            DropdownMenu(expanded = currencyMenuExpanded, onDismissRequest = { currencyMenuExpanded = false }) {
                                SUPPORTED_CURRENCIES.forEach { currency ->
                                    DropdownMenuItem(text = { Text(currency.label) }, onClick = {
                                        selectedCurrency = currency
                                        currencyMenuExpanded = false
                                    })
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = initialBalance,
                        onValueChange = { initialBalance = it },
                        placeholder = { Text("Saldo inicial ${selectedCurrency.symbol} (opcional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        viewModel.addAccount(
                            newAccountName.trim(),
                            selectedType,
                            selectedCurrency.code,
                            initialBalance.toDoubleOrNull() ?: 0.0
                        )
                        newAccountName = ""
                        initialBalance = ""
                    }) { Text("+ Agregar cuenta") }
                }
            }

            editingBalanceFor?.let { account ->
                EditBalanceDialog(
                    account = account,
                    onDismiss = { editingBalanceFor = null },
                    onConfirm = { newBalance ->
                        viewModel.updateAccountBalance(account, newBalance)
                        editingBalanceFor = null
                    }
                )
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "APPS A VIGILAR",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Marcá la app de tu banco (y cualquier otra que quieras vigilar). Solo esas notificaciones se analizan; el resto se ignora.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Buscar app...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        }

        items(filteredApps) { app ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = app.packageName in state.watchedPackages,
                    onCheckedChange = { checked ->
                        val updated = state.watchedPackages.toMutableSet()
                        if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                        viewModel.setWatchedPackages(updated)
                    }
                )
                Column {
                    Text(app.label, style = MaterialTheme.typography.bodyMedium)
                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun EditBalanceDialog(
    account: AccountEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var text by remember { mutableStateOf(account.balance.toString()) }
    val symbol = currencySymbolFor(account.currencyCode)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saldo de ${account.name}") },
        text = {
            Column {
                Text(
                    "Para una tarjeta de crédito podés poner lo que debés; para efectivo o débito, lo que tenés disponible.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Saldo $symbol") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = text.toDoubleOrNull()
                if (amt != null) onConfirm(amt)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
