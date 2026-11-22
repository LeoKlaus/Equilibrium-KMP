import SharedLogic
import SwiftUI

struct ConnectedHubsList: View {

    @Environment(\.dismiss) private var dismiss
    @Environment(HubSession.self) private var session

    @State private var showAddHub = false

    var body: some View {
        List {
            if session.savedHubs.isEmpty {
                Text("No hubs connected.")
            }
            ForEach(session.savedHubs, id: \.id) { hub in
                Menu {
                    if hub.id != session.currentHub?.id {
                        Button("Switch to \(hub.name)") {
                            session.switchToHub(hub)
                            dismiss()
                        }
                        Divider()
                    }
                    Button(role: .destructive) {
                        session.removeHub(hub)
                    } label: {
                        Label("Disconnect from \(hub.name)", systemImage: "trash")
                    }
                } label: {
                    HStack {
                        VStack(alignment: .leading) {
                            Text(hub.name)
                                .bold()
                            Text(verbatim: "\(hub.host):\(hub.port)")
                                .foregroundStyle(.secondary)
                                .font(.footnote)
                        }
                        Spacer()
                        if hub.id == session.currentHub?.id {
                            Image(systemName: "checkmark")
                        }
                    }
                }
                .foregroundStyle(.primary)
            }
        }
        .navigationTitle("Connected Hubs")
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                NavigationLink(destination: DiscoverHubsView()) {
                    Label("Add Hub", systemImage: "plus")
                }
            }
        }
    }
}
