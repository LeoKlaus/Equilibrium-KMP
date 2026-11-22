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
    @Environment(HubSession.self) private var session

    let component: LayoutComponent
    let key: String
    let groups: [CommandGroup]
    let onApply: (Slot?) -> Void

    @State private var commandId: KotlinInt?
    @State private var label: String
    @State private var iconId: KotlinInt?
    @State private var symbol: String?
    @State private var icons: [UserImage] = []

    private let slot: Slot?

    init(component: LayoutComponent, key: String, groups: [CommandGroup], onApply: @escaping (Slot?) -> Void) {
        self.component = component
        self.key = key
        self.groups = groups
        self.onApply = onApply
        let slot = component.slot(key: key)
        self.slot = slot
        _commandId = State(initialValue: slot?.commandId)
        _label = State(initialValue: slot?.label ?? "")
        _iconId = State(initialValue: slot?.iconId)
        _symbol = State(initialValue: slot?.symbol)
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
                Section("Icon") {
                    iconPicker
                    NavigationLink {
                        SymbolPicker(selection: $symbol) { iconId = nil }
                    } label: {
                        HStack {
                            Text("Symbol")
                            Spacer()
                            if let chosen = SlotSymbols.shared.find(key: symbol) {
                                Image(systemName: chosen.sfSymbol).foregroundStyle(.tint)
                            }
                        }
                    }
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
            .task { icons = (try? await session.loadImages()) ?? [] }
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
        onApply(Slot(commandId: commandId, label: trimmed.isEmpty ? nil : trimmed, iconId: iconId, symbol: symbol))
        dismiss()
    }

    private var iconPicker: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 12) {
                iconChoice(selected: iconId == nil && symbol == nil, id: nil) { Image(systemName: "nosign").foregroundStyle(.secondary) }
                ImageUploadMenu { image in
                    icons.append(image)
                    iconId = image.id
                    symbol = nil
                } label: {
                    Image(systemName: "plus")
                        .foregroundStyle(.tint)
                        .frame(width: 48, height: 48)
                        .background(RoundedRectangle(cornerRadius: 10).fill(.quinary))
                }
                .accessibilityLabel("Upload icon")
                ForEach(icons, id: \.id) { icon in
                    iconChoice(selected: icon.id == iconId, id: icon.id) { ImageView(image: icon).padding(6) }
                }
            }
            .padding(.vertical, 4)
        }
    }

    private func iconChoice<Content: View>(selected: Bool, id: KotlinInt?, @ViewBuilder content: () -> Content) -> some View {
        Button { iconId = id; symbol = nil } label: {
            content()
                .frame(width: 48, height: 48)
                .background(RoundedRectangle(cornerRadius: 10).fill(.quinary))
                .overlay { if selected { RoundedRectangle(cornerRadius: 10).strokeBorder(Color.accentColor, lineWidth: 2) } }
        }
        .buttonStyle(.plain)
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

/// Picks a symbol from the shared catalogue, grouped by category and filtered by the search text.
private struct SymbolPicker: View {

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
