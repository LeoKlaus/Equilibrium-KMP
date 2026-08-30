import SharedLogic
import SwiftUI

/// Mirrors `EquilibriumApp`: onboarding until a hub is connected, then the main app.
struct RootView: View {

    @Environment(HubSession.self) private var session
    @State private var hasHub = false

    var body: some View {
        Group {
            if hasHub {
                ContentView()
            } else {
                DiscoverHubsView(onConnected: { hasHub = true })
            }
        }
        .onAppear {
            hasHub = session.currentHub != nil
        }
    }
}
