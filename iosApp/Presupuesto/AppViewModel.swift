import Foundation
import shared

/// Puente entre SwiftUI y `PresupuestoRepository` (módulo `:shared`, compartido con
/// Android). Mantiene un único `CoroutineScope` de Kotlin vivo mientras la app corre,
/// y refleja `uiState` (un `StateFlow` de Kotlin) en una `@Published` property normal
/// usando el puente de `FlowBridge.kt`.
@MainActor
final class AppViewModel: ObservableObject {

    @Published var state: BudgetUiState

    // Mismo repositorio (y mismo CoroutineScope, vivo mientras dure el proceso) que
    // usa `AddExpenseIntent`, para que una escritura disparada desde Siri/Atajos no
    // quede "a medio camino" por un scope que se cancela antes de que termine.
    let repo: PresupuestoRepository = SharedRepository.instance

    init() {
        self.state = BudgetUiState(
            income: 0,
            categories: [],
            expenses: [],
            allExpenses: [],
            monthKey: "",
            watchedPackages: [],
            debts: [],
            recurringExpenses: [],
            savingsGoals: [],
            accounts: [],
            appLockEnabled: false,
            mainCurrencyCode: "GTQ"
        )

        _ = repo.uiState.watch(scope: SharedRepository.scope) { [weak self] newState in
            guard let self, let newState else { return }
            self.state = newState
        }
    }
}

// Pequeños helpers para convertir los tipos "con caja" de Kotlin (Long?, Double?)
// a lo que Swift usa normalmente.
extension KotlinLong {
    var longValue: Int64 { self.int64Value }
}
