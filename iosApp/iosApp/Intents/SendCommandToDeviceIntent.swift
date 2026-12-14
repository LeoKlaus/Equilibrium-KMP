import AppIntents

struct SendCommandToDeviceIntent: AppIntent {
    static let title: LocalizedStringResource = "Send Command to Device"
    static let description = IntentDescription("Sends one of a device's commands.")

    @Parameter(title: "Hub")
    var hub: HubEntity

    @Parameter(title: "Device")
    var device: DeviceEntity

    @Parameter(title: "Command")
    var command: CommandEntity

    static var parameterSummary: some ParameterSummary {
        Summary("Send \(\.$command) to \(\.$device) via \(\.$hub)")
    }

    func perform() async throws -> some IntentResult {
        let id = Int32(command.commandId)
        try await hub.withApi { try await $0.sendCommand(id: id) }
        return .result()
    }
}
