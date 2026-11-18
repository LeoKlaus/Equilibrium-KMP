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

    /// The slot's own label, else the name of its command.
    func label(_ slot: Slot) -> String { slot.label ?? command(for: slot)?.name ?? "" }

    func press(_ slot: Slot?) {
        if let id = slot?.commandId, isAssigned(slot) { onCommand(id.int32Value) }
    }
}

/// A rounded text button for a slot, filling its cell, with a light haptic on press.
struct SlotButton: View {

    let slot: Slot
    let actions: SlotActions

    @State private var presses = 0

    var body: some View {
        Button {
            presses += 1
            actions.press(slot)
        } label: {
            Text(actions.label(slot))
                .font(.footnote.weight(.medium))
                .lineLimit(2)
                .minimumScaleFactor(0.7)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.roundedRectangle(radius: 14))
        .disabled(!actions.isAssigned(slot))
        .sensoryFeedback(.impact(weight: .light), trigger: presses)
    }
}

#Preview {
    SlotButton(slot: Slot(commandId: nil, label: "Menu", iconId: nil), actions: SlotActions(commands: [], onCommand: { _ in }))
        .frame(width: 90, height: 90)
        .padding()
}
