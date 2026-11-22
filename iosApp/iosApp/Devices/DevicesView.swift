import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Devices/DevicesView.swift` + `DeviceListView.swift`.
struct DevicesView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State private var isLoading = true
    @State private var showDeviceCreationSheet = false
    @State private var deviceToDelete: Device?

    @Sendable
    private func getDevices() async {
        isLoading = true
        do {
            try await session.loadDevices()
        } catch {
            errorHandler.handle(error, while: "getting devices")
        }
        isLoading = false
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

    private func deleteDevice(_ device: Device) {
        guard let id = device.id else {
            errorHandler.handle("\(device.name) has no ID", while: "deleting device")
            return
        }
        Task {
            do {
                try await session.deleteDevice(id.int32Value)
            } catch {
                errorHandler.handle(error, while: "deleting device")
            }
        }
    }

    var body: some View {
        NavigationStack {
            List {
                if session.devices.isEmpty {
                    if isLoading {
                        Label { Text("Loading devices...") } icon: { ProgressView() }
                    } else {
                        Text("No devices found.")
                        Button {
                            showDeviceCreationSheet = true
                        } label: {
                            Label("Create one now?", systemImage: "plus")
                        }
                    }
                }

                ForEach(session.devices, id: \.self) { device in
                    NavigationLink(destination: DeviceDetailView(device: device)) {
                        DeviceListItem(device: device)
                    }
                    .contextMenu {
                        if let id = device.commandId(for: .powerToggle) {
                            Button { sendCommand(id) } label: {
                                Label("Toggle Power", systemImage: "power")
                            }
                        }
                        if let id = device.commandId(for: .powerOn) {
                            Button { sendCommand(id) } label: {
                                Label("Turn On", systemImage: "togglepower")
                            }
                        }
                        if let id = device.commandId(for: .powerOff) {
                            Button(role: .destructive) { sendCommand(id) } label: {
                                Label("Turn Off", systemImage: "poweroff")
                            }
                        }
                        Divider()
                        NavigationLink(destination: CreateDeviceView(device: device)) {
                            Label("Edit \(device.name)", systemImage: "pencil")
                        }
                        Button(role: .destructive) {
                            deviceToDelete = device
                        } label: {
                            Label("Delete \(device.name)", systemImage: "trash")
                        }
                    }
                }
            }
            .navigationTitle("Devices")
            .toolbarTitleDisplayMode(.inlineLarge)
            .task(id: session.currentHub?.id) { await getDevices() }
            .refreshable(action: getDevices)
            .deleteAlert($deviceToDelete, name: { $0.name }, onDelete: deleteDevice)
            .sheet(isPresented: $showDeviceCreationSheet) {
                NavigationStack {
                    CreateDeviceView()
                }
            }
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        showDeviceCreationSheet = true
                    } label: {
                        Label("Add Device", systemImage: "plus")
                    }
                }
            }
        }
    }
}
