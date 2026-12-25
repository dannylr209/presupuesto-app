import SwiftUI
import Charts
import shared

struct HistoryView: View {
    @EnvironmentObject var vm: AppViewModel
    @State private var csvURL: URL?

    private var symbol: String { vm.state.mainCurrencySymbol }

    private var monthly: [MonthSpend] { vm.state.spentByMonthList(lastN: 6) }

    private var byCategory: [(CategoryEntity, Double)] {
        vm.state.categories.map { ($0, vm.state.spentFor(categoryId: $0.id)) }
            .filter { $0.1 > 0 }
    }

    var body: some View {
        NavigationView {
            List {
                Section("Últimos 6 meses") {
                    if monthly.isEmpty {
                        Text("Todavía no hay historial").foregroundStyle(.secondary)
                    } else {
                        Chart(monthly, id: \.monthKey) { item in
                            BarMark(
                                x: .value("Mes", item.monthKey),
                                y: .value("Gasto", item.amount)
                            )
                        }
                        .frame(height: 200)
                    }
                }

                Section("Este mes por categoría") {
                    if byCategory.isEmpty {
                        Text("Todavía no hay gastos este mes").foregroundStyle(.secondary)
                    }
                    ForEach(byCategory, id: \.0.id) { category, amount in
                        HStack {
                            Circle().fill(Color(hex: category.colorHex)).frame(width: 10, height: 10)
                            Text(category.name)
                            Spacer()
                            Text("\(symbol)\(String(format: "%.2f", amount))")
                        }
                    }
                }

                Section {
                    Button("Exportar y compartir CSV") { csvURL = writeCsv() }
                }
            }
            .navigationTitle("Historial")
            .sheet(item: Binding(
                get: { csvURL.map { ShareableURL(url: $0) } },
                set: { csvURL = $0?.url }
            )) { wrapper in
                ActivityView(activityItems: [wrapper.url])
            }
        }
    }

    private func writeCsv() -> URL? {
        let csvText = vm.repo.exportCsv()
        let dir = FileManager.default.temporaryDirectory
        let url = dir.appendingPathComponent("presupuesto_gastos.csv")
        do {
            try csvText.write(to: url, atomically: true, encoding: .utf8)
            return url
        } catch {
            return nil
        }
    }
}

private struct ShareableURL: Identifiable {
    let url: URL
    var id: String { url.absoluteString }
}

/// `UIActivityViewController` envuelto para SwiftUI (no hay un "share sheet" de
/// archivos nativo más simple antes de iOS 16's `ShareLink`, y así funciona también
/// para quien compile con un SDK algo más viejo).
private struct ActivityView: UIViewControllerRepresentable {
    let activityItems: [Any]

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: activityItems, applicationActivities: nil)
    }

    func updateUIViewController(_ uiViewController: UIActivityViewController, context: Context) {}
}
