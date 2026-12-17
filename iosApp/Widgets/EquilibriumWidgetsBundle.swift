import SwiftUI
import WidgetKit

@main
struct EquilibriumWidgetsBundle: WidgetBundle {
    var body: some Widget {
        SceneControlWidget()
        SceneLiveActivity()
        if #available(iOS 18.0, *) {
            SceneToggleControl()
            CommandControl()
        }
    }
}
