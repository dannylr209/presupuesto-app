import AppIntents
import shared

/// Lo más cercano a la "automatización" de Android que Apple permite: no existe una
/// API para que una app lea las notificaciones de otra (por eso no hay nada como
/// `BankNotificationListenerService` acá), pero con esto el usuario puede decirle a
/// Siri "Agregar gasto con Presupuesto" (o armar un Atajo) para registrar uno rápido
/// sin abrir la app — o pegar el texto completo de la notificación para que se
/// analice igual que en la pantalla de "Pegar texto de notificación".
struct AddExpenseIntent: AppIntent {
    static var title: LocalizedStringResource = "Agregar gasto"
    static var description = IntentDescription(
        "Agrega un gasto a Presupuesto, o analiza el texto de una notificación bancaria pegada/compartida."
    )

    @Parameter(title: "Monto")
    var amount: Double?

    @Parameter(title: "Categoría")
    var categoryId: String?

    @Parameter(title: "Descripción")
    var desc: String?

    @Parameter(title: "Texto de notificación (opcional, en vez del monto)")
    var notificationText: String?

    @MainActor
    func perform() async throws -> some IntentResult & ProvidesDialog {
        // Reusa el repositorio/scope de toda la app (ver `SharedRepository.swift`):
        // `addManualExpense`/`confirmParsedExpense` no son `suspend`, lanzan la
        // escritura en el scope y retornan al toque, así que un scope propio creado y
        // cancelado dentro de este mismo `perform()` podría cortar esa escritura a
        // mitad de camino.
        let repo = SharedRepository.instance

        if let text = notificationText, !text.isEmpty {
            guard let parsed = repo.parseNotificationText(text: text) else {
                return .result(dialog: "No encontré ningún monto en ese texto.")
            }
            repo.confirmParsedExpense(parsed: parsed, categoryId: parsed.guessedCategoryId)
            return .result(dialog: "Agregado: Q\(String(format: "%.2f", parsed.amount))")
        }

        guard let amount, amount > 0 else {
            return .result(dialog: "Decime el monto del gasto.")
        }
        let category = categoryId ?? "otros"
        repo.addManualExpense(amount: amount, categoryId: category, desc: desc ?? "", accountId: nil)
        return .result(dialog: "Gasto de Q\(String(format: "%.2f", amount)) agregado.")
    }
}

struct PresupuestoShortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: AddExpenseIntent(),
            phrases: [
                "Agregar gasto con \(.applicationName)",
                "Agregar un gasto en \(.applicationName)"
            ],
            shortTitle: "Agregar gasto",
            systemImageName: "plus.circle"
        )
    }
}
