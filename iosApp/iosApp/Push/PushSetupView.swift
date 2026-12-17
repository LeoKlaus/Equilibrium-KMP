import EasyErrorHandling
import SharedLogic
import SwiftUI

struct PushSetupView: View {

    private static let policyVersion = 1

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @AppStorage("relayPolicyAccepted") private var acceptedVersion = 0

    private enum Status {
        case loading
        case off
        /// The hub already sends to the relay, but this device hasn't joined.
        case joinable(Webhook, secret: String)
        case on(Webhook)
    }

    @State private var status = Status.loading
    @State private var isWorking = false
    @State private var confirmingRemoval = false

    private var hub: DiscoveredService? { session.currentHub }

    var body: some View {
        List {
            if acceptedVersion < Self.policyVersion {
                policy
            } else if let hub {
                setup(hub)
            } else {
                Text("Connect to a hub first.").foregroundStyle(.secondary)
            }
        }
        .navigationTitle("Live Activities & Widgets")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: hub?.id) { await refresh() }
    }

    private var policy: some View {
        Group {
            Section {
                Text("""
                Equilibrium can show your running scene as a Live Activity and refresh your widgets \
                when a scene starts or stops, even when the app is closed. Your hub can't reach Apple's \
                push service itself, so it sends these events to a relay server run by me, which passes them on to Apple.
                """)
            }
            Section("What the relay receives and stores") {
                Text("""
                • From your hub, with every scene event: the hub's name, the scene's id and name, the \
                event type and the time.
                • From this device: a random device id, the push tokens Apple assigns for Live \
                Activities and widgets, and whether this is a development or a production build.
                • A random secret that identifies your hub. Only a hash of it is stored.
                """)
                Text("""
                Scene names and hub names are passed on to Apple to update your Live Activity but are \
                not stored. Your hub's address, your devices' commands and your scenes' contents never \
                leave your network. Devices that haven't been used for 90 days and hubs without devices \
                are deleted automatically, and you can turn the feature off here at any time to remove \
                this device's data from the relay.
                """)
            }
            Section {
                Button("I've read this and accept") { acceptedVersion = Self.policyVersion }
            }
        }
    }

    @ViewBuilder
    private func setup(_ hub: DiscoveredService) -> some View {
        Section {
            switch status {
            case .loading:
                ProgressView()
            case .off:
                Text("Turn this on to follow \(hub.name)'s running scene on the lock screen and in the Dynamic Island, and to keep widgets current.")
                Button("Set Up") { run("setting up pushes") { try await setUp(hub, joining: nil) } }
            case .joinable(let webhook, let secret):
                Text("\(hub.name) is already set up on another device. Join it to get Live Activities on this one.")
                Button("Join") { run("joining pushes") { try await setUp(hub, joining: (webhook, secret)) } }
            case .on:
                Label("On for \(hub.name)", systemImage: "checkmark.circle.fill").foregroundStyle(.green)
                Button("Turn Off on This Device", role: .destructive) { run("turning off pushes") { try await turnOff(hub) } }
                Button("Remove for All Devices", role: .destructive) { confirmingRemoval = true }
            }
        } footer: {
            Text("Setup adds a webhook to the hub.")
        }
        .disabled(isWorking)
        .confirmationDialog(
            "Remove for all devices?", isPresented: $confirmingRemoval, titleVisibility: .visible
        ) {
            Button("Remove", role: .destructive) { run("removing pushes") { try await removeEverywhere(hub) } }
        } message: {
            Text("Deletes this hub from the relay and its webhook from the hub. Other devices will also stop receiving updates.")
        }
    }

    private func run(_ activity: String, _ work: @escaping () async throws -> Void) {
        isWorking = true
        Task {
            do { try await work() } catch { errorHandler.handle(error, while: activity) }
            await refresh()
            isWorking = false
        }
    }

    private func refresh() async {
        guard let hub else { return }
        do {
            let webhook = try await session.loadWebhooks().first(where: RelayWebhook.isRelay)
            if let webhook, RelaySecrets.secret(hubId: hub.id) != nil {
                status = .on(webhook)
            } else if let webhook, let secret = RelayWebhook.secret(in: webhook) {
                status = .joinable(webhook, secret: secret)
            } else {
                status = .off
            }
        } catch {
            status = .off
            errorHandler.handle(error, while: "reading the hub's webhooks")
        }
    }

    private func setUp(_ hub: DiscoveredService, joining: (Webhook, String)?) async throws {
        let client = RelayClient()
        if let (_, secret) = joining {
            try await RelayRegistrar.registerDevice(hubId: hub.id, secret: secret)
            RelaySecrets.save(secret, hubId: hub.id)
        } else {
            let secret = try await client.createHub()
            do {
                _ = try await session.createWebhook(RelayWebhook.make(secret: secret))
            } catch {
                try? await client.deleteHub(secret: secret)
                throw error
            }
            RelaySecrets.save(secret, hubId: hub.id)
            try await RelayRegistrar.registerDevice(hubId: hub.id, secret: secret)
        }
        await ActivityAssets.refresh(hub: HubEntity(hub))
    }

    private func turnOff(_ hub: DiscoveredService) async throws {
        guard let secret = RelaySecrets.secret(hubId: hub.id) else { return }
        try await RelayClient().deleteDevice(secret: secret, deviceId: RelayDevice.id)
        RelaySecrets.remove(hubId: hub.id)
    }

    private func removeEverywhere(_ hub: DiscoveredService) async throws {
        guard let secret = RelaySecrets.secret(hubId: hub.id) else { return }
        try await RelayClient().deleteHub(secret: secret)
        RelaySecrets.remove(hubId: hub.id)
        if case .on(let webhook) = status, let id = webhook.id?.int32Value {
            try await session.deleteWebhook(id)
        }
    }
}
