import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `SubViews/CurrentSceneQuickSettings.swift`. Renders nothing when no
/// scene is active. (Scene icon + tap-to-open-detail are TODO — need `ImageView` /
/// `SceneDetailView`.)
struct CurrentSceneQuickSettings: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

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
        if let scene = session.currentSceneStatus?.currentScene {
            switch session.currentSceneStatus?.sceneStatus {
            case .starting:
                HStack {
                    Spacer()
                    ProgressView()
                    Text("Starting \(scene.name ?? "scene")...")
                    Spacer()
                }
            case .stopping:
                HStack {
                    Spacer()
                    ProgressView()
                    Text("Stopping \(scene.name ?? "scene")...")
                    Spacer()
                }
            default:
                HStack {
                    if let name = scene.name {
                        Text(name)
                    }
                    Spacer()
                    Button(action: stopScene) {
                        Label("Stop \(scene.name ?? "scene")", systemImage: "power")
                            .foregroundStyle(.red)
                    }
                }
                .contentShape(.rect)
                .padding(.horizontal)
            }
        }
    }
}
