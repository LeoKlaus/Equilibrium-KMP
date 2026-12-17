import SharedLogic
import SwiftUI
import WidgetKit

private struct GridPosition: Identifiable {
    let x: Int32
    let y: Int32
    var id: String { "\(x),\(y)" }
}

/// Edits the buttons the home screen widget shows while this scene runs, one grid per widget size.
/// Changes are saved on the device right away.
struct WidgetLayoutView: View {

    @Environment(HubSession.self) private var session

    let scene: SharedLogic.Scene

    @State private var size = WidgetSize.small
    @State private var layout = WidgetLayout(cells: [])
    @State private var edited: GridPosition?

    private let store = WidgetLayoutStore(store: AppleKeyValueStore(suiteName: AppGroup.identifier))

    private var groups: [CommandGroup] {
        (scene.devices ?? []).map { CommandGroup(title: $0.name, commands: $0.commands ?? []) }
    }

    private var commandNames: [Int32: String] {
        Dictionary(groups.flatMap(\.commands).compactMap { command in command.id.map { ($0.int32Value, command.name) } }) { first, _ in first }
    }

    var body: some View {
        if let hubId = session.currentHub?.id, let sceneId = scene.id?.int32Value {
            content(hubId: hubId, sceneId: sceneId)
        } else {
            ContentUnavailableView("No hub selected", systemImage: "externaldrive.badge.questionmark")
        }
    }

    private func content(hubId: String, sceneId: Int32) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Picker("Widget size", selection: $size) {
                    ForEach(WidgetSize.allCases, id: \.self) { Text($0.title).tag($0) }
                }
                .pickerStyle(.segmented)

                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 6), count: Int(size.columns)), spacing: 6) {
                    ForEach(0..<Int(size.rows) * Int(size.columns), id: \.self) { index in
                        cell(GridPosition(x: Int32(index % Int(size.columns)), y: Int32(index / Int(size.columns))))
                    }
                }

                Text("Tap a cell to choose its button. Widgets show these buttons while \(scene.name ?? "this scene") is running; sizes without buttons show a hint instead.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            .padding()
        }
        .navigationTitle("Widget layout")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
        .task(id: size) { layout = store.layout(hubId: hubId, sceneId: sceneId, size: size) ?? WidgetLayout(cells: []) }
        .sheet(item: $edited) { position in
            SlotEditSheet(
                component: LayoutComponent.Button(slot: layout.slotAt(x: position.x, y: position.y) ?? Slot(commandId: nil, label: nil, iconId: nil, symbol: nil)),
                key: "slot",
                groups: groups
            ) { slot in
                apply(slot, at: position, hubId: hubId, sceneId: sceneId)
            }
        }
    }

    private func cell(_ position: GridPosition) -> some View {
        let slot = layout.slotAt(x: position.x, y: position.y)
        return Button { edited = position } label: {
            RoundedRectangle(cornerRadius: 8)
                .fill(.gray.opacity(0.15))
                .aspectRatio(1, contentMode: .fit)
                .overlay { cellContent(slot) }
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private func cellContent(_ slot: Slot?) -> some View {
        if let slot {
            if let iconId = slot.iconId {
                ImageView(id: iconId.int32Value).padding(6)
            } else if let symbol = SlotSymbols.shared.find(key: slot.symbol)?.sfSymbol {
                Image(systemName: symbol).foregroundStyle(.tint)
            } else {
                Text(slot.label ?? slot.commandId.flatMap { commandNames[$0.int32Value] } ?? "")
                    .font(.system(size: 10))
                    .lineLimit(2)
                    .minimumScaleFactor(0.5)
                    .multilineTextAlignment(.center)
                    .padding(2)
            }
        } else {
            Image(systemName: "plus").foregroundStyle(.tertiary)
        }
    }

    /// A slot without a command leaves the cell empty.
    private func apply(_ slot: Slot?, at position: GridPosition, hubId: String, sceneId: Int32) {
        let filled = slot?.commandId != nil ? slot : nil
        layout = layout.with(x: position.x, y: position.y, slot: filled)
        store.save(hubId: hubId, sceneId: sceneId, size: size, layout: layout)
        WidgetCenter.shared.reloadAllTimelines()
        Task { await ActivityAssets.refreshAll() }
    }
}

private extension WidgetSize {
    var title: String {
        switch self {
        case .small: "Small"
        case .medium: "Medium"
        case .large: "Large"
        case .extraLarge: "Extra large"
        }
    }
}
