import SwiftUI
import shared

struct SettingsView: View {
    @EnvironmentObject var vm: AppViewModel
    @State private var showAddAccount = false
    @State private var editingAccount: AccountEntity?
    @State private var showResetConfirm = false

    private let currencies: [CurrencyOption] = CurrencyKt.SUPPORTED_CURRENCIES

    var body: some View {
        NavigationView {
            Form {
                Section("Moneda principal") {
                    Picker("Moneda", selection: Binding(
                        get: { vm.state.mainCurrencyCode },
                        set: { vm.repo.setMainCurrencyCode(code: $0) }
                    )) {
                        ForEach(currencies, id: \.code) { option in
                            Text(option.label).tag(option.code)
                        }
                    }
                }

                Section("Cuentas") {
                    ForEach(vm.state.accounts, id: \.id) { account in
                        Button {
                            editingAccount = account
                        } label: {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(account.name)
                                    Text(account.type).font(.caption).foregroundStyle(.secondary)
                                }
                                Spacer()
                                Text("\(currencySymbolForKt(account.currencyCode))\(String(format: "%.2f", account.balance))")
                            }
                        }
                        .swipeActions {
                            Button("Eliminar", role: .destructive) { vm.repo.deleteAccount(account: account) }
                        }
                    }
                    Button("+ Agregar cuenta") { showAddAccount = true }
                }

                Section("Bloqueo") {
                    Toggle("Pedir Face ID / Touch ID / código al abrir", isOn: Binding(
                        get: { vm.state.appLockEnabled },
                        set: { vm.repo.setAppLockEnabled(enabled: $0) }
                    ))
                }

                Section("Detección automática de gastos") {
                    Text("""
                    iOS no permite que ninguna app lea las notificaciones de otras apps \
                    (ni siquiera las del banco) — es una restricción de privacidad de Apple, \
                    no algo que esta app pueda evitar.

                    Por eso, acá el registro es manual: pegá el texto de la notificación en \
                    "Pegar texto de notificación" (pestaña Presupuesto), o agregá el gasto a mano. \
                    También podés decirle a Siri "Agregar gasto con Presupuesto" para registrar uno \
                    rápido por voz.
                    """)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                }

                Section {
                    Button("Reiniciar todo (borra gastos del mes e ingreso)", role: .destructive) {
                        showResetConfirm = true
                    }
                }
            }
            .navigationTitle("Ajustes")
            .sheet(isPresented: $showAddAccount) {
                AccountSheet(account: nil, currencies: currencies) { name, type, currency, balance in
                    vm.repo.addAccount(name: name, type: type, currencyCode: currency, initialBalance: balance)
                }
            }
            .sheet(item: $editingAccount) { account in
                AccountSheet(account: account, currencies: currencies) { _, _, _, balance in
                    vm.repo.updateAccountBalance(account: account, newBalance: balance)
                }
            }
            .alert("¿Reiniciar todo?", isPresented: $showResetConfirm) {
                Button("Reiniciar", role: .destructive) { vm.repo.resetAll() }
                Button("Cancelar", role: .cancel) {}
            } message: {
                Text("Esto borra los gastos del mes actual y pone el ingreso en cero. Las deudas, metas y cuentas no se tocan.")
            }
        }
    }

    private func currencySymbolForKt(_ code: String) -> String {
        CurrencyKt.currencySymbolFor(code: code)
    }
}

extension AccountEntity: Identifiable {}

private struct AccountSheet: View {
    let account: AccountEntity?
    let currencies: [CurrencyOption]
    /// Para una cuenta nueva: (nombre, tipo, moneda, saldo inicial).
    /// Para editar: solo cambia el saldo; nombre/tipo/moneda llegan vacíos/ignorados.
    let onSave: (String, String, String, Double) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var type = AccountEntityKt.DEFAULT_ACCOUNT_TYPES.first ?? "Efectivo"
    @State private var currencyCode = "GTQ"
    @State private var balanceText = "0"

    var body: some View {
        NavigationView {
            Form {
                if account == nil {
                    TextField("Nombre", text: $name)
                    Picker("Tipo", selection: $type) {
                        ForEach(AccountEntityKt.DEFAULT_ACCOUNT_TYPES, id: \.self) { Text($0).tag($0) }
                    }
                    Picker("Moneda", selection: $currencyCode) {
                        ForEach(currencies, id: \.code) { Text($0.label).tag($0.code) }
                    }
                }
                TextField(account == nil ? "Saldo inicial" : "Editar saldo", text: $balanceText)
                    .keyboardType(.decimalPad)
            }
            .navigationTitle(account == nil ? "Nueva cuenta" : "Editar saldo")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Guardar") {
                        let balance = Double(balanceText) ?? 0
                        onSave(name, type, currencyCode, balance)
                        dismiss()
                    }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancelar") { dismiss() }
                }
            }
            .onAppear {
                if let account {
                    balanceText = String(format: "%.2f", account.balance)
                }
            }
        }
    }
}
