import SwiftUI

struct SettingsView: View {

    @Environment(HubSession.self) private var session

    @State private var webhooksEnabled = false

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
                    if webhooksEnabled {
                        NavigationLink {
                            PushSetupView()
                        } label: {
                            Label("Live Activities & Widgets", systemImage: "bolt.horizontal.circle")
                        }
                        NavigationLink {
                            WebhooksView()
                        } label: {
                            Label("Webhooks", systemImage: "arrow.up.forward.app")
                        }
                    }
                }

                Section {
                    Toggle("Invert Images in Dark Mode", systemImage: "circle.lefthalf.filled.righthalf.striped.horizontal", isOn: $invertImagesInDarkMode)
                } footer: {
                    Text("Inverts all images for scenes and devices while in dark mode (especially useful for black & white icons).")
                }
            }
            .task(id: session.currentHub?.id) {
                webhooksEnabled = (try? await session.webhooksEnabled()) ?? false
            }
            .navigationTitle("Settings")
            .toolbarTitleDisplayMode(.inlineLarge)
        }
    }
}
