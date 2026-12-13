import SharedLogic
import SwiftUI

/// The icon for a command's `button` in lists: its catalogue symbol, a colored dot, or the digit it stands for.
struct CommandButtonIcon: View {

    let button: RemoteButton

    private var dotColor: Color? {
        switch button {
        case .green: .green
        case .red: .red
        case .blue: .blue
        case .yellow: .yellow
        default: nil
        }
    }

    var body: some View {
        Group {
            if let symbol = SlotSymbols.shared.find(key: button.symbolKey) {
                Image(systemName: symbol.sfSymbol)
                    .foregroundStyle(.tint)
            } else if let dotColor {
                Image(systemName: "circle.fill")
                    .foregroundStyle(dotColor)
            } else if let digit = button.digit {
                Image(systemName: "\(digit.intValue).square")
                    .foregroundStyle(.tint)
            }
        }
        .frame(width: 28, height: 28)
    }
}
