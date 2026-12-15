import AppIntents

struct StartSceneIntent: AppIntent {
    static let title: LocalizedStringResource = "Start Scene"
    static let description = IntentDescription("Starts a scene on a hub.")

    @Parameter(title: "Hub")
    var hub: HubEntity

    @Parameter(title: "Scene")
    var scene: SceneEntity

    init() {}

    init(hub: HubEntity, scene: SceneEntity) {
        self.hub = hub
        self.scene = scene
    }

    static var parameterSummary: some ParameterSummary {
        Summary("Start \(\.$scene) on \(\.$hub)")
    }

    func perform() async throws -> some IntentResult {
        let id = Int32(scene.sceneId)
        try await hub.withApi { try await $0.startScene(id: id) }
        return .result()
    }
}
