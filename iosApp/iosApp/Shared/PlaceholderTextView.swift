import SwiftUI
import UIKit

/// A multi-line monospaced text field with a horizontally scrolling row of buttons above the keyboard.
/// Tapping a button inserts its text at the cursor (replacing any selection).
struct PlaceholderTextView: UIViewRepresentable {

    @Binding var text: String
    let insertions: [String]

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> UITextView {
        let view = UITextView()
        view.font = .monospacedSystemFont(ofSize: 14, weight: .regular)
        view.backgroundColor = .clear
        view.isScrollEnabled = false
        view.textContainerInset = UIEdgeInsets(top: 8, left: 0, bottom: 8, right: 0)
        view.textContainer.lineFragmentPadding = 0
        view.autocorrectionType = .no
        view.autocapitalizationType = .none
        view.smartQuotesType = .no
        view.smartDashesType = .no
        view.delegate = context.coordinator
        view.text = text
        context.coordinator.attach(to: view)
        return view
    }

    func updateUIView(_ view: UITextView, context: Context) {
        context.coordinator.parent = self
        if view.text != text { view.text = text }
        context.coordinator.updateAccessory()
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: UITextView, context: Context) -> CGSize? {
        let width = proposal.width ?? 320
        let fitted = uiView.sizeThatFits(CGSize(width: width, height: .greatestFiniteMagnitude))
        return CGSize(width: width, height: max(fitted.height, 100))
    }

    final class Coordinator: NSObject, UITextViewDelegate {
        var parent: PlaceholderTextView
        private weak var textView: UITextView?
        private var accessory: UIHostingController<PlaceholderBar>?

        init(_ parent: PlaceholderTextView) { self.parent = parent }

        func attach(to view: UITextView) {
            textView = view
            let hosting = UIHostingController(rootView: bar())
            hosting.view.frame = CGRect(x: 0, y: 0, width: 0, height: 44)
            hosting.view.autoresizingMask = .flexibleWidth
            hosting.view.backgroundColor = .clear
            accessory = hosting
            view.inputAccessoryView = hosting.view
        }

        func updateAccessory() {
            accessory?.rootView = bar()
        }

        private func bar() -> PlaceholderBar {
            PlaceholderBar(insertions: parent.insertions) { [weak self] insertion in
                guard let self, let textView else { return }
                textView.insertText(insertion)
                parent.text = textView.text
            }
        }

        func textViewDidChange(_ textView: UITextView) {
            parent.text = textView.text
        }
    }
}

private struct PlaceholderBar: View {

    let insertions: [String]
    let insert: (String) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(insertions, id: \.self) { insertion in
                    Button(insertion) { insert(insertion) }
                        .buttonStyle(.bordered)
                        .buttonBorderShape(.capsule)
                        .font(.footnote.monospaced())
                }
            }
            .padding(.horizontal, 12)
        }
        .frame(height: 44)
        .background(.bar)
    }
}
