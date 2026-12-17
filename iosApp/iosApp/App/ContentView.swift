import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `ContentView.swift` — the Scenes / Devices / Settings tabs plus the
/// current-scene accessory, and the status-websocket lifecycle.
struct ContentView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @Environment(\.scenePhase) private var scenePhase
    @State private var showScene = false
    @State private var linkedScene: SharedLogic.Scene?

    var body: some View {
        Group {
            if #available(iOS 26.1, macOS 26.1, *) {
                TabView {
                    Tab("Scenes", systemImage: "tv") { ScenesView() }
                    Tab("Devices", systemImage: "cpu") { DevicesView() }
                    Tab("Settings", systemImage: "gear") { SettingsView() }
                }
                #if os(iOS)
                .tabViewBottomAccessory(isEnabled: session.currentSceneStatus?.currentScene != nil) {
                    CurrentSceneQuickSettings { showScene = true }
                }
                #else
                .tabViewStyle(.sidebarAdaptable)
                .overlay(alignment: .bottom) {
                    CurrentSceneQuickSettings { showScene = true }
                        .padding(.vertical)
                        .background(.thinMaterial)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                        .padding()
                        .frame(height: 45)
                        .offset(y: -60)
                        .shadow(radius: 10)
                        .transition(.move(edge: .bottom))
                }
                #endif
            } else {
                TabView {
                    ScenesView()
                        .tabItem { Label("Scenes", systemImage: "tv") }
                    DevicesView()
                        .tabItem { Label("Devices", systemImage: "cpu") }
                    SettingsView()
                        .tabItem { Label("Settings", systemImage: "gear") }
                }
                .overlay(alignment: .bottom) {
                    CurrentSceneQuickSettings { showScene = true }
                        .padding(.vertical)
                        .background(.thinMaterial)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                        .padding()
                        .frame(height: 45)
                        .offset(y: -60)
                        .shadow(radius: 10)
                        .transition(.move(edge: .bottom))
                }
            }
        }
        .animation(.default, value: session.currentSceneStatus?.currentScene != nil)
        .sheet(isPresented: $showScene) {
            if let scene = session.currentSceneStatus?.currentScene {
                NavigationStack {
                    SceneDetailView(scene: scene, allowsEditing: false)
                        .toolbar {
                            ToolbarItem(placement: .cancellationAction) { Button("Close") { showScene = false } }
                        }
                }
                .presentationDetents([.medium, .large])
            }
        }
        .sheet(isPresented: Binding(get: { linkedScene != nil }, set: { if !$0 { linkedScene = nil } })) {
            if let scene = linkedScene {
                NavigationStack {
                    SceneDetailView(scene: scene, allowsEditing: false)
                        .toolbar {
                            ToolbarItem(placement: .cancellationAction) { Button("Close") { linkedScene = nil } }
                        }
                }
                .presentationDetents([.medium, .large])
            }
        }
        .onOpenURL(perform: self.open)
        .onChange(of: session.currentSceneStatus?.currentScene == nil) { _, none in
            if none { showScene = false }
        }
        .task(id: "\(session.currentHub?.id ?? "")-\(scenePhase == .active)") {
            guard scenePhase == .active else {
                try? await session.closeStatusWebsocket()
                return
            }
            do {
                try await session.connectToStatusWebsocket()
            } catch {
                errorHandler.handle(error, while: "connecting to status socket")
            }
        }
        .onDisappear {
            Task { try? await session.closeStatusWebsocket() }
        }
    }

    /// Handles `equilibrium://scene/<id>`, which the widget links to.
    private func open(_ url: URL) {
        guard url.scheme == "equilibrium", url.host == "scene",
              let id = Int32(url.lastPathComponent) else { return }
        if session.currentSceneStatus?.currentScene?.id?.int32Value == id {
            showScene = true
            return
        }
        Task {
            do {
                linkedScene = try await session.scene(id)
            } catch {
                errorHandler.handle(error, while: "opening scene")
            }
        }
    }
}
