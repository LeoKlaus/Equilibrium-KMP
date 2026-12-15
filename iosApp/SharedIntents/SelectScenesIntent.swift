import AppIntents

/// Configuration of the scene control widget.
struct SelectScenesIntent: WidgetConfigurationIntent {
    static let title: LocalizedStringResource = "Select Scenes"
    static let description = IntentDescription("Select the scenes to display.")

    @Parameter(title: "Hub")
    var hub: HubEntity?

    @Parameter(
        title: "Show controls for current scene",
        description: "If a scene is active, the widget shows common controls for it, like volume or channel.",
        default: true
    )
    var showControls: Bool

    @Parameter(title: "Scenes", description: "Which scenes to show", default: [], size: [
        .systemSmall: IntentCollectionSize(min: 0, max: 2),
        .systemMedium: IntentCollectionSize(min: 0, max: 6),
        .systemLarge: IntentCollectionSize(min: 0, max: 12),
        .systemExtraLarge: IntentCollectionSize(min: 0, max: 24),
        .accessoryInline: IntentCollectionSize(min: 0, max: 1),
        .accessoryCorner: IntentCollectionSize(min: 0, max: 1),
        .accessoryCircular: IntentCollectionSize(min: 0, max: 1),
        .accessoryRectangular: IntentCollectionSize(min: 0, max: 2),
    ])
    var scenes: [SceneEntity]

    init() {}
}
