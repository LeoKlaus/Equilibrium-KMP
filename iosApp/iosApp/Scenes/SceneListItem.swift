import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Scenes/SceneListItem.swift` — the 50pt scene icon (start button /
/// stop button / progress spinner) plus name and device list.
struct SceneListItem: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    let scene: SharedLogic.Scene

    private func startScene() {
        guard let id = scene.id else {
            errorHandler.handle("\(scene.name ?? "Scene") has no id", while: "starting scene")
            return
        }
        Task {
            do {
                try await session.startScene(id.int32Value)
            } catch {
                errorHandler.handle(error, while: "starting scene")
            }
        }
    }

    private func stopScene() {
        Task {
            do {
                try await session.stopCurrentScene()
            } catch {
                errorHandler.handle(error, while: "stopping scene")
            }
        }
    }

    var body: some View {
        HStack {
            VStack {
                if let status = session.currentSceneStatus, status.currentScene == scene {
                    switch status.sceneStatus {
                    case .active:
                        Button(action: stopScene) {
                            Image(systemName: "stop.fill")
                                .foregroundStyle(.red)
                                .background {
                                    Circle()
                                        .fill(.thickMaterial)
                                        .frame(width: 50, height: 50)
                                }
                        }
                    default:
                        ProgressView()
                    }
                } else {
                    Button(action: startScene) {
                        if let image = scene.image {
                            ImageView(image: image)
                        } else if let symbol = SlotSymbols.shared.find(key: scene.symbol) {
                            Image(systemName: symbol.sfSymbol)
                                .resizable()
                                .scaledToFit()
                                .padding(8)
                        } else {
                            Text(String(scene.name?.first ?? "U"))
                                .font(.title)
                                .background {
                                    Circle()
                                        .fill(.thickMaterial)
                                        .frame(width: 50, height: 50)
                                }
                        }
                    }
                    .foregroundStyle(.primary)
                }
            }
            .frame(width: 50, height: 50)

            VStack(alignment: .leading) {
                Text(scene.name ?? "Unnamed Scene")
                    .font(.title3)
                    .bold()
                Text((scene.devices?.map { $0.name } ?? []).joined(separator: " - "))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            Spacer()
        }
    }
}
