import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `BonjourDiscovery/DiscoverHubsView.swift`, on top of the shared
/// `HubConnectionHandler` + `BonjourHubDiscovery`.
struct DiscoverHubsView: View {

    @Environment(\.dismiss) var dismiss
    
    @EnvironmentObject var errorHandler: ErrorHandler
    @Environment(HubSession.self) private var session
    @StateObject private var discovery = BonjourHubDiscovery()

    @State private var isTestingConnection = false
    @State private var loadingLong = false
    @State private var manualConfiguration = false

    @State private var name = "Equilibrium"
    @State private var host = ""
    @State private var port = "8000"

    var body: some View {
        VStack {
            Spacer(minLength: 300)
            if manualConfiguration {
                manualConfigurationPage
            } else {
                browserPage
            }
        }
        .onAppear {
            discovery.start(onServices: { _ in }, onError: { _ in })
            DispatchQueue.main.asyncAfter(deadline: .now() + 5) {
                withAnimation { loadingLong = true }
            }
        }
        .onDisappear { discovery.stop() }
    }

    private var browserPage: some View {
        VStack {
            Text("Discovered Hubs:")
                .font(.headline)
            ScrollView {
                if discovery.services.isEmpty {
                    VStack {
                        Text(loadingLong
                             ? "This is taking longer than expected. If you know your instance IP and port, use the manual configuration option below."
                             : "Looking for Equilibrium instances in your network...")
                            .padding(.horizontal)
                        ProgressView()
                    }
                    .foregroundStyle(.secondary)
                }
                ForEach(discovery.services, id: \.id) { service in
                    let isConnected = isAlreadyConnected(service)
                    Button {
                        connect(name: service.name, host: service.host, port: Int(service.port))
                    } label: {
                        DiscoveredServiceView(service: service, isConnected: isConnected)
                    }
                    .padding()
                    .disabled(isTestingConnection || isConnected)
                }
            }
            Button("Manual configuration") {
                withAnimation { manualConfiguration.toggle() }
            }
            .buttonStyle(.bordered)
        }
    }

    private func isAlreadyConnected(_ service: DiscoveredService) -> Bool {
        session.currentHub != nil && session.savedHubs.contains { $0.id == service.id }
    }

    private var manualConfigurationPage: some View {
        VStack {
            VStack {
                VStack(alignment: .leading, spacing: 0) {
                    Text("Name:")
                        .foregroundStyle(.secondary)
                        .font(.footnote)
                        .padding(.leading, 5)
                    TextField("Name", text: $name)
                        .textFieldStyle(.roundedBorder)
                }
                HStack {
                    VStack(alignment: .leading, spacing: 0) {
                        Text("Host:")
                            .foregroundStyle(.secondary)
                            .font(.footnote)
                            .padding(.leading, 5)
                        TextField("192.168.0.123", text: $host)
                            .textFieldStyle(.roundedBorder)
                            .autocorrectionDisabled()
                        #if os(iOS)
                            .textInputAutocapitalization(.never)
                        #endif
                    }
                    VStack(alignment: .leading, spacing: 0) {
                        Text("Port:")
                            .foregroundStyle(.secondary)
                            .font(.footnote)
                            .padding(.leading, 5)
                        TextField("Port", text: $port)
                            .textFieldStyle(.roundedBorder)
                            .frame(maxWidth: 80)
                        #if os(iOS)
                            .keyboardType(.numberPad)
                        #endif
                    }
                }
            }
            .padding()
            HStack {
                Button("Back") {
                    withAnimation { manualConfiguration.toggle() }
                }
                .buttonStyle(.bordered)
                Button("Connect") {
                    connect(name: name, host: host, port: Int(port) ?? 8000)
                }
                .buttonStyle(.borderedProminent)
                .disabled(isTestingConnection || host.isEmpty)
            }
        }
    }

    private func connect(name: String, host: String, port: Int) {
        isTestingConnection = true
        Task {
            do {
                let service = DiscoveredService(name: name, host: host, port: Int32(port))
                _ = try await session.testConnection(service)
                session.switchToHub(service)
                isTestingConnection = false
                self.dismiss()
            } catch {
                isTestingConnection = false
                errorHandler.handle(error, while: "Testing connection to the hub")
            }
        }
    }
}
