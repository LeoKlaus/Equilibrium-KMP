import SharedLogic
import SwiftUI
import EasyErrorHandling

private let gridGap: CGFloat = 8
private let gridPadding: CGFloat = 16
private let maxCellSize: CGFloat = 80

/// A device's or scene's control layout as swipeable pages. Ported from the Compose `RemoteLayout`.
/// The model is owned by the detail screen, which needs it for the edit toolbar.
struct RemoteLayoutView: View {

    @EnvironmentObject private var errorHandler: ErrorHandler

    /// Creates the model on first appearance, when the session is available.
    @Binding var model: LayoutModel?
    let makeModel: @MainActor () -> LayoutModel
    let commands: [Command]
    let onCommand: (Int32) -> Void

    @State private var page = 0

    var body: some View {
        Group {
            if let layout = model?.layout {
                VStack(spacing: 0) {
                    pages(layout)
                    if let model, model.isEditing, let current = layout.pages[safe: page] ?? layout.pages.last {
                        Divider()
                        LayoutEditPanel(model: model, page: current, pageIndex: min(page, layout.pages.count - 1), pageCount: layout.pages.count)
                    }
                }
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .task {
            let model = self.model ?? makeModel()
            self.model = model
            async let observing: Void = model.observe()
            do {
                try await model.load()
            } catch {
                errorHandler.handle(error, while: "getting layout from hub")
            }
            await observing
        }
    }

    private func pages(_ layout: SharedLogic.Layout) -> some View {
        PagedLayout(layout: layout, actions: SlotActions(commands: commands, onCommand: onCommand), model: model, page: $page)
    }
}

private struct PagedLayout: View {

    @Environment(\.horizontalSizeClass) private var sizeClass

    let layout: SharedLogic.Layout
    let actions: SlotActions
    let model: LayoutModel?
    @Binding var page: Int

    var body: some View {
        let count = layout.pages.count
        let perScreen = sizeClass == .regular && count > 1 ? 2 : 1
        let current = min(page, max(count - 1, 0))
        let spreads = stride(from: 0, to: count, by: perScreen).map { Array(layout.pages[$0..<min($0 + perScreen, count)]) }
        let spread = Binding(get: { current / perScreen }, set: { page = $0 * perScreen })

        VStack(spacing: 0) {
            #if os(iOS)
            if spreads.count > 1 {
                TabView(selection: spread) {
                    ForEach(spreads.indices, id: \.self) { index in
                        spreadView(spreads[index], perScreen: perScreen).tag(index)
                    }
                }
                .tabViewStyle(.page(indexDisplayMode: .never))
            } else {
                spreadView(spreads[0], perScreen: perScreen)
            }
            #else
            spreadView(spreads[spread.wrappedValue], perScreen: perScreen)
            #endif
            if spreads.count > 1 {
                PageDots(count: spreads.count, current: spread.wrappedValue) { spread.wrappedValue = $0 }
            }
        }
        .environment(\.layoutDirection, .leftToRight)
    }

    /// An odd last page keeps its half-width slot, so cells match the other spreads.
    private func spreadView(_ pages: [LayoutPage], perScreen: Int) -> some View {
        HStack(spacing: 0) {
            ForEach(pages, id: \.id) { PageGrid(page: $0, actions: actions, model: model) }
            ForEach(0..<perScreen - pages.count, id: \.self) { _ in Color.clear }
        }
    }
}

private struct PageGrid: View {

    let page: LayoutPage
    let actions: SlotActions
    let model: LayoutModel?

    @State private var step: CGFloat = 1
    @State private var drag: CGSize?
    @State private var target = (dx: 0, dy: 0)
    @State private var preview: LayoutPage?

    private var editing: Bool { model?.isEditing == true }

    var body: some View {
        let moved = Dictionary(uniqueKeysWithValues: (preview?.cells ?? []).map { ($0.id, $0) })

        CellGrid(columns: Int(page.columns), rows: Int(page.rows)) {
            ForEach(page.cells, id: \.id) { cell in
                let dragged = drag != nil && cell.id == model?.selected
                let shown = dragged ? cell : moved[cell.id] ?? cell

                LayoutCellView(cell: cell, actions: actions)
                    .allowsHitTesting(!editing)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .overlay { if editing { editOverlay(cell, dragged: dragged, fits: preview != nil) } }
                    .opacity(dragged ? 0.8 : 1)
                    .offset(dragged ? drag ?? .zero : .zero)
                    .zIndex(dragged ? 1 : 0)
                    .layoutValue(key: CellFrame.self, value: CellFrame(x: Int(shown.x), y: Int(shown.y), w: Int(shown.w), h: Int(shown.h)))
                    .animation(.default, value: [shown.x, shown.y])
            }
        }
        .background {
            if editing {
                GridSlots(columns: Int(page.columns), rows: Int(page.rows))
                    .contentShape(Rectangle())
                    .onTapGesture { model?.select(nil) }
            }
        }
        .onGeometryChange(for: CGFloat.self) { ($0.size.width + gridGap) / CGFloat(page.columns) } action: { step = $0 }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    /// Touching selects, dragging moves; slots inside the component are inactive while editing.
    private func editOverlay(_ cell: LayoutCell, dragged: Bool, fits: Bool) -> some View {
        ZStack {
            Color.clear.contentShape(Rectangle())
            if model?.selected == cell.id {
                RoundedRectangle(cornerRadius: 14)
                    .strokeBorder(dragged && !fits ? Color.red : Color.accentColor, lineWidth: 2)
            }
        }
        .gesture(
            DragGesture(minimumDistance: 0, coordinateSpace: .global)
                .onChanged { value in
                    if model?.selected != cell.id { model?.select(cell.id) }
                    guard drag != nil || hypot(value.translation.width, value.translation.height) > 4 else { return }
                    let started = drag == nil
                    drag = value.translation
                    let moved = shift(value.translation)
                    if started || moved != target {
                        target = moved
                        preview = model?.movedSelected(moved.dx, moved.dy)?.pages.first { $0.id == page.id }
                    }
                }
                .onEnded { value in
                    guard drag != nil else { return }
                    var transaction = Transaction()
                    transaction.disablesAnimations = true
                    withTransaction(transaction) {
                        model?.moveSelected(target.dx, target.dy)
                        drag = nil
                        target = (0, 0)
                        preview = nil
                    }
                }
        )
    }

    private func shift(_ translation: CGSize) -> (dx: Int, dy: Int) {
        (Int((translation.width / step).rounded()), Int((translation.height / step).rounded()))
    }
}

/// The empty cells of a page's grid, drawn while editing.
private struct GridSlots: View {

    let columns: Int
    let rows: Int

    var body: some View {
        Canvas { context, size in
            let cell = (size.width - gridGap * CGFloat(columns - 1)) / CGFloat(columns)
            for column in 0..<columns {
                for row in 0..<rows {
                    let origin = CGPoint(x: (cell + gridGap) * CGFloat(column), y: (cell + gridGap) * CGFloat(row))
                    context.fill(Path(roundedRect: CGRect(origin: origin, size: CGSize(width: cell, height: cell)), cornerRadius: cell * 0.15), with: .color(.secondary.opacity(0.15)))
                }
            }
        }
    }
}

/// Where a cell sits on its page's grid, in grid units.
private struct CellFrame: LayoutValueKey {
    var x = 0, y = 0, w = 1, h = 1
    static let defaultValue = CellFrame()
}

/// Square cells as large as fit in the proposal (up to `maxCellSize`), with the grid itself
/// sized to its cells so the parent centers it.
private struct CellGrid: SwiftUI.Layout {

    let columns: Int
    let rows: Int

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let available = proposal.replacingUnspecifiedDimensions(by: CGSize(width: maxCellSize * CGFloat(columns), height: maxCellSize * CGFloat(rows)))
        let cell = min(
            cellSize(fitting: CGSize(width: available.width - gridPadding * 2, height: available.height - gridPadding * 2)),
            maxCellSize
        )
        return CGSize(width: span(cell, columns), height: span(cell, rows))
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let cell = cellSize(fitting: bounds.size)
        for subview in subviews {
            let frame = subview[CellFrame.self]
            subview.place(
                at: CGPoint(x: bounds.minX + (cell + gridGap) * CGFloat(frame.x), y: bounds.minY + (cell + gridGap) * CGFloat(frame.y)),
                anchor: .topLeading,
                proposal: ProposedViewSize(width: span(cell, frame.w), height: span(cell, frame.h))
            )
        }
    }

    private func cellSize(fitting size: CGSize) -> CGFloat {
        max(0, min(
            (size.width - gridGap * CGFloat(columns - 1)) / CGFloat(columns),
            (size.height - gridGap * CGFloat(rows - 1)) / CGFloat(rows)
        ))
    }

    private func span(_ cell: CGFloat, _ count: Int) -> CGFloat {
        cell * CGFloat(count) + gridGap * CGFloat(count - 1)
    }
}

private struct PageDots: View {

    let count: Int
    let current: Int
    let onSelect: (Int) -> Void

    var body: some View {
        HStack(spacing: 0) {
            ForEach(0..<count, id: \.self) { index in
                Button { onSelect(index) } label: {
                    Circle()
                        .fill(index == current ? Color.accentColor : Color.secondary.opacity(0.4))
                        .frame(width: 8, height: 8)
                        .frame(width: 32, height: 32)
                }
                .buttonStyle(.plain)
                .accessibilityLabel("Go to page \(index + 1)")
            }
        }
        .padding(.bottom, 4)
    }
}

private extension Array {
    subscript(safe index: Int) -> Element? { indices.contains(index) ? self[index] : nil }
}
