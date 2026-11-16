import SwiftUI

struct SettingsView: View {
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
                    comingSoon("Bluetooth Devices", systemImage: "point.3.connected.trianglepath.dotted")
                    comingSoon("Commands", systemImage: "terminal")
                    NavigationLink {
                        MacroListView()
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
