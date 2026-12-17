import AppIntents

struct SendCommandByIdIntent: AppIntent {
    static let title: LocalizedStringResource = "Send Command by ID"
    static let isDiscoverable = false

    @Parameter(title: "Hub")
    var hub: HubEntity

    @Parameter(title: "Command ID")
    var commandId: Int

    init() {}

    init(hub: HubEntity, commandId: Int) {
        self.hub = hub
        self.commandId = commandId
    }

    func perform() async throws -> some IntentResult {
        let id = Int32(commandId)
        try await hub.withApi { try await $0.sendCommand(id: id) }
        return .result()
    }
}
