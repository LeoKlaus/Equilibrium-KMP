import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Commands/CreateCommandView.swift`. Creates a command for one button of a device; the device,
/// group and button are fixed by where the form is opened from, so only the name and the type-specific
/// settings are asked for. Infrared commands are recorded from the
/// original remote instead of saved.
struct CreateCommandView: View {

    private struct HeaderRow: Identifiable {
        let id = UUID()
        var header = ""
        var value = ""
    }

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    let device: Device
    let group: CommandGroupType
    let button: RemoteButton
    let onSaved: () -> Void

    @State private var name = ""
    @State private var type: CommandType = .ir
    @State private var btKeyIsMedia = false
    @State private var btKey: CommonBluetoothKey = .up
    @State private var btMediaKey: BluetoothMediaKey = .play
    @State private var btCustomKey = ""
    @State private var host = ""
    @State private var method: HttpMethod = .get
    @State private var requestBody = ""
    @State private var headers: [HeaderRow] = []
    @State private var integrationAction: IntegrationAction = .toggleLight
    @State private var integrationEntity = ""
    @State private var isSaving = false
    @State private var irResponse: IrResponse?
    @State private var recording: Task<Void, Never>?

    private static let types: [CommandType] = [.ir, .bluetooth, .network, .integration]

    private var draft: CommandDraft? {
        guard let id = device.id else { return nil }
        let draft = CommandDraft(deviceId: id.int32Value, group: group, button: button)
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
                try await session.createCommand(draft.toCommand())
                onSaved()
            } catch {
                errorHandler.handle(error, while: "creating command")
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
                LabeledContent("Device", value: device.name)
                LabeledContent("Command group", value: group.displayName)
                LabeledContent("Button", value: button.displayName)
            } footer: {
                Text("Setting the correct button allows Equilibrium to automatically suggest key maps for scenes.")
            }

            Section {
                Picker("Type", selection: $type) {
                    ForEach(Self.types, id: \.self) { Text(typeName($0)) }
                }
            }

            switch type {
            case .ir: infraredSection
            case .bluetooth: bluetoothSection
            case .network: networkSection
            case .integration: integrationSection
            default: EmptyView()
            }

            Section {
                if type == .ir {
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
        .navigationTitle("New Command")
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
            if device.bluetoothAddress?.isEmpty ?? true {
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
