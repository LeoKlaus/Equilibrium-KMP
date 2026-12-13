import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Walks through setting up a new scene after its details are saved: start macro, stop macro, then done.
/// `onClose` closes the whole flow, whether it was finished or left early.
struct SceneSetupAssistant: View {

    @Environment(HubSession.self) private var session

    let scene: SharedLogic.Scene
    let onClose: () -> Void

    @State private var step = SceneSetupStep.companion.first
    @State private var devices: [Device]?

    @Sendable
    private func loadDevices() async {
        let ids = Set((scene.deviceIds ?? []).map(\.int32Value) + (scene.devices ?? []).compactMap { $0.id?.int32Value })
        do {
            devices = try await session.loadDevices().filter { device in device.id.map { ids.contains($0.int32Value) } ?? false }
        } catch {
            if !Task.isCancelled {
                ErrorHandler.shared.handle(error, while: "getting devices from hub")
            }
            devices = []
        }
    }

    var body: some View {
        List {
            switch step {
            case .startMacro:
                macroSections(
                    "This macro runs every time the scene is started. It usually turns on the devices and switches their inputs.",
                    suggestions: devices.map { MacroSuggestionsKt.suggestStartMacro(devices: $0) }
                )
            case .stopMacro:
                macroSections(
                    "This macro runs every time the scene is stopped. It usually turns the devices off again.",
                    suggestions: nil
                )
            case .done:
                Section {
                    Text("\(scene.name ?? "The scene") is set up.")
                }
                Section {
                    Button("Done") { onClose() }
                }
            }
        }
        .navigationTitle(scene.name ?? "Scene")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
        .navigationBarBackButtonHidden()
        .toolbar {
            if let previous = step.previous {
                ToolbarItem(placement: .navigation) {
                    Button { step = previous } label: { Label("Back", systemImage: "chevron.backward") }
                }
            }
            ToolbarItem(placement: .cancellationAction) {
                Button("Close") { onClose() }
            }
        }
        .task(loadDevices)
        .safeAreaInset(edge: .top, spacing: 0) {
            if let progress = step.progress {
                ProgressView(value: Double(progress.first?.intValue ?? 0), total: Double(progress.second?.intValue ?? 1))
                    .padding(.horizontal)
                    .padding(.vertical, 8)
            }
        }
    }

    @ViewBuilder
    private func macroSections(_ description: String, suggestions: [MacroStepSuggestion]?) -> some View {
        Section {
            Text(description)
        }
        Section {
            if let suggestions {
                if suggestions.isEmpty {
                    Text("Nothing to suggest yet. The scene's devices have no power or input commands.")
                        .foregroundStyle(.secondary)
                }
                ForEach(Array(suggestions.enumerated()), id: \.offset) { index, suggestion in
                    HStack {
                        Label { Text(suggestion.command.name) } icon: { CommandButtonIcon(button: suggestion.command.button) }
                        Spacer()
                        VStack(alignment: .trailing) {
                            Text(suggestion.device.name)
                            if index < suggestions.count - 1 {
                                Text(String(format: "%.1f s", Double(suggestion.delayMs) / 1000))
                            }
                        }
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    }
                }
            } else {
                ProgressView()
            }
        } header: {
            Text("Suggested commands")
        } footer: {
            VStack(alignment: .leading, spacing: 4) {
                if suggestions?.contains(where: { $0.isToggle }) == true {
                    Text("Some devices only have a power toggle, which switches them off if they are already on.")
                }
                Text("Saving the macro will be added in the next update.")
            }
        }
        Section {
            Button("Next") { step = step.next }
            Button("Skip") { step = step.next }
        }
    }
}
