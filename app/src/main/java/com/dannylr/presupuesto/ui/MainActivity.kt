package com.dannylr.presupuesto.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.dannylr.presupuesto.notification.PaymentReminderWorker
import com.dannylr.presupuesto.ui.theme.PresupuestoTheme

class MainActivity : FragmentActivity() {

    private val viewModel: BudgetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val launcher = registerForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { /* resultado ignorado: si lo niega, simplemente no verá avisos propios */ }
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        PaymentReminderWorker.schedule(applicationContext)

        setContent {
            PresupuestoTheme {
                Surface {
                    AppRoot(viewModel)
                }
            }
        }
    }
}

@Composable
fun AppRoot(viewModel: BudgetViewModel) {
    var selected by remember { mutableIntStateOf(0) }
    val state by viewModel.uiState.collectAsState()
    // Mientras la app está cerrada con llave, no mostramos nada del contenido real.
    var unlocked by remember(state.appLockEnabled) { mutableStateOf(!state.appLockEnabled) }

    if (!unlocked) {
        LockScreen(onUnlocked = { unlocked = true })
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selected == 0,
                    onClick = { selected = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Presupuesto") }
                )
                NavigationBarItem(
                    selected = selected == 1,
                    onClick = { selected = 1 },
                    icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
                    label = { Text("Deudas") }
                )
                NavigationBarItem(
                    selected = selected == 2,
                    onClick = { selected = 2 },
                    icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                    label = { Text("Metas") }
                )
                NavigationBarItem(
                    selected = selected == 3,
                    onClick = { selected = 3 },
                    icon = { Icon(Icons.Filled.List, contentDescription = null) },
                    label = { Text("Historial") }
                )
                NavigationBarItem(
                    selected = selected == 4,
                    onClick = { selected = 4 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("Ajustes") }
                )
            }
        }
    ) { padding ->
        when (selected) {
            0 -> BudgetScreen(viewModel = viewModel, modifier = Modifier.padding(padding))
            1 -> DebtsScreen(viewModel = viewModel, modifier = Modifier.padding(padding))
            2 -> SavingsGoalsScreen(viewModel = viewModel, modifier = Modifier.padding(padding))
            3 -> HistoryScreen(viewModel = viewModel, modifier = Modifier.padding(padding))
            4 -> SettingsScreen(viewModel = viewModel, modifier = Modifier.padding(padding))
        }
    }
}
