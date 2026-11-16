import SharedLogic
import SwiftUI

struct MacrosView: View {

    @Environment(HubSession.self) private var session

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
            execute: session.sendMacro
        )
    }
}
