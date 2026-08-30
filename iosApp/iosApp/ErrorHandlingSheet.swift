//
//  ErrorHandlingSheet.swift
//  iosApp
//
//  Created by Leo Wehrfritz on 30.08.26.
//

import SwiftUI
import EasyErrorHandling

struct ErrorHandlingSheet: View {
    
    @Environment(AppDependencies.self) var appDependencies
    
    let toast: ErrorToast
    
    var body: some View {
        List {
            ContentUnavailableView("Oh no :-(", systemImage: "pc")
            
            Section {
                VStack(alignment: .leading) {
                    Text("plappa ran into the following error while \(self.toast.performedTask):")
                    Text(self.toast.errorDescription)
                        .foregroundStyle(.red)
                }
            }
            
            if let rawError = toast.rawError {
                Section("Details") {
                    Text(String(describing: rawError))
                }
            }
        }
    }
}

#Preview {
    ErrorHandlingSheet(
        toast: ErrorToast(
            error: URLError(.appTransportSecurityRequiresSecureConnection),
            performedTask: "loading something"
        )
    )
    .environment(AppDependencies())
}
