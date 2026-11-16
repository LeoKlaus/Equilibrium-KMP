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
                    NavigationLink {
                        IconsView()
                    } label: {
                        Label("Icons", systemImage: "photo")
                    }
                    NavigationLink {
                        BluetoothDevicesView()
                    } label: {
                        Label("Bluetooth Devices", systemImage: "point.3.connected.trianglepath.dotted")
                    }
                    NavigationLink {
                        CommandsView()
                    } label: {
                        Label("Commands", systemImage: "terminal")
                    }
                    NavigationLink {
                        MacrosView()
                    } label: {
                        Label("Macros", systemImage: "command")
                    }
                }
            }
            .navigationTitle("Settings")
            .toolbarTitleDisplayMode(.inlineLarge)
        }
    }
}
