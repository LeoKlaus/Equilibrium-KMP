import SwiftUI
import EasyErrorHandling

@main
struct iOSApp: App {

    @State private var deps = AppDependencies()

    @State private var tappedErrorToast: ErrorToast?
    
    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(deps)
                .withErrorHandling {
                    self.tappedErrorToast = $0
                }
                .sheet(item: self.$tappedErrorToast) { tappedToast in
                    Text("t.b.d")
                    Text(tappedToast.errorDescription)
                }
        }
    }
}
