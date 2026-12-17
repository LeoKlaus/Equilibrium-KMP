import Foundation
import Observation
import SharedLogic

/// The single SwiftUI-facing facade over the shared hub layer.
///
/// Owns the `HubRepository` (hub inventory + selection + persistence) and its
/// `HubConnectionHandler` (the live connection to the current hub). Those Kotlin
/// objects expose `SkieSwiftStateFlow`s; `observe()` — driven from a long-lived
/// `.task {}` — mirrors them into plain `@Observable` properties. Action methods are
/// thin `async throws` pass-throughs. No view needs the repository or handler directly.
@MainActor
@Observable
final class HubSession {

    private let repository: HubRepository
    private let handler: HubConnectionHandler

    private(set) var savedHubs: [DiscoveredService] = []
    private(set) var currentHub: DiscoveredService?
    private(set) var currentSceneStatus: StatusReport?
    private(set) var scenes: [Scene] = []
    private(set) var devices: [Device] = []

    init(repository: HubRepository) {
        self.repository = repository
        self.handler = HubConnectionHandler(repository: repository)
        self.savedHubs = repository.hubs.value
        self.currentHub = repository.currentHub.value
        self.currentSceneStatus = handler.currentSceneStatus.value
        self.scenes = handler.scenes.value
        self.devices = handler.devices.value
    }

    /// Mirrors the shared flows into the observable properties until the calling task is cancelled.
    func observe() async {
        async let hubs: Void = mirror(repository.hubs) { self.savedHubs = $0 }
        async let hub: Void = mirror(repository.currentHub) { self.currentHub = $0 }
        async let status: Void = mirror(handler.currentSceneStatus) { self.currentSceneStatus = $0 }
        async let scenes: Void = mirror(handler.scenes) { self.scenes = $0 }
        async let devices: Void = mirror(handler.devices) { self.devices = $0 }
        _ = await (hubs, hub, status, scenes, devices)
    }

    private func mirror<S: AsyncSequence>(
        _ flow: S,
        _ apply: @escaping @MainActor (S.Element) -> Void,
    ) async {
        do {
            for try await value in flow { apply(value) }
        } catch {
            // flow cancellation / completion — nothing to do
        }
    }

    // MARK: - Hub inventory

    func testConnection(_ service: DiscoveredService) async throws -> ServerInfo {
        try await handler.testConnection(service: service)
    }

    /// Selects [service] as the current hub (adding it to the inventory) and connects.
    func switchToHub(_ service: DiscoveredService) {
        handler.switchToHub(service: service)
    }

    func addHub(_ service: DiscoveredService) {
        repository.addHub(service: service)
    }

    func removeHub(_ service: DiscoveredService) {
        let wasCurrent = repository.currentHub.value?.id == service.id
        let next = repository.hubs.value.first { $0.id != service.id }
        repository.removeHub(service: service)
        if wasCurrent, let next {
            handler.switchToHub(service: next)
        }
    }

    func clearCurrentHub() {
        repository.clearCurrent()
    }

    // MARK: - Status websocket

    func connectToStatusWebsocket() async throws {
        try await handler.connectToStatusWebsocket()
    }

    func closeStatusWebsocket() async throws {
        try await handler.closeStatusWebsocket()
    }

    // MARK: - Scenes

    @discardableResult
    func loadScenes() async throws -> [Scene] { try await handler.getScenes() }

    func scene(_ id: Int32) async throws -> Scene { try await handler.getScene(id: id) }

    @discardableResult
    func createScene(_ scene: Scene) async throws -> Scene { try await handler.createScene(scene: scene) }

    @discardableResult
    func updateScene(_ scene: Scene) async throws -> Scene { try await handler.updateScene(scene: scene) }

    func deleteScene(_ id: Int32) async throws { try await handler.deleteScene(id: id) }

    func startScene(_ id: Int32) async throws { try await handler.startScene(id: id) }
    func stopCurrentScene() async throws { try await handler.stopCurrentScene() }
    func setCurrentScene(_ id: Int32) async throws { try await handler.setCurrentScene(id: id) }

    // MARK: - Macros

    @discardableResult
    func loadMacros() async throws -> [Macro] { try await handler.getMacros() }

    func createMacro(_ macro: Macro) async throws -> Macro { try await handler.createMacro(macro: macro) }

    func sendMacro(_ id: Int32) async throws { try await handler.sendMacro(id: id) }

    func deleteMacro(_ id: Int32) async throws { try await handler.deleteMacro(id: id) }

    // MARK: - Webhooks

    func webhooksEnabled() async throws -> Bool { try await handler.webhooksEnabled().boolValue }

    func loadWebhooks() async throws -> [Webhook] { try await handler.getWebhooks() }

    func createWebhook(_ webhook: Webhook) async throws -> Webhook { try await handler.createWebhook(webhook: webhook) }

    func updateWebhook(_ webhook: Webhook) async throws -> Webhook { try await handler.updateWebhook(webhook: webhook) }

    func deleteWebhook(_ id: Int32) async throws { try await handler.deleteWebhook(id: id) }

    func loadWebhookEvents() async throws -> [String] { try await handler.getWebhookEvents() }

    func loadWebhookPlaceholders() async throws -> [WebhookPlaceholder] { try await handler.getWebhookPlaceholders() }

    // MARK: - Images

    /// Fetches the raw bytes for [id] and bridges the Kotlin `ByteArray` to `Data`.
    func imageData(_ id: Int32) async throws -> Data {
        try await handler.getImage(id: id).toData()
    }

    @discardableResult
    func loadImages() async throws -> [UserImage] { try await handler.getImages() }

    @discardableResult
    func uploadImage(fileName: String, contentType: String, data: Data) async throws -> UserImage {
        try await handler.uploadImage(fileName: fileName, contentType: contentType, bytes: data.toKotlinByteArray())
    }

    func deleteImage(_ id: Int32) async throws { try await handler.deleteImage(id: id) }

    // MARK: - Bluetooth

    @discardableResult
    func loadBleDevices() async throws -> [BleDevice] { try await handler.getBleDevices() }

    func advertiseBle() async throws { try await handler.advertiseBle() }
    func pairBle() async throws { try await handler.pairBle() }
    func connectBleDevice(_ address: String) async throws { try await handler.connectBleDevice(address: address) }
    func disconnectBleDevices() async throws { try await handler.disconnectBleDevices() }

    // MARK: - Devices

    @discardableResult
    func loadDevices() async throws -> [Device] { try await handler.getDevices() }

    func device(_ id: Int32) async throws -> Device { try await handler.getDevice(id: id) }

    @discardableResult
    func createDevice(_ device: Device) async throws -> Device { try await handler.createDevice(device: device) }

    @discardableResult
    func updateDevice(_ device: Device) async throws -> Device { try await handler.updateDevice(device: device) }

    func deleteDevice(_ id: Int32) async throws { try await handler.deleteDevice(id: id) }

    // MARK: - Commands

    @discardableResult
    func loadCommands() async throws -> [Command] { try await handler.getCommands() }

    func sendCommand(_ id: Int32) async throws { try await handler.sendCommand(id: id) }

    func deleteCommand(_ id: Int32) async throws { try await handler.deleteCommand(id: id) }

    @discardableResult
    func createCommand(_ command: Command) async throws -> Command { try await handler.createCommand(command: command) }

    @discardableResult
    func updateCommand(_ command: Command) async throws -> Command { try await handler.updateCommand(command: command) }

    func recordIrCommand(_ command: Command, onResponse: @escaping (IrResponse) -> Void) async throws {
        try await handler.createIrCommand(command: command, onResponse: onResponse)
    }

    // MARK: - Layouts

    func deviceLayout(_ id: Int32) -> LayoutModel { LayoutModel(editor: handler.deviceLayoutEditor(id: id)) }

    func sceneLayout(_ id: Int32) -> LayoutModel { LayoutModel(editor: handler.sceneLayoutEditor(id: id)) }

    /// Whether the status websocket currently reports [device] as powered.
    func isPowered(_ device: Device) -> Bool {
        guard let id = device.id else { return false }
        return currentSceneStatus?.devices?.states[id]?.powered ?? false
    }
}
