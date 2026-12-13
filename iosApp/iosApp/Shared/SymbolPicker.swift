import SharedLogic
import SwiftUI

/// Picks a symbol from the shared catalogue, grouped by category and filtered by the search text.
struct SymbolPicker: View {

    @Environment(\.dismiss) private var dismiss

    @Binding var selection: String?
    let onPick: () -> Void

    @State private var query = ""

    private var groups: [(category: String, symbols: [SlotSymbol])] {
        SlotSymbols.shared.categories.compactMap { category in
            let symbols = SlotSymbols.shared.all.filter { $0.category == category && $0.matches(query: query) }
            return symbols.isEmpty ? nil : (category, symbols)
        }
    }

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 16, pinnedViews: .sectionHeaders) {
                if query.isEmpty {
                    Button { pick(nil) } label: {
                        Label("No symbol", systemImage: selection == nil ? "checkmark" : "nosign")
                    }
                    .buttonStyle(.plain)
                    .padding(.horizontal)
                }
                ForEach(groups, id: \.category) { group in
                    Section {
                        LazyVGrid(columns: [GridItem(.adaptive(minimum: 56), spacing: 8)], spacing: 8) {
                            ForEach(group.symbols, id: \.key) { symbol in
                                Button { pick(symbol.key) } label: {
                                    VStack(spacing: 4) {
                                        Image(systemName: symbol.sfSymbol).font(.title3)
                                        Text(symbol.label).font(.caption2).lineLimit(1).minimumScaleFactor(0.6)
                                    }
                                    .frame(maxWidth: .infinity, minHeight: 56)
                                    .padding(4)
                                    .background(RoundedRectangle(cornerRadius: 10).fill(.quinary))
                                    .overlay { if symbol.key == selection { RoundedRectangle(cornerRadius: 10).strokeBorder(Color.accentColor, lineWidth: 2) } }
                                }
                                .buttonStyle(.plain)
                                .accessibilityLabel(symbol.label)
                            }
                        }
                        .padding(.horizontal)
                    } header: {
                        Text(group.category)
                            .font(.footnote.weight(.semibold))
                            .foregroundStyle(.secondary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(.horizontal)
                            .padding(.vertical, 4)
                            .background(.bar)
                    }
                }
                if groups.isEmpty {
                    ContentUnavailableView.search(text: query)
                }
            }
        }
        .navigationTitle("Symbol")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
        .searchable(text: $query, prompt: "Search symbols")
    }

    private func pick(_ key: String?) {
        selection = key
        if key != nil { onPick() }
        dismiss()
    }
}
