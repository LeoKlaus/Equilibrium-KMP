import SharedLogic
import SwiftUI

/// A suggested macro step the user can reorder, remove and set the delay of.
struct MacroStep: Identifiable {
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

/// Lists the commands of the devices, grouped by device, and reports the one picked.
struct CommandPicker: View {
    let devices: [Device]
    let onPick: (Device, Command) -> Void

    var body: some View {
        List {
            if !devices.contains(where: { $0.commands?.contains { $0.id != nil } == true }) {
                Text("There are no commands to add yet.")
                    .foregroundStyle(.secondary)
            }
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

/// One step of a macro being edited: the command, and the wait before the next step unless it is the last.
struct MacroStepRow: View {
    @Binding var row: MacroStep
    let isLast: Bool
    var focus: FocusState<UUID?>.Binding

    var body: some View {
        VStack(alignment: .leading) {
            HStack {
                Label { Text(row.command.name) } icon: { CommandButtonIcon(button: row.command.button) }
                Spacer()
                Text(row.device.name)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if !isLast {
                LabeledContent("Wait after (ms)") {
                    TextField("ms", value: $row.delayMs, format: .number)
                        .keyboardType(.numberPad)
                        .multilineTextAlignment(.trailing)
                        .focused(focus, equals: row.id)
                }
                .font(.footnote)
                .foregroundStyle(.secondary)
            }
        }
    }
}
