import SharedLogic
import SwiftUI

struct CommandGroup {
    let title: String
    let commands: [Command]
}

struct EditedSlot: Identifiable {
    let cellId: String
    let key: String
    var id: String { "\(cellId)/\(key)" }
}

/// Picks the command (and an optional label) for one slot of a component; Remove empties the slot.
/// Ported from the Compose `SlotEditDialog`.
struct SlotEditSheet: View {

    @Environment(\.dismiss) private var dismiss

    let component: LayoutComponent
    let key: String
    let groups: [CommandGroup]
    let onApply: (Slot?) -> Void

    @State private var commandId: KotlinInt?
    @State private var label: String

    private let slot: Slot?

    init(component: LayoutComponent, key: String, groups: [CommandGroup], onApply: @escaping (Slot?) -> Void) {
        self.component = component
        self.key = key
        self.groups = groups
        self.onApply = onApply
        let slot = component.slot(key)
        self.slot = slot
        _commandId = State(initialValue: slot?.commandId)
        _label = State(initialValue: slot?.label ?? "")
    }

    private var removable: Bool {
        switch onEnum(of: component) {
        case .dpad, .rocker, .transport: slot != nil
        default: false
        }
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("Label", text: $label, prompt: Text("Command name"))
                }
                Section {
                    option("No command", selected: commandId == nil) { apply(nil) }
                }
                ForEach(Array(groups.filter { !$0.commands.isEmpty }.enumerated()), id: \.offset) { _, group in
                    Section(groups.count > 1 ? group.title : "") {
                        ForEach(group.commands, id: \.id) { command in
                            option(command.name, selected: command.id == commandId) { apply(command.id) }
                        }
                    }
                }
                if removable {
                    Section {
                        Button("Remove", role: .destructive) { onApply(nil); dismiss() }
                    }
                }
            }
            .navigationTitle("\(component.displayName) – \(slotName)")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Apply") { apply(commandId) }
                }
            }
        }
    }

    /// Picking a command applies it together with the label as typed so far, and closes the sheet.
    private func apply(_ commandId: KotlinInt?) {
        let trimmed = label.trimmingCharacters(in: .whitespaces)
        onApply(Slot(commandId: commandId, label: trimmed.isEmpty ? nil : trimmed, iconId: slot?.iconId))
        dismiss()
    }

    private func option(_ title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack {
                Text(title)
                Spacer()
                if selected { Image(systemName: "checkmark").foregroundStyle(.tint) }
            }
        }
        .foregroundStyle(.primary)
    }

    private var slotName: String {
        switch onEnum(of: component) {
        case .transport: "Button \((Int(key) ?? 0) + 1)"
        case .numpad: "Digit \(key)"
        default: key == "slot" ? "Button" : key.replacingOccurrences(of: "_", with: " ").capitalized
        }
    }
}

private extension LayoutComponent {

    /// The slot kept under `key`, mirroring the shared `slot(key)`.
    func slot(_ key: String) -> Slot? {
        switch onEnum(of: self) {
        case .button(let button): button.slot
        case .dpad(let dpad):
            switch key {
            case "up": dpad.up
            case "down": dpad.down
            case "left": dpad.left
            case "right": dpad.right
            case "select": dpad.select
            case "top_left": dpad.topLeft
            case "top_right": dpad.topRight
            case "bottom_left": dpad.bottomLeft
            case "bottom_right": dpad.bottomRight
            default: nil
            }
        case .rocker(let rocker):
            switch key {
            case "plus": rocker.plus
            case "minus": rocker.minus
            case "center": rocker.center
            default: nil
            }
        case .transport(let transport): Int(key).flatMap { transport.buttons[safe: $0] }
        case .numpad(let numpad): Int32(key).flatMap { numpad.digits[KotlinInt(int: $0)] }
        case .colors(let colors):
            switch key {
            case "red": colors.red
            case "green": colors.green
            case "yellow": colors.yellow
            case "blue": colors.blue
            default: nil
            }
        case .unknown: nil
        }
    }
}
