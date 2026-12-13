import SharedLogic
import SwiftUI

struct CommandsView: View {

    @Environment(HubSession.self) private var session

    var body: some View {
        CommandListView(
            title: "Commands",
            load: session.loadCommands,
            subtitle: { "\($0.device?.name ?? "No device") - \($0.commandGroup.displayName)" }
        )
    }
}

struct CommandListView: View {

    @Environment(HubSession.self) private var session

    let title: String
    let load: () async throws -> [Command]
    let subtitle: (Command) -> String

    @State private var editing: Command?
    @State private var reloads = 0

    var body: some View {
        ManagedListView(
            title: title,
            noun: "command",
            load: load,
            itemId: { $0.id },
            itemName: { $0.name },
            delete: session.deleteCommand,
            itemSubtitle: subtitle,
            executeLabel: "Send",
            execute: session.sendCommand,
            edit: { editing = $0 },
            reloadToken: reloads
        )
        .navigationDestination(item: $editing) { command in
            CreateCommandView(device: command.device, group: command.commandGroup, button: command.button, existing: command) {
                editing = nil
                reloads += 1
            }
        }
    }
}
