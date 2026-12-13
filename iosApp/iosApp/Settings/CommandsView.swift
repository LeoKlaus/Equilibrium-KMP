import SharedLogic
import SwiftUI

struct CommandsView: View {

    @Environment(HubSession.self) private var session

    var body: some View {
        CommandListView(
            title: "Commands",
            load: session.loadCommands,
            subtitle: { "\($0.device?.name ?? "No device") - \($0.commandGroup.displayName)" },
            pickDeviceToAdd: true
        )
    }
}

struct CommandListView: View {

    @Environment(HubSession.self) private var session

    let title: String
    let load: () async throws -> [Command]
    let subtitle: (Command) -> String
    var addFor: Device?
    var pickDeviceToAdd = false

    @State private var editing: Command?
    @State private var assistantFor: Device?
    @State private var creating = false
    @State private var devices: [Device] = []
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
            reloadToken: reloads,
            leading: { AnyView(CommandButtonIcon(button: $0.button)) }
        )
        .toolbar {
            if let addFor {
                ToolbarItem(placement: .primaryAction) {
                    Button { assistantFor = addFor } label: { Label("Add commands", systemImage: "plus") }
                }
            } else if pickDeviceToAdd {
                ToolbarItem(placement: .primaryAction) {
                    Menu {
                        Button("New command") { creating = true }
                        Section("Add commands to") {
                            ForEach(devices, id: \.self) { device in
                                Button(device.name) { assistantFor = device }
                            }
                        }
                    } label: {
                        Label("Add commands", systemImage: "plus")
                    }
                }
            }
        }
        .task {
            guard pickDeviceToAdd else { return }
            devices = (try? await session.loadDevices()) ?? []
        }
        .navigationDestination(isPresented: $creating) {
            CreateCommandView(device: nil, group: .other, button: .other, chooseTarget: true) {
                creating = false
                reloads += 1
            }
        }
        .navigationDestination(item: $assistantFor) { device in
            DeviceCommandAssistant(device: device) {
                assistantFor = nil
                reloads += 1
            }
        }
        .navigationDestination(item: $editing) { command in
            CreateCommandView(device: command.device, group: command.commandGroup, button: command.button, existing: command) {
                editing = nil
                reloads += 1
            }
        }
    }
}
