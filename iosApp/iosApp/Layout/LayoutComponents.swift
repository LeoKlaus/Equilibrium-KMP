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
        case .rocker(let rocker): RockerView(rocker: rocker, rows: Int(cell.h), actions: actions)
        case .transport(let transport): TransportView(transport: transport, columns: Int(cell.w), rows: Int(cell.h), actions: actions)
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

    @State private var side: CGFloat = 0

    var body: some View {
        let arrow = side * 0.2
        let corner = side * 0.22

        ZStack {
            Circle()
                .fill(self.colorScheme == .light ? .quinary : .quaternary)
                .frame(width: side * 0.8, height: side * 0.8)
            arrowButton(dpad.up, "up", "arrowtriangle.up.fill", size: arrow)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                .padding(side * 0.075)
            arrowButton(dpad.down, "down", "arrowtriangle.down.fill", size: arrow)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                .padding(side * 0.075)
            arrowButton(dpad.left, "left", "arrowtriangle.left.fill", size: arrow)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                .padding(side * 0.075)
            arrowButton(dpad.right, "right", "arrowtriangle.right.fill", size: arrow)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
                .padding(side * 0.075)
            if dpad.select != nil || actions.editing {
                SlotControl(slot: dpad.select, key: "select", actions: actions, outline: AnyShape(Circle())) {
                    SlotLabel(slot: dpad.select, actions: actions)
                        .foregroundStyle(.tint)
                        .frame(width: side * 0.32, height: side * 0.32)
                        .background(Circle().fill(.quinary))
                }
                .buttonStyle(.plain)
            }
            cornerButton(dpad.topLeft, "top_left", size: corner, alignment: .topLeading)
            cornerButton(dpad.topRight, "top_right", size: corner, alignment: .topTrailing)
            cornerButton(dpad.bottomLeft, "bottom_left", size: corner, alignment: .bottomLeading)
            cornerButton(dpad.bottomRight, "bottom_right", size: corner, alignment: .bottomTrailing)
        }
        .aspectRatio(1, contentMode: .fit)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { side = $0 }
    }

    @ViewBuilder
    private func arrowButton(_ slot: Slot?, _ key: String, _ symbol: String, size: CGFloat) -> some View {
        if slot != nil || actions.editing {
            SlotControl(slot: slot, key: key, actions: actions) {
                Image(systemName: symbol)
                    .font(.system(size: size * 0.7))
                    .foregroundStyle(.tint.opacity(0.75))
            }
            .buttonStyle(.plain)
            .frame(width: size * 1.6, height: size * 1.6)
        }
    }

    @ViewBuilder
    private func cornerButton(_ slot: Slot?, _ key: String, size: CGFloat, alignment: Alignment) -> some View {
        if slot != nil || actions.editing {
            SlotButton(slot: slot, key: key, actions: actions, lineLimit: 1)
                .frame(width: size, height: size)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: alignment)
        }
    }
}

struct RockerView: View {
    
    @Environment(\.colorScheme) var colorScheme

    let rocker: LayoutComponent.Rocker
    let rows: Int
    let actions: SlotActions

    var body: some View {
        VStack(spacing: 0) {
            segment(rocker.plus, "plus", repeats: true) { Image(systemName: "plus") }
            if rocker.center != nil || (actions.editing && rocker.hasRoom(w: 1, h: Int32(rows))) {
                segment(rocker.center, "center") { SlotLabel(slot: rocker.center, actions: actions) }
            }
            segment(rocker.minus, "minus", repeats: true) { Image(systemName: "minus") }
        }
        .background(Capsule().fill(self.colorScheme == .light ? .quinary : .quaternary))
    }

    @ViewBuilder
    private func segment<Content: View>(_ slot: Slot?, _ key: String, repeats: Bool = false, @ViewBuilder content: @escaping () -> Content) -> some View {
        if slot != nil || actions.editing {
            SlotControl(slot: slot, key: key, actions: actions, repeats: repeats, label: content)
                .foregroundStyle(.tint)
                .buttonStyle(.plain)
        } else {
            Color.clear
        }
    }
}

struct TransportView: View {

    let transport: LayoutComponent.Transport
    let columns: Int
    let rows: Int
    let actions: SlotActions

    var body: some View {
        let canAdd = actions.editing && transport.hasRoom(w: Int32(columns), h: Int32(rows))
        let indices = Array(0..<transport.buttons.count + (canAdd ? 1 : 0))
        ButtonGrid(items: indices, columns: max(1, (indices.count + rows - 1) / max(rows, 1))) { index in
            let slot = transport.buttons[safe: index]
            SlotControl(slot: slot, key: String(index), actions: actions) {
                if let slot, slot.label == nil, let symbol = symbol(for: actions.button(slot)) {
                    Image(systemName: symbol).resizable().scaledToFit().frame(maxWidth: 24, maxHeight: 24)
                } else {
                    SlotLabel(slot: slot, actions: actions)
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
            SlotControl(slot: numpad.digits[KotlinInt(int: Int32(digit))], key: String(digit), actions: actions) {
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
        let buttons: [(String, Slot?, Color)] = [
            ("red", colors.red, .red), ("green", colors.green, .green), ("yellow", colors.yellow, .yellow), ("blue", colors.blue, .blue),
        ]
        HStack(spacing: componentGap) {
            ForEach(buttons.indices, id: \.self) { index in
                let (key, slot, color) = buttons[index]
                SlotControl(slot: slot, key: key, actions: actions, showsIcon: false) {
                    RoundedRectangle(cornerRadius: 14)
                        .fill(color.opacity(actions.isAssigned(slot) ? 1 : 0.2))
                }
                .buttonStyle(.plain)
            }
        }
    }
}

#Preview {
    let slot = { (name: String) in Slot(commandId: nil, label: name, iconId: nil, symbol: nil) }
    let none = SlotActions(commands: [], onCommand: { _ in })
    ScrollView {
        VStack(spacing: 24) {
            DpadView(dpad: LayoutComponent.Dpad(up: slot(""), down: slot(""), left: slot(""), right: slot(""), select: slot("Select"), topLeft: slot("Menu"), topRight: nil, bottomLeft: slot("Home"), bottomRight: slot("Back")), actions: none)
                .frame(width: 240, height: 240)
            RockerView(rocker: LayoutComponent.Rocker(plus: slot(""), minus: slot(""), center: slot("Mute")), rows: 3, actions: none)
                .frame(width: 70, height: 200)
            TransportView(transport: LayoutComponent.Transport(buttons: [slot("<<"), slot("Play"), slot(">>")]), columns: 3, rows: 1, actions: none)
                .frame(height: 56)
            NumpadView(numpad: LayoutComponent.Numpad(digits: [1: slot(""), 2: slot("")]), actions: none)
                .frame(width: 220, height: 280)
            ColorsView(colors: LayoutComponent.Colors(red: slot(""), green: slot(""), yellow: nil, blue: slot("")), actions: none)
                .frame(height: 44)
        }
        .padding()
    }
}
