import SwiftUI

struct RootView: View {
    @EnvironmentObject var vm: AppViewModel
    @State private var unlocked = false

    var body: some View {
        Group {
            if vm.state.appLockEnabled && !unlocked {
                LockView(onUnlocked: { unlocked = true })
            } else {
                TabView {
                    BudgetView()
                        .tabItem { Label("Presupuesto", systemImage: "house.fill") }

                    DebtsView()
                        .tabItem { Label("Deudas", systemImage: "exclamationmark.triangle.fill") }

                    SavingsGoalsView()
                        .tabItem { Label("Metas", systemImage: "star.fill") }

                    HistoryView()
                        .tabItem { Label("Historial", systemImage: "list.bullet") }

                    SettingsView()
                        .tabItem { Label("Ajustes", systemImage: "gearshape.fill") }
                }
            }
        }
        .onChange(of: vm.state.appLockEnabled) { enabled in
            if !enabled { unlocked = true }
        }
        .onAppear {
            PaymentReminders.requestAuthorizationIfNeeded()
            rescheduleReminders()
        }
        .onChange(of: vm.state.debts.count) { _ in rescheduleReminders() }
        .onChange(of: vm.state.recurringExpenses.count) { _ in rescheduleReminders() }
    }

    private func rescheduleReminders() {
        PaymentReminders.reschedule(
            debts: vm.state.debts,
            recurringExpenses: vm.state.recurringExpenses,
            currencySymbol: vm.state.mainCurrencySymbol
        )
    }
}
