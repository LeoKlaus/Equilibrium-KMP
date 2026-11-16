import SharedLogic
import SwiftUI
import EasyErrorHandling

struct MacroListView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State private var macros: [Macro] = []
    @State private var isLoading = true
    @State private var macroToDelete: Macro?

    @Sendable
    private func getMacros() async {
        do {
            macros = try await session.loadMacros()
        } catch {
            if !Task.isCancelled {
                errorHandler.handle(error, while: "fetching macros")
            }
        }
        isLoading = false
    }

    private func sendMacro(_ macro: Macro) {
        guard let id = macro.id else {
            errorHandler.handle("\(macro.name ?? "Macro") has no id", while: "executing macro")
            return
        }
        Task {
            do {
                try await session.sendMacro(id.int32Value)
            } catch {
                errorHandler.handle(error, while: "executing macro")
            }
        }
    }

    private func deleteMacro(_ macro: Macro) {
        guard let id = macro.id else {
            errorHandler.handle("\(macro.name ?? "Macro") has no id", while: "deleting macro")
            return
        }
        Task {
            do {
                try await session.deleteMacro(id.int32Value)
                macros.removeAll { $0.id == macro.id }
            } catch {
                errorHandler.handle(error, while: "deleting macro")
            }
        }
    }

    var body: some View {
        List {
            if macros.isEmpty {
                if isLoading {
                    Label { Text("Loading macros...") } icon: { ProgressView() }
                } else {
                    Text("No macros found")
                }
            }
            ForEach(macros, id: \.self) { macro in
                Menu {
                    Button {
                        sendMacro(macro)
                    } label: {
                        Label("Execute \(macro.name ?? "")", systemImage: "paperplane")
                    }
                    Divider()
                    Button(role: .destructive) {
                        macroToDelete = macro
                    } label: {
                        Label("Delete \(macro.name ?? "macro")", systemImage: "trash")
                    }
                } label: {
                    VStack(alignment: .leading) {
                        Text(macro.name ?? "Unnamed Macro")
                            .bold()
                        Text("^[\(macro.commandIds?.count ?? 0) command](inflect: true)")
                            .foregroundStyle(.secondary)
                            .font(.footnote)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .contentShape(.rect)
                }
                .foregroundStyle(.primary)
            }
        }
        .navigationTitle("Macros")
        .task(getMacros)
        .refreshable(action: getMacros)
        .alert(
            "Delete \(macroToDelete?.name ?? "macro")?",
            isPresented: Binding(get: { macroToDelete != nil }, set: { if !$0 { macroToDelete = nil } }),
            presenting: macroToDelete
        ) { macro in
            Button("Delete", role: .destructive) { deleteMacro(macro) }
            Button("Cancel", role: .cancel) {}
        }
    }
}
