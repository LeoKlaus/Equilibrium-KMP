import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Commands/CreateCommandView.swift` and `EditCommandView.swift`. Without `existing` it creates a
/// command for one button of a device; the device, group and button are fixed by where the form is opened
/// from, so only the name and the type-specific settings are asked for. Infrared commands are recorded from
/// the original remote instead of saved. With `existing` it edits that command: the device, group and button
/// can be changed too, but not the type, and an infrared command keeps its recorded signal.
struct CreateCommandView: View {

    private struct HeaderRow: Identifiable {
        let id = UUID()
        var header = ""
        var value = ""
    }

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    let device: Device?
    let existing: Command?
    let chooseTarget: Bool
    let onSaved: () -> Void

    @State private var devices: [Device] = []
    @State private var deviceId: KotlinInt?
    @State private var group: CommandGroupType
    @State private var button: RemoteButton
    @State private var name: String
    @State private var type: CommandType
    @State private var btKeyIsMedia: Bool
    @State private var btKey: CommonBluetoothKey
    @State private var btMediaKey: BluetoothMediaKey
    @State private var btCustomKey: String
    @State private var host: String
    @State private var method: HttpMethod
    @State private var requestBody: String
    @State private var headers: [HeaderRow]
    @State private var integrationAction: IntegrationAction
    @State private var integrationEntity: String
    @State private var isSaving = false
    @State private var irResponse: IrResponse?
    @State private var recording: Task<Void, Never>?

    init(device: Device?, group: CommandGroupType, button: RemoteButton, existing: Command? = nil, chooseTarget: Bool = false, onSaved: @escaping () -> Void) {
        self.device = device
        self.existing = existing
        self.chooseTarget = chooseTarget
        self.onSaved = onSaved

        let initial = existing.map { CommandDraft.companion.from(command: $0) }
            ?? CommandDraft(deviceId: device?.id, group: group, button: button)
        _deviceId = State(initialValue: initial.deviceId)
        _group = State(initialValue: initial.group)
        _button = State(initialValue: initial.button)
        _name = State(initialValue: initial.name)
        _type = State(initialValue: initial.type)
        _btKeyIsMedia = State(initialValue: initial.btKeyIsMedia)
        _btKey = State(initialValue: initial.btKey)
        _btMediaKey = State(initialValue: initial.btMediaKey)
        _btCustomKey = State(initialValue: initial.btCustomKey)
        _host = State(initialValue: initial.host)
        _method = State(initialValue: initial.method)
        _requestBody = State(initialValue: initial.body)
        _headers = State(initialValue: initial.headers.map { HeaderRow(header: $0.header, value: $0.value) })
        _integrationAction = State(initialValue: initial.integrationAction)
        _integrationEntity = State(initialValue: initial.integrationEntity)
    }

    private var isEdit: Bool { existing != nil }

    private var targetEditable: Bool { isEdit || chooseTarget }

    private var selectedDevice: Device? { devices.first { $0.id == deviceId } ?? device }

    private static let types: [CommandType] = [.ir, .bluetooth, .network, .integration]

    private var draft: CommandDraft? {
        let draft = CommandDraft(deviceId: deviceId, group: group, button: button)
        draft.id = existing?.id
        draft.name = name
        draft.type = type
        draft.btKeyIsMedia = btKeyIsMedia
        draft.btKey = btKey
        draft.btMediaKey = btMediaKey
        draft.btCustomKey = btCustomKey
        draft.host = host
        draft.method = method
        draft.body = requestBody
        draft.headers = headers.map { CustomHeader(header: $0.header, value: $0.value) }
        draft.integrationAction = integrationAction
        draft.integrationEntity = integrationEntity
        return draft
    }

    private func save() {
        guard let draft else { return }
        isSaving = true
        Task {
            do {
                if isEdit {
                    try await session.updateCommand(draft.toCommand())
                } else {
                    try await session.createCommand(draft.toCommand())
                }
                onSaved()
            } catch {
                errorHandler.handle(error, while: "saving command")
            }
            isSaving = false
        }
    }

    private func record() {
        guard let draft else { return }
        let command = draft.toCommand()
        irResponse = nil
        recording = Task {
            do {
                try await session.recordIrCommand(command) { response in
                    irResponse = response
                    if response == .done {
                        UINotificationFeedbackGenerator().notificationOccurred(.success)
                        Task {
                            try? await Task.sleep(for: .seconds(1))
                            onSaved()
                        }
                    }
                }
            } catch {
                if !Task.isCancelled {
                    errorHandler.handle(error, while: "recording command")
                }
            }
            recording = nil
        }
    }

    private func typeName(_ type: CommandType) -> String {
        switch type {
        case .ir: "Infrared"
        case .bluetooth: "Bluetooth"
        case .network: "Network request"
        case .script: "Script"
        case .integration: "Integration"
        }
    }

    private func integrationName(_ action: IntegrationAction) -> String {
        switch action {
        case .toggleLight: "Toggle Light"
        case .brightnessUp: "Brightness Up"
        case .brightnessDown: "Brightness Down"
        }
    }

    var body: some View {
        List {
            Section {
                TextField(button.displayName, text: $name)
                if targetEditable {
                    Picker("Device", selection: $deviceId) {
                        Text("None").tag(KotlinInt?.none)
                        ForEach(devices, id: \.self) { Text($0.name).tag($0.id) }
                    }
                    Picker("Command group", selection: $group) {
                        ForEach(RemoteButtonCategoriesKt.commandGroupDisplayOrder, id: \.self) { Text($0.displayName) }
                    }
                    Picker("Button", selection: $button) {
                        ForEach(group.buttons.contains(button) ? group.buttons : group.buttons + [button], id: \.self) {
                            Text($0.displayName)
                        }
                    }
                } else {
                    LabeledContent("Device", value: device?.name ?? "None")
                    LabeledContent("Command group", value: group.displayName)
                    LabeledContent("Button", value: button.displayName)
                }
            } footer: {
                Text("Setting the correct button allows Equilibrium to automatically suggest key maps for scenes.")
            }

            Section {
                if isEdit {
                    LabeledContent("Type", value: typeName(type))
                } else {
                    Picker("Type", selection: $type) {
                        ForEach(Self.types, id: \.self) { Text(typeName($0)) }
                    }
                }
            }

            switch type {
            case .ir: if !isEdit { infraredSection }
            case .bluetooth: bluetoothSection
            case .network: networkSection
            case .integration: integrationSection
            default: EmptyView()
            }

            Section {
                if type == .ir && !isEdit {
                    Button(irResponse?.isFailure == true ? "Try Again" : "Start Recording \(draft?.resolvedName ?? button.displayName)", action: record)
                        .disabled(recording != nil || irResponse == .done)
                } else {
                    Button(action: save) {
                        Label(isSaving ? "Saving command…" : "Save", systemImage: "square.and.arrow.down")
                    }
                    .disabled(isSaving || draft?.isValid != true)
                }
            }
        }
        .onDisappear { recording?.cancel() }
        .navigationTitle(isEdit ? "Edit Command" : "New Command")
        .onChange(of: group) { _, group in
            if !group.buttons.contains(button), let first = group.buttons.first { button = first }
        }
        .task {
            guard targetEditable else { return }
            devices = (try? await session.loadDevices()) ?? []
        }
        .navigationBarTitleDisplayMode(.inline)
    }

    private var infraredSection: some View {
        Section {
            if let irResponse {
                Label {
                    Text(irResponse.message(name: draft?.resolvedName ?? button.displayName))
                } icon: {
                    if irResponse.isRecording {
                        ProgressView()
                    } else if irResponse.isFailure {
                        Image(systemName: "xmark.circle.fill").foregroundStyle(.red)
                    } else {
                        Image(systemName: "checkmark.circle.fill").foregroundStyle(.green)
                    }
                }
            } else if recording != nil {
                Label { Text("Connecting to the hub…") } icon: { ProgressView() }
            }
        } header: {
            Text("Infrared Command")
        } footer: {
            if irResponse == nil {
                Text("Point the original remote at the hub's infrared receiver and press the key when asked.")
            }
        }
    }

    private var bluetoothSection: some View {
        Section {
            Picker("Type", selection: $btKeyIsMedia) {
                Text("Regular Key").tag(false)
                Text("Media Key").tag(true)
            }
            if btKeyIsMedia {
                Picker("Media Key", selection: $btMediaKey) {
                    ForEach(BluetoothMediaKey.allCases, id: \.self) { Text($0.displayName) }
                }
            } else {
                Picker("Key", selection: $btKey) {
                    ForEach(CommonBluetoothKey.allCases, id: \.self) { Text($0.displayName) }
                }
                if btKey == .other {
                    TextField("KEY_CODE", text: $btCustomKey)
                        .autocorrectionDisabled()
                        .textInputAutocapitalization(.characters)
                }
            }
        } header: {
            Text("Bluetooth Command")
        } footer: {
            if selectedDevice?.bluetoothAddress?.isEmpty ?? true {
                Text("This device has no associated Bluetooth address! You can still create this command, but you might need to configure the connection for it to work.")
                    .foregroundStyle(.red)
            }
        }
    }

    private var networkSection: some View {
        Group {
            Section("Network Command") {
                TextField("Host", text: $host)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                    .textContentType(.URL)
                Picker("Method", selection: $method) {
                    ForEach(HttpMethod.allCases, id: \.self) { Text($0.name) }
                }
                if draft?.usesBody == true {
                    TextField("Body", text: $requestBody, axis: .vertical)
                        .font(.system(size: 14, design: .monospaced))
                        .lineLimit(3...)
                }
            }
            Section("Headers") {
                ForEach($headers) { $row in
                    HStack {
                        TextField("Header", text: $row.header)
                        Text(verbatim: ":")
                        TextField("Value", text: $row.value)
                    }
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                }
                .onDelete { headers.remove(atOffsets: $0) }
                Button { headers.append(HeaderRow()) } label: { Label("Add Header", systemImage: "plus") }
            }
        }
    }

    private var integrationSection: some View {
        Section {
            Picker("Action", selection: $integrationAction) {
                ForEach(IntegrationAction.allCases, id: \.self) { Text(integrationName($0)) }
            }
            if draft?.needsEntity == true {
                TextField("Entity", text: $integrationEntity)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
            }
        } header: {
            Text("Integration Command")
        } footer: {
            if draft?.needsEntity == true {
                Text("Enter the lights full entity ID from Home Assistant (e.g. \"light.ceiling_lamp\")")
            }
        }
    }
}
