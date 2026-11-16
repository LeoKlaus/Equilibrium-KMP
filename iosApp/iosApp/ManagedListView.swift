import SharedLogic
import SwiftUI
import EasyErrorHandling

struct ManagedListView<Item: Hashable>: View {

    @EnvironmentObject private var errorHandler: ErrorHandler

    let title: String
    let noun: String
    let load: () async throws -> [Item]
    let itemId: (Item) -> KotlinInt?
    let itemName: (Item) -> String
    let delete: (Int32) async throws -> Void
    var itemSubtitle: ((Item) -> String)?
    var executeLabel = ""
    var execute: ((Int32) async throws -> Void)?
    var reloadToken = 0
    var leading: (Item) -> AnyView = { _ in AnyView(EmptyView()) }

    @State private var items: [Item] = []
    @State private var isLoading = true
    @State private var itemToDelete: Item?

    @Sendable
    private func refresh() async {
        do {
            items = try await load()
        } catch {
            if !Task.isCancelled {
                errorHandler.handle(error, while: "fetching \(noun)s")
            }
        }
        isLoading = false
    }

    private func perform(_ item: Item, while action: String, _ block: @escaping (Int32) async throws -> Void) {
        guard let id = itemId(item) else {
            errorHandler.handle("\(itemName(item)) has no id", while: action)
            return
        }
        Task {
            do {
                try await block(id.int32Value)
            } catch {
                errorHandler.handle(error, while: action)
            }
        }
    }

    var body: some View {
        List {
            if items.isEmpty {
                if isLoading {
                    Label { Text("Loading \(noun)s...") } icon: { ProgressView() }
                } else {
                    Text("No \(noun)s found")
                }
            }
            ForEach(items, id: \.self) { item in
                Menu {
                    if let execute {
                        Button {
                            perform(item, while: "\(executeLabel.lowercased()) \(noun)", execute)
                        } label: {
                            Label("\(executeLabel) \(itemName(item))", systemImage: "paperplane")
                        }
                        Divider()
                    }
                    Button(role: .destructive) {
                        itemToDelete = item
                    } label: {
                        Label("Delete \(itemName(item))", systemImage: "trash")
                    }
                } label: {
                    HStack {
                        leading(item)
                        VStack(alignment: .leading) {
                            Text(itemName(item))
                                .bold()
                            if let itemSubtitle {
                                Text(itemSubtitle(item))
                                    .foregroundStyle(.secondary)
                                    .font(.footnote)
                            }
                        }
                        Spacer()
                    }
                    .contentShape(.rect)
                }
                .foregroundStyle(.primary)
            }
        }
        .navigationTitle(title)
        .task(id: reloadToken) { await refresh() }
        .refreshable(action: refresh)
        .alert(
            "Delete \(itemToDelete.map(itemName) ?? noun)?",
            isPresented: Binding(get: { itemToDelete != nil }, set: { if !$0 { itemToDelete = nil } }),
            presenting: itemToDelete
        ) { item in
            Button("Delete", role: .destructive) {
                perform(item, while: "deleting \(noun)") { id in
                    try await delete(id)
                    items.removeAll { itemId($0)?.int32Value == id }
                }
            }
            Button("Cancel", role: .cancel) {}
        }
    }
}
