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
                    pages(layout).allowsHitTesting(model?.isEditing != true)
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
        PagedLayout(layout: layout, actions: SlotActions(commands: commands, onCommand: onCommand), page: $page)
    }
}

private struct PagedLayout: View {

    @Environment(\.horizontalSizeClass) private var sizeClass

    let layout: SharedLogic.Layout
    let actions: SlotActions
    @Binding var page: Int

    var body: some View {
        let count = layout.pages.count
        let perScreen = sizeClass == .regular && count > 1 ? 2 : 1
        let current = min(page, max(count - 1, 0))
        let spreads = stride(from: 0, to: count, by: perScreen).map { Array(layout.pages[$0..<min($0 + perScreen, count)]) }
        let spread = Binding(get: { current / perScreen }, set: { page = $0 * perScreen })

        VStack(spacing: 0) {
            #if os(iOS)
            TabView(selection: spread) {
                ForEach(spreads.indices, id: \.self) { index in
                    spreadView(spreads[index], perScreen: perScreen).tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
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
            ForEach(pages, id: \.id) { PageGrid(page: $0, actions: actions) }
            ForEach(0..<perScreen - pages.count, id: \.self) { _ in Color.clear }
        }
    }
}

private struct PageGrid: View {

    let page: LayoutPage
    let actions: SlotActions

    var body: some View {
        GeometryReader { geometry in
            let columns = CGFloat(page.columns)
            let rows = CGFloat(page.rows)
            let available = CGSize(width: geometry.size.width - gridPadding * 2, height: geometry.size.height - gridPadding * 2)
            let cellSize = max(0, min(
                (available.width - gridGap * (columns - 1)) / columns,
                (available.height - gridGap * (rows - 1)) / rows,
                maxCellSize
            ))
            let step = cellSize + gridGap

            ZStack(alignment: .topLeading) {
                ForEach(page.cells, id: \.id) { cell in
                    LayoutCellView(cell: cell, actions: actions)
                        .frame(width: span(cellSize, Int(cell.w)), height: span(cellSize, Int(cell.h)))
                        .offset(x: step * CGFloat(cell.x), y: step * CGFloat(cell.y))
                }
            }
            .frame(width: span(cellSize, Int(page.columns)), height: span(cellSize, Int(page.rows)), alignment: .topLeading)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    private func span(_ cellSize: CGFloat, _ count: Int) -> CGFloat {
        cellSize * CGFloat(count) + gridGap * CGFloat(count - 1)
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
