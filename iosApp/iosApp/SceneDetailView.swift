import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Scenes/SceneDetailView.swift`. The original hosts a paged `TabView`
/// of remote control-pads (`CommonControlsView` / `NumberControlGroup` /
/// `OtherControlGroup`); those come with the remote/command port, so for now this
/// shows the scene's devices and macros. The `.task` refresh and the start/stop +
/// macros toolbar are ported as-is.
struct SceneDetailView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State var scene: SharedLogic.Scene

    @Sendable
    private func getScene() async {
        guard let id = scene.id else {
            errorHandler.handle("\(scene.name ?? "scene") has no id", while: "getting scene details from hub")
            return
        }
        do {
            scene = try await session.scene(id.int32Value)
        } catch {
            errorHandler.handle(error, while: "getting scene details from hub")
        }
    }

    private func startScene() {
        guard let id = scene.id else {
            errorHandler.handle("\(scene.name ?? "scene") has no id", while: "starting scene")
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

    private func sendMacro(_ macro: Macro) {
        guard let id = macro.id else {
            errorHandler.handle("\(macro.name ?? "Macro") has no id", while: "executing macro")
            return
        }
        Task {
            do {
                try await session.sendMacro(id.int32Value)
            } catch {
                errorHandler.handle(error, while: "executing macro")
            }
        }
    }

    private var content: some View {
        List {
            Section("Devices") {
                let devices = scene.devices ?? []
                if devices.isEmpty {
                    Text("No devices").foregroundStyle(.secondary)
                } else {
                    ForEach(devices, id: \.self) { device in
                        VStack(alignment: .leading) {
                            Text(device.name)
                            if let subtitle = [device.manufacturer, device.model].compactMap({ $0 }).joined(separator: " ").nilIfEmpty {
                                Text(subtitle).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                    }
                }
            }

            let macros = scene.macros ?? []
            if !macros.isEmpty {
                Section("Macros") {
                    ForEach(macros, id: \.self) { macro in
                        Button(macro.name ?? "Unnamed Macro") {
                            sendMacro(macro)
                        }
                    }
                }
            }

            Section {
                Text("Remote control-pads for this scene are coming with the command port.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }

    var body: some View {
        content
            .task(getScene)
            .navigationTitle(scene.name ?? "")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                if !(scene.macros?.isEmpty ?? true) {
                    ToolbarItem(placement: .primaryAction) {
                        Menu {
                            ForEach(scene.macros ?? [], id: \.self) { macro in
                                Button(macro.name ?? "Unnamed Macro") {
                                    sendMacro(macro)
                                }
                            }
                        } label: {
                            Label("Macros", systemImage: "command")
                        }
                    }
                }

                ToolbarItem(placement: .primaryAction) {
                    if session.currentSceneStatus?.sceneStatus == .starting
                        || session.currentSceneStatus?.sceneStatus == .stopping {
                        ProgressView()
                    } else if session.currentSceneStatus?.currentScene == scene {
                        Button(role: .destructive, action: stopScene) {
                            Image(systemName: "power.circle.fill")
                                .foregroundStyle(.red)
                        }
                        .accessibilityHint(Text("Stop \(scene.name ?? "scene")"))
                    } else {
                        Button(action: startScene) {
                            Image(systemName: "power.circle")
                                .foregroundStyle(.green)
                        }
                        .accessibilityHint(Text("Start \(scene.name ?? "scene")"))
                    }
                }
            }
    }
}

private extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
}
