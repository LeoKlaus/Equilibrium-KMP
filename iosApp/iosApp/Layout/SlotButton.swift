import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Resolves layout slots to the commands they trigger. Ported from the Compose `SlotActions`.
struct SlotActions {

    let commands: [Int32: Command]
    let onCommand: (Int32) -> Void
    /// While editing, pressing a slot opens it for editing instead, and every slot stays pressable so empty ones can be filled.
    var editing = false
    var cellId = ""
    var onEditSlot: (_ cellId: String, _ key: String) -> Void = { _, _ in }

    init(commands: [Command], onCommand: @escaping (Int32) -> Void, editing: Bool = false, onEditSlot: @escaping (String, String) -> Void = { _, _ in }) {
        self.commands = Dictionary(commands.compactMap { command in command.id.map { ($0.int32Value, command) } }) { first, _ in first }
        self.onCommand = onCommand
        self.editing = editing
        self.onEditSlot = onEditSlot
    }

    func forCell(_ id: String) -> SlotActions {
        var actions = self
        actions.cellId = id
        return actions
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

    func isEnabled(_ slot: Slot?) -> Bool { editing || isAssigned(slot) }

    func press(_ key: String, _ slot: Slot?) {
        if editing {
            onEditSlot(cellId, key)
        } else if let id = slot?.commandId, isAssigned(slot) {
            onCommand(id.int32Value)
        }
    }
}

/// A button that triggers a slot: gives a light haptic, runs its command, and is disabled while the
/// slot has no working command. While editing, an empty slot is dimmed and a slot without a working
/// command is outlined. Style it with `.buttonStyle`.
struct SlotControl<Label: View>: View {

    let slot: Slot?
    let key: String
    let actions: SlotActions
    var outline = AnyShape(RoundedRectangle(cornerRadius: 14))
    /// Whether a slot's icon or symbol takes the place of the label; off for controls that are their own picture.
    var showsIcon = true
    /// Whether holding the button repeats its command (not while editing, where a press opens the slot).
    var repeats = false
    @ViewBuilder let label: () -> Label

    @ViewBuilder
    private var content: some View {
        if showsIcon, let iconId = slot?.iconId {
            ImageView(id: iconId.int32Value)
                .frame(maxWidth: 32, maxHeight: 32)
                .accessibilityLabel(slot.map(actions.label) ?? "")
        } else if showsIcon, let symbol = SlotSymbols.shared.find(key: slot?.symbol) {
            Image(systemName: symbol.sfSymbol)
                .resizable()
                .scaledToFit()
                .frame(maxWidth: 24, maxHeight: 24)
                .foregroundStyle(.tint)
                .accessibilityLabel(slot.map(actions.label) ?? symbol.label)
        } else {
            label()
        }
    }

    var body: some View {
        Button {
            ImpactGenerator.shared.impactOccured(style: .medium)
            actions.press(key, slot)
        } label: {
            content.frame(maxWidth: .infinity, maxHeight: .infinity).contentShape(Rectangle())
        }
        .buttonRepeatBehavior(repeats && !actions.editing ? .enabled : .disabled)
        .disabled(!actions.isEnabled(slot))
        .opacity(actions.editing && slot == nil ? 0.3 : 1)
        .overlay {
            if actions.editing && slot != nil && !actions.isAssigned(slot) {
                outline.stroke(.red, lineWidth: 1.5).allowsHitTesting(false)
            }
        }
    }
}

/// A rounded text button for a slot, filling its cell.
struct SlotButton: View {

    let slot: Slot?
    var key = "slot"
    let actions: SlotActions
    var lineLimit = 2

    var body: some View {
        SlotControl(slot: slot, key: key, actions: actions) {
            if let slot {
                SlotText(text: actions.label(slot), lineLimit: lineLimit)
            } else {
                Image(systemName: "plus")
            }
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.roundedRectangle(radius: 14))
    }
}

/// A slot's text, or a plus for a slot that isn't there yet.
struct SlotLabel: View {

    let slot: Slot?
    let actions: SlotActions

    var body: some View {
        if let slot { SlotText(text: actions.label(slot), lineLimit: 1) } else { Image(systemName: "plus") }
    }
}

struct SlotText: View {

    let text: String
    var lineLimit = 2

    var body: some View {
        Text(text)
            .font(.footnote.weight(.medium))
            .lineLimit(lineLimit)
            .minimumScaleFactor(0.5)
            .multilineTextAlignment(.center)
    }
}

#Preview {
    SlotButton(slot: Slot(commandId: nil, label: "Menu", iconId: nil, symbol: nil), actions: SlotActions(commands: [], onCommand: { _ in }))
        .frame(width: 90, height: 90)
        .padding()
}
