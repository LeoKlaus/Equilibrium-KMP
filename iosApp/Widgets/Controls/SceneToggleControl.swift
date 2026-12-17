import AppIntents
import SharedLogic
import SwiftUI
import WidgetKit

/// A scene as picked in the control's configuration. Separate from `SceneEntity` because its query
/// depends on an intent that only exists on iOS 18.
@available(iOS 18.0, *)
struct ControlSceneEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Scene"
    static let defaultQuery = ControlSceneQuery()

    let id: String
    let sceneId: Int
    let name: String
    let symbol: String?

    init?(_ scene: SharedLogic.Scene) {
        guard let id = scene.id?.intValue else { return nil }
        self.id = String(id)
        sceneId = id
        name = scene.name ?? "Untitled Scene"
        symbol = scene.symbol
    }

    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)") }
}

@available(iOS 18.0, *)
struct ControlSceneQuery: EntityQuery {
    @IntentParameterDependency<SceneToggleConfiguration>(\.$hub)
    var configuration

    private func scenes() async throws -> [ControlSceneEntity] {
        guard let hub = configuration?.hub else { throw IntentFailure.noHubSelected }
        return try await hub.withApi { try await $0.scenes() }.compactMap(ControlSceneEntity.init)
    }

    func entities(for identifiers: [String]) async throws -> [ControlSceneEntity] {
        try await scenes().filter { identifiers.contains($0.id) }
    }

    func suggestedEntities() async throws -> [ControlSceneEntity] {
        try await scenes()
    }
}

@available(iOS 18.0, *)
struct SceneToggleConfiguration: ControlConfigurationIntent {
    static let title: LocalizedStringResource = "Scene"

    @Parameter(title: "Hub")
    var hub: HubEntity?

    @Parameter(title: "Scene")
    var scene: ControlSceneEntity?

    static var parameterSummary: some ParameterSummary {
        Summary("\(\.$scene) on \(\.$hub)")
    }
}

/// Starts the scene, or stops whatever is running. Takes plain values so the system doesn't need to look the scene up again.
@available(iOS 18.0, *)
struct ToggleSceneIntent: SetValueIntent {
    static let title: LocalizedStringResource = "Toggle Scene"

    @Parameter(title: "Hub")
    var hub: HubEntity?

    @Parameter(title: "Scene ID")
    var sceneId: Int

    @Parameter(title: "Running")
    var value: Bool

    init() {}

    init(hub: HubEntity?, sceneId: Int) {
        self.hub = hub
        self.sceneId = sceneId
    }

    func perform() async throws -> some IntentResult {
        guard let hub else { throw IntentFailure.noHubSelected }
        let id = Int32(sceneId)
        let start = value
        try await hub.withApi { api in
            if start { try await api.startScene(id: id) } else { try await api.stopCurrentScene() }
        }
        await ControlCenter.shared.reloadControls(ofKind: SceneToggleControl.kind)
        return .result()
    }
}

@available(iOS 18.0, *)
struct SceneToggleControl: ControlWidget {
    static let kind = "me.wehrfritz.equilibrium.SceneToggle"

    struct Value {
        var hub: HubEntity?
        var sceneId: Int?
        var name: String
        var symbol: String?
        var isRunning: Bool
    }

    struct Provider: AppIntentControlValueProvider {
        func previewValue(configuration: SceneToggleConfiguration) -> Value {
            value(for: configuration, isRunning: false)
        }

        func currentValue(configuration: SceneToggleConfiguration) async throws -> Value {
            guard let hub = configuration.hub, let scene = configuration.scene else {
                return value(for: configuration, isRunning: false)
            }
            let status = try await hub.withApi { try await $0.status() }
            return value(for: configuration, isRunning: status.currentScene?.id?.intValue == scene.sceneId)
        }

        private func value(for configuration: SceneToggleConfiguration, isRunning: Bool) -> Value {
            Value(
                hub: configuration.hub,
                sceneId: configuration.scene?.sceneId,
                name: configuration.scene?.name ?? "Scene",
                symbol: configuration.scene?.symbol,
                isRunning: isRunning
            )
        }
    }

    private static func icon(for value: Value) -> String {
        if value.isRunning { return "power" }
        return SlotSymbols.shared.find(key: value.symbol)?.sfSymbol ?? "play.fill"
    }

    var body: some ControlWidgetConfiguration {
        AppIntentControlConfiguration(kind: Self.kind, provider: Provider()) { value in
            ControlWidgetToggle(
                isOn: value.isRunning,
                action: ToggleSceneIntent(hub: value.hub, sceneId: value.sceneId ?? 0)
            ) {
                Label(value.name, systemImage: Self.icon(for: value))
            } valueLabel: { isOn in
                Text(isOn ? "Running" : "Stopped")
            }
            .disabled(value.hub == nil || value.sceneId == nil)
        }
        .displayName("Scene")
        .description("Starts a scene, or stops it while it is running.")
        .promptsForUserConfiguration()
        .pushHandler(RelayControlPushHandler.self)
    }
}
