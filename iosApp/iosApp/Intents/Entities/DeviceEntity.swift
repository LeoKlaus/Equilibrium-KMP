import AppIntents
import SharedLogic

struct DeviceEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Device"
    static let defaultQuery = DeviceQuery()

    let id: String
    let deviceId: Int
    let name: String
    let model: String

    init?(_ device: Device) {
        guard let id = device.id?.intValue else { return nil }
        self.id = String(id)
        deviceId = id
        name = device.name
        model = [device.manufacturer, device.model].compactMap { $0 }.joined(separator: " ")
    }

    var displayRepresentation: DisplayRepresentation {
        model.isEmpty
            ? DisplayRepresentation(title: "\(name)")
            : DisplayRepresentation(title: "\(name)", subtitle: "\(model)")
    }
}

struct DeviceQuery: EntityQuery {
    @IntentParameterDependency<SendCommandToDeviceIntent>(\.$hub)
    var sendCommandToDeviceIntent

    private func devices() async throws -> [DeviceEntity] {
        guard let hub = sendCommandToDeviceIntent?.hub else { throw IntentFailure.noHubSelected }
        return try await hub.withApi { try await $0.devices() }.compactMap(DeviceEntity.init)
    }

    func entities(for identifiers: [String]) async throws -> [DeviceEntity] {
        try await devices().filter { identifiers.contains($0.id) }
    }

    func suggestedEntities() async throws -> [DeviceEntity] {
        try await devices()
    }
}
