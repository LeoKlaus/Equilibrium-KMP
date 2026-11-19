import Observation
import SharedLogic

/// SwiftUI-facing view of a shared `LayoutEditor`: mirrors its flows into `@Observable`
/// properties (like `HubSession` does for the hub) so views re-render on changes.
@MainActor
@Observable
final class LayoutModel {

    let editor: LayoutEditor

    private(set) var saved: LayoutResponse?
    private(set) var draft: SharedLogic.Layout?
    private(set) var selected: String?
    private(set) var catalog: LayoutCatalog?

    init(editor: LayoutEditor) {
        self.editor = editor
        saved = editor.saved.value
        draft = editor.draft.value
        selected = editor.selected.value
        catalog = editor.catalog.value
    }

    /// What to render: the draft while editing, otherwise the saved layout.
    var layout: SharedLogic.Layout? { draft ?? saved?.layout }

    var isEditing: Bool { draft != nil }

    /// Whether the saved layout is the hub's generated one, so there is nothing to reset.
    var isDefault: Bool { saved?.isDefault ?? true }

    func load() async throws { try await editor.load() }
    func startEditing() async throws { try await editor.startEditing() }
    func save() async throws { try await editor.save() }
    func reset() async throws { try await editor.reset() }
    func cancel() { editor.cancel() }

    func setColumns(_ page: LayoutPage, _ columns: Int) { editor.setColumns(pageId: page.id, columns: Int32(columns)) }
    func setRows(_ page: LayoutPage, _ rows: Int) { editor.setRows(pageId: page.id, rows: Int32(rows)) }
    func addComponent(_ page: LayoutPage, type: String) -> Bool { editor.addComponent(pageId: page.id, type: type) }
    func removeSelected() { editor.removeSelected() }
    func canResizeSelected(_ dw: Int, _ dh: Int) -> Bool { editor.canResizeSelected(dw: Int32(dw), dh: Int32(dh)) }
    func resizeSelected(_ dw: Int, _ dh: Int) { editor.resizeSelected(dw: Int32(dw), dh: Int32(dh)) }

    /// The selected component, if it is still in the layout.
    var selectedCell: LayoutCell? {
        layout?.pages.lazy.flatMap { $0.cells }.first { $0.id == selected }
    }

    /// Mirrors the editor's flows until the calling task is cancelled.
    func observe() async {
        async let saved: Void = mirror(editor.saved) { self.saved = $0 }
        async let draft: Void = mirror(editor.draft) { self.draft = $0 }
        async let selected: Void = mirror(editor.selected) { self.selected = $0 }
        async let catalog: Void = mirror(editor.catalog) { self.catalog = $0 }
        _ = await (saved, draft, selected, catalog)
    }

    private func mirror<S: AsyncSequence>(
        _ flow: S,
        _ apply: @escaping @MainActor (S.Element) -> Void,
    ) async {
        do {
            for try await value in flow { apply(value) }
        } catch {
            // flow cancellation / completion — nothing to do
        }
    }
}
