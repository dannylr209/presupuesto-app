import SwiftUI
import shared

struct SavingsGoalsView: View {
    @EnvironmentObject var vm: AppViewModel
    @State private var showAdd = false
    @State private var depositFor: SavingsGoalEntity?

    private var symbol: String { vm.state.mainCurrencySymbol }

    var body: some View {
        NavigationView {
            List {
                ForEach(vm.state.savingsGoals, id: \.id) { goal in
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text(goal.name).bold()
                            Spacer()
                            if goal.isComplete {
                                Text("¡Lista! 🎉").foregroundStyle(.green).font(.caption)
                            }
                        }
                        ProgressView(value: goal.progressPct)
                        HStack {
                            Text("\(symbol)\(String(format: "%.2f", goal.savedAmount)) de \(symbol)\(String(format: "%.2f", goal.targetAmount))")
                                .font(.caption).foregroundStyle(.secondary)
                            Spacer()
                            if !goal.isComplete {
                                Button("Abonar") { depositFor = goal }.font(.caption)
                            }
                        }
                    }
                    .swipeActions {
                        Button("Eliminar", role: .destructive) { vm.repo.deleteSavingsGoal(goal: goal) }
                    }
                }
            }
            .navigationTitle("Metas de ahorro")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(action: { showAdd = true }) { Image(systemName: "plus") }
                }
            }
            .sheet(isPresented: $showAdd) {
                AddGoalSheet { name, target in vm.repo.addSavingsGoal(name: name, targetAmount: target) }
            }
            .sheet(item: $depositFor) { goal in
                GoalDepositSheet(goal: goal) { amount in vm.repo.registerGoalDeposit(goal: goal, amount: amount) }
            }
        }
    }
}

extension SavingsGoalEntity: Identifiable {}

private struct AddGoalSheet: View {
    let onAdd: (String, Double) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var target = ""

    var body: some View {
        NavigationView {
            Form {
                TextField("Nombre (ej. Viaje a Cali)", text: $name)
                TextField("Monto objetivo", text: $target).keyboardType(.decimalPad)
            }
            .navigationTitle("Nueva meta")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Agregar") {
                        if let value = Double(target) {
                            onAdd(name, value)
                            dismiss()
                        }
                    }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancelar") { dismiss() }
                }
            }
        }
    }
}

private struct GoalDepositSheet: View {
    let goal: SavingsGoalEntity
    let onDeposit: (Double) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var amount = ""

    var body: some View {
        NavigationView {
            Form {
                TextField("Monto del abono", text: $amount).keyboardType(.decimalPad)
            }
            .navigationTitle("Abonar: \(goal.name)")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Registrar") {
                        if let value = Double(amount) {
                            onDeposit(value)
                            dismiss()
                        }
                    }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancelar") { dismiss() }
                }
            }
        }
    }
}
