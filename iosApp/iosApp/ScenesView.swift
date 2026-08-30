import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Lean port of `Scenes/ScenesView.swift` — list + start/stop. Detail / create /
/// edit screens (`SceneDetailView`, `CreateSceneView`, `SceneListItem`) are TODO.
struct ScenesView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State private var isLoading = true

    @Sendable
    private func load() async {
        isLoading = true
        do {
            try await session.loadScenes()
        } catch {
            errorHandler.handle(error, while: "getting scenes from hub")
        }
        isLoading = false
    }

    private func start(_ scene: SharedLogic.Scene) {
        guard let id = scene.id else {
            errorHandler.handle("Scene \(scene.name ?? "") has no ID", while: "starting scene")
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

    private func stop() {
        Task {
            do {
                try await session.stopCurrentScene()
            } catch {
                errorHandler.handle(error, while: "stopping scene")
            }
        }
    }

    var body: some View {
        NavigationStack {
            List {
                if session.scenes.isEmpty {
                    if isLoading {
                        Label { Text("Loading scenes...") } icon: { ProgressView() }
                    } else {
                        Text("No scenes found.")
                    }
                }
                ForEach(session.scenes, id: \.self) { scene in
                    let isCurrent = session.currentSceneStatus?.currentScene == scene
                    HStack {
                        Text(scene.name ?? "Untitled Scene")
                        Spacer()
                        if isCurrent {
                            Image(systemName: "play.circle.fill")
                                .foregroundStyle(.green)
                        }
                    }
                    .contextMenu {
                        if isCurrent {
                            Button(role: .destructive, action: stop) {
                                Label("Stop \(scene.name ?? "Scene")", systemImage: "poweroff")
                            }
                        } else {
                            Button {
                                start(scene)
                            } label: {
                                Label("Start \(scene.name ?? "Scene")", systemImage: "power")
                            }
                        }
                    }
                }
            }
            .navigationTitle("Scenes")
            .task(load)
            .refreshable(action: load)
        }
    }
}
