import Foundation
import ImageIO
import SharedLogic
import UIKit

/// Scene and button images for the Live Activity, which can't reach the hub. The app writes them
/// to the App Group while it runs; the activity only reads.
enum ActivityAssets {
    private static var directory: URL? {
        FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: AppGroup.identifier)?
            .appending(path: "ActivityAssets", directoryHint: .isDirectory)
    }

    private static func file(_ name: String, hubId: String) -> URL? {
        directory?.appending(path: "\(hubId.filter { $0.isLetter || $0.isNumber })-\(name)")
    }

    static func sceneImage(hubId: String, sceneId: Int) -> Data? {
        file("scene-\(sceneId).png", hubId: hubId).flatMap { try? Data(contentsOf: $0) }
    }

    static func sceneSymbol(hubId: String, sceneId: Int) -> String? {
        file("scene-\(sceneId).symbol", hubId: hubId)
            .flatMap { try? String(contentsOf: $0, encoding: .utf8) }
    }

    static func slotImage(hubId: String, iconId: Int32) -> Data? {
        file("slot-\(iconId).png", hubId: hubId).flatMap { try? Data(contentsOf: $0) }
    }

    /// Refreshes every saved hub.
    static func refreshAll() async {
        let hubs = HubRepository(store: AppleKeyValueStore(suiteName: AppGroup.identifier)).hubs.value
        for hub in hubs { await refresh(hub: HubEntity(hub)) }
    }

    /// Replaces the hub's stored images with the current ones. Leaves them as they were if the hub can't be reached.
    static func refresh(hub: HubEntity) async {
        guard let directory else { return }
        let layouts = WidgetLayoutStore(store: AppleKeyValueStore(suiteName: AppGroup.identifier))
        do {
            let written: Set<URL> = try await hub.withApi { api in
                var written: Set<URL> = []
                func write(_ data: Data, to name: String) {
                    guard let url = file(name, hubId: hub.id) else { return }
                    try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
                    if (try? data.write(to: url, options: .atomic)) != nil { written.insert(url) }
                }
                var iconIds: Set<Int32> = []
                for scene in try await api.scenes() {
                    guard let sceneId = scene.id?.intValue else { continue }
                    if let symbol = scene.symbol { write(Data(symbol.utf8), to: "scene-\(sceneId).symbol") }
                    if let imageId = scene.image?.id?.int32Value ?? scene.imageId?.int32Value,
                       let thumbnail = try? await api.image(id: imageId).toData().widgetThumbnail() {
                        write(thumbnail, to: "scene-\(sceneId).png")
                    }
                    let layout = layouts.layout(hubId: hub.id, sceneId: Int32(sceneId), size: .small)
                    for cell in layout?.cells ?? [] {
                        if let id = cell.slot.iconId?.int32Value { iconIds.insert(id) }
                    }
                }
                for id in iconIds {
                    if let thumbnail = try? await api.image(id: id).toData().widgetThumbnail(maxPixelSize: 96) {
                        write(thumbnail, to: "slot-\(id).png")
                    }
                }
                return written
            }
            removeStale(for: hub.id, keeping: written, in: directory)
        } catch {}
    }

    private static func removeStale(for hubId: String, keeping written: Set<URL>, in directory: URL) {
        guard let marker = file("", hubId: hubId)?.lastPathComponent,
              let urls = try? FileManager.default.contentsOfDirectory(at: directory, includingPropertiesForKeys: nil)
        else { return }
        for url in urls where url.lastPathComponent.hasPrefix(marker) && !written.contains(url) {
            try? FileManager.default.removeItem(at: url)
        }
    }
}

extension Data {
    /// PNG data scaled down so a widget timeline stays small.
    func widgetThumbnail(maxPixelSize: Int = 160) -> Data? {
        guard let source = CGImageSourceCreateWithData(self as CFData, nil),
              let image = CGImageSourceCreateThumbnailAtIndex(source, 0, [
                  kCGImageSourceCreateThumbnailFromImageAlways: true,
                  kCGImageSourceCreateThumbnailWithTransform: true,
                  kCGImageSourceThumbnailMaxPixelSize: maxPixelSize,
              ] as CFDictionary) else { return nil }
        return UIImage(cgImage: image).pngData()
    }
}
