import SwiftUI

/// Placeholder for `Settings/SettingsView.swift`. `ConnectedHubsList`, icons,
/// bluetooth, commands, macros and the dark-mode toggle come later.
struct SettingsView: View {
    var body: some View {
        NavigationStack {
            List {
                Section {
                    Text("Connected Hubs — coming soon")
                        .foregroundStyle(.secondary)
                }
                Section {
                    Text("Icons · Bluetooth · Commands · Macros — coming soon")
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Settings")
            .toolbarTitleDisplayMode(.inlineLarge)
        }
    }
}
