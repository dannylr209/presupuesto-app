import Foundation
import shared

/// Punto de acceso único a `PresupuestoRepository` para código que no vive dentro de
/// una `View` SwiftUI (como `AddExpenseIntent`, invocado por Siri/Atajos). Reusa un
/// `CoroutineScope` que vive mientras dure el proceso: los métodos de
/// `PresupuestoRepository` (como `addManualExpense`) no son `suspend` — lanzan la
/// escritura en el scope y retornan al toque — así que si creáramos un scope nuevo y
/// lo canceláramos apenas termina `perform()`, podríamos cortar la escritura a mitad
/// de camino. Compartiendo este scope de larga vida (el mismo patrón que ya usa
/// `AppViewModel` para la UI) esa carrera desaparece.
enum SharedRepository {
    static let scope = FlowBridgeKt.createRepositoryScope()
    static let instance = PresupuestoRepository(scope: scope)
}
