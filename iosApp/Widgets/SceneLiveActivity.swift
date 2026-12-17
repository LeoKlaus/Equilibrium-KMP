import ActivityKit
import SharedLogic
import SwiftUI
import WidgetKit

struct SceneLiveActivity: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: SceneActivityAttributes.self) { context in
            SceneActivityLockScreen(state: context.state)
                .padding()
                .activityBackgroundTint(nil)
                .widgetURL(context.state.sceneURL)
        } dynamicIsland: { context in
            let state = context.state
            return DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    SceneActivityIcon(state: state).frame(width: 36, height: 36)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    SceneActivityStatus(state: state)
                }
                DynamicIslandExpandedRegion(.center) {
                    Text(state.sceneName).font(.headline).lineLimit(1)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    SceneActivityButtons(state: state)
                }
            } compactLeading: {
                SceneActivityIcon(state: state).frame(width: 22, height: 22)
            } compactTrailing: {
                Image(systemName: state.statusSymbol)
            } minimal: {
                SceneActivityIcon(state: state)
            }
            .widgetURL(state.sceneURL)
        }
    }
}

extension SceneActivityAttributes.ContentState {
    /// Opens the scene in the app, as the widget does.
    var sceneURL: URL? {
        sceneId.flatMap { URL(string: "equilibrium://scene/\($0)") }
    }

    var statusText: String {
        switch status {
        case "starting": "Starting"
        case "stopping": "Stopping"
        case "stopped": "Stopped"
        default: "Active"
        }
    }

    var statusSymbol: String {
        switch status {
        case "starting": "hourglass"
        case "stopping": "hourglass"
        case "stopped": "stop.circle"
        default: "play.circle.fill"
        }
    }

    /// The saved hub with the name the hub sent along.
    var hub: HubEntity? {
        #if DEBUG
        if let sample = Self.previewData { return sample.hub }
        #endif
        let hubs = HubRepository(store: AppleKeyValueStore(suiteName: AppGroup.identifier)).hubs.value
        return hubs.first { $0.name == hubName }.map(HubEntity.init)
    }

    /// The commands of the scene's small widget layout, in reading order.
    var slots: [Slot] {
        #if DEBUG
        if let sample = Self.previewData { return sample.slots }
        #endif
        guard let hub, let sceneId,
              let layout = WidgetLayoutStore(store: AppleKeyValueStore(suiteName: AppGroup.identifier))
                  .layout(hubId: hub.id, sceneId: Int32(sceneId), size: .small)
        else { return [] }
        let grid = WidgetGrid(.small)
        return (0..<grid.rows).flatMap { row in
            (0..<grid.columns).compactMap { column in layout.slotAt(x: Int32(column), y: Int32(row)) }
        }
    }
}

#if DEBUG
extension SceneActivityAttributes.ContentState {
    /// Previews have no saved hub, so they bring their own.
    nonisolated(unsafe) static var previewData: (hub: HubEntity, slots: [Slot])?
}
#endif

private struct SceneActivityLockScreen: View {
    let state: SceneActivityAttributes.ContentState

    var body: some View {
        VStack(spacing: 12) {
            HStack(spacing: 12) {
                SceneActivityIcon(state: state).frame(width: 40, height: 40)
                VStack(alignment: .leading) {
                    Text(state.sceneName).font(.headline).lineLimit(1)
                    SceneActivityStatus(state: state).font(.subheadline).foregroundStyle(.secondary)
                }
                Spacer()
                if let hub = state.hub {
                    Button(intent: StopSceneIntent(hub: hub)) {
                        Image(systemName: "power")
                            .foregroundStyle(.red)
                            .frame(width: 36, height: 36)
                            .background(.gray.opacity(0.2), in: Circle())
                    }
                    .buttonStyle(.plain)
                }
            }
            SceneActivityButtons(state: state)
        }
    }
}

private struct SceneActivityStatus: View {
    let state: SceneActivityAttributes.ContentState

    var body: some View {
        Label(state.statusText, systemImage: state.statusSymbol)
    }
}

private struct SceneActivityIcon: View {
    let state: SceneActivityAttributes.ContentState

    var body: some View {
        if let hubId = state.hub?.id, let sceneId = state.sceneId {
            if let data = ActivityAssets.sceneImage(hubId: hubId, sceneId: sceneId), let image = UIImage(data: data) {
                WidgetImage(image: image)
            } else if let key = ActivityAssets.sceneSymbol(hubId: hubId, sceneId: sceneId),
                      let symbol = SlotSymbols.shared.find(key: key) {
                Image(systemName: symbol.sfSymbol).resizable().scaledToFit().padding(6)
            } else {
                initial
            }
        } else {
            initial
        }
    }

    private var initial: some View {
        Text(String(state.sceneName.first ?? "S"))
            .font(.headline)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(.gray.opacity(0.2), in: Circle())
    }
}

/// The scene's small-widget buttons in a single row of four.
private struct SceneActivityButtons: View {
    private static let count = 4

    let state: SceneActivityAttributes.ContentState

    var body: some View {
        if let hub = state.hub {
            let slots = state.slots
            HStack(spacing: WidgetGrid.spacing) {
                ForEach(0..<Self.count, id: \.self) { index in
                    if index < slots.count, let id = slots[index].commandId?.intValue {
                        Button(intent: SendCommandByIdIntent(hub: hub, commandId: id)) {
                            label(for: slots[index])
                                .frame(maxWidth: .infinity, minHeight: WidgetGrid.cellSize)
                                .background(.gray.opacity(0.2), in: RoundedRectangle(cornerRadius: 8))
                        }
                        .buttonStyle(.plain)
                    } else {
                        RoundedRectangle(cornerRadius: 8)
                            .fill(.gray.opacity(0.1))
                            .frame(maxWidth: .infinity, minHeight: WidgetGrid.cellSize)
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func label(for slot: Slot) -> some View {
        if let hubId = state.hub?.id, let iconId = slot.iconId?.int32Value,
           let data = ActivityAssets.slotImage(hubId: hubId, iconId: iconId), let image = UIImage(data: data) {
            WidgetImage(image: image, cornerRadius: 4).padding(8)
        } else if let symbol = SlotSymbols.shared.find(key: slot.symbol)?.sfSymbol {
            Image(systemName: symbol)
        } else if let text = slot.label {
            Text(text).font(.caption2).lineLimit(1)
        } else {
            Image(systemName: "circle")
        }
    }
}

#if DEBUG
private extension SceneActivityAttributes.ContentState {
    static func sample(_ status: String) -> Self {
        Self.previewData = (Mock.hub, (0..<2).flatMap { row in
            (0..<2).compactMap { Mock.layout.slotAt(x: Int32($0), y: Int32(row)) }
        })
        return Self(sceneId: 1, sceneName: "Watch Apple TV", hubName: Mock.hub.name, status: status)
    }
}

private let previewAttributes = SceneActivityAttributes()

#Preview("Lock screen", as: .content, using: previewAttributes) {
    SceneLiveActivity()
} contentStates: {
    SceneActivityAttributes.ContentState.sample("starting")
    SceneActivityAttributes.ContentState.sample("active")
    SceneActivityAttributes.ContentState.sample("stopping")
}

#Preview("Expanded", as: .dynamicIsland(.expanded), using: previewAttributes) {
    SceneLiveActivity()
} contentStates: {
    SceneActivityAttributes.ContentState.sample("active")
}

#Preview("Compact", as: .dynamicIsland(.compact), using: previewAttributes) {
    SceneLiveActivity()
} contentStates: {
    SceneActivityAttributes.ContentState.sample("starting")
    SceneActivityAttributes.ContentState.sample("active")
}

#Preview("Minimal", as: .dynamicIsland(.minimal), using: previewAttributes) {
    SceneLiveActivity()
} contentStates: {
    SceneActivityAttributes.ContentState.sample("active")
}
#endif
