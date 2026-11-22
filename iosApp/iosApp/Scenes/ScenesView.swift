import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Scenes/ScenesView.swift` — the scene list with pull-to-refresh,
/// an empty state, a context menu (start / stop / edit) and a creation sheet.
struct ScenesView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State private var navigationPath = NavigationPath()
    @State private var isLoading = true
    @State private var showSceneCreationSheet = false
    @State private var sceneToDelete: SharedLogic.Scene?

    @Sendable
    private func getScenes() async {
        isLoading = true
        do {
            try await session.loadScenes()
        } catch {
            errorHandler.handle(error, while: "getting scenes from hub")
        }
        isLoading = false
    }

    private func startScene(_ scene: SharedLogic.Scene) {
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

    private func stopScene() {
        Task {
            do {
                try await session.stopCurrentScene()
            } catch {
                errorHandler.handle(error, while: "stopping scene")
            }
        }
    }

    private func deleteScene(_ scene: SharedLogic.Scene) {
        guard let id = scene.id else {
            errorHandler.handle("Scene \(scene.name ?? "") has no ID", while: "deleting scene")
            return
        }
        Task {
            do {
                try await session.deleteScene(id.int32Value)
            } catch {
                errorHandler.handle(error, while: "deleting scene")
            }
        }
    }

    var body: some View {
        NavigationStack(path: $navigationPath) {
            List {
                if session.scenes.isEmpty {
                    if isLoading {
                        Label { Text("Loading scenes...") } icon: { ProgressView() }
                    } else {
                        Text("No scenes found.")
                        Button {
                            showSceneCreationSheet = true
                        } label: {
                            Label("Create one now?", systemImage: "plus")
                        }
                    }
                }
                ForEach(session.scenes, id: \.self) { scene in
                    NavigationLink(destination: SceneDetailView(scene: scene)) {
                        SceneListItem(scene: scene)
                    }
                    .contextMenu {
                        if session.currentSceneStatus?.currentScene == scene {
                            Button(role: .destructive, action: stopScene) {
                                Label("Stop \(scene.name ?? "Scene")", systemImage: "poweroff")
                            }
                        } else {
                            Button {
                                startScene(scene)
                            } label: {
                                Label("Start \(scene.name ?? "Scene")", systemImage: "power")
                            }
                        }
                        Divider()
                        NavigationLink(destination: CreateSceneView(scene: scene)) {
                            Label("Edit \(scene.name ?? "Scene")", systemImage: "pencil")
                        }
                        Button(role: .destructive) {
                            sceneToDelete = scene
                        } label: {
                            Label("Delete \(scene.name ?? "Scene")", systemImage: "trash")
                        }
                    }
                }
            }
            .navigationTitle("Scenes")
            .toolbarTitleDisplayMode(.inlineLarge)
            .task(id: session.currentHub?.id) { await getScenes() }
            .refreshable(action: getScenes)
            .deleteAlert($sceneToDelete, name: { $0.name ?? "Scene" }, onDelete: deleteScene)
            .sheet(isPresented: $showSceneCreationSheet) {
                NavigationStack {
                    CreateSceneView()
                }
            }
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        showSceneCreationSheet = true
                    } label: {
                        Label("Add Scene", systemImage: "plus")
                    }
                }
            }
        }
    }
}
