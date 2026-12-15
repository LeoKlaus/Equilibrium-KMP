import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `SubViews/ImageView.swift`. Loads a hub-hosted `UserImage` by id and
/// renders it, optionally colour-inverted in dark mode.
struct ImageView: View {

    @Environment(\.colorScheme) private var colorScheme
    @EnvironmentObject private var errorHandler: ErrorHandler
    @Environment(HubSession.self) private var session

    @AppStorage("invertImagesInDarkMode", store: UserDefaults(suiteName: AppGroup.identifier)) private var invertImagesInDarkMode = true

    let id: Int32?

    init(image: UserImage) { id = image.id?.int32Value }
    init(id: Int32) { self.id = id }

    @State private var data: Data?

    @Sendable private func load() async {
        data = nil
        guard let id else { return }
        do {
            data = try await session.imageData(id)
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
            }
        }
        .task(id: id, load)
    }
}
