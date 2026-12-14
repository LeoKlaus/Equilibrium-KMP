import AppIntents
import WidgetKit

struct ReloadAllWidgetsIntent: AppIntent {
    static let title: LocalizedStringResource = "Reload All Widgets"
    static let description = IntentDescription("Reloads all widgets and controls.")

    func perform() async throws -> some IntentResult {
        if #available(iOS 18.0, *) {
            ControlCenter.shared.reloadAllControls()
        }
        WidgetCenter.shared.reloadAllTimelines()
        return .result()
    }
}
