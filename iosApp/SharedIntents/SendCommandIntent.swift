import AppIntents

struct SendCommandIntent: AppIntent {
    static let title: LocalizedStringResource = "Send Command"
    static let description = IntentDescription("Sends a command that doesn't belong to a device.")

    @Parameter(title: "Hub")
    var hub: HubEntity

    @Parameter(title: "Command")
    var command: CommandEntity

    init() {}

    init(hub: HubEntity, command: CommandEntity) {
        self.hub = hub
        self.command = command
    }

    static var parameterSummary: some ParameterSummary {
        Summary("Send \(\.$command) via \(\.$hub)")
    }

    func perform() async throws -> some IntentResult {
        let id = Int32(command.commandId)
        try await hub.withApi { try await $0.sendCommand(id: id) }
        return .result()
    }
}
