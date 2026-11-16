import SharedLogic
import SwiftUI

/// Mirrors `EquilibriumApp`: onboarding until a hub is connected, then the main app.
struct RootView: View {

    @Environment(HubSession.self) private var session

    var body: some View {
        Group {
            if session.currentHub != nil {
                ContentView()
            } else {
                DiscoverHubsView()
            }
        }
        .task { await session.observe() }
    }
}
