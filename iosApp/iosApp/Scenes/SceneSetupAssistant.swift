import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Walks through setting up a new scene after its details are saved: start macro, stop macro, then done.
/// `onClose` closes the whole flow, whether it was finished or left early.
struct SceneSetupAssistant: View {

    @Environment(HubSession.self) private var session

    let onClose: () -> Void

    @State private var scene: SharedLogic.Scene
    @State private var step = SceneSetupStep.companion.first
    @State private var startSteps: [MacroStep] = []
    @State private var stopSteps: [MacroStep] = []
    @State private var loaded = false
    @State private var saving = false
    @State private var devices: [Device] = []
    @State private var addingCommand = false
    @State private var otherMacros: [Macro]?
    @State private var selectedMacros: Set<Int32> = []
    @FocusState private var focusedStep: UUID?

    init(scene: SharedLogic.Scene, onClose: @escaping () -> Void) {
        _scene = State(initialValue: scene)
        self.onClose = onClose
    }

    @Sendable
    private func loadDevices() async {
        guard !loaded else { return }
        let ids = Set((scene.deviceIds ?? []).map(\.int32Value) + (scene.devices ?? []).compactMap { $0.id?.int32Value })
        do {
            devices = try await session.loadDevices().filter { device in device.id.map { ids.contains($0.int32Value) } ?? false }
            startSteps = MacroSuggestionsKt.suggestStartMacro(devices: devices).map(MacroStep.init)
            stopSteps = MacroSuggestionsKt.suggestStopMacro(devices: devices).map(MacroStep.init)
        } catch {
            if !Task.isCancelled {
                ErrorHandler.shared.handle(error, while: "getting devices from hub")
            }
        }
        loaded = true
    }

    private func saveMacro(_ steps: [MacroStep], prefix: String, setOn: @escaping (SharedLogic.Scene, KotlinInt) -> SharedLogic.Scene) {
        let name = "\(prefix) \(scene.name ?? "")".trimmingCharacters(in: .whitespaces)
        guard let macro = MacroSuggestionsKt.toMacro(steps.map(\.suggestion), name: name) else {
            step = step.next
            return
        }
        saving = true
        Task {
            do {
                let saved = try await session.createMacro(macro)
                scene = try await session.updateScene(setOn(scene, saved.id!))
                step = step.next
            } catch {
                ErrorHandler.shared.handle(error, while: "saving macro")
            }
            saving = false
        }
    }

    @Sendable
    private func loadOtherMacros() async {
        guard step == .otherMacros else { return }
        do {
            otherMacros = MacroSuggestionsKt.attachableTo(try await session.loadMacros(), scene: scene)
        } catch {
            otherMacros = []
            if !Task.isCancelled {
                ErrorHandler.shared.handle(error, while: "getting macros from hub")
            }
        }
    }

    /// Adds the selected macros to the scene as shortcuts, then moves on; nothing is saved if none are selected.
    private func attachMacros() {
        guard !selectedMacros.isEmpty else {
            step = step.next
            return
        }
        saving = true
        Task {
            do {
                scene = try await session.updateScene(scene.forAttaching(macroIds: selectedMacros.map { KotlinInt(int: $0) }))
                step = step.next
            } catch {
                ErrorHandler.shared.handle(error, while: "adding macros")
            }
            saving = false
        }
    }

    private func setInput(_ command: Command?, of device: Device) {
        startSteps = MacroSuggestionsKt.withInput(startSteps.map(\.suggestion), device: device, command: command).map(MacroStep.init)
    }

    var body: some View {
        List {
            switch step {
            case .startMacro:
                macroSections(
                    "This macro runs every time the scene is started. It usually turns on the devices and switches their inputs.",
                    steps: $startSteps,
                    showsSteps: loaded,
                    withInputs: true,
                    onNext: { saveMacro(startSteps, prefix: "Start") { $0.forUpdate(startMacroId: $1, stopMacroId: $0.stopMacroId ?? $0.stopMacro?.id) } }
                )
            case .stopMacro:
                macroSections(
                    "This macro runs every time the scene is stopped. It usually turns the devices off again.",
                    steps: $stopSteps,
                    showsSteps: loaded,
                    withInputs: false,
                    onNext: { saveMacro(stopSteps, prefix: "Stop") { $0.forUpdate(startMacroId: $0.startMacroId ?? $0.startMacro?.id, stopMacroId: $1) } }
                )
            case .otherMacros:
                otherMacrosSections()
            case .done:
                Section {
                    Text("\(scene.name ?? "The scene") is set up.")
                }
                Section {
                    Button("Done") { onClose() }
                }
            }
        }
        .environment(\.editMode, .constant(.active))
        .scrollDismissesKeyboard(.immediately)
        .sheet(isPresented: $addingCommand) {
            NavigationStack {
                CommandPicker(devices: devices) { device, command in
                    if step == .stopMacro {
                        stopSteps.append(MacroStep(MacroSuggestionsKt.suggestStopStep(device: device, command: command)))
                    } else {
                        startSteps.append(MacroStep(MacroSuggestionsKt.suggestStep(device: device, command: command)))
                    }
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
        .navigationTitle(scene.name ?? "Scene")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
        .navigationBarBackButtonHidden()
        .toolbar {
            if let previous = step.previous {
                ToolbarItem(placement: .navigation) {
                    Button { step = previous } label: { Label("Back", systemImage: "chevron.backward") }
                }
            }
            ToolbarItem(placement: .cancellationAction) {
                Button("Close") { onClose() }
            }
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button("Done") { focusedStep = nil }
            }
        }
        .task(loadDevices)
        .task(id: step, loadOtherMacros)
        .safeAreaInset(edge: .top, spacing: 0) {
            if let progress = step.progress {
                ProgressView(value: Double(progress.first?.intValue ?? 0), total: Double(progress.second?.intValue ?? 1))
                    .padding(.horizontal)
                    .padding(.vertical, 8)
            }
        }
    }

    @ViewBuilder
    private func otherMacrosSections() -> some View {
        Section {
            Text("Macros you select here are available as shortcuts for this scene.")
        }
        Section("Macros") {
            if let macros = otherMacros {
                if macros.isEmpty {
                    Text("There are no other macros to add.")
                        .foregroundStyle(.secondary)
                }
                ForEach(macros, id: \.self) { macro in
                    let id = macro.id?.int32Value ?? 0
                    Button {
                        if selectedMacros.contains(id) { selectedMacros.remove(id) } else { selectedMacros.insert(id) }
                    } label: {
                        HStack {
                            Text(macro.name ?? "Unnamed Macro")
                            Spacer()
                            if selectedMacros.contains(id) {
                                Image(systemName: "checkmark")
                            }
                        }
                    }
                    .foregroundStyle(.primary)
                }
            } else {
                ProgressView()
            }
        }
        Section {
            Button(action: attachMacros) {
                if saving {
                    HStack {
                        ProgressView()
                        Text("Saving...")
                    }
                } else {
                    Text(selectedMacros.isEmpty ? "Next" : "Save and continue")
                }
            }
            .disabled(saving)
            Button("Skip") { step = step.next }
                .disabled(saving)
        }
    }

    @ViewBuilder
    private func macroSections(
        _ description: String,
        steps: Binding<[MacroStep]>,
        showsSteps: Bool,
        withInputs: Bool,
        onNext: @escaping () -> Void
    ) -> some View {
        Section {
            Text(description)
        }
        Section {
            if !showsSteps {
                ProgressView()
            } else if steps.wrappedValue.isEmpty {
                Text("Nothing to suggest yet. The scene's devices have no power or input commands.")
                    .foregroundStyle(.secondary)
            }
            ForEach(steps) { $row in
                VStack(alignment: .leading) {
                    HStack {
                        Label { Text(row.command.name) } icon: { CommandButtonIcon(button: row.command.button) }
                        Spacer()
                        Text(row.device.name)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if row.id != steps.wrappedValue.last?.id {
                        LabeledContent("Wait after (ms)") {
                            TextField("ms", value: $row.delayMs, format: .number)
                                .keyboardType(.numberPad)
                                .multilineTextAlignment(.trailing)
                                .focused($focusedStep, equals: row.id)
                        }
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    }
                }
            }
            .onMove { steps.wrappedValue.move(fromOffsets: $0, toOffset: $1) }
            .onDelete { steps.wrappedValue.remove(atOffsets: $0) }
        } header: {
            Text("Commands")
        } footer: {
            if steps.wrappedValue.contains(where: { $0.isToggle }) {
                Text("Some devices only have a power toggle, which switches them off if they are already on.")
            }
        }
        if showsSteps {
            Section {
                Button { addingCommand = true } label: {
                    Label("Add command", systemImage: "plus")
                }
            }
        }
        if withInputs {
            let inputDevices = MacroSuggestionsKt.withInputChoice(devices)
            if !inputDevices.isEmpty {
                Section {
                    ForEach(inputDevices, id: \.self) { device in
                        let steps = startSteps.map(\.suggestion)
                        Menu {
                            Button("None") { setInput(nil, of: device) }
                            ForEach(device.inputCommands(), id: \.self) { command in
                                Button(command.name) { setInput(command, of: device) }
                            }
                        } label: {
                            LabeledContent(device.name, value: MacroSuggestionsKt.inputOf(steps, device: device)?.name ?? "None")
                        }
                        .foregroundStyle(.primary)
                    }
                } header: {
                    Text("Inputs")
                } footer: {
                    Text("These devices have several inputs. Choose the one this macro should switch to.")
                }
            }
        }
        Section {
            Button(action: onNext) {
                if saving {
                    HStack {
                        ProgressView()
                        Text("Saving macro...")
                    }
                } else {
                    Text(steps.wrappedValue.isEmpty ? "Next" : "Save and continue")
                }
            }
            .disabled(saving)
            Button("Skip") { step = step.next }
                .disabled(saving)
        }
    }
}

/// A suggested macro step the user can reorder, remove and set the delay of.
private struct MacroStep: Identifiable {
    let id = UUID()
    let device: Device
    let command: Command
    var delayMs: Int
    let isToggle: Bool

    init(_ suggestion: MacroStepSuggestion) {
        device = suggestion.device
        command = suggestion.command
        delayMs = Int(suggestion.delayMs)
        isToggle = suggestion.isToggle
    }

    var suggestion: MacroStepSuggestion {
        MacroStepSuggestion(device: device, command: command, delayMs: Int32(delayMs), isToggle: isToggle)
    }
}

/// Lists the commands of the scene's devices, grouped by device, and reports the one picked.
private struct CommandPicker: View {
    let devices: [Device]
    let onPick: (Device, Command) -> Void

    var body: some View {
        List {
            ForEach(devices.filter { $0.commands?.contains { $0.id != nil } == true }, id: \.self) { device in
                Section(device.name) {
                    ForEach((device.commands ?? []).filter { $0.id != nil }, id: \.self) { command in
                        Button { onPick(device, command) } label: {
                            Label { Text(command.name) } icon: { CommandButtonIcon(button: command.button) }
                        }
                        .foregroundStyle(.primary)
                    }
                }
            }
        }
        .navigationTitle("Add Command")
    }
}
