import AppIntents
import SharedLogic

struct SceneEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Scene"
    static let defaultQuery = SceneQuery()

    let id: String
    let sceneId: Int
    let name: String
    let devices: String
    let symbol: String?
    let imageId: Int?

    init?(_ scene: SharedLogic.Scene) {
        guard let id = scene.id?.intValue else { return nil }
        self.id = String(id)
        sceneId = id
        name = scene.name ?? "Untitled Scene"
        symbol = scene.symbol
        imageId = scene.image?.id?.intValue ?? scene.imageId?.intValue
        devices = (scene.devices ?? []).map(\.name).joined(separator: ", ")
    }

    var displayRepresentation: DisplayRepresentation {
        devices.isEmpty
            ? DisplayRepresentation(title: "\(name)")
            : DisplayRepresentation(title: "\(name)", subtitle: "\(devices)")
    }
}

struct SceneQuery: EntityQuery {
    @IntentParameterDependency<StartSceneIntent>(\.$hub)
    var startSceneIntent

    @IntentParameterDependency<SelectScenesIntent>(\.$hub)
    var selectScenesIntent

    private func scenes() async throws -> [SceneEntity] {
        guard let hub = startSceneIntent?.hub ?? selectScenesIntent?.hub else { throw IntentFailure.noHubSelected }
        return try await hub.withApi { try await $0.scenes() }.compactMap(SceneEntity.init)
    }

    func entities(for identifiers: [String]) async throws -> [SceneEntity] {
        try await scenes().filter { identifiers.contains($0.id) }
    }

    func suggestedEntities() async throws -> [SceneEntity] {
        try await scenes()
    }
}
