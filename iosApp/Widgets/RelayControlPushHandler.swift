import WidgetKit

/// Receives the tokens WidgetKit uses to reload controls by push, and passes them to the relay.
@available(iOS 18.0, *)
struct RelayControlPushHandler: ControlPushHandler {
    func pushTokensDidChange(controls: [ControlInfo]) {
        Task { await RelayRegistrar.refreshControlTokens() }
    }
}
