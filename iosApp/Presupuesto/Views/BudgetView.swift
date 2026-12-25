import SwiftUI
import shared

struct BudgetView: View {
    @EnvironmentObject var vm: AppViewModel

    @State private var incomeText: String = ""
    @State private var showAddCategory = false
    @State private var newCategoryName = ""
    @State private var showManualExpense = false
    @State private var showPasteText = false
    @State private var pastedText = ""
    @State private var parsed: ParsedExpense?

    private var symbol: String { vm.state.mainCurrencySymbol }

    var body: some View {
        NavigationView {
            List {
                Section("Ingreso mensual") {
                    HStack {
                        Text(symbol)
                        TextField("0.00", text: $incomeText)
                            .keyboardType(.decimalPad)
                            .onSubmit { commitIncome() }
                        Button("Guardar") { commitIncome() }
                            .buttonStyle(.bordered)
                    }
                    HStack {
                        Text("Gastado: \(symbol)\(fmt(vm.state.totalSpent))")
                        Spacer()
                        Text("Queda: \(symbol)\(fmt(vm.state.totalLeft))")
                            .foregroundStyle(vm.state.totalLeft < 0 ? .red : .primary)
                    }
                    .font(.footnote)
                }

                Section("Categorías (\(vm.state.totalPct)% asignado)") {
                    ForEach(vm.state.categories, id: \.id) { category in
                        VStack(alignment: .leading) {
                            HStack {
                                Circle().fill(Color(hex: category.colorHex)).frame(width: 10, height: 10)
                                Text(category.name)
                                Spacer()
                                Text("\(category.pct)% · \(symbol)\(fmt(vm.state.spentFor(categoryId: category.id)))/\(symbol)\(fmt(vm.state.budgetFor(category: category)))")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            Slider(
                                value: Binding(
                                    get: { Double(category.pct) },
                                    set: { vm.repo.updateCategoryPct(category: category, newPct: Int32($0)) }
                                ),
                                in: 0...100,
                                step: 1
                            )
                        }
                        .swipeActions {
                            Button("Eliminar", role: .destructive) {
                                vm.repo.removeCategory(category: category)
                            }
                        }
                    }
                    Button("+ Agregar categoría") { showAddCategory = true }
                }

                Section("Gastos de \(vm.state.monthKey)") {
                    if vm.state.expenses.isEmpty {
                        Text("Todavía no hay gastos este mes").foregroundStyle(.secondary)
                    }
                    ForEach(vm.state.expenses, id: \.id) { expense in
                        HStack {
                            VStack(alignment: .leading) {
                                Text(categoryName(expense.categoryId))
                                if !expense.desc.isEmpty {
                                    Text(expense.desc).font(.caption).foregroundStyle(.secondary)
                                }
                            }
                            Spacer()
                            Text("\(symbol)\(fmt(expense.amount))")
                        }
                        .swipeActions {
                            Button("Eliminar", role: .destructive) {
                                vm.repo.removeExpense(expense: expense)
                            }
                        }
                    }
                    Button("+ Gasto manual") { showManualExpense = true }
                    Button("Pegar texto de notificación") { showPasteText = true }
                }

                Section {
                    Button("Empezar mes nuevo") { vm.repo.startNewMonth() }
                }
            }
            .navigationTitle("Presupuesto")
            .onAppear { incomeText = fmt(Double(vm.state.income)) }
            .alert("Nueva categoría", isPresented: $showAddCategory) {
                TextField("Nombre", text: $newCategoryName)
                Button("Agregar") {
                    vm.repo.addCategory(name: newCategoryName)
                    newCategoryName = ""
                }
                Button("Cancelar", role: .cancel) {}
            }
            .sheet(isPresented: $showManualExpense) {
                ManualExpenseSheet(categories: vm.state.categories, accounts: vm.state.accounts) { amount, categoryId, desc, accountId in
                    vm.repo.addManualExpense(amount: amount, categoryId: categoryId, desc: desc, accountId: accountId)
                }
            }
            .sheet(isPresented: $showPasteText) {
                PasteTextSheet(text: $pastedText) {
                    parsed = vm.repo.parseNotificationText(text: pastedText)
                    showPasteText = false
                }
            }
            .sheet(item: Binding(get: { parsed.map(ParsedExpenseWrapper.init) }, set: { parsed = $0?.value })) { wrapper in
                ParsedExpenseConfirmSheet(parsed: wrapper.value, categories: vm.state.categories) { categoryId in
                    vm.repo.confirmParsedExpense(parsed: wrapper.value, categoryId: categoryId)
                    parsed = nil
                    pastedText = ""
                }
            }
        }
    }

    private func commitIncome() {
        if let value = Float(incomeText.replacingOccurrences(of: ",", with: ".")) {
            vm.repo.setIncome(value: value)
        }
    }

    private func categoryName(_ id: String) -> String {
        vm.state.categories.first { $0.id == id }?.name ?? "Otro"
    }
}

private func fmt(_ value: Double) -> String {
    String(format: "%.2f", value)
}

/// `.sheet(item:)` necesita `Identifiable`; `ParsedExpense` viene de Kotlin y no lo es,
/// así que lo envolvemos acá nomás para mostrar la hoja de confirmación.
private struct ParsedExpenseWrapper: Identifiable {
    let value: ParsedExpense
    var id: String { "\(value.amount)-\(value.merchant ?? "")" }
}

private struct ManualExpenseSheet: View {
    let categories: [CategoryEntity]
    let accounts: [AccountEntity]
    let onAdd: (Double, String, String, KotlinLong?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var amountText = ""
    @State private var desc = ""
    @State private var categoryId: String = ""
    @State private var accountId: Int64?

    var body: some View {
        NavigationView {
            Form {
                TextField("Monto", text: $amountText).keyboardType(.decimalPad)
                TextField("Descripción", text: $desc)
                Picker("Categoría", selection: $categoryId) {
                    ForEach(categories, id: \.id) { Text($0.name).tag($0.id) }
                }
                if !accounts.isEmpty {
                    Picker("Cuenta", selection: $accountId) {
                        Text("Ninguna").tag(Int64?.none)
                        ForEach(accounts, id: \.id) { account in
                            Text(account.name).tag(Int64?.some(account.id))
                        }
                    }
                }
            }
            .navigationTitle("Gasto manual")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Agregar") {
                        if let amount = Double(amountText.replacingOccurrences(of: ",", with: ".")), !categoryId.isEmpty {
                            onAdd(amount, categoryId, desc, accountId.map { KotlinLong(value: $0) })
                            dismiss()
                        }
                    }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancelar") { dismiss() }
                }
            }
            .onAppear { if categoryId.isEmpty { categoryId = categories.first?.id ?? "" } }
        }
    }
}

private struct PasteTextSheet: View {
    @Binding var text: String
    let onParse: () -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationView {
            Form {
                TextEditor(text: $text).frame(minHeight: 120)
                Text("Pegá el texto de la notificación del banco (monto, comercio, etc.)")
                    .font(.caption).foregroundStyle(.secondary)
            }
            .navigationTitle("Pegar notificación")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Analizar") { onParse() }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancelar") { dismiss() }
                }
            }
        }
    }
}

private struct ParsedExpenseConfirmSheet: View {
    let parsed: ParsedExpense
    let categories: [CategoryEntity]
    let onConfirm: (String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var categoryId: String = ""

    var body: some View {
        NavigationView {
            Form {
                Text("Gasto detectado: Q\(String(format: "%.2f", parsed.amount))")
                if let merchant = parsed.merchant {
                    Text("En: \(merchant)").foregroundStyle(.secondary)
                }
                Picker("Categoría", selection: $categoryId) {
                    ForEach(categories, id: \.id) { Text($0.name).tag($0.id) }
                }
            }
            .navigationTitle("¿Agregarlo?")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Agregar") { onConfirm(categoryId) }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Descartar") { dismiss() }
                }
            }
            .onAppear { categoryId = parsed.guessedCategoryId }
        }
    }
}

extension Color {
    init(hex: String) {
        var sanitized = hex.trimmingCharacters(in: .whitespacesAndNewlines)
        sanitized = sanitized.replacingOccurrences(of: "#", with: "")
        var rgb: UInt64 = 0
        Scanner(string: sanitized).scanHexInt64(&rgb)
        let r = Double((rgb >> 16) & 0xFF) / 255
        let g = Double((rgb >> 8) & 0xFF) / 255
        let b = Double(rgb & 0xFF) / 255
        self.init(red: r, green: g, blue: b)
    }
}
