import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `ContentView.swift` — the Scenes / Devices / Settings tabs plus the
/// current-scene accessory, and the status-websocket lifecycle.
struct ContentView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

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
                    CurrentSceneQuickSettings()
                }
                #else
                .tabViewStyle(.sidebarAdaptable)
                .overlay(alignment: .bottom) {
                    CurrentSceneQuickSettings()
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
                    CurrentSceneQuickSettings()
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
        .task { await session.observe() }
        .task {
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
}
