import AppIntents

struct StopSceneIntent: AppIntent {
    static let title: LocalizedStringResource = "Stop Scene"
    static let description = IntentDescription("Stops the current scene on a hub.")

    @Parameter(title: "Hub")
    var hub: HubEntity

    init() {}

    init(hub: HubEntity) {
        self.hub = hub
    }

    static var parameterSummary: some ParameterSummary {
        Summary("Stop the current scene on \(\.$hub)")
    }

    func perform() async throws -> some IntentResult {
        try await hub.withApi { try await $0.stopCurrentScene() }
        return .result()
    }
}
