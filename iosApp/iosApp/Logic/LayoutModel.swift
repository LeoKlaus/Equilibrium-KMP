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

    func setColumns(_ page: LayoutPage, _ columns: Int) { edit { $0.setColumns(pageId: page.id, columns: Int32(columns)) } }
    func setRows(_ page: LayoutPage, _ rows: Int) { edit { $0.setRows(pageId: page.id, rows: Int32(rows)) } }
    func addComponent(_ page: LayoutPage, type: String) -> Bool { edit { $0.addComponent(pageId: page.id, type: type) } }
    func setSlot(_ cellId: String, _ key: String, _ slot: Slot?) { edit { $0.setSlot(cellId: cellId, key: key, slot: slot) } }
    func addPage() -> Bool { edit { $0.addPage() } }
    func removePage(_ page: LayoutPage) { edit { _ = $0.removePage(pageId: page.id) } }
    var canAddPage: Bool { editor.canAddPage() }
    func removeSelected() { edit { $0.removeSelected() } }
    func resizeSelected(_ dw: Int, _ dh: Int) { edit { $0.resizeSelected(dw: Int32(dw), dh: Int32(dh)) } }
    func select(_ cellId: String?) { edit { $0.select(cellId: cellId) } }
    func moveSelected(_ dx: Int, _ dy: Int) { edit { $0.moveSelected(dx: Int32(dx), dy: Int32(dy)) } }

    func resizeSelectedNearest(_ dw: Int, _ dh: Int) { edit { $0.resizeSelectedNearest(dw: Int32(dw), dh: Int32(dh)) } }

    /// The draft with the selected component resized by as much of `dw`, `dh` as is valid, or nil without a selection.
    func resizedSelectedNearest(_ dw: Int, _ dh: Int) -> SharedLogic.Layout? { editor.resizedSelectedNearest(dw: Int32(dw), dh: Int32(dh)) }

    func canResizeSelected(_ dw: Int, _ dh: Int) -> Bool { editor.canResizeSelected(dw: Int32(dw), dh: Int32(dh)) }

    /// The draft with the selected component moved by `dx`, `dy` (pushing others aside), or nil if that doesn't fit.
    func movedSelected(_ dx: Int, _ dy: Int) -> SharedLogic.Layout? { editor.movedSelected(dx: Int32(dx), dy: Int32(dy)) }

    /// Runs an edit and takes over its result at once, instead of when the flows deliver it.
    private func edit<Result>(_ change: (LayoutEditor) -> Result) -> Result {
        let result = change(editor)
        draft = editor.draft.value
        selected = editor.selected.value
        return result
    }

    /// The selected component, if it is still in the layout.
    var selectedCell: LayoutCell? {
        layout?.pages.lazy.flatMap { $0.cells }.first { $0.id == selected }
    }

    /// Mirrors the editor's flows until the calling task is cancelled.
    func observe() async {
        async let saved: Void = mirror(editor.saved) { _ in self.saved = self.editor.saved.value }
        async let draft: Void = mirror(editor.draft) { _ in self.draft = self.editor.draft.value }
        async let selected: Void = mirror(editor.selected) { _ in self.selected = self.editor.selected.value }
        async let catalog: Void = mirror(editor.catalog) { _ in self.catalog = self.editor.catalog.value }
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
