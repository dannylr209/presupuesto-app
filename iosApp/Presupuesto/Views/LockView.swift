import SwiftUI
import LocalAuthentication

/// Equivalente a `LockScreen.kt` en Android: pide Face ID/Touch ID (o el código del
/// iPhone como respaldo) antes de mostrar el contenido real de la app. Si el celular
/// no tiene ninguna forma de autenticación configurada, deja pasar directo.
struct LockView: View {
    let onUnlocked: () -> Void
    @State private var errorMessage: String?

    var body: some View {
        VStack(spacing: 12) {
            Text("🔒").font(.system(size: 48))
            Text("Presupuesto bloqueado").font(.title3.bold())
            if let errorMessage {
                Text(errorMessage).font(.caption).foregroundStyle(.secondary)
            }
            Button("Desbloquear") { authenticate() }
                .buttonStyle(.borderedProminent)
                .padding(.top, 8)
        }
        .padding(24)
        .onAppear { authenticate() }
    }

    private func authenticate() {
        let context = LAContext()
        var authError: NSError?
        let policy: LAPolicy = .deviceOwnerAuthentication // biometría o código del iPhone

        guard context.canEvaluatePolicy(policy, error: &authError) else {
            // No hay forma de autenticar en este dispositivo: no bloqueamos al usuario afuera.
            onUnlocked()
            return
        }

        context.evaluatePolicy(policy, localizedReason: "Usá Face ID, Touch ID o tu código para entrar") { success, error in
            DispatchQueue.main.async {
                if success {
                    onUnlocked()
                } else {
                    errorMessage = error?.localizedDescription ?? "No se reconoció — intentá de nuevo"
                }
            }
        }
    }
}
