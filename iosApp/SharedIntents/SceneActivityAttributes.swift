import ActivityKit

/// The Live Activity of the active scene. The relay starts and updates it by push, so the type name and
/// the keys of `ContentState` must match what the relay sends.
struct SceneActivityAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        var sceneId: Int?
        var sceneName: String
        var hubName: String
        /// starting, active, stopping or stopped
        var status: String
    }
}
