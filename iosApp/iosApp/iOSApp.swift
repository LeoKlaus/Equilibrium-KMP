import SwiftUI
import EasyErrorHandling

@main
struct iOSApp: App {

    @State private var deps = AppDependencies()

    @State private var tappedErrorToast: ErrorToast?
    
    var body: some Scene {
        WindowGroup {
            RootView()
                .withErrorHandling {
                    self.tappedErrorToast = $0
                }
                .sheet(item: self.$tappedErrorToast) { tappedToast in
                    ErrorHandlingSheet(toast: tappedToast)
                }
                .environment(deps)
                .environment(deps.session)
        }
    }
}
