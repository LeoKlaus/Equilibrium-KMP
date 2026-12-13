import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Scenes/CreateSceneView.swift`. Name, device and macro selection are
/// wired up, as are the image, symbol and bluetooth device.
struct CreateSceneView: View {

    @Environment(\.dismiss) private var dismiss
    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    private let isEditView: Bool
    private let sceneId: KotlinInt?

    @State private var isSaving = false
    @State private var allMacros: [Macro] = []
    @State private var allDevices: [Device] = []

    @State private var createdScene: SharedLogic.Scene?

    @State private var name: String
    @State private var imageId: KotlinInt?
    @State private var symbol: String?
    @State private var bluetoothAddress: String?
    @State private var startMacro: Macro?
    @State private var stopMacro: Macro?
    @State private var devices: [Device]
    @State private var assignedMacros: [Macro]

    init(scene: SharedLogic.Scene) {
        isEditView = true
        sceneId = scene.id
        _imageId = State(initialValue: scene.imageId ?? scene.image?.id)
        _symbol = State(initialValue: scene.symbol)
        _name = State(initialValue: scene.name ?? "")
        _bluetoothAddress = State(initialValue: scene.bluetoothAddress)
        _startMacro = State(initialValue: scene.startMacro)
        _stopMacro = State(initialValue: scene.stopMacro)
        _devices = State(initialValue: scene.devices ?? [])
        _assignedMacros = State(initialValue: scene.macros ?? [])
    }

    init() {
        isEditView = false
        sceneId = nil
        _imageId = State(initialValue: nil)
        _symbol = State(initialValue: nil)
        _name = State(initialValue: "")
        _bluetoothAddress = State(initialValue: nil)
        _startMacro = State(initialValue: nil)
        _stopMacro = State(initialValue: nil)
        _devices = State(initialValue: [])
        _assignedMacros = State(initialValue: [])
    }

    @Sendable
    private func load() async {
        do {
            allMacros = try await session.loadMacros()
        } catch {
            errorHandler.handle(error, while: "getting macros from hub")
        }
        do {
            allDevices = try await session.loadDevices()
        } catch {
            errorHandler.handle(error, while: "getting devices from hub")
        }
    }

    private func saveScene() {
        isSaving = true
        let scene = SharedLogic.Scene(
            id: sceneId,
            name: name,
            image: nil,
            imageId: imageId,
            symbol: symbol,
            bluetoothAddress: bluetoothAddress,
            keymap: nil,
            devices: nil,
            deviceIds: devices.compactMap { $0.id },
            startMacro: nil,
            startMacroId: startMacro?.id,
            stopMacro: nil,
            stopMacroId: stopMacro?.id,
            macros: nil,
            macroIds: assignedMacros.compactMap { $0.id }
        )

        Task {
            do {
                if isEditView {
                    _ = try await session.updateScene(scene)
                    dismiss()
                } else {
                    createdScene = try await session.createScene(scene)
                }
            } catch {
                errorHandler.handle(error, while: "saving scene")
            }
            isSaving = false
        }
    }

    var body: some View {
        List {
            TextField("Name", text: $name)

            Section("Image or symbol") {
                ImageSymbolPicker(imageId: $imageId, symbol: $symbol)
            }

            Section {
                BluetoothDeviceField(address: $bluetoothAddress)
            } header: {
                Text("Bluetooth Device")
            } footer: {
                Text("Select the bluetooth device to be used with this scene, if applicable.")
            }

            if isEditView {
                Section {
                    NavigationLink {
                        MacroPicker(title: "Start Macro", macros: allMacros, selection: $startMacro)
                    } label: {
                        LabeledContent("Start Macro", value: startMacro?.name ?? "None")
                    }
                    NavigationLink {
                        MacroPicker(title: "Stop Macro", macros: allMacros, selection: $stopMacro)
                    } label: {
                        LabeledContent("Stop Macro", value: stopMacro?.name ?? "None")
                    }
                } header: {
                    Text("Start/Stop Macros")
                } footer: {
                    Text("These macros will run every time the scene is started or stopped. You should use these to turn on and off devices and change inputs as needed.")
                }

                Section {
                    NavigationLink {
                        DevicesPicker(devices: allDevices, selection: $devices)
                    } label: {
                        LabeledContent("Devices", value: summary(devices.map { $0.name }))
                    }
                } header: {
                    Text("Devices")
                } footer: {
                    Text("All devices included in either start or stop macro and the associated bluetooth device (if applicable) will be added automatically. You can still manually add devices to this scene.")
                }

                Section {
                    NavigationLink {
                        MacrosPicker(macros: allMacros, selection: $assignedMacros)
                    } label: {
                        LabeledContent("Macros", value: summary(assignedMacros.map { $0.name ?? "Unnamed Macro" }))
                    }
                } header: {
                    Text("Other Macros")
                } footer: {
                    Text("These macros will be available as shortcuts for this scene.")
                }
            } else {
                Section {
                    ForEach(allDevices, id: \.self) { device in
                        Button {
                            toggle(device)
                        } label: {
                            HStack {
                                Text(device.name).foregroundStyle(.primary)
                                Spacer()
                                if devices.contains(device) {
                                    Image(systemName: "checkmark").foregroundStyle(.tint)
                                }
                            }
                        }
                        .foregroundStyle(.primary)
                    }
                } header: {
                    Text("Devices")
                } footer: {
                    Text("Select the devices this scene uses. You can set up the start and stop macros afterwards.")
                }
            }

            Button(action: saveScene) {
                if isSaving {
                    HStack {
                        ProgressView()
                        Text("Saving scene...")
                    }
                } else if isEditView {
                    Label("Save Changes", systemImage: "square.and.arrow.down")
                } else {
                    Label("Next", systemImage: "chevron.forward")
                }
            }
            .disabled(isSaving)
        }
        .navigationTitle(isEditView ? "Edit Scene" : "New Scene")
        .task(load)
        .navigationDestination(item: $createdScene) { scene in
            SceneSetupAssistant(scene: scene) { dismiss() }
        }
    }

    private func toggle(_ device: Device) {
        if let index = devices.firstIndex(of: device) {
            devices.remove(at: index)
        } else {
            devices.append(device)
        }
    }

    private func summary(_ names: [String]) -> String {
        switch names.count {
        case 0: return "None"
        case 1: return names[0]
        default: return String(names.count)
        }
    }
}

// MARK: - Pickers

private struct MacroPicker: View {
    let title: String
    let macros: [Macro]
    @Binding var selection: Macro?

    var body: some View {
        List {
            Button {
                selection = nil
            } label: {
                row("None", selected: selection == nil)
            }
            ForEach(macros, id: \.self) { macro in
                Button {
                    selection = macro
                } label: {
                    row(macro.name ?? "Unnamed Macro", selected: selection == macro)
                }
            }
        }
        .navigationTitle(title)
    }

    private func row(_ text: String, selected: Bool) -> some View {
        HStack {
            Text(text).foregroundStyle(.primary)
            Spacer()
            if selected { Image(systemName: "checkmark").foregroundStyle(.tint) }
        }
    }
}

private struct MacrosPicker: View {
    let macros: [Macro]
    @Binding var selection: [Macro]

    var body: some View {
        List(macros, id: \.self) { macro in
            Button {
                toggle(macro)
            } label: {
                HStack {
                    Text(macro.name ?? "Unnamed Macro").foregroundStyle(.primary)
                    Spacer()
                    if selection.contains(macro) {
                        Image(systemName: "checkmark").foregroundStyle(.tint)
                    }
                }
            }
        }
        .navigationTitle("Macros")
    }

    private func toggle(_ macro: Macro) {
        if let index = selection.firstIndex(of: macro) {
            selection.remove(at: index)
        } else {
            selection.append(macro)
        }
    }
}

private struct DevicesPicker: View {
    let devices: [Device]
    @Binding var selection: [Device]

    var body: some View {
        List(devices, id: \.self) { device in
            Button {
                toggle(device)
            } label: {
                HStack {
                    Text(device.name).foregroundStyle(.primary)
                    Spacer()
                    if selection.contains(device) {
                        Image(systemName: "checkmark").foregroundStyle(.tint)
                    }
                }
            }
        }
        .navigationTitle("Devices")
    }

    private func toggle(_ device: Device) {
        if let index = selection.firstIndex(of: device) {
            selection.remove(at: index)
        } else {
            selection.append(device)
        }
    }
}
