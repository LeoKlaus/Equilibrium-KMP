import SharedLogic
import SwiftUI

private let componentGap: CGFloat = 6

/// Renders one layout cell's component. Ported from the Compose `CellContent`.
struct LayoutCellView: View {

    let cell: LayoutCell
    let actions: SlotActions

    var body: some View {
        switch onEnum(of: cell.component) {
        case .button(let button): SlotButton(slot: button.slot, actions: actions)
        case .dpad(let dpad): DpadView(dpad: dpad, actions: actions)
        case .rocker(let rocker): RockerView(rocker: rocker, actions: actions)
        case .transport(let transport): TransportView(transport: transport, rows: Int(cell.h), actions: actions)
        case .numpad(let numpad): NumpadView(numpad: numpad, actions: actions)
        case .colors(let colors): ColorsView(colors: colors, actions: actions)
        case .unknown(let unknown):
            Text(unknown.type)
                .font(.caption2)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(.secondary.opacity(0.4)))
        }
    }
}

/// Fills `columns` x rows evenly with `items`; a nil item leaves its cell empty.
private struct ButtonGrid<Item, Content: View>: View {

    let items: [Item?]
    let columns: Int
    @ViewBuilder let content: (Item) -> Content

    var body: some View {
        let rows = stride(from: 0, to: items.count, by: columns).map { Array(items[$0..<min($0 + columns, items.count)]) }
        VStack(spacing: componentGap) {
            ForEach(rows.indices, id: \.self) { row in
                HStack(spacing: componentGap) {
                    ForEach(0..<columns, id: \.self) { column in
                        if let item = rows[row].indices.contains(column) ? rows[row][column] : nil {
                            content(item)
                        } else {
                            Color.clear
                        }
                    }
                }
            }
        }
    }
}

struct DpadView: View {
    
    @Environment(\.colorScheme) var colorScheme

    let dpad: LayoutComponent.Dpad
    let actions: SlotActions

    var body: some View {
        GeometryReader { geometry in
            let side = min(geometry.size.width, geometry.size.height)
            let arrow = side * 0.2
            let corner = side * 0.22

            ZStack {
                Circle()
                    .fill(self.colorScheme == .light ? .quinary : .quaternary)
                    .frame(width: side * 0.8, height: side * 0.8)
                arrowButton(dpad.up, "arrowtriangle.up.fill", size: arrow)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                    .padding(side * 0.075)
                arrowButton(dpad.down, "arrowtriangle.down.fill", size: arrow)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                    .padding(side * 0.075)
                arrowButton(dpad.left, "arrowtriangle.left.fill", size: arrow)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                    .padding(side * 0.075)
                arrowButton(dpad.right, "arrowtriangle.right.fill", size: arrow)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
                    .padding(side * 0.075)
                if let select = dpad.select {
                    SlotControl(slot: select, actions: actions) {
                        SlotText(text: actions.label(select), lineLimit: 1)
                            .foregroundStyle(.tint)
                            .frame(width: side * 0.32, height: side * 0.32)
                            .background(Circle().fill(.quinary))
                    }
                    .buttonStyle(.plain)
                }
                cornerButton(dpad.topLeft, size: corner, alignment: .topLeading)
                cornerButton(dpad.topRight, size: corner, alignment: .topTrailing)
                cornerButton(dpad.bottomLeft, size: corner, alignment: .bottomLeading)
                cornerButton(dpad.bottomRight, size: corner, alignment: .bottomTrailing)
            }
            .frame(width: side, height: side)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    @ViewBuilder
    private func arrowButton(_ slot: Slot?, _ symbol: String, size: CGFloat) -> some View {
        if let slot {
            SlotControl(slot: slot, actions: actions) {
                Image(systemName: symbol)
                    .font(.system(size: size * 0.7))
                    .foregroundStyle(.tint.opacity(0.75))
            }
            .buttonStyle(.plain)
            .frame(width: size * 1.6, height: size * 1.6)
        }
    }

    @ViewBuilder
    private func cornerButton(_ slot: Slot?, size: CGFloat, alignment: Alignment) -> some View {
        if let slot {
            SlotButton(slot: slot, actions: actions, lineLimit: 1)
                .frame(width: size, height: size)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: alignment)
        }
    }
}

struct RockerView: View {
    
    @Environment(\.colorScheme) var colorScheme

    let rocker: LayoutComponent.Rocker
    let actions: SlotActions

    var body: some View {
        VStack(spacing: 0) {
            segment(rocker.plus) { Image(systemName: "plus") }
            if let center = rocker.center {
                segment(center) { SlotText(text: actions.label(center), lineLimit: 1) }
            }
            segment(rocker.minus) { Image(systemName: "minus") }
        }
        .background(Capsule().fill(self.colorScheme == .light ? .quinary : .quaternary))
    }

    @ViewBuilder
    private func segment<Content: View>(_ slot: Slot?, @ViewBuilder content: @escaping () -> Content) -> some View {
        if let slot {
            SlotControl(slot: slot, actions: actions, label: content)
                .foregroundStyle(.tint)
                .buttonStyle(.plain)
        } else {
            Color.clear
        }
    }
}

struct TransportView: View {

    let transport: LayoutComponent.Transport
    let rows: Int
    let actions: SlotActions

    var body: some View {
        let slots = transport.buttons
        ButtonGrid(items: slots, columns: max(1, (slots.count + rows - 1) / max(rows, 1))) { slot in
            SlotControl(slot: slot, actions: actions) {
                if let symbol = slot.label == nil ? symbol(for: actions.button(slot)) : nil {
                    Image(systemName: symbol).font(.title3)
                } else {
                    SlotText(text: actions.label(slot), lineLimit: 1)
                }
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.roundedRectangle(radius: 14))
        }
    }

    private func symbol(for button: RemoteButton?) -> String? {
        switch button {
        case .play: "play.fill"
        case .pause: "pause.fill"
        case .playpause: "playpause.fill"
        case .stop: "stop.fill"
        case .fastForward: "forward.fill"
        case .rewind: "backward.fill"
        case .nextTrack: "forward.end.fill"
        case .previousTrack: "backward.end.fill"
        case .record: "record.circle"
        default: nil
        }
    }
}

struct NumpadView: View {

    let numpad: LayoutComponent.Numpad
    let actions: SlotActions

    var body: some View {
        let digits: [Int?] = Array(1...9) + [nil, 0, nil]
        ButtonGrid(items: digits, columns: 3) { digit in
            SlotControl(slot: numpad.digits[KotlinInt(int: Int32(digit))], actions: actions) {
                Text("\(digit)").font(.title3)
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.roundedRectangle(radius: 14))
        }
    }
}

struct ColorsView: View {

    let colors: LayoutComponent.Colors
    let actions: SlotActions

    var body: some View {
        let buttons: [(Slot?, Color)] = [
            (colors.red, .red), (colors.green, .green), (colors.yellow, .yellow), (colors.blue, .blue),
        ]
        HStack(spacing: componentGap) {
            ForEach(buttons.indices, id: \.self) { index in
                let (slot, color) = buttons[index]
                SlotControl(slot: slot, actions: actions) {
                    RoundedRectangle(cornerRadius: 14)
                        .fill(color.opacity(actions.isAssigned(slot) ? 1 : 0.2))
                }
                .buttonStyle(.plain)
            }
        }
    }
}

#Preview {
    let slot = { (name: String) in Slot(commandId: nil, label: name, iconId: nil) }
    let none = SlotActions(commands: [], onCommand: { _ in })
    ScrollView {
        VStack(spacing: 24) {
            DpadView(dpad: LayoutComponent.Dpad(up: slot(""), down: slot(""), left: slot(""), right: slot(""), select: slot("Select"), topLeft: slot("Menu"), topRight: nil, bottomLeft: slot("Home"), bottomRight: slot("Back")), actions: none)
                .frame(width: 240, height: 240)
            RockerView(rocker: LayoutComponent.Rocker(plus: slot(""), minus: slot(""), center: slot("Mute")), actions: none)
                .frame(width: 70, height: 200)
            TransportView(transport: LayoutComponent.Transport(buttons: [slot("<<"), slot("Play"), slot(">>")]), rows: 1, actions: none)
                .frame(height: 56)
            NumpadView(numpad: LayoutComponent.Numpad(digits: [1: slot(""), 2: slot("")]), actions: none)
                .frame(width: 220, height: 280)
            ColorsView(colors: LayoutComponent.Colors(red: slot(""), green: slot(""), yellow: nil, blue: slot("")), actions: none)
                .frame(height: 44)
        }
        .padding()
    }
}
