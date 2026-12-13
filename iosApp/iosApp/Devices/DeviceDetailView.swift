import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Devices/DeviceDetailView.swift`: the device's control layout, plus the
/// power toggle, macros menu and refresh.
struct DeviceDetailView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State private var layout: LayoutModel?
    @State var device: Device

    @Sendable
    private func getDevice() async {
        guard let id = device.id else {
            errorHandler.handle("\(device.name) has no id", while: "getting device from hub")
            return
        }
        do {
            device = try await session.device(id.int32Value)
        } catch {
            errorHandler.handle(error, while: "getting device from hub")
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

    private var content: some View {
        RemoteLayoutView(
            model: $layout,
            makeModel: { session.deviceLayout(device.id?.int32Value ?? 0) },
            commandGroups: [CommandGroup(title: device.name, commands: device.commands ?? [])],
            onCommand: sendCommand
        )
    }

    private var commandList: some View {
        CommandListView(
            title: "\(device.name) Commands",
            load: {
                guard let id = device.id else { return [] }
                return try await session.device(id.int32Value).commands ?? []
            },
            subtitle: { $0.commandGroup.displayName },
            addFor: device
        )
    }

    var body: some View {
        content
            .task(getDevice)
            .layoutEditing(layout, title: device.name, detailsLabel: "Edit device", commands: { AnyView(commandList) }) {
                CreateDeviceView(device: device)
            }
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                if !editing && !(device.macros?.isEmpty ?? true) {
                    ToolbarItem(placement: .primaryAction) {
                        Menu {
                            ForEach(device.macros ?? [], id: \.self) { macro in
                                Button(macro.name ?? "Unnamed Macro") { sendMacro(macro) }
                            }
                        } label: {
                            Label("Macros", systemImage: "command")
                        }
                    }
                }

                if !editing {
                    ToolbarItem(placement: .primaryAction) {
                        if session.isPowered(device), let id = device.powerOffId {
                            Button(role: .destructive) { sendCommand(id) } label: {
                                Image(systemName: "power.circle.fill").foregroundStyle(.red)
                            }
                            .accessibilityHint(Text("Turn \(device.name) off"))
                        } else if let id = device.powerOnId {
                            Button { sendCommand(id) } label: {
                                Image(systemName: "power.circle").foregroundStyle(.green)
                            }
                            .accessibilityHint(Text("Turn \(device.name) on"))
                        }
                    }
                }
            }
    }
}
