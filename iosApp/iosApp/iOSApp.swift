import SwiftUI

@main
struct iOSApp: App {

    @State private var deps = AppDependencies()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(deps)
        }
    }
}
