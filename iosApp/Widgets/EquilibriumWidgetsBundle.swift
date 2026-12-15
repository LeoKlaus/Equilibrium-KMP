import SwiftUI
import WidgetKit

@main
struct EquilibriumWidgetsBundle: WidgetBundle {
    var body: some Widget {
        SceneControlWidget()
        if #available(iOS 18.0, *) {
            SceneToggleControl()
            CommandControl()
        }
    }
}
