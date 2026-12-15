import AppIntents
import SharedLogic

struct CommandEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Command"
    static let defaultQuery = CommandQuery()

    let id: String
    let commandId: Int
    let name: String
    let deviceName: String?

    /// For commands known only by id, such as those placed in a widget layout.
    init(commandId: Int) {
        id = String(commandId)
        self.commandId = commandId
        name = ""
        deviceName = nil
    }

    init?(_ command: Command, deviceName: String? = nil) {
        guard let id = command.id?.intValue else { return nil }
        self.id = String(id)
        commandId = id
        name = command.name
        self.deviceName = deviceName
    }

    var displayRepresentation: DisplayRepresentation {
        if let deviceName {
            DisplayRepresentation(title: "\(name)", subtitle: "\(deviceName)")
        } else {
            DisplayRepresentation(title: "\(name)")
        }
    }
}

/// Offers the chosen device's commands for "Send a command to a device", otherwise the hub's standalone commands.
struct CommandQuery: EntityQuery {
    @IntentParameterDependency<SendCommandToDeviceIntent>(\.$hub, \.$device)
    var sendCommandToDeviceIntent

    @IntentParameterDependency<SendCommandIntent>(\.$hub)
    var sendCommandIntent

    private func commands() async throws -> [CommandEntity] {
        if let intent = sendCommandToDeviceIntent {
            let deviceId = Int32(intent.device.deviceId)
            let device = try await intent.hub.withApi { try await $0.devices() }.first { $0.id?.int32Value == deviceId }
            return (device?.commands ?? []).compactMap { CommandEntity($0, deviceName: device?.name) }
        }
        guard let hub = sendCommandIntent?.hub else { throw IntentFailure.noHubSelected }
        return try await hub.withApi { try await $0.standaloneCommands() }.compactMap { CommandEntity($0) }
    }

    func entities(for identifiers: [String]) async throws -> [CommandEntity] {
        try await commands().filter { identifiers.contains($0.id) }
    }

    func suggestedEntities() async throws -> [CommandEntity] {
        try await commands()
    }
}
