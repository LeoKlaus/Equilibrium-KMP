import SharedLogic
import SwiftUI

/// On-device smoke test for mDNS discovery + the shared `HubConnectionHandler`.
struct HubTestView: View {

    @StateObject private var discovery = BonjourHubDiscovery()
    @State private var hub = HubConnectionHandler(
        repository: HubRepository(store: AppleKeyValueStore(suiteName: nil))
    )

    @State private var manualHost = ""
    @State private var manualPort = "8000"
    @State private var status = "Idle"
    @State private var busy = false
    @State private var savedHub = "none"

    var body: some View {
        NavigationStack {
            List {
                Section("Saved hub") {
                    Text(savedHub).font(.callout)
                }

                Section("Discovered hubs") {
                    if discovery.services.isEmpty {
                        Label("Searching…", systemImage: "antenna.radiowaves.left.and.right")
                            .foregroundStyle(.secondary)
                    }
                    ForEach(discovery.services, id: \.id) { service in
                        Button {
                            connect(to: service)
                        } label: {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(service.name)
                                Text(verbatim: "\(service.host):\(service.port)")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                        }
                        .disabled(busy)
                    }
                    if let err = discovery.errorText {
                        Text(err).font(.caption).foregroundStyle(.red)
                    }
                }

                Section("Manual") {
                    TextField("Host", text: $manualHost)
                    #if os(iOS)
                        .textInputAutocapitalization(.never)
                    #endif
                        .autocorrectionDisabled()
                    TextField("Port", text: $manualPort)
                    #if os(iOS)
                        .keyboardType(.numberPad)
                    #endif
                    Button("Connect") {
                        connect(to: DiscoveredService(
                            name: "Manual",
                            host: manualHost,
                            port: Int32(manualPort) ?? 8000
                        ))
                    }
                    .disabled(busy || manualHost.isEmpty)
                }

                Section("Result") {
                    if busy { ProgressView() }
                    Text(status)
                        .font(.callout)
                        .foregroundStyle(status.hasPrefix("❌") ? .red : .primary)
                }
            }
            .navigationTitle("Hub Connection Test")
        }
        .onAppear {
            refreshSavedHub()
            discovery.start(onServices: { _ in }, onError: { _ in })
        }
        .onDisappear {
            discovery.stop()
        }
    }

    private func refreshSavedHub() {
        if let s = hub.currentHub.value as? DiscoveredService {
            savedHub = "\(s.name) — \(s.host):\(s.port)"
        } else {
            savedHub = "none"
        }
    }

    private func connect(to service: DiscoveredService) {
        busy = true
        status = "Connecting to \(service.host):\(service.port)…"
        hub.switchToHub(service: service)
        refreshSavedHub()
        Task {
            do {
                let scenes = try await hub.getScenes()
                let devices = try await hub.getDevices()
                status = "✅ \(service.name) — \(scenes.count) scenes, \(devices.count) devices"
            } catch {
                let kotlin = (error as NSError).userInfo["KotlinException"]
                let message = (kotlin as? KotlinThrowable)?.message ?? error.localizedDescription
                status = "❌ \(message)"
            }
            busy = false
        }
    }
}
