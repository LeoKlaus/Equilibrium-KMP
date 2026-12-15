import AppIntents
import SharedLogic
import SwiftUI
import WidgetKit

/// A command as picked in the control's configuration; see `ControlSceneEntity` for why it is separate.
@available(iOS 18.0, *)
struct ControlCommandEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Command"
    static let defaultQuery = ControlCommandQuery()

    let id: String
    let commandId: Int
    let name: String
    let deviceName: String?
    let symbol: String?

    init?(_ command: Command, deviceName: String? = nil) {
        guard let id = command.id?.intValue else { return nil }
        self.id = String(id)
        commandId = id
        name = command.name
        self.deviceName = deviceName
        symbol = command.button.symbolKey
    }

    var displayRepresentation: DisplayRepresentation {
        if let deviceName {
            DisplayRepresentation(title: "\(name)", subtitle: "\(deviceName)")
        } else {
            DisplayRepresentation(title: "\(name)")
        }
    }
}

@available(iOS 18.0, *)
struct ControlDeviceEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Device"
    static let defaultQuery = ControlDeviceQuery()

    let id: String
    let deviceId: Int
    let name: String

    init?(_ device: Device) {
        guard let id = device.id?.intValue else { return nil }
        self.id = String(id)
        deviceId = id
        name = device.name
    }

    private init() {
        id = "none"
        deviceId = -1
        name = "No device"
    }

    /// An optional parameter can't be cleared once set, so "no device" is an entry of its own.
    static let none = ControlDeviceEntity()

    var isNone: Bool { id == Self.none.id }

    var displayRepresentation: DisplayRepresentation {
        isNone
            ? DisplayRepresentation(title: "No device", subtitle: "Commands without a device")
            : DisplayRepresentation(title: "\(name)")
    }
}

@available(iOS 18.0, *)
struct ControlDeviceQuery: EntityQuery {
    @IntentParameterDependency<CommandControlConfiguration>(\.$hub)
    var configuration

    private func devices() async throws -> [ControlDeviceEntity] {
        guard let hub = configuration?.hub else { throw IntentFailure.noHubSelected }
        return [.none] + (try await hub.withApi { try await $0.devices() }.compactMap(ControlDeviceEntity.init))
    }

    func entities(for identifiers: [String]) async throws -> [ControlDeviceEntity] {
        try await devices().filter { identifiers.contains($0.id) }
    }

    func suggestedEntities() async throws -> [ControlDeviceEntity] {
        try await devices()
    }
}

/// The chosen device's commands, or the hub's standalone commands when no device is chosen.
@available(iOS 18.0, *)
struct ControlCommandQuery: EntityQuery {
    @IntentParameterDependency<CommandControlConfiguration>(\.$hub)
    var hubConfiguration

    @IntentParameterDependency<CommandControlConfiguration>(\.$device)
    var deviceConfiguration

    private func commands() async throws -> [ControlCommandEntity] {
        guard let hub = hubConfiguration?.hub else { throw IntentFailure.noHubSelected }
        let deviceId = deviceConfiguration?.device.isNone == false ? deviceConfiguration.map { Int32($0.device.deviceId) } : nil
        return try await hub.withApi { api in
            guard let deviceId else {
                return try await api.standaloneCommands().compactMap { ControlCommandEntity($0) }
            }
            let device = try await api.devices().first { $0.id?.int32Value == deviceId }
            return (device?.commands ?? []).compactMap { ControlCommandEntity($0, deviceName: device?.name) }
        }
    }

    func entities(for identifiers: [String]) async throws -> [ControlCommandEntity] {
        try await commands().filter { identifiers.contains($0.id) }
    }

    func suggestedEntities() async throws -> [ControlCommandEntity] {
        try await commands()
    }
}

@available(iOS 18.0, *)
struct CommandControlConfiguration: ControlConfigurationIntent {
    static let title: LocalizedStringResource = "Command"

    @Parameter(title: "Hub")
    var hub: HubEntity?

    @Parameter(title: "Device", description: "Leave empty to pick a command that doesn't belong to a device.")
    var device: ControlDeviceEntity?

    @Parameter(title: "Command")
    var command: ControlCommandEntity?

    static var parameterSummary: some ParameterSummary {
        Summary("\(\.$command) on \(\.$device) via \(\.$hub)")
    }
}

/// Takes a plain id so the system doesn't need to look the command up again when the control is pressed.
@available(iOS 18.0, *)
struct SendControlCommandIntent: AppIntent {
    static let title: LocalizedStringResource = "Send Command"

    @Parameter(title: "Hub")
    var hub: HubEntity?

    @Parameter(title: "Command ID")
    var commandId: Int

    init() {}

    init(hub: HubEntity?, commandId: Int) {
        self.hub = hub
        self.commandId = commandId
    }

    func perform() async throws -> some IntentResult {
        guard let hub else { throw IntentFailure.noHubSelected }
        let id = Int32(commandId)
        try await hub.withApi { try await $0.sendCommand(id: id) }
        return .result()
    }
}

@available(iOS 18.0, *)
struct CommandControl: ControlWidget {
    var body: some ControlWidgetConfiguration {
        AppIntentControlConfiguration(kind: "me.wehrfritz.equilibrium.Command", intent: CommandControlConfiguration.self) { configuration in
            ControlWidgetButton(
                action: SendControlCommandIntent(hub: configuration.hub, commandId: configuration.command?.commandId ?? 0)
            ) {
                Label(
                    configuration.command?.name ?? "Command",
                    systemImage: SlotSymbols.shared.find(key: configuration.command?.symbol)?.sfSymbol ?? "circle"
                )
            }
            .disabled(configuration.hub == nil || configuration.command == nil)
        }
        .displayName("Command")
        .description("Sends a command each time it is pressed.")
        .promptsForUserConfiguration()
    }
}
