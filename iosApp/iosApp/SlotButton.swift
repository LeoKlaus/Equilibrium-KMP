import SharedLogic
import SwiftUI

/// Resolves layout slots to the commands they trigger. Ported from the Compose `SlotActions`.
struct SlotActions {

    let commands: [Int32: Command]
    let onCommand: (Int32) -> Void

    init(commands: [Command], onCommand: @escaping (Int32) -> Void) {
        self.commands = Dictionary(commands.compactMap { command in command.id.map { ($0.int32Value, command) } }) { first, _ in first }
        self.onCommand = onCommand
    }

    private func command(for slot: Slot?) -> Command? {
        slot?.commandId.flatMap { commands[$0.int32Value] }
    }

    /// Whether the slot points at a command that exists. Unassigned slots render disabled.
    func isAssigned(_ slot: Slot?) -> Bool { command(for: slot) != nil }

    /// The remote button the slot's command stands for, used to pick an icon.
    func button(_ slot: Slot) -> RemoteButton? { command(for: slot)?.button }

    /// The slot's own label, else the name of its command.
    func label(_ slot: Slot) -> String { slot.label ?? command(for: slot)?.name ?? "" }

    func press(_ slot: Slot?) {
        if let id = slot?.commandId, isAssigned(slot) { onCommand(id.int32Value) }
    }
}

/// A button that triggers a slot: gives a light haptic, runs its command, and is disabled while the
/// slot has no working command. Style it with `.buttonStyle`.
struct SlotControl<Label: View>: View {

    let slot: Slot?
    let actions: SlotActions
    @ViewBuilder let label: () -> Label

    @State private var presses = 0

    var body: some View {
        Button {
            presses += 1
            actions.press(slot)
        } label: {
            label().frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .disabled(!actions.isAssigned(slot))
        .sensoryFeedback(.impact(weight: .light), trigger: presses)
    }
}

/// A rounded text button for a slot, filling its cell.
struct SlotButton: View {

    let slot: Slot
    let actions: SlotActions
    var lineLimit = 2

    var body: some View {
        SlotControl(slot: slot, actions: actions) {
            SlotText(text: actions.label(slot), lineLimit: lineLimit)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.roundedRectangle(radius: 14))
    }
}

struct SlotText: View {

    let text: String
    var lineLimit = 2

    var body: some View {
        Text(text)
            .font(.footnote.weight(.medium))
            .lineLimit(lineLimit)
            .minimumScaleFactor(0.7)
            .multilineTextAlignment(.center)
    }
}

#Preview {
    SlotButton(slot: Slot(commandId: nil, label: "Menu", iconId: nil), actions: SlotActions(commands: [], onCommand: { _ in }))
        .frame(width: 90, height: 90)
        .padding()
}
