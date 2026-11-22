import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Assistant/BasicDeviceCreationView.swift`. Name / manufacturer / model /
/// type are editable; image and bluetooth rows are read-only until those pickers are
/// ported. Creating a device dismisses afterwards (the original continues into the
/// `DeviceCommandAssistant`, which is not ported yet).
struct CreateDeviceView: View {

    @Environment(\.dismiss) private var dismiss
    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    private let isEditView: Bool
    private let deviceId: KotlinInt?
    private let image: UserImage?
    private let bluetoothAddress: String?

    @State private var name: String
    @State private var manufacturer: String
    @State private var model: String
    @State private var type: DeviceType
    @State private var isSaving = false

    init() {
        isEditView = false
        deviceId = nil
        image = nil
        bluetoothAddress = nil
        _name = State(initialValue: "")
        _manufacturer = State(initialValue: "")
        _model = State(initialValue: "")
        _type = State(initialValue: .other)
    }

    init(device: Device) {
        isEditView = true
        deviceId = device.id
        image = device.image
        bluetoothAddress = device.bluetoothAddress
        _name = State(initialValue: device.name)
        _manufacturer = State(initialValue: device.manufacturer ?? "")
        _model = State(initialValue: device.model ?? "")
        _type = State(initialValue: device.type)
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
            imageId: image?.id,
            commands: nil,
            scenes: nil,
            macros: nil
        )
        Task {
            do {
                if isEditView {
                    try await session.updateDevice(device)
                } else {
                    try await session.createDevice(device)
                }
                dismiss()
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
                Picker("Type", selection: $type) {
                    ForEach(DeviceExtensionsKt.deviceTypeDisplayOrder, id: \.self) { type in
                        Text(type.displayName).tag(type)
                    }
                }
            } footer: {
                Text("Select the type that best fits your device. This information will be used to automatically suggest key maps for your remote.")
            }

            Section("Image") {
                LabeledContent("Image", value: image?.filename ?? "None")
            }

            Section {
                LabeledContent("Device", value: bluetoothAddress ?? "None")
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
                        Label("Save device", systemImage: "terminal")
                    }
                }
                .disabled(isSaving || name.isEmpty)
            }
        }
        .navigationTitle(isEditView ? "Edit Device" : "New Device")
    }
}
