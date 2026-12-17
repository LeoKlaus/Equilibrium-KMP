import SharedLogic

/// The hub webhook that sends scene events to the push relay. It carries the relay secret, which is how
/// other devices connected to the hub learn it.
enum RelayWebhook {
    static let name = "Equilibrium Push"
    private static let url = RelayClient.baseURL.appending(path: "notify").absoluteString

    static func isRelay(_ webhook: Webhook) -> Bool {
        webhook.url == url
    }

    static func secret(in webhook: Webhook) -> String? {
        webhook.headers?["Authorization"].flatMap { value in
            value.hasPrefix("Bearer ") ? String(value.dropFirst("Bearer ".count)) : nil
        }
    }

    static func make(secret: String) -> Webhook {
        Webhook(
            id: nil,
            name: name,
            url: url,
            method: .post,
            headers: ["Authorization": "Bearer \(secret)"],
            bodyTemplate: """
            {"event": "{{ EVENT }}", "scene_id": "{{ SCENE_ID }}", "scene_name": "{{ SCENE_NAME }}", \
            "hub_name": "{{ INSTANCE_NAME }}", "timestamp": "{{ TIMESTAMP }}"}
            """,
            bodyFormat: .json,
            events: ["scene.started", "scene.stopped"],
            sceneIds: [],
            enabled: true
        )
    }
}
