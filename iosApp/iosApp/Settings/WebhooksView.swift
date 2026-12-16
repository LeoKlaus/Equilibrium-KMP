import SharedLogic
import SwiftUI

struct WebhooksView: View {

    @Environment(HubSession.self) private var session

    @State private var creating = false
    @State private var editing: Webhook?
    @State private var reloads = 0

    var body: some View {
        ManagedListView(
            title: "Webhooks",
            noun: "webhook",
            load: { try await session.loadWebhooks().filter { !RelayWebhook.isRelay($0) } },
            itemId: { $0.id },
            itemName: { $0.name },
            delete: session.deleteWebhook,
            itemSubtitle: { webhook in
                let events = webhook.events.isEmpty
                    ? "All events"
                    : webhook.events.map { $0.replacingOccurrences(of: "scene.", with: "") }.joined(separator: ", ")
                return "\(webhook.method.name) \(webhook.url)\n\(events)\(webhook.enabled ? "" : " · Disabled")"
            },
            edit: { editing = $0 },
            reloadToken: reloads
        )
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button { creating = true } label: { Label("New webhook", systemImage: "plus") }
            }
        }
        .navigationDestination(isPresented: $creating) {
            EditWebhookView(existing: nil) {
                creating = false
                reloads += 1
            }
        }
        .navigationDestination(item: $editing) { webhook in
            EditWebhookView(existing: webhook) {
                editing = nil
                reloads += 1
            }
        }
    }
}
