import SwiftUI
import EasyErrorHandling

extension View {

    /// Adds the layout editing controls to a detail screen: a pencil menu that starts editing (or
    /// opens `details` or `commands`; omitted when not `editable`), and cancel / reset / save while a layout is being edited.
    func layoutEditing<Details: View>(
        _ model: LayoutModel?,
        title: String,
        detailsLabel: String,
        editable: Bool = true,
        commands: (() -> AnyView)? = nil,
        widgetLayout: (() -> AnyView)? = nil,
        @ViewBuilder details: @escaping () -> Details
    ) -> some View {
        modifier(LayoutEditing(model: model, title: title, detailsLabel: detailsLabel, editable: editable, commands: commands, widgetLayout: widgetLayout, details: details))
    }
}

private struct LayoutEditing<Details: View>: ViewModifier {

    let model: LayoutModel?
    let title: String
    let detailsLabel: String
    let editable: Bool
    let commands: (() -> AnyView)?
    let widgetLayout: (() -> AnyView)?
    @ViewBuilder let details: () -> Details

    @State private var showDetails = false
    @State private var showCommands = false
    @State private var showWidgetLayout = false
    @State private var confirmReset = false

    private var editing: Bool { model?.isEditing == true }

    private func run(_ failure: String, _ action: @escaping @MainActor (LayoutModel) async throws -> Void) {
        guard let model else { return }
        Task {
            do {
                try await action(model)
            } catch {
                ErrorHandler.shared.handle(error, while: failure)
            }
        }
    }

    func body(content: Content) -> some View {
        content
            .navigationTitle(editing ? "Edit layout" : title)
            .navigationBarBackButtonHidden(editing)
            .navigationDestination(isPresented: $showDetails, destination: details)
            .navigationDestination(isPresented: $showCommands) { commands?() }
            .navigationDestination(isPresented: $showWidgetLayout) { widgetLayout?() }
            .toolbar {
                if editing {
                    ToolbarItem(placement: .cancellationAction) {
                        Button {
                            model?.cancel()
                        } label: {
                            Image(systemName: "xmark")
                        }
                        .accessibilityLabel("Cancel")
                    }
                    if model?.isDefault == false {
                        ToolbarItem(placement: .primaryAction) {
                            Button { confirmReset = true } label: { Image(systemName: "arrow.counterclockwise") }
                                .accessibilityLabel("Reset to default")
                                .confirmationDialog("Reset layout?", isPresented: $confirmReset, titleVisibility: .visible) {
                                    Button("Reset", role: .destructive) { run("resetting layout") { try await $0.reset() } }
                                } message: {
                                    Text("This discards your layout and goes back to the automatically generated one.")
                                }
                        }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button {
                            run("saving layout") { try await $0.save() }
                        } label: {
                            Label("Save", systemImage: "checkmark")
                        }
                    }
                } else if editable {
                    ToolbarItem(placement: .primaryAction) {
                        Menu {
                            Button("Edit layout", systemImage: "rectangle.3.group") { run("starting layout editing") { try await $0.startEditing() } }
                            Button(detailsLabel, systemImage: "square.and.pencil") { showDetails = true }
                            if widgetLayout != nil {
                                Button("Edit widget layout", systemImage: "square.grid.2x2") { showWidgetLayout = true }
                            }
                            if commands != nil {
                                Button("Commands", systemImage: "list.bullet") { showCommands = true }
                            }
                        } label: {
                            Label("Edit", systemImage: "pencil")
                        }
                    }
                }
            }
    }
}
