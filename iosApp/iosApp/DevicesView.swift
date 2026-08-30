import SwiftUI

/// Placeholder for `Devices/DevicesView.swift` (→ `DeviceListView`), ported later.
struct DevicesView: View {
    var body: some View {
        NavigationStack {
            List {
                Text("Devices — coming soon")
                    .foregroundStyle(.secondary)
            }
            .navigationTitle("Devices")
            .toolbarTitleDisplayMode(.inlineLarge)
        }
    }
}
