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
    /// Images of the layout's buttons by hub image id.
    var slotIcons: [Int32: Data] = [:]
    /// The buttons configured for the running scene at this widget size; nil if there are none.
    var layout: WidgetLayout?

    var widgetURL: URL? {
        guard let id = status?.currentScene?.id else { return nil }
        return URL(string: "equilibrium://scene/\(id)")
    }
}

struct StatusProvider: AppIntentTimelineProvider {
    private static let noHubMessage =
        "Couldn't get hub, make sure to select a hub in the widget configuration (long press widget)."

    func placeholder(in context: Context) -> StatusTimelineEntry {
        Mock.idle
    }

    func snapshot(for configuration: SelectScenesIntent, in context: Context) async -> StatusTimelineEntry {
        // The gallery and the configuration screen show the chosen scenes, or samples, without waiting on the hub.
        if context.isPreview {
            return StatusTimelineEntry(
                date: .now,
                hub: configuration.hub ?? Mock.hub,
                scenes: configuration.scenes.isEmpty ? Mock.scenes : configuration.scenes,
                showControls: configuration.showControls,
                status: StatusReport(currentScene: nil, sceneStatus: nil, devices: nil),
                error: nil,
                icons: await previewIcons(for: configuration)
            )
        }
        guard let hub = configuration.hub else {
            return entry(configuration, hub: nil, status: nil, error: Self.noHubMessage)
        }
        do {
            let family = context.family
            let (status, icons, layout, slotIcons) = try await hub.withApi { api -> (StatusReport, [String: Data], WidgetLayout?, [Int32: Data]) in
                let status = try await api.status()
                let layout = Self.layout(hub: hub, status: status, family: family)
                return (
                    status,
                    await Self.icons(for: configuration.scenes, using: api),
                    layout,
                    await Self.slotIcons(for: layout, using: api)
                )
            }
            return entry(configuration, hub: hub, status: status, error: nil, icons: icons, layout: layout, slotIcons: slotIcons)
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
        icons: [String: Data] = [:],
        layout: WidgetLayout? = nil,
        slotIcons: [Int32: Data] = [:]
    ) -> StatusTimelineEntry {
        StatusTimelineEntry(
            date: .now,
            hub: hub,
            scenes: configuration.scenes,
            showControls: configuration.showControls,
            status: status,
            error: error,
            icons: icons,
            slotIcons: slotIcons,
            layout: layout
        )
    }

    private static func layout(hub: HubEntity, status: StatusReport, family: WidgetFamily) -> WidgetLayout? {
        guard let size = WidgetGrid.size(for: family), let sceneId = status.currentScene?.id?.int32Value else { return nil }
        return WidgetLayoutStore(store: AppleKeyValueStore(suiteName: AppGroup.identifier))
            .layout(hubId: hub.id, sceneId: sceneId, size: size)
    }

    /// Images of the configured scenes, skipped if the hub doesn't answer quickly.
    private func previewIcons(for configuration: SelectScenesIntent) async -> [String: Data] {
        guard let hub = configuration.hub, !configuration.scenes.isEmpty else { return [:] }
        return await withTaskGroup(of: [String: Data]?.self) { group in
            group.addTask {
                try? await hub.withApi { await Self.icons(for: configuration.scenes, using: $0) }
            }
            group.addTask {
                try? await Task.sleep(for: .seconds(3))
                return nil
            }
            let first = await group.next() ?? nil
            group.cancelAll()
            return first ?? [:]
        }
    }

    /// Images of the layout's buttons by hub image id, skipping any that can't be loaded.
    private static func slotIcons(for layout: WidgetLayout?, using api: HubShortcutsApi) async -> [Int32: Data] {
        var icons: [Int32: Data] = [:]
        for id in Set((layout?.cells ?? []).compactMap { $0.slot.iconId?.int32Value }) {
            guard let data = try? await api.image(id: id).toData(),
                  let thumbnail = data.widgetThumbnail(maxPixelSize: 96) else { continue }
            icons[id] = thumbnail
        }
        return icons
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
