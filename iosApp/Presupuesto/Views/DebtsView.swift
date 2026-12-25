import SwiftUI
import shared

struct DebtsView: View {
    @EnvironmentObject var vm: AppViewModel
    @State private var showAdd = false
    @State private var paymentFor: DebtEntity?

    private var symbol: String { vm.state.mainCurrencySymbol }

    var body: some View {
        NavigationView {
            List {
                Section("Total pendiente: \(symbol)\(String(format: "%.2f", vm.state.totalDebtRemaining))") {
                    ForEach(vm.state.debts, id: \.id) { debt in
                        VStack(alignment: .leading, spacing: 6) {
                            HStack {
                                Text(debt.name).bold()
                                Spacer()
                                if debt.isPaidOff {
                                    Text("Pagada").foregroundStyle(.green).font(.caption)
                                }
                            }
                            ProgressView(value: debt.progressPct)
                            HStack {
                                Text("\(symbol)\(String(format: "%.2f", debt.paidAmount)) de \(symbol)\(String(format: "%.2f", debt.totalAmount))")
                                    .font(.caption).foregroundStyle(.secondary)
                                Spacer()
                                if !debt.isPaidOff {
                                    Button("Abonar") { paymentFor = debt }
                                        .font(.caption)
                                }
                            }
                        }
                        .swipeActions {
                            Button("Eliminar", role: .destructive) { vm.repo.deleteDebt(debt: debt) }
                        }
                    }
                }
            }
            .navigationTitle("Deudas")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(action: { showAdd = true }) { Image(systemName: "plus") }
                }
            }
            .sheet(isPresented: $showAdd) {
                AddDebtSheet { name, total, monthly, dueDay, notes in
                    vm.repo.addDebt(name: name, totalAmount: total, monthlyPayment: monthly, dueDay: Int32(dueDay), notes: notes)
                }
            }
            .sheet(item: $paymentFor) { debt in
                DebtPaymentSheet(debt: debt) { amount, alsoExpense in
                    vm.repo.registerDebtPayment(debt: debt, amount: amount, alsoLogAsExpense: alsoExpense)
                }
            }
        }
    }
}

extension DebtEntity: Identifiable {}

private struct AddDebtSheet: View {
    let onAdd: (String, Double, Double, Int, String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var total = ""
    @State private var monthly = ""
    @State private var dueDay = ""
    @State private var notes = ""

    var body: some View {
        NavigationView {
            Form {
                TextField("Nombre", text: $name)
                TextField("Monto total", text: $total).keyboardType(.decimalPad)
                TextField("Cuota mensual (opcional)", text: $monthly).keyboardType(.decimalPad)
                TextField("Día de pago (opcional, 1-31)", text: $dueDay).keyboardType(.numberPad)
                TextField("Notas", text: $notes)
            }
            .navigationTitle("Nueva deuda")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Agregar") {
                        if let totalAmount = Double(total) {
                            onAdd(name, totalAmount, Double(monthly) ?? 0, Int(dueDay) ?? 0, notes)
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

private struct DebtPaymentSheet: View {
    let debt: DebtEntity
    let onPay: (Double, Bool) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var amount = ""
    @State private var alsoExpense = true

    var body: some View {
        NavigationView {
            Form {
                TextField("Monto del abono", text: $amount).keyboardType(.decimalPad)
                Toggle("Registrar también como gasto del mes", isOn: $alsoExpense)
            }
            .navigationTitle("Abonar: \(debt.name)")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Registrar") {
                        if let value = Double(amount) {
                            onPay(value, alsoExpense)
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
