import ActivityKit

/// Passes the Live Activity tokens to the relay: the push-to-start token of this device and the token
/// of every running activity, including those the relay started by push.
enum ActivityTokenObserver {
    /// Activities already observed: the same one shows up in `activities` and in `activityUpdates`.
    @MainActor private static var observed: Set<String> = []

    @MainActor
    static func start() {
        Task {
            for await token in Activity<SceneActivityAttributes>.pushToStartTokenUpdates {
                await RelayRegistrar.setPushToStartToken(RelayRegistrar.hex(token))
            }
        }
        Task {
            for activity in Activity<SceneActivityAttributes>.activities { observe(activity) }
            for await activity in Activity<SceneActivityAttributes>.activityUpdates { observe(activity) }
        }
    }

    @MainActor
    private static func observe(_ activity: Activity<SceneActivityAttributes>) {
        guard observed.insert(activity.id).inserted else { return }
        let hubName = activity.content.state.hubName
        Task {
            for await token in activity.pushTokenUpdates {
                await RelayRegistrar.setActivityToken(
                    RelayRegistrar.hex(token), activityId: activity.id, state: activity.content.state
                )
            }
        }
        Task {
            for await state in activity.activityStateUpdates where state == .ended || state == .dismissed {
                await RelayRegistrar.removeActivity(activityId: activity.id, hubName: hubName)
            }
        }
    }
}
