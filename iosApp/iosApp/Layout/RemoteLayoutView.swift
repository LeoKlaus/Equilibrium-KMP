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
    let commandGroups: [CommandGroup]
    let onCommand: (Int32) -> Void

    @State private var page = 0
    @State private var editedSlot: EditedSlot?

    var body: some View {
        Group {
            if let layout = model?.layout {
                VStack(spacing: 0) {
                    let editing = model?.isEditing == true
                    let current = layout.pages[safe: page] ?? layout.pages.last
                    let index = min(page, layout.pages.count - 1)
                    if let model, editing, let current {
                        LayoutPageBar(model: model, page: current, pageIndex: index, pageCount: layout.pages.count) {
                            let new = layout.pages.count
                            if model.addPage() { withAnimation { page = new } }
                        }
                        Divider()
                    }
                    pages(layout)
                    if let model, editing, let current {
                        Divider()
                        LayoutEditPanel(model: model, page: current, pageIndex: index, pageCount: layout.pages.count)
                    }
                }
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .sheet(item: $editedSlot) { edited in
            if let model, let component = component(of: edited.cellId) {
                SlotEditSheet(component: component, key: edited.key, groups: commandGroups) { model.setSlot(edited.cellId, edited.key, $0) }
            }
        }
        .onChange(of: model?.layout?.pages.flatMap(\.cells).map(\.id)) {
            if let edited = editedSlot, component(of: edited.cellId) == nil { editedSlot = nil }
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

    private func component(of cellId: String) -> LayoutComponent? {
        model?.layout?.pages.flatMap(\.cells).first { $0.id == cellId }?.component
    }

    private func pages(_ layout: SharedLogic.Layout) -> some View {
        let actions = SlotActions(commands: commandGroups.flatMap(\.commands), onCommand: onCommand, editing: model?.isEditing == true) { cellId, key in
            model?.select(cellId)
            editedSlot = EditedSlot(cellId: cellId, key: key)
        }
        return PagedLayout(layout: layout, actions: actions, model: model, page: $page)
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
        let perScreen = sizeClass == .regular && count > 1 && model?.isEditing != true ? 2 : 1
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
    @State private var moving = false
    @State private var slotPressed = false
    @State private var resize: CGSize?
    @State private var resizePreview: LayoutCell?
    @State private var resizeTarget = (dw: 0, dh: 0)
    @GestureState private var touching = false

    private var editing: Bool { model?.isEditing == true }

    var body: some View {
        let moved = Dictionary(uniqueKeysWithValues: (preview?.cells ?? []).map { ($0.id, $0) })

        CellGrid(columns: Int(page.columns), rows: Int(page.rows)) {
            ForEach(page.cells, id: \.id) { cell in
                let dragged = drag != nil && cell.id == model?.selected
                let resized = resize != nil && cell.id == model?.selected ? resizePreview : nil
                let shown = dragged ? cell : resized ?? moved[cell.id] ?? cell

                LayoutCellView(cell: cell, actions: cellActions(cell))
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .contentShape(Rectangle())
                    .simultaneousGesture(dragGesture(cell), including: editing ? .all : .none)
                    .overlay {
                        if editing && model?.selected == cell.id {
                            outline(dragged: dragged, fits: preview != nil)
                            resizeHandle
                        }
                    }
                    .opacity(dragged ? 0.8 : 1)
                    .offset(dragged ? drag ?? .zero : .zero)
                    .zIndex(dragged ? 2 : editing && model?.selected == cell.id ? 1 : 0)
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
        .onChange(of: touching) { _, touching in
            if !touching {
                Task {
                    endDrag(commit: false)
                    moving = false
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func cellActions(_ cell: LayoutCell) -> SlotActions {
        var cellActions = actions.forCell(cell.id)
        let edit = cellActions.onEditSlot
        cellActions.onEditSlot = {
            guard !moving else { return }
            slotPressed = true
            if model?.selected == cell.id { edit($0, $1) } else { model?.select(cell.id) }
        }
        return cellActions
    }

    /// The corner grip of the selected component: dragging it resizes the component.
    private var resizeHandle: some View {
        Image(systemName: "arrow.up.left.and.arrow.down.right")
            .font(.system(size: 11, weight: .bold))
            .foregroundStyle(.white)
            .frame(width: 22, height: 22)
            .background(Circle().fill(Color.accentColor))
            .padding(9)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .global)
                    .onChanged { value in
                        let started = resize == nil
                        resize = value.translation
                        let shift = shift(value.translation)
                        if started || shift != (resizeTarget.dw, resizeTarget.dh) {
                            resizeTarget = (shift.dx, shift.dy)
                            resizePreview = model?.resizedSelectedNearest(shift.dx, shift.dy)?.pages
                                .first { $0.id == page.id }?.cells.first { $0.id == model?.selected }
                        }
                    }
                    .onEnded { _ in
                        var transaction = Transaction()
                        transaction.disablesAnimations = true
                        withTransaction(transaction) {
                            model?.resizeSelectedNearest(resizeTarget.dw, resizeTarget.dh)
                            resize = nil
                            resizePreview = nil
                            resizeTarget = (0, 0)
                        }
                    }
            )
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
            // Centred just outside the component's corner, so it doesn't cover the slot there.
            .offset(x: 26, y: 26)
            .accessibilityLabel("Resize")
    }

    private func outline(dragged: Bool, fits: Bool) -> some View {
        RoundedRectangle(cornerRadius: 14)
            .strokeBorder(dragged && !fits ? Color.red : Color.accentColor, lineWidth: 2)
            .allowsHitTesting(false)
    }

    private func dragGesture(_ cell: LayoutCell) -> some Gesture {
        DragGesture(minimumDistance: 0, coordinateSpace: .global)
            .updating($touching) { _, touching, _ in touching = true }
            .onChanged { value in
                slotPressed = false
                guard drag != nil || hypot(value.translation.width, value.translation.height) > 4 else {
                    moving = false
                    return
                }
                if model?.selected != cell.id { model?.select(cell.id) }
                moving = true
                let started = drag == nil
                drag = value.translation
                let moved = shift(value.translation)
                if started || moved != target {
                    target = moved
                    preview = model?.movedSelected(moved.dx, moved.dy)?.pages.first { $0.id == page.id }
                }
            }
            .onEnded { _ in
                let dragged = drag != nil
                endDrag(commit: true)
                Task {
                    if !dragged && !slotPressed { model?.select(cell.id) }
                    slotPressed = false
                }
            }
    }

    private func endDrag(commit: Bool) {
        guard drag != nil else { return }
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            if commit { model?.moveSelected(target.dx, target.dy) }
            drag = nil
            target = (0, 0)
            preview = nil
        }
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

extension Array {
    subscript(safe index: Int) -> Element? { indices.contains(index) ? self[index] : nil }
}
