import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Assistant/BasicDeviceCreationView.swift`. Name / manufacturer / model /
/// type / image / bluetooth device are editable.
/// Creating a device continues into the `DeviceCommandAssistant`.
struct CreateDeviceView: View {

    @Environment(\.dismiss) private var dismiss
    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    private let isEditView: Bool
    private let deviceId: KotlinInt?

    @State private var name: String
    @State private var manufacturer: String
    @State private var model: String
    @State private var type: DeviceType
    @State private var imageId: KotlinInt?
    @State private var symbol: String?
    @State private var bluetoothAddress: String?
    @State private var isSaving = false
    @State private var createdDevice: Device?

    init() {
        isEditView = false
        deviceId = nil
        _bluetoothAddress = State(initialValue: nil)
        _name = State(initialValue: "")
        _manufacturer = State(initialValue: "")
        _model = State(initialValue: "")
        _type = State(initialValue: .other)
        _imageId = State(initialValue: nil)
        _symbol = State(initialValue: nil)
    }

    init(device: Device) {
        isEditView = true
        deviceId = device.id
        _bluetoothAddress = State(initialValue: device.bluetoothAddress)
        _name = State(initialValue: device.name)
        _manufacturer = State(initialValue: device.manufacturer ?? "")
        _model = State(initialValue: device.model ?? "")
        _type = State(initialValue: device.type)
        _imageId = State(initialValue: device.imageId ?? device.image?.id)
        _symbol = State(initialValue: device.symbol)
    }

    private func saveDevice() {
        isSaving = true
        let device = Device(
            id: deviceId,
            name: name,
            manufacturer: manufacturer.isEmpty ? nil : manufacturer,
            model: model.isEmpty ? nil : model,
            type: type,
            bluetoothAddress: bluetoothAddress,
            image: nil,
            imageId: imageId,
            symbol: symbol,
            commands: nil,
            scenes: nil,
            macros: nil
        )
        Task {
            do {
                if isEditView {
                    try await session.updateDevice(device)
                    dismiss()
                } else {
                    createdDevice = try await session.createDevice(device)
                }
            } catch {
                errorHandler.handle(error, while: "saving device")
            }
            isSaving = false
        }
    }

    var body: some View {
        List {
            Section {
                TextField("Name", text: $name)
                TextField("Manufacturer", text: $manufacturer)
                TextField("Model", text: $model)
                LabeledContent("Type") {
                    Menu {
                        ForEach(DeviceExtensionsKt.deviceTypeDisplayOrder, id: \.self) { option in
                            Toggle(isOn: Binding(get: { type == option }, set: { _ in type = option })) {
                                Text(option.displayName)
                                Text(option.examples)
                            }
                        }
                    } label: {
                        HStack(spacing: 4) {
                            Text(type.displayName)
                            Image(systemName: "chevron.up.chevron.down").font(.footnote)
                        }
                    }
                }
            } footer: {
                Text("Select the type that best fits your device. This information will be used to automatically suggest key maps for your remote.")
            }

            Section("Image or symbol") {
                ImageSymbolPicker(imageId: $imageId, symbol: $symbol)
            }

            Section {
                BluetoothDeviceField(address: $bluetoothAddress)
            } header: {
                Text("Bluetooth Device")
            } footer: {
                Text("If this device can be controlled with a bluetooth keyboard (like an Apple TV), Equilibrium can connect to it that way.")
            }

            Section {
                Button(action: saveDevice) {
                    if isSaving {
                        HStack {
                            ProgressView()
                            Text("Saving device...")
                        }
                    } else if isEditView {
                        Label("Save changes", systemImage: "square.and.arrow.down")
                    } else {
                        Label("Add commands", systemImage: "terminal")
                    }
                }
                .disabled(isSaving || name.isEmpty)
            }
        }
        .navigationTitle(isEditView ? "Edit Device" : "New Device")
        .navigationDestination(item: $createdDevice) { device in
            DeviceCommandAssistant(device: device) { dismiss() }
        }
    }
}
