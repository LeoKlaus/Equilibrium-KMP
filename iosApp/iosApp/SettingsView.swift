import SwiftUI

/// Ported from `Settings/SettingsView.swift`. Connected Hubs works; icons, bluetooth
/// devices, commands and macros arrive with their ports (shown as disabled rows), and
/// so does the "invert images in dark mode" toggle.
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
                    comingSoon("Macros", systemImage: "command")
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
