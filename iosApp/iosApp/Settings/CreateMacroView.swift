import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Creates a macro from commands of any device. `onSaved` gets the macro the hub created.
struct CreateMacroView: View {

    @Environment(HubSession.self) private var session

    let onSaved: (Macro) -> Void

    @State private var name = ""
    @State private var steps: [MacroStep] = []
    @State private var devices: [Device] = []
    @State private var addingCommand = false
    @State private var saving = false
    @FocusState private var focusedStep: UUID?

    private var macro: Macro? {
        MacroSuggestionsKt.toMacro(steps.map(\.suggestion), name: name.trimmingCharacters(in: .whitespaces))
    }

    @Sendable
    private func loadDevices() async {
        do {
            devices = try await session.loadDevices()
        } catch {
            if !Task.isCancelled {
                ErrorHandler.shared.handle(error, while: "getting devices from hub")
            }
        }
    }

    private func save() {
        guard let macro else { return }
        saving = true
        Task {
            do {
                onSaved(try await session.createMacro(macro))
            } catch {
                ErrorHandler.shared.handle(error, while: "saving macro")
            }
            saving = false
        }
    }

    var body: some View {
        List {
            Section("Name") {
                TextField("Name", text: $name)
            }
            Section {
                if steps.isEmpty {
                    Text("Add the commands this macro should send, in order.")
                        .foregroundStyle(.secondary)
                }
                ForEach($steps) { $row in
                    MacroStepRow(row: $row, isLast: row.id == steps.last?.id, focus: $focusedStep)
                }
                .onMove { steps.move(fromOffsets: $0, toOffset: $1) }
                .onDelete { steps.remove(atOffsets: $0) }
            } header: {
                Text("Commands")
            }
            Section {
                Button { addingCommand = true } label: {
                    Label("Add command", systemImage: "plus")
                }
            }
            Section {
                Button(action: save) {
                    if saving {
                        HStack {
                            ProgressView()
                            Text("Saving macro...")
                        }
                    } else {
                        Text("Save Macro")
                    }
                }
                .disabled(macro == nil || saving)
            }
        }
        .environment(\.editMode, .constant(.active))
        .scrollDismissesKeyboard(.immediately)
        .sheet(isPresented: $addingCommand) {
            NavigationStack {
                CommandPicker(devices: devices) { device, command in
                    steps.append(MacroStep(MacroSuggestionsKt.suggestStep(device: device, command: command)))
                    addingCommand = false
                }
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancel") { addingCommand = false }
                    }
                }
            }
            .environment(\.editMode, .constant(.inactive))
        }
        .navigationTitle("New Macro")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button("Done") { focusedStep = nil }
            }
        }
        .task(loadDevices)
        .onChange(of: addingCommand) { _, adding in
            if adding && devices.isEmpty { Task { await loadDevices() } }
        }
    }
}
