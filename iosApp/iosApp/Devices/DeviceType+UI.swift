import SharedLogic
import SwiftUI

extension DeviceType {
    /// SF Symbol per type, ported from `Extensions/DeviceType+Image.swift`.
    var image: Image {
        switch self {
        case .display: Image(systemName: "display")
        case .amplifier: Image(systemName: "hifireceiver")
        case .player: Image(systemName: "tv.and.mediabox")
        case .integration: Image(systemName: "macwindow.badge.plus")
        case .other: Image(systemName: "cpu")
        }
    }
}

extension Device {
    /// Unwrapped `Int32` command ids (Kotlin exports `Int?` as `KotlinInt?`).
    var powerOnId: Int32? { powerOnCommandId?.int32Value }
    var powerOffId: Int32? { powerOffCommandId?.int32Value }
    func commandId(for button: RemoteButton) -> Int32? { commandId(button: button)?.int32Value }
}
