import SharedLogic
import SwiftUI

struct CommandsView: View {

    @Environment(HubSession.self) private var session

    var body: some View {
        ManagedListView(
            title: "Commands",
            noun: "command",
            load: session.loadCommands,
            itemId: { $0.id },
            itemName: { $0.name },
            delete: session.deleteCommand,
            itemSubtitle: { "\($0.device?.name ?? "No device") - \($0.commandGroup.displayName)" },
            executeLabel: "Send",
            execute: session.sendCommand
        )
    }
}
