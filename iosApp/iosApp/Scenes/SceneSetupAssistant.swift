import SharedLogic
import SwiftUI

/// Walks through setting up a new scene after its details are saved: start macro, stop macro, then done.
/// `onClose` closes the whole flow, whether it was finished or left early.
struct SceneSetupAssistant: View {

    let scene: SharedLogic.Scene
    let onClose: () -> Void

    @State private var step = SceneSetupStep.companion.first

    var body: some View {
        List {
            switch step {
            case .startMacro:
                macroSections(
                    "This macro runs every time the scene is started. It usually turns on the devices and switches their inputs."
                )
            case .stopMacro:
                macroSections(
                    "This macro runs every time the scene is stopped. It usually turns the devices off again."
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
        .safeAreaInset(edge: .top, spacing: 0) {
            if let progress = step.progress {
                ProgressView(value: Double(progress.first?.intValue ?? 0), total: Double(progress.second?.intValue ?? 1))
                    .padding(.horizontal)
                    .padding(.vertical, 8)
            }
        }
    }

    @ViewBuilder
    private func macroSections(_ description: String) -> some View {
        Section {
            Text(description)
        } footer: {
            Text("Suggested commands will show up here in the next update.")
        }
        Section {
            Button("Next") { step = step.next }
            Button("Skip") { step = step.next }
        }
    }
}
