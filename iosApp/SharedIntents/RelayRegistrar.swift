import Foundation
import SharedLogic
import WidgetKit

/// Keeps the relay informed of this device's push tokens, for every saved hub that has a relay secret.
/// Failures are dropped: tokens are sent again whenever they change or the app starts.
enum RelayRegistrar {
    private static let defaults = UserDefaults(suiteName: AppGroup.identifier) ?? .standard
    private static let client = RelayClient()

    private enum Key {
        static let pushToStart = "relayPushToStartToken"
        static let widget = "relayWidgetToken"
        static let controls = "relayControlTokens"
    }

    private static var hubs: [(id: String, name: String, secret: String)] {
        HubRepository(store: AppleKeyValueStore(suiteName: AppGroup.identifier)).hubs.value.compactMap { hub in
            RelaySecrets.secret(hubId: hub.id).map { (hub.id, hub.name, $0) }
        }
    }

    static func hex(_ token: Data) -> String {
        token.map { String(format: "%02x", $0) }.joined()
    }

    static func setPushToStartToken(_ token: String) async {
        defaults.set(token, forKey: Key.pushToStart)
        for hub in hubs { try? await client.putDevice(secret: hub.secret, deviceId: RelayDevice.id, pushToStartToken: .some(token)) }
    }

    static func setWidgetToken(_ token: String) async {
        defaults.set(token, forKey: Key.widget)
        for hub in hubs { try? await client.putDevice(secret: hub.secret, deviceId: RelayDevice.id, widgetToken: .some(token)) }
    }

    /// Sends the push tokens of the controls currently in Control Center. Each control has its own.
    @available(iOS 18.0, *)
    static func refreshControlTokens() async {
        guard let controls = try? await ControlCenter.shared.currentControls() else { return }
        let tokens = controls.compactMap { $0.pushInfo.map { hex($0.token) } }
        defaults.set(tokens, forKey: Key.controls)
        for hub in hubs { try? await client.putControls(secret: hub.secret, deviceId: RelayDevice.id, tokens: tokens) }
    }

    /// Registers this device with one hub, e.g. right after its relay setup, with the tokens known so far.
    static func registerDevice(hubId: String, secret: String) async throws {
        try await client.putDevice(
            secret: secret,
            deviceId: RelayDevice.id,
            pushToStartToken: defaults.string(forKey: Key.pushToStart).map { .some($0) },
            widgetToken: defaults.string(forKey: Key.widget).map { .some($0) }
        )
        if let tokens = defaults.stringArray(forKey: Key.controls), !tokens.isEmpty {
            try await client.putControls(secret: secret, deviceId: RelayDevice.id, tokens: tokens)
        }
    }

    static func setActivityToken(_ token: String, activityId: String, state: SceneActivityAttributes.ContentState) async {
        guard let secret = hubs.first(where: { $0.name == state.hubName })?.secret else { return }
        try? await client.putActivity(
            secret: secret, deviceId: RelayDevice.id, activityId: activityId, token: token, sceneId: state.sceneId
        )
    }

    static func removeActivity(activityId: String, hubName: String) async {
        guard let secret = hubs.first(where: { $0.name == hubName })?.secret else { return }
        try? await client.deleteActivity(secret: secret, deviceId: RelayDevice.id, activityId: activityId)
    }
}
