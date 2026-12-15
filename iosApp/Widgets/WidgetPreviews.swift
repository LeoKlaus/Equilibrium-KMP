#if DEBUG
import WidgetKit

#Preview("Small", as: .systemSmall) {
    SceneControlWidget()
} timeline: {
    Mock.idle
    Mock.active
    Mock.failed
}

#Preview("Medium", as: .systemMedium) {
    SceneControlWidget()
} timeline: {
    Mock.idle
    Mock.active
    Mock.failed
}

#Preview("Large", as: .systemLarge) {
    SceneControlWidget()
} timeline: {
    Mock.idle
    Mock.active
    Mock.failed
}

#Preview("Accessory", as: .accessoryRectangular) {
    SceneControlWidget()
} timeline: {
    Mock.idle
    Mock.active
    Mock.failed
}
#endif
