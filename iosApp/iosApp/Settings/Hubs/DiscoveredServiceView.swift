import SharedLogic
import SwiftUI

/// Ported from `BonjourDiscovery/DiscoveredServiceView.swift`.
struct DiscoveredServiceView: View {

    let service: DiscoveredService
    var isConnected = false

    var body: some View {
        VStack(alignment: .leading) {
            Text(service.name)
                .font(.headline)
            Text(verbatim: "\(service.host):\(service.port)")
                .font(.caption)
                .foregroundStyle(.secondary)
            if isConnected {
                Label("Already connected", systemImage: "checkmark.circle")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
