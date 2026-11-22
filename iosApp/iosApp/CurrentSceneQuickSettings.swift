import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `SubViews/CurrentSceneQuickSettings.swift`. Renders nothing when no
/// scene is active. Tapping the scene name calls `onOpen`. (The scene icon is still TODO.)
struct CurrentSceneQuickSettings: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    var onOpen: () -> Void = {}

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
                    Button(action: onOpen) {
                        HStack {
                            Text(scene.name ?? "")
                            Spacer()
                        }
                        .contentShape(.rect)
                    }
                    .buttonStyle(.plain)
                    Button(action: stopScene) {
                        Label("Stop \(scene.name ?? "scene")", systemImage: "power")
                            .foregroundStyle(.red)
                    }
                }
                .padding(.horizontal)
            }
        }
    }
}
