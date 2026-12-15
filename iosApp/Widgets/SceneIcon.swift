import ImageIO
import SharedLogic
import SwiftUI
import UIKit

/// A hub image, inverted in dark mode unless the app's setting says otherwise.
struct WidgetImage: View {
    @Environment(\.colorScheme) private var colorScheme

    let image: UIImage
    var cornerRadius: CGFloat = 10

    private var invertsImages: Bool {
        UserDefaults(suiteName: AppGroup.identifier)?.object(forKey: "invertImagesInDarkMode") as? Bool ?? true
    }

    var body: some View {
        let rendered = Image(uiImage: image)
            .resizable()
            .scaledToFit()
        if invertsImages && colorScheme == .dark {
            rendered.colorInvert().clipShape(RoundedRectangle(cornerRadius: cornerRadius))
        } else {
            rendered.clipShape(RoundedRectangle(cornerRadius: cornerRadius))
        }
    }
}

/// A scene's image, symbol or initial, in the same order of preference as the app's scene list.
struct SceneIcon: View {
    let scene: SceneEntity
    let imageData: Data?

    var body: some View {
        if let imageData, let image = UIImage(data: imageData) {
            WidgetImage(image: image)
        } else if let symbol = SlotSymbols.shared.find(key: scene.symbol) {
            Image(systemName: symbol.sfSymbol)
                .resizable()
                .scaledToFit()
                .padding(8)
        } else {
            Text(String(scene.name.first ?? "U"))
                .font(.title)
                .background {
                    Circle().fill(.gray.opacity(0.1)).frame(width: 50, height: 50)
                }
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
