import SharedLogic
import WidgetKit

/// Sample content for the widget gallery placeholder and Xcode previews.
enum Mock {
    static let hub = HubEntity(DiscoveredService(name: "Living Room", host: "192.168.1.10", port: 8000))

    static func command(_ id: Int32, _ name: String, _ button: RemoteButton) -> Command {
        Command(
            id: KotlinInt(int: id), name: name, button: button, type: .ir, commandGroup: .power,
            deviceId: nil, device: nil, host: nil, method: nil, body: nil, headers: nil,
            btAction: nil, btMediaAction: nil, macros: nil, integrationAction: nil, integrationEntity: nil
        )
    }

    static func device(_ id: Int32, _ name: String, _ type: DeviceType, _ commands: [Command]) -> Device {
        Device(
            id: KotlinInt(int: id), name: name, manufacturer: nil, model: nil, type: type,
            bluetoothAddress: nil, image: nil, imageId: nil, symbol: nil,
            commands: commands, scenes: nil, macros: nil
        )
    }

    static func scene(_ id: Int32, _ name: String, symbol: String? = nil, devices: [Device]? = nil) -> SharedLogic.Scene {
        SharedLogic.Scene(
            id: KotlinInt(int: id), name: name, image: nil, imageId: nil, symbol: symbol,
            bluetoothAddress: nil, keymap: nil, devices: devices, deviceIds: nil,
            startMacro: nil, startMacroId: nil, stopMacro: nil, stopMacroId: nil, macros: nil, macroIds: nil
        )
    }

    static let player = device(1, "Apple TV", .player, [
        command(1, "Play", .play), command(2, "Pause", .pause), command(3, "Stop", .stop),
        command(4, "Rewind", .rewind), command(5, "Fast Forward", .fastForward),
    ])
    static let amplifier = device(2, "Receiver", .amplifier, [
        command(6, "Mute", .mute), command(7, "Volume Down", .volumeDown), command(8, "Volume Up", .volumeUp),
    ])

    static let scenes = [
        SceneEntity(scene(1, "Watch Apple TV", symbol: "streaming"))!,
        SceneEntity(scene(2, "Play PS5", symbol: "game"))!,
        SceneEntity(scene(3, "Listen to Music", symbol: "music"))!,
    ]

    static func entry(status: StatusReport? = nil, error: String? = nil, layout: WidgetLayout? = nil) -> StatusTimelineEntry {
        StatusTimelineEntry(
            date: .now, hub: error == nil ? hub : nil, scenes: scenes, showControls: true,
            status: status, error: error, layout: layout
        )
    }

    private static func slot(_ id: Int32, _ button: RemoteButton) -> Slot {
        Slot(commandId: KotlinInt(int: id), label: nil, iconId: nil, symbol: button.symbolKey)
    }

    /// Fits the smallest grid (2x2), so every widget size has something to show.
    static let layout = WidgetLayout(cells: [])
        .with(x: 0, y: 0, slot: slot(6, .mute))
        .with(x: 1, y: 0, slot: slot(1, .play))
        .with(x: 0, y: 1, slot: slot(7, .volumeDown))
        .with(x: 1, y: 1, slot: slot(8, .volumeUp))

    static let idle = entry(status: StatusReport(currentScene: nil, sceneStatus: nil, devices: nil))
    private static let activeStatus = StatusReport(
        currentScene: scene(1, "Watch Apple TV", devices: [player, amplifier]), sceneStatus: nil, devices: nil
    )
    static let active = entry(status: activeStatus, layout: layout)
    static let unconfigured = entry(status: activeStatus)
    static let failed = entry(error: "Couldn't connect to server")
}
