import SharedLogic
import SwiftUI
import EasyErrorHandling

@main
struct iOSApp: App {
    @Environment(\.scenePhase) private var scenePhase

    @State private var session: HubSession
    @State private var tappedErrorToast: ErrorToast?

    init() {
        let repository = HubRepository(store: AppleKeyValueStore(suiteName: AppGroup.identifier))
        _session = State(initialValue: HubSession(repository: repository))
        ActivityTokenObserver.start()
    }

    var body: some SwiftUI.Scene {
        WindowGroup {
            RootView()
                .withErrorHandling {
                    self.tappedErrorToast = $0
                }
                .sheet(item: self.$tappedErrorToast) { tappedToast in
                    ErrorHandlingSheet(toast: tappedToast)
                }
                .environment(session)
                .onChange(of: scenePhase, initial: true) {
                    if scenePhase == .active {
                        ReloadAllWidgetsIntent.reloadAll()
                        if #available(iOS 18.0, *) { Task { await RelayRegistrar.refreshControlTokens() } }
                        Task { await ActivityAssets.refreshAll() }
                    }
                }
                .onChange(of: session.currentSceneStatus.map { "\($0.currentScene?.id?.intValue ?? -1) \($0.sceneStatus)" }) { old, new in
                    if scenePhase == .active, old != nil, new != nil { ReloadAllWidgetsIntent.reloadAll() }
                }
        }
    }
}
