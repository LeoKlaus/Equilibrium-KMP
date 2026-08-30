import Observation
import SharedLogic

/// SwiftUI-facing wrapper around the shared `HubConnectionHandler`.
///
/// The Kotlin handler exposes `SkieSwiftStateFlow`s; SwiftUI wants plain observable
/// properties. `observe()` (driven from a long-lived `.task {}`) keeps these mirrored,
/// and the action methods are thin `async throws` pass-throughs.
@MainActor
@Observable
final class HubSession {

    private let handler: HubConnectionHandler

    private(set) var currentHub: DiscoveredService?
    private(set) var currentSceneStatus: StatusReport?
    private(set) var scenes: [Scene] = []
    private(set) var devices: [Device] = []

    init(handler: HubConnectionHandler) {
        self.handler = handler
        self.currentHub = handler.currentHub.value
        self.currentSceneStatus = handler.currentSceneStatus.value
        self.scenes = handler.scenes.value
        self.devices = handler.devices.value
    }

    /// Mirrors the shared flows into the observable properties until the calling task is cancelled.
    func observe() async {
        async let a: Void = mirror(handler.currentHub) { self.currentHub = $0 }
        async let b: Void = mirror(handler.currentSceneStatus) { self.currentSceneStatus = $0 }
        async let c: Void = mirror(handler.scenes) { self.scenes = $0 }
        async let d: Void = mirror(handler.devices) { self.devices = $0 }
        _ = await (a, b, c, d)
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

    // MARK: - Hub selection

    func testConnection(_ service: DiscoveredService) async throws -> ServerInfo {
        try await handler.testConnection(service: service)
    }

    func switchToHub(_ service: DiscoveredService) {
        handler.switchToHub(service: service)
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

    func startScene(_ id: Int32) async throws { try await handler.startScene(id: id) }
    func stopCurrentScene() async throws { try await handler.stopCurrentScene() }
    func setCurrentScene(_ id: Int32) async throws { try await handler.setCurrentScene(id: id) }

    // MARK: - Devices

    @discardableResult
    func loadDevices() async throws -> [Device] { try await handler.getDevices() }
}
