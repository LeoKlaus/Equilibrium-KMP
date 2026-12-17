import WidgetKit

/// Receives the token WidgetKit uses to reload widgets by push, and passes it to the relay.
@available(iOS 26.0, *)
struct RelayWidgetPushHandler: WidgetPushHandler {
    func pushTokenDidChange(_ pushInfo: WidgetPushInfo, widgets: [WidgetInfo]) {
        let token = RelayRegistrar.hex(pushInfo.token)
        Task { await RelayRegistrar.setWidgetToken(token) }
    }
}
