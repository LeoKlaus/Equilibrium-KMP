import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported (scaled back) from `Devices/DeviceDetailView.swift`. The paged control-pad
/// `TabView` arrives with the command port; for now this lists the device's commands
/// (tap to send) and macros. The power toggle, macros menu and refresh are ported as-is.
struct DeviceDetailView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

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

    private var content: some View {
        List {
            Section("Commands") {
                let commands = device.commands ?? []
                if commands.isEmpty {
                    Text("No commands").foregroundStyle(.secondary)
                } else {
                    ForEach(commands, id: \.self) { command in
                        Button(command.name) {
                            if let id = command.id { sendCommand(id.int32Value) }
                        }
                    }
                }
            }
            let macros = device.macros ?? []
            if !macros.isEmpty {
                Section("Macros") {
                    ForEach(macros, id: \.self) { macro in
                        Button(macro.name ?? "Unnamed Macro") { sendMacro(macro) }
                    }
                }
            }
            Section {
                NavigationLink(destination: CreateDeviceView(device: device)) {
                    Label("Edit device", systemImage: "pencil")
                }
                Text("Remote control-pads for this device arrive with the command port.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }

    var body: some View {
        content
            .task(getDevice)
            .navigationTitle(device.name)
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                if !(device.macros?.isEmpty ?? true) {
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
