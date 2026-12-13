import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Lists the hub's bluetooth devices, with pairing help. Given a `selection`, tapping a device chooses it
/// (or "None") instead of opening its connect menu.
struct BluetoothDevicesView: View {

    @Environment(\.dismiss) private var dismiss
    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    var selection: Binding<String?>?

    @State private var devices: [BleDevice] = []
    @State private var isLoading = true

    @Sendable
    private func refresh() async {
        do {
            devices = try await session.loadBleDevices()
        } catch {
            if !Task.isCancelled {
                errorHandler.handle(error, while: "getting bluetooth devices from hub")
            }
        }
        isLoading = false
    }

    private func perform(_ action: String, _ block: @escaping () async throws -> Void) {
        Task {
            do {
                try await block()
            } catch {
                errorHandler.handle(error, while: action)
            }
        }
    }

    private func label(_ device: BleDevice, name: String) -> some View {
        HStack {
            VStack(alignment: .leading) {
                Text(name)
                    .bold()
                Text(device.address)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            Spacer()
            VStack(alignment: .trailing) {
                Text(device.connected ? "Connected" : "Not connected")
                    .foregroundStyle(device.connected ? .green : .red)
                Text(device.paired ? "Paired" : "Not paired")
                    .foregroundStyle(device.paired ? .green : .red)
            }
            .font(.caption2)
        }
    }

    var body: some View {
        List {
            if devices.isEmpty {
                if isLoading {
                    Label { Text("Loading devices from hub...") } icon: { ProgressView() }
                } else {
                    Text("No bluetooth devices connected")
                }
            }
            if let selection {
                Button {
                    selection.wrappedValue = nil
                    dismiss()
                } label: {
                    HStack {
                        Text("None")
                        Spacer()
                        if selection.wrappedValue == nil { Image(systemName: "checkmark").foregroundStyle(.tint) }
                    }
                }
                .foregroundStyle(.primary)
            }
            ForEach(devices, id: \.address) { device in
                let name = device.name.isEmpty ? "Unknown device" : device.name
                if let selection {
                    Button {
                        selection.wrappedValue = device.address
                        dismiss()
                    } label: {
                        HStack {
                            label(device, name: name)
                            if selection.wrappedValue == device.address {
                                Image(systemName: "checkmark").foregroundStyle(.tint)
                            }
                        }
                    }
                    .foregroundStyle(.primary)
                } else {
                    Menu {
                        if device.connected {
                            Button("Disconnect from \(name)") {
                                perform("disconnecting bluetooth devices") { try await session.disconnectBleDevices() }
                            }
                        } else {
                            Button("Connect to \(name)") {
                                perform("connecting to bluetooth device") { try await session.connectBleDevice(device.address) }
                            }
                        }
                    } label: {
                        label(device, name: name)
                    }
                    .foregroundStyle(.primary)
                }
            }

            Section {
                Text("To pair Equilibrium to a new bluetooth device, enable discovery here first and then connect to **Equilibrium Virtual Keyboard** from the bluetooth settings of your device. If pairing doesn't start automatically, use the \"Pair devices\" button below after connecting to the hub.")
                Button {
                    perform("enabling discovery") { try await session.advertiseBle() }
                } label: {
                    Label("Enable discovery", systemImage: "eyes")
                }
                Button {
                    perform("starting pairing") { try await session.pairBle() }
                } label: {
                    Label("Pair devices", systemImage: "link.badge.plus")
                }
            } footer: {
                Text("Warning: The Bluetooth integration in Equilibrium is in the earlier stages of development. While connecting to paired devices and controlling them (usually) works reliably, pairing can take a few attempts to work.")
            }
        }
        .navigationTitle(selection == nil ? "Bluetooth Devices" : "Bluetooth Device")
        .task(refresh)
        .refreshable(action: refresh)
    }
}
