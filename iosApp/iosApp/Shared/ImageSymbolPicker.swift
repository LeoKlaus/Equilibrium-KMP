import SharedLogic
import SwiftUI

/// Chooses what stands for a device or scene: one of the hub's images or a symbol from the catalogue.
/// Picking one clears the other, so at most one is set.
struct ImageSymbolPicker: View {

    @Binding var imageId: KotlinInt?
    @Binding var symbol: String?

    var body: some View {
        ImagePickerRow(
            selectedId: imageId,
            noneSelected: imageId == nil && symbol == nil,
            noneLabel: "No image or symbol"
        ) { id in
            imageId = id
            symbol = nil
        }
        NavigationLink {
            SymbolPicker(selection: $symbol) { imageId = nil }
        } label: {
            HStack {
                Text("Symbol")
                Spacer()
                if let chosen = SlotSymbols.shared.find(key: symbol) {
                    Image(systemName: chosen.sfSymbol).foregroundStyle(.tint)
                } else {
                    Text("None").foregroundStyle(.secondary)
                }
            }
        }
    }
}
