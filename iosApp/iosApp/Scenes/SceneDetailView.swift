import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Scenes/SceneDetailView.swift`: the scene's control layout, plus the
/// start/stop and macros toolbar and the refresh.
struct SceneDetailView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State private var layout: LayoutModel?
    @State var scene: SharedLogic.Scene
    var allowsEditing = true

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

    private func sendCommand(_ id: Int32) {
        Task {
            do {
                try await session.sendCommand(id)
            } catch {
                errorHandler.handle(error, while: "sending command")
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

    private var editing: Bool { layout?.isEditing == true }

    private var isCurrent: Bool { scene.id != nil && session.currentSceneStatus?.currentScene?.id == scene.id }

    /// The power and input commands of the startup macro, to put a device right without restarting the scene.
    private var fixCommands: [(commandName: String, deviceName: String?, id: Int32)] {
        (scene.startMacro?.commands ?? []).compactMap { command in
            guard let id = command.id, command.commandGroup == .power || command.commandGroup == .input else { return nil }
            let device = (scene.devices ?? []).first { $0.id == command.deviceId }
            return (command.name, device?.name, id.int32Value)
        }
    }

    private var content: some View {
        RemoteLayoutView(
            model: $layout,
            makeModel: { session.sceneLayout(scene.id?.int32Value ?? 0) },
            commandGroups: (scene.devices ?? []).map { CommandGroup(title: $0.name, commands: $0.commands ?? []) },
            onCommand: sendCommand
        )
    }

    var body: some View {
        content
            .task(getScene)
            .layoutEditing(layout, title: scene.name ?? "", detailsLabel: "Edit scene", editable: allowsEditing, widgetLayout: { AnyView(WidgetLayoutView(scene: scene)) }) { CreateSceneView(scene: scene) }
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                if !editing && isCurrent && !fixCommands.isEmpty {
                    ToolbarItem(placement: .primaryAction) {
                        Menu {
                            ForEach(fixCommands, id: \.id) { fix in
                                Button {
                                    sendCommand(fix.id)
                                } label: {
                                    Text(fix.commandName)
                                    if let device = fix.deviceName {
                                        Text(device)
                                    }
                                }
                            }
                        } label: {
                            Label("Fix", systemImage: "wrench.and.screwdriver")
                        }
                    }
                }

                if !editing && !(scene.macros?.isEmpty ?? true) {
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

                if !editing {
                    ToolbarItem(placement: .primaryAction) {
                        if session.currentSceneStatus?.sceneStatus == .starting
                            || session.currentSceneStatus?.sceneStatus == .stopping {
                            ProgressView()
                        } else if isCurrent {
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
}
