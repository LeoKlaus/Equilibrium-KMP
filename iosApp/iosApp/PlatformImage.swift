import SwiftUI

#if os(iOS)
import UIKit

/// Platform-native bitmap type, so image-decoding code can be shared iOS/macOS.
typealias PlatformImage = UIImage

extension Image {
    init(platformImage: PlatformImage) { self.init(uiImage: platformImage) }
}
#elseif os(macOS)
import AppKit

typealias PlatformImage = NSImage

extension Image {
    init(platformImage: PlatformImage) { self.init(nsImage: platformImage) }
}
#endif
