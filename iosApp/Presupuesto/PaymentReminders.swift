import Foundation
import UserNotifications
import shared

/// Equivalente a `PaymentReminderWorker.kt` en Android, pero sin trabajo en segundo
/// plano: como esto se vuelve a calcular cada vez que la app pasa a primer plano (ver
/// `RootView`), alcanza con programar notificaciones locales para las fechas exactas
/// de vencimiento — iOS las entrega igual aunque la app no se vuelva a abrir antes.
enum PaymentReminders {

    private static let daysBeforeToWarn = 3

    static func requestAuthorizationIfNeeded() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { _, _ in }
    }

    static func reschedule(debts: [DebtEntity], recurringExpenses: [RecurringExpenseEntity], currencySymbol: String) {
        let center = UNUserNotificationCenter.current()
        center.removeAllPendingNotificationRequests()

        let calendar = Calendar.current
        let today = calendar.component(.day, from: Date())

        for debt in debts where !debt.isPaidOff && (1...31).contains(Int(debt.dueDay)) {
            guard let daysUntil = daysUntilDue(today: today, dueDay: Int(debt.dueDay)), daysUntil <= daysBeforeToWarn else { continue }
            let amount = debt.monthlyPayment > 0 ? debt.monthlyPayment : debt.remaining
            schedule(
                center: center,
                identifier: "debt_\(debt.id)",
                title: "Pago próximo: \(debt.name)",
                body: "Vence \(whenText(daysUntil)) · \(currencySymbol)\(String(format: "%.2f", amount))",
                daysFromNow: daysUntil
            )
        }

        for item in recurringExpenses where item.active && (1...31).contains(Int(item.dayOfMonth)) {
            guard let daysUntil = daysUntilDue(today: today, dueDay: Int(item.dayOfMonth)), daysUntil <= daysBeforeToWarn else { continue }
            schedule(
                center: center,
                identifier: "recurring_\(item.id)",
                title: "Pago próximo: \(item.name)",
                body: "Vence \(whenText(daysUntil)) · \(currencySymbol)\(String(format: "%.2f", item.amount))",
                daysFromNow: daysUntil
            )
        }
    }

    /// `nil` si ya pasó este mes (no molestamos hasta que se acerque el próximo ciclo),
    /// igual que la versión de Android.
    private static func daysUntilDue(today: Int, dueDay: Int) -> Int? {
        dueDay >= today ? dueDay - today : nil
    }

    private static func whenText(_ daysUntil: Int) -> String {
        switch daysUntil {
        case 0: return "hoy"
        case 1: return "mañana"
        default: return "en \(daysUntil) días"
        }
    }

    private static func schedule(center: UNUserNotificationCenter, identifier: String, title: String, body: String, daysFromNow: Int) {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default

        var dateComponents = Calendar.current.dateComponents([.year, .month, .day], from: Date())
        dateComponents.day = (dateComponents.day ?? 1) + daysFromNow
        dateComponents.hour = 9
        dateComponents.minute = 0

        let trigger = UNCalendarNotificationTrigger(dateMatching: dateComponents, repeats: false)
        let request = UNNotificationRequest(identifier: identifier, content: content, trigger: trigger)
        center.add(request, withCompletionHandler: nil)
    }
}
