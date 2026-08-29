import Combine
import Foundation
import Network
import SharedLogic

/// Swift implementation of the shared `HubDiscovery` contract, using `NWBrowser`
/// (adapted from the original app's `ZeroconfBrowser`). Also an `ObservableObject`
/// so SwiftUI can bind to it directly.
final class BonjourHubDiscovery: ObservableObject, HubDiscovery {

    @Published private(set) var services: [DiscoveredService] = []
    @Published private(set) var errorText: String?

    private var browser: NWBrowser?
    private var connections: [NWConnection] = []
    private var onServices: (([DiscoveredService]) -> Void)?
    private var onError: ((KotlinThrowable) -> Void)?

    // MARK: HubDiscovery

    func start(
        onServices: @escaping ([DiscoveredService]) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        self.onServices = onServices
        self.onError = onError
        configureBrowser()
        onServices(services)
    }

    func stop() {
        browser?.cancel()
        browser = nil
        connections.forEach { $0.cancel() }
        connections.removeAll()
        services.removeAll()
        errorText = nil
        onServices = nil
        onError = nil
    }

    // MARK: Browsing

    private func configureBrowser() {
        let params = NWParameters()
        params.allowLocalEndpointReuse = true
        params.acceptLocalOnly = true
        params.allowFastOpen = true

        let browser = NWBrowser(
            for: .bonjour(type: "_equilibrium._tcp", domain: nil),
            using: params
        )
        self.browser = browser

        browser.stateUpdateHandler = { [weak self] state in
            guard let self else { return }
            if case .failed(let error) = state {
                let message = "Bonjour browser failed: \(error.localizedDescription)"
                self.errorText = message
                self.onError?(KotlinThrowable(message: message))
                self.browser?.cancel()
            }
        }

        browser.browseResultsChangedHandler = { [weak self] _, changes in
            guard let self else { return }
            for change in changes {
                switch change {
                case .added(let result):
                    self.resolve(result.endpoint)
                case .removed(let result):
                    if case .service(let name, _, _, _) = result.endpoint {
                        self.services.removeAll { $0.name == name }
                        self.onServices?(self.services)
                    }
                default:
                    break
                }
            }
        }

        browser.start(queue: .main)
    }

    private func resolve(_ endpoint: NWEndpoint) {
        guard case .service(let name, _, _, _) = endpoint else { return }

        let connection = NWConnection(to: endpoint, using: .tcp)
        connections.append(connection)

        connection.stateUpdateHandler = { [weak self, weak connection] state in
            guard let self, let connection else { return }
            guard case .ready = state,
                  case .hostPort(let host, let port) = connection.currentPath?.remoteEndpoint
            else { return }

            let hostString: String
            switch host {
            case .name(let hostName, _):
                hostString = hostName
            case .ipv4(let addr):
                hostString = "\(addr)".components(separatedBy: "%").first ?? "\(addr)"
            case .ipv6(let addr):
                hostString = "\(addr)".components(separatedBy: "%").first ?? "\(addr)"
            @unknown default:
                return
            }

            let service = DiscoveredService(
                name: name,
                host: hostString,
                port: Int32(port.rawValue)
            )

            DispatchQueue.main.async {
                self.services.removeAll { $0.name == name }
                self.services.append(service)
                self.onServices?(self.services)
            }
            connection.cancel()
            self.connections.removeAll { $0 === connection }
        }

        connection.start(queue: .global())
    }
}
