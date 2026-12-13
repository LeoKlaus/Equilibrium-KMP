import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Ported from `Assistant/DeviceCommandAssistant.swift` and `CommandGroupView.swift`. Walks through the command
/// groups of a new device, one at a time, as a single view that steps forwards and back instead of stacking a
/// view per group.
struct DeviceCommandAssistant: View {

    @Environment(HubSession.self) private var session

    let onClose: () -> Void

    @State private var device: Device
    @State private var step: AssistantStep = AssistantStepCompanion.shared.first
    @State private var creating: RemoteButton?
    @State private var editing: Command?
    @State private var commandToDelete: Command?
    @State private var reloads = 0

    init(device: Device, onClose: @escaping () -> Void) {
        self.onClose = onClose
        _device = State(initialValue: device)
    }

    private var commandGroup: CommandGroupType? {
        switch onEnum(of: step) {
        case .intro(let intro): intro.group
        case .commands(let commands): commands.group
        case .done: nil
        }
    }

    @Sendable
    private func refreshDevice() async {
        guard let id = device.id, case .commands = onEnum(of: step) else { return }
        do {
            device = try await session.device(id.int32Value)
        } catch {
            if !Task.isCancelled {
                ErrorHandler.shared.handle(error, while: "refreshing device")
            }
        }
    }

    var body: some View {
        List {
            switch onEnum(of: step) {
            case .intro(let intro): introSections(intro.group)
            case .commands(let commands): commandSections(commands.group)
            case .done: doneSections
            }
        }
        .navigationTitle(device.name)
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
        }
        .safeAreaInset(edge: .top, spacing: 0) {
            if let progress = step.progress {
                ProgressView(value: Double(progress.first?.intValue ?? 0), total: Double(progress.second?.intValue ?? 1))
                    .padding(.horizontal)
                    .padding(.vertical, 8)
            }
        }
        .task(id: "\(String(describing: step))-\(reloads)", refreshDevice)
        .navigationDestination(item: $editing) { command in
            CreateCommandView(device: device, group: command.commandGroup, button: command.button, existing: command) {
                editing = nil
                reloads += 1
            }
        }
        .deleteAlert($commandToDelete, name: { $0.name }, onDelete: deleteCommand)
        .navigationDestination(item: $creating) { button in
            if let group = commandGroup {
                CreateCommandView(device: device, group: group, button: button) {
                    creating = nil
                    reloads += 1
                }
            }
        }
    }

    // MARK: Steps

    @ViewBuilder
    private func introSections(_ group: CommandGroupType) -> some View {
        if group == RemoteButtonCategoriesKt.commandGroupDisplayOrder.first {
            Section {
                Text("In the next steps, you will teach Equilibrium the different commands to control your \(device.name). This guide will ask for different groups of commands and create them in Equilibrium.")
            } footer: {
                Text("If you want to control the device via Bluetooth, select yes for any group you want to create commands for.")
            }
        }
        Section {
            Text(group.descriptionText)
        }
        Section {
            Button("Add \(group.displayName) commands") { step = step.next }
            Button("This device doesn't have \(group.displayName) commands", role: .destructive) { step = step.skipped }
        }
    }

    @ViewBuilder
    private func commandSections(_ group: CommandGroupType) -> some View {
        let recorded = device.commandsIn(group: group)
        let available = device.availableButtons(group: group)

        if !recorded.isEmpty {
            Section("Recorded Commands") {
                ForEach(recorded, id: \.self) { command in
                    Menu {
                        Button("Test \(command.name)") { test(command) }
                        Button("Edit \(command.name)") { editing = command }
                        Button("Delete \(command.name)", role: .destructive) { commandToDelete = command }
                    } label: {
                        Label { Text(command.name) } icon: { CommandButtonIcon(button: command.button) }
                    }
                    .foregroundStyle(.primary)
                }
            }
        }
        if !available.isEmpty {
            Section("Available Commands") {
                ForEach(available, id: \.self) { button in
                    Button { creating = button } label: {
                        HStack {
                            Label { Text(button.displayName) } icon: { CommandButtonIcon(button: button) }
                            Spacer()
                            Image(systemName: "plus")
                        }
                    }
                    .foregroundStyle(.primary)
                }
            }
        }
        Section {
            Button("Next") { step = step.next }
        }
    }

    @ViewBuilder
    private var doneSections: some View {
        Section {
            Text("\(device.name) is now ready to use!")
            Button("Done") { onClose() }
        }
    }

    private func deleteCommand(_ command: Command) {
        guard let id = command.id else { return }
        Task {
            do {
                try await session.deleteCommand(id.int32Value)
                reloads += 1
            } catch {
                ErrorHandler.shared.handle(error, while: "deleting command")
            }
        }
    }

    private func test(_ command: Command) {
        guard let id = command.id else { return }
        Task {
            do {
                try await session.sendCommand(id.int32Value)
            } catch {
                ErrorHandler.shared.handle(error, while: "sending command")
            }
        }
    }
}
