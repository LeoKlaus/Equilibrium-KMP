import SwiftUI

extension View {
    func deleteAlert<Item>(
        _ item: Binding<Item?>,
        name: @escaping (Item) -> String,
        onDelete: @escaping (Item) -> Void
    ) -> some View {
        alert(
            "Delete \(item.wrappedValue.map(name) ?? "")?",
            isPresented: Binding(get: { item.wrappedValue != nil }, set: { if !$0 { item.wrappedValue = nil } }),
            presenting: item.wrappedValue
        ) { value in
            Button("Delete", role: .destructive) { onDelete(value) }
            Button("Cancel", role: .cancel) {}
        }
    }
}
