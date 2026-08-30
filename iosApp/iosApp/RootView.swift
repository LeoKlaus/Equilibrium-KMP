import SharedLogic
import SwiftUI

/// Mirrors `EquilibriumApp`: onboarding until a hub is connected, then the main app.
struct RootView: View {

    @Environment(AppDependencies.self) private var deps
    @State private var hasHub = false

    var body: some View {
        Group {
            if hasHub {
                ConnectedPlaceholderView()
            } else {
                DiscoverHubsView(onConnected: { hasHub = true })
            }
        }
        .onAppear {
            hasHub = (deps.handler.currentHub.value as? DiscoveredService) != nil
        }
    }
}

/// Temporary stand-in for the Scenes/Devices/Settings tab view.
struct ConnectedPlaceholderView: View {

    @Environment(AppDependencies.self) private var deps

    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: "checkmark.circle.fill")
                .font(.largeTitle)
                .foregroundStyle(.green)
            Text("Connected")
                .font(.headline)
            if let hub = deps.handler.currentHub.value as? DiscoveredService {
                Text(verbatim: "\(hub.name) — \(hub.host):\(hub.port)")
                    .foregroundStyle(.secondary)
            }
            Text("Main app UI comes next.")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
        .padding()
    }
}
