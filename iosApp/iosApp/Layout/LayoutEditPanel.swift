import SharedLogic
import SwiftUI

/// Edit-mode controls: grid size of the visible page, size of the selected component, and adding
/// or removing components. Ported from the Compose `LayoutEditPanel`.
struct LayoutEditPanel: View {

    let model: LayoutModel
    let page: LayoutPage
    let pageIndex: Int
    let pageCount: Int
    let onAddPage: () -> Void

    @State private var picking = false
    @State private var removingPage = false
    @State private var noRoom: String?

    var body: some View {
        let suffix = pageCount > 1 ? " (page \(pageIndex + 1))" : ""
        let maxColumns = Int(model.catalog?.maxColumns ?? page.columns)
        let maxRows = Int(model.catalog?.maxRows ?? page.rows)

        let minColumns = max(1, page.cells.map { Int($0.x + $0.w) }.max() ?? 0)
        let minRows = max(1, page.cells.map { Int($0.y + $0.h) }.max() ?? 0)

        VStack(spacing: 8) {
            HStack {
                CountStepper(label: "Columns\(suffix)", value: Int(page.columns), canDecrease: Int(page.columns) > minColumns, canIncrease: Int(page.columns) < maxColumns) {
                    model.setColumns(page, Int(page.columns) + $0)
                }
                CountStepper(label: "Rows\(suffix)", value: Int(page.rows), canDecrease: Int(page.rows) > minRows, canIncrease: Int(page.rows) < maxRows) {
                    model.setRows(page, Int(page.rows) + $0)
                }
            }
            let cell = model.selectedCell
            HStack {
                CountStepper(label: "Width", value: Int(cell?.w ?? 0), canDecrease: model.canResizeSelected(-1, 0), canIncrease: model.canResizeSelected(1, 0)) {
                    model.resizeSelected($0, 0)
                }
                CountStepper(label: "Height", value: Int(cell?.h ?? 0), canDecrease: model.canResizeSelected(0, -1), canIncrease: model.canResizeSelected(0, 1)) {
                    model.resizeSelected(0, $0)
                }
            }
            // Always laid out, so selecting a component doesn't resize the grid above.
            .opacity(cell == nil ? 0 : 1)
            .accessibilityHidden(cell == nil)
            HStack {
                Button("Add", systemImage: "plus") { picking = true }
                    .frame(maxWidth: .infinity)
                Button("Remove", systemImage: "trash", role: .destructive) { model.removeSelected() }
                    .disabled(model.selected == nil)
                    .frame(maxWidth: .infinity)
            }
            HStack {
                Button("Add page", systemImage: "plus.rectangle.on.rectangle", action: onAddPage)
                    .disabled(!model.canAddPage)
                    .frame(maxWidth: .infinity)
                Button("Remove page", systemImage: "rectangle.badge.minus", role: .destructive) {
                    if page.cells.isEmpty { model.removePage(page) } else { removingPage = true }
                }
                .disabled(pageCount < 2)
                .frame(maxWidth: .infinity)
            }
        }
        .padding(.horizontal)
        .padding(.vertical, 8)
        .confirmationDialog("Add component", isPresented: $picking) {
            ForEach(model.catalog?.components ?? [], id: \.type) { entry in
                if let name = LayoutComponent.companion.default(type: entry.type)?.displayName {
                    Button(name) {
                        if !model.addComponent(page, type: entry.type) {
                            noRoom = "No room for a \(name) on this page. Add rows or remove something first."
                        }
                    }
                }
            }
        }
        .alert("Remove page \(pageIndex + 1)?", isPresented: $removingPage) {
            Button("Remove", role: .destructive) { model.removePage(page) }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("Its \(page.cells.count) component\(page.cells.count == 1 ? "" : "s") will be removed too.")
        }
        .alert("Can't add component", isPresented: Binding(get: { noRoom != nil }, set: { if !$0 { noRoom = nil } })) {
        } message: {
            Text(noRoom ?? "")
        }
    }
}

private struct CountStepper: View {

    let label: String
    let value: Int
    let canDecrease: Bool
    let canIncrease: Bool
    let onChange: (Int) -> Void

    var body: some View {
        VStack(spacing: 2) {
            Text(label).font(.caption)
            HStack {
                Button("Fewer", systemImage: "minus") { onChange(-1) }
                    .disabled(!canDecrease)
                Text("\(value)").font(.headline).monospacedDigit().frame(minWidth: 24)
                Button("More", systemImage: "plus") { onChange(1) }
                    .disabled(!canIncrease)
            }
            .labelStyle(.iconOnly)
            .buttonStyle(.bordered)
        }
        .frame(maxWidth: .infinity)
    }
}
