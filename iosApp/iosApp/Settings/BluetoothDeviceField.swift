import SharedLogic
import SwiftUI

/// A "Device" row for choosing the bluetooth device that controls a device or scene. Shows the chosen
/// device's name where the hub knows it, else its address.
struct BluetoothDeviceField: View {

    @Environment(HubSession.self) private var session

    @Binding var address: String?

    @State private var devices: [BleDevice] = []

    private var title: String {
        guard let address else { return "None" }
        let name = devices.first { $0.address == address }?.name
        return name?.isEmpty == false ? name! : address
    }

    var body: some View {
        NavigationLink {
            BluetoothDevicesView(selection: $address)
        } label: {
            LabeledContent("Device", value: title)
        }
        .task { devices = (try? await session.loadBleDevices()) ?? [] }
    }
}
