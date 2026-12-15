import SharedLogic
import WidgetKit

struct StatusTimelineEntry: TimelineEntry {
    let date: Date
    let hub: HubEntity?
    let scenes: [SceneEntity]
    let showControls: Bool
    let status: StatusReport?
    let error: String?
    var icons: [String: Data] = [:]

    var widgetURL: URL? {
        guard let id = status?.currentScene?.id else { return nil }
        return URL(string: "equilibrium://scene/\(id)")
    }
}

struct StatusProvider: AppIntentTimelineProvider {
    private static let noHubMessage =
        "Couldn't get hub, make sure to select a hub in the widget configuration (long press widget)."

    func placeholder(in context: Context) -> StatusTimelineEntry {
        StatusTimelineEntry(
            date: .now,
            hub: nil,
            scenes: [],
            showControls: true,
            status: nil,
            error: "Equilibrium"
        )
    }

    func snapshot(for configuration: SelectScenesIntent, in context: Context) async -> StatusTimelineEntry {
        guard let hub = configuration.hub else {
            return entry(configuration, hub: nil, status: nil, error: Self.noHubMessage)
        }
        do {
            let (status, icons) = try await hub.withApi { api in
                (try await api.status(), await Self.icons(for: configuration.scenes, using: api))
            }
            return entry(configuration, hub: hub, status: status, error: nil, icons: icons)
        } catch {
            return entry(configuration, hub: nil, status: nil, error: error.localizedDescription)
        }
    }

    func timeline(for configuration: SelectScenesIntent, in context: Context) async -> Timeline<StatusTimelineEntry> {
        let entry = await snapshot(for: configuration, in: context)
        return Timeline(entries: [entry], policy: .after(.now.addingTimeInterval(15 * 60)))
    }

    private func entry(
        _ configuration: SelectScenesIntent,
        hub: HubEntity?,
        status: StatusReport?,
        error: String?,
        icons: [String: Data] = [:]
    ) -> StatusTimelineEntry {
        StatusTimelineEntry(
            date: .now,
            hub: hub,
            scenes: configuration.scenes,
            showControls: configuration.showControls,
            status: status,
            error: error,
            icons: icons
        )
    }

    /// Scene images by scene id, shrunk to fit a widget. Scenes whose image can't be loaded fall back to a symbol.
    private static func icons(for scenes: [SceneEntity], using api: HubShortcutsApi) async -> [String: Data] {
        var icons: [String: Data] = [:]
        for scene in scenes {
            guard let imageId = scene.imageId,
                  let data = try? await api.image(id: Int32(imageId)).toData(),
                  let thumbnail = data.widgetThumbnail() else { continue }
            icons[scene.id] = thumbnail
        }
        return icons
    }
}
