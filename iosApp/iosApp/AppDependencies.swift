import Observation
import SharedLogic

/// App-wide shared-logic objects. Created once, injected via `.environment`.
@Observable
final class AppDependencies {

    let repository: HubRepository
    let handler: HubConnectionHandler

    init() {
        let repository = HubRepository(store: AppleKeyValueStore(suiteName: nil))
        self.repository = repository
        self.handler = HubConnectionHandler(repository: repository)
    }
}
