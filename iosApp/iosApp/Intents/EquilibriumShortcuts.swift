import AppIntents

struct EquilibriumShortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: StartSceneIntent(),
            phrases: ["Start a scene in \(.applicationName)"],
            shortTitle: "Start Scene",
            systemImageName: "play.fill"
        )
        AppShortcut(
            intent: StopSceneIntent(),
            phrases: ["Stop the scene in \(.applicationName)"],
            shortTitle: "Stop Scene",
            systemImageName: "stop.fill"
        )
    }
}
