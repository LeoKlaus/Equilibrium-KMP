import AppIntents
import SharedLogic

struct HubEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Hub"
    static let defaultQuery = HubQuery()

    let id: String
    let name: String
    let host: String
    let port: Int

    init(_ service: DiscoveredService) {
        id = service.id
        name = service.name
        host = service.host
        port = Int(service.port)
    }

    var displayRepresentation: DisplayRepresentation {
        DisplayRepresentation(title: "\(name)", subtitle: "\(host):\(port)")
    }

    var service: DiscoveredService {
        DiscoveredService(name: name, host: host, port: Int32(port))
    }

    /// Runs [body] against this hub and closes the connection afterwards.
    func withApi<T>(_ body: (HubShortcutsApi) async throws -> T) async throws -> T {
        let api = HubShortcutsApi(service: service)
        defer { api.close() }
        return try await body(api)
    }
}

struct HubQuery: EntityQuery {
    // A fresh repository per call reads what the app last saved to the shared group.
    private func hubs() -> (all: [DiscoveredService], current: DiscoveredService?) {
        let repository = HubRepository(store: AppleKeyValueStore(suiteName: AppGroup.identifier))
        return (repository.hubs.value, repository.currentHub.value)
    }

    func entities(for identifiers: [String]) async throws -> [HubEntity] {
        hubs().all.filter { identifiers.contains($0.id) }.map(HubEntity.init)
    }

    func suggestedEntities() async throws -> [HubEntity] {
        hubs().all.map(HubEntity.init)
    }

    func defaultResult() async -> HubEntity? {
        let hubs = hubs()
        return (hubs.current ?? hubs.all.first).map(HubEntity.init)
    }
}

enum IntentFailure: LocalizedError {
    case noHubSelected

    var errorDescription: String? {
        switch self {
        case .noHubSelected: "Select a hub first."
        }
    }
}
