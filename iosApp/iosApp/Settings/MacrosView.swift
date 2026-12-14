import SharedLogic
import SwiftUI

struct MacrosView: View {

    @Environment(HubSession.self) private var session

    @State private var creating = false
    @State private var reloads = 0

    var body: some View {
        ManagedListView(
            title: "Macros",
            noun: "macro",
            load: session.loadMacros,
            itemId: { $0.id },
            itemName: { $0.name ?? "Unnamed Macro" },
            delete: session.deleteMacro,
            itemSubtitle: {
                let count = $0.commandIds?.count ?? 0
                return count == 1 ? "1 command" : "\(count) commands"
            },
            executeLabel: "Execute",
            execute: session.sendMacro,
            reloadToken: reloads
        )
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button { creating = true } label: { Label("New macro", systemImage: "plus") }
            }
        }
        .navigationDestination(isPresented: $creating) {
            CreateMacroView { _ in
                creating = false
                reloads += 1
            }
        }
    }
}
