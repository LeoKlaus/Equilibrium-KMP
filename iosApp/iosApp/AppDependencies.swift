import Observation
import SharedLogic

/// App-wide shared-logic objects. Created once, injected via `.environment`.
@Observable
final class AppDependencies {

    let repository: HubRepository
    let handler: HubConnectionHandler
    let session: HubSession

    @MainActor
    init() {
        let repository = HubRepository(store: AppleKeyValueStore(suiteName: nil))
        let handler = HubConnectionHandler(repository: repository)
        self.repository = repository
        self.handler = handler
        self.session = HubSession(handler: handler)
    }
}
