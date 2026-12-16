import AppIntents
import SwiftUI
import WidgetKit

struct SceneControlWidget: Widget {
    let kind = "EquilibriumWidgets"

    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: kind, intent: SelectScenesIntent.self, provider: StatusProvider()) { entry in
            SceneWidgetEntryView(entry: entry)
                .containerBackground(.background, for: .widget)
                .widgetURL(entry.widgetURL)
        }
        .promptsForUserConfigurationIfPossible()
        .relayPushHandler()
        .configurationDisplayName("Activity Controls")
        .description("Control which activity is running on your hub.")
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge, .systemExtraLarge, .accessoryRectangular])
    }
}

extension WidgetConfiguration {
    func promptsForUserConfigurationIfPossible() -> some WidgetConfiguration {
        if #available(iOS 18.0, *) {
            return self.promptsForUserConfiguration()
        } else {
            return self
        }
    }
}

extension WidgetConfiguration {
    func relayPushHandler() -> some WidgetConfiguration {
        if #available(iOS 26.0, *) {
            return self.pushHandler(RelayWidgetPushHandler.self)
        } else {
            return self
        }
    }
}
