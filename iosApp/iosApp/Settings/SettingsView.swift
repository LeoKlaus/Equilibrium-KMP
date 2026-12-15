import SwiftUI

struct SettingsView: View {

    @AppStorage("invertImagesInDarkMode", store: UserDefaults(suiteName: AppGroup.identifier)) private var invertImagesInDarkMode = true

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

                Section {
                    Toggle("Invert Images in Dark Mode", systemImage: "circle.lefthalf.filled.righthalf.striped.horizontal", isOn: $invertImagesInDarkMode)
                } footer: {
                    Text("Inverts all images for scenes and devices while in dark mode (especially useful for black & white icons).")
                }
            }
            .navigationTitle("Settings")
            .toolbarTitleDisplayMode(.inlineLarge)
        }
    }
}
