import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `SubViews/ImageView.swift`. Loads a hub-hosted `UserImage` by id and
/// renders it, optionally colour-inverted in dark mode.
struct ImageView: View {

    @Environment(\.colorScheme) private var colorScheme
    @EnvironmentObject private var errorHandler: ErrorHandler
    @Environment(HubSession.self) private var session

    @AppStorage("invertImagesInDarkMode") private var invertImagesInDarkMode = true

    let image: UserImage

    @State private var data: Data?

    @Sendable private func load() async {
        guard let id = image.id else { return }
        do {
            data = try await session.imageData(id.int32Value)
        } catch {
            errorHandler.handle(error, while: "getting image data")
        }
    }

    var body: some View {
        VStack {
            if let data, let bitmap = PlatformImage(data: data) {
                let rendered = Image(platformImage: bitmap)
                    .resizable()
                    .scaledToFit()
                if invertImagesInDarkMode && colorScheme == .dark {
                    rendered
                        .colorInvert()
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                } else {
                    rendered
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
            } else {
                ProgressView()
                    .task(load)
            }
        }
    }
}
