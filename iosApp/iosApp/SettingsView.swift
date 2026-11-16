import SwiftUI

struct SettingsView: View {

    @Environment(HubSession.self) private var session

    var body: some View {
        NavigationStack {
            List {
                Section {
                    NavigationLink {
                        ConnectedHubsList()
                    } label: {
                        Label("Connected Hubs", systemImage: "server.rack")
                    }
                }

                Section {
                    comingSoon("Icons", systemImage: "photo")
                    NavigationLink {
                        BluetoothDevicesView()
                    } label: {
                        Label("Bluetooth Devices", systemImage: "point.3.connected.trianglepath.dotted")
                    }
                    NavigationLink {
                        ManagedListView(
                            title: "Commands",
                            noun: "command",
                            executeLabel: "Send",
                            load: session.loadCommands,
                            itemId: { $0.id },
                            itemName: { $0.name },
                            itemSubtitle: { "\($0.device?.name ?? "No device") - \($0.commandGroup.displayName)" },
                            execute: session.sendCommand,
                            delete: session.deleteCommand
                        )
                    } label: {
                        Label("Commands", systemImage: "terminal")
                    }
                    NavigationLink {
                        ManagedListView(
                            title: "Macros",
                            noun: "macro",
                            executeLabel: "Execute",
                            load: session.loadMacros,
                            itemId: { $0.id },
                            itemName: { $0.name ?? "Unnamed Macro" },
                            itemSubtitle: {
                                let count = $0.commandIds?.count ?? 0
                                return count == 1 ? "1 command" : "\(count) commands"
                            },
                            execute: session.sendMacro,
                            delete: session.deleteMacro
                        )
                    } label: {
                        Label("Macros", systemImage: "command")
                    }
                }
            }
            .navigationTitle("Settings")
            .toolbarTitleDisplayMode(.inlineLarge)
        }
    }

    private func comingSoon(_ title: String, systemImage: String) -> some View {
        LabeledContent {
            Text("Coming soon")
        } label: {
            Label(title, systemImage: systemImage)
        }
        .foregroundStyle(.secondary)
    }
}
