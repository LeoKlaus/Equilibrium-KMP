import SharedLogic
import SwiftUI

/// Edit-mode controls below the layout: grid size of the visible page, and adding or removing components. Ported from the Compose `LayoutEditPanel`.
struct LayoutEditPanel: View {

    let model: LayoutModel
    let page: LayoutPage
    let pageIndex: Int
    let pageCount: Int

    @State private var picking = false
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
            HStack {
                Button("Add", systemImage: "plus") { picking = true }
                    .padding(.vertical, 6)
                    .frame(maxWidth: .infinity)
                Button("Remove", systemImage: "trash", role: .destructive) { model.removeSelected() }
                    .padding(.vertical, 6)
                    .disabled(model.selected == nil)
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
        .alert("Can't add component", isPresented: Binding(get: { noRoom != nil }, set: { if !$0 { noRoom = nil } })) {
        } message: {
            Text(noRoom ?? "")
        }
    }
}

/// Edit-mode controls above the layout: adding and removing pages.
struct LayoutPageBar: View {

    let model: LayoutModel
    let page: LayoutPage
    let pageIndex: Int
    let pageCount: Int
    let onAddPage: () -> Void

    @State private var removingPage = false

    var body: some View {
        HStack {
            Button("Add page", systemImage: "plus.rectangle.on.rectangle", action: onAddPage)
                .disabled(!model.canAddPage)
                .frame(maxWidth: .infinity)
            Text("Page \(pageIndex + 1) of \(pageCount)")
                .font(.caption)
                .foregroundStyle(.secondary)
            Button("Remove page", systemImage: "rectangle.badge.minus", role: .destructive) {
                if page.cells.isEmpty { model.removePage(page) } else { removingPage = true }
            }
            .disabled(pageCount < 2)
            .frame(maxWidth: .infinity)
        }
        .padding(.horizontal)
        .padding(.vertical, 8)
        .alert("Remove page \(pageIndex + 1)?", isPresented: $removingPage) {
            Button("Remove", role: .destructive) { model.removePage(page) }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("Its \(page.cells.count) component\(page.cells.count == 1 ? "" : "s") will be removed too.")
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
