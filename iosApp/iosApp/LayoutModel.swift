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
