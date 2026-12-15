import AppIntents
import SharedLogic
import SwiftUI
import WidgetKit

struct SceneWidgetEntryView: View {
    @Environment(\.widgetFamily) var widgetFamily

    var entry: StatusTimelineEntry

    /// Matches the limits in `SelectScenesIntent`, which only apply to scenes picked in the configuration.
    private var scenes: [SceneEntity] {
        let limit = switch widgetFamily {
        case .systemSmall, .accessoryRectangular: 2
        case .systemMedium: 6
        case .systemLarge: 12
        case .systemExtraLarge: 24
        default: 1
        }
        return Array(entry.scenes.prefix(limit))
    }

    private var showsGrid: Bool {
        entry.error == nil && entry.hub != nil && entry.showControls && entry.status?.currentScene != nil
            && widgetFamily != .accessoryRectangular
    }

    var body: some View {
        VStack {
            if let error = entry.error {
                Text(error).minimumScaleFactor(0.75)
            } else if let hub = entry.hub {
                content(hub: hub)
            }
            Spacer()
            if !showsGrid { refreshTime }
        }
    }

    @ViewBuilder
    private func content(hub: HubEntity) -> some View {
        if entry.showControls, let currentScene = entry.status?.currentScene {
            controls(for: currentScene, hub: hub)
        } else if widgetFamily == .accessoryRectangular {
            HStack {
                ForEach(scenes, id: \.id) { scene in
                    Button(intent: StartSceneIntent(hub: hub, scene: scene)) {
                        SceneIcon(scene: scene, imageData: entry.icons[scene.id])
                            .frame(width: 36, height: 36)
                            .widgetAccentable()
                    }
                    .buttonStyle(.plain)
                    .frame(maxHeight: 60)
                }
            }
        } else {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 110))]) {
                ForEach(scenes, id: \.id) { scene in
                    Button(intent: StartSceneIntent(hub: hub, scene: scene)) {
                        SmallGridItem(scene: scene, imageData: entry.icons[scene.id])
                    }
                    .buttonStyle(.plain)
                    .frame(maxHeight: 55)
                }
            }
        }
    }

    @ViewBuilder
    private func controls(for scene: SharedLogic.Scene, hub: HubEntity) -> some View {
        let devices = scene.devices ?? []
        if widgetFamily == .accessoryRectangular {
            HStack {
                VolumeControlGroup(devices: devices, hub: hub)
                    .widgetAccentable()
            }
        } else {
            let grid = WidgetGrid.grid(for: widgetFamily) ?? WidgetGrid(.small)
            VStack(spacing: WidgetGrid.spacing) {
                if grid.hasHeader {
                    HStack {
                        Button(intent: StopSceneIntent(hub: hub)) {
                            stopIcon
                            if let label = scene.name {
                                Text(label)
                                    .foregroundStyle(.secondary)
                                    .font(.footnote)
                                    .lineLimit(1)
                                    .widgetAccentable()
                            }
                        }
                        .buttonStyle(.plain)
                        Spacer()
                    }
                    .frame(height: WidgetGrid.headerHeight)
                }
                if let layout = entry.layout {
                    ForEach(0..<grid.rows, id: \.self) { row in
                        HStack(spacing: WidgetGrid.spacing) {
                            ForEach(0..<grid.columns, id: \.self) { column in
                                if let slot = layout.slotAt(x: Int32(column), y: Int32(row)) {
                                    SlotButton(hub: hub, slot: slot, imageData: slot.iconId.flatMap { entry.slotIcons[$0.int32Value] })
                                } else {
                                    PlaceholderCell()
                                }
                            }
                        }
                    }
                } else {
                    Text("No buttons yet. Open this scene in Equilibrium and choose Edit Widget Layout to add some.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .minimumScaleFactor(0.8)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                }
            }
            .frame(maxWidth: .infinity, alignment: .top)
        }
    }

    private var stopIcon: some View {
        Image(systemName: "power")
            .foregroundStyle(Color.red)
            .padding(5)
            .background { Circle().fill(.gray.opacity(0.1)) }
            .widgetAccentable(false)
    }

    private var refreshTime: some View {
        HStack {
            Spacer()
            Button(intent: ReloadAllWidgetsIntent()) {
                Label {
                    Text(entry.date, style: .time)
                } icon: {
                    Image(systemName: "arrow.clockwise")
                }
                .font(.caption2)
                .foregroundStyle(.secondary)
            }
            .buttonStyle(.plain)
        }
    }
}

private struct PlaceholderCell: View {
    var body: some View {
        RoundedRectangle(cornerRadius: 8)
            .fill(.gray.opacity(0.15))
            .frame(width: WidgetGrid.cellSize, height: WidgetGrid.cellSize)
    }
}

private struct SlotButton: View {
    let hub: HubEntity
    let slot: Slot
    let imageData: Data?

    var body: some View {
        if let id = slot.commandId?.intValue {
            Button(intent: SendCommandIntent(hub: hub, command: CommandEntity(commandId: id))) {
                if let imageData, let image = UIImage(data: imageData) {
                    WidgetImage(image: image, cornerRadius: 4).padding(8)
                } else if let symbol = SlotSymbols.shared.find(key: slot.symbol)?.sfSymbol {
                    Image(systemName: symbol)
                } else if let label = slot.label {
                    Text(label).font(.caption2).lineLimit(1)
                } else {
                    Image(systemName: "circle")
                }
            }
            .buttonStyle(.plain)
            .foregroundStyle(.secondary)
            .frame(width: WidgetGrid.cellSize, height: WidgetGrid.cellSize)
            .background(.gray.opacity(0.15), in: RoundedRectangle(cornerRadius: 8))
        } else {
            PlaceholderCell()
        }
    }
}

private struct CommandButton: View {
    let hub: HubEntity
    let command: Command

    var body: some View {
        if let entity = CommandEntity(command) {
            Button(intent: SendCommandIntent(hub: hub, command: entity)) {
                Image(systemName: SlotSymbols.shared.find(key: command.button.symbolKey)?.sfSymbol ?? "circle")
            }
            .buttonStyle(.plain)
            .frame(width: 30, height: 30)
        }
    }
}

private extension Array where Element == Device {
    func command(_ button: RemoteButton, on device: Device?) -> Command? {
        device?.commands?.first { $0.button == button }
    }
}

private func firstDevice(_ devices: [Device], _ types: [DeviceType]) -> Device? {
    for type in types {
        if let device = devices.first(where: { $0.type == type }) { return device }
    }
    return nil
}

private struct TransportControlGroup: View {
    @Environment(\.widgetFamily) var widgetFamily

    let devices: [Device]
    let hub: HubEntity

    private var isWide: Bool {
        widgetFamily == .systemMedium || widgetFamily == .systemLarge || widgetFamily == .systemExtraLarge
    }

    private var controller: Device? { firstDevice(devices, [.player, .display, .other]) }

    private func button(_ button: RemoteButton) -> some View {
        Group {
            if let command = devices.command(button, on: controller) {
                CommandButton(hub: hub, command: command)
            }
        }
    }

    var body: some View {
        HStack {
            if isWide {
                Spacer()
                button(.stop)
                Spacer()
                button(.rewind)
            }
            Spacer()
            button(.play)
            Spacer()
            button(.pause)
            Spacer()
            if isWide {
                button(.fastForward)
                Spacer()
            }
        }
        .foregroundStyle(.secondary)
    }
}

private struct VolumeControlGroup: View {
    @Environment(\.widgetFamily) var widgetFamily

    let devices: [Device]
    let hub: HubEntity

    private var isWide: Bool {
        widgetFamily == .systemMedium || widgetFamily == .systemLarge || widgetFamily == .systemExtraLarge
    }

    private var audioController: Device? { firstDevice(devices, [.amplifier, .player, .display, .other]) }
    private var channelController: Device? { firstDevice(devices, [.player, .display, .other]) }

    private func button(_ button: RemoteButton, on device: Device?) -> some View {
        Group {
            if let command = devices.command(button, on: device) {
                CommandButton(hub: hub, command: command)
            }
        }
    }

    var body: some View {
        HStack {
            Spacer()
            button(.mute, on: audioController)
            Spacer()
            button(.volumeDown, on: audioController)
            Spacer()
            button(.volumeUp, on: audioController)
            Spacer()
            if isWide,
               devices.command(.channelUp, on: channelController) != nil,
               devices.command(.channelDown, on: channelController) != nil {
                button(.channelUp, on: channelController)
                Spacer()
                button(.channelDown, on: channelController)
                    .offset(y: 8)
                Spacer()
            }
        }
        .foregroundStyle(.secondary)
        .padding(.bottom, 8)
    }
}
