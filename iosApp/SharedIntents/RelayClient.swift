import Foundation

/// The push relay's API. The relay forwards hub scene events to Live Activities, widgets and controls.
struct RelayClient {
    static let baseURL = URL(string: "https://equilibriumrelay.wehrfritz.me")!

    #if DEBUG
    static let environment = "sandbox"
    #else
    static let environment = "production"
    #endif

    struct RelayError: LocalizedError {
        let status: Int
        var errorDescription: String? {
            status == 401 ? "The relay doesn't know this hub's secret." : "The relay answered with status \(status)."
        }
    }

    var session: URLSession = .shared

    func createHub() async throws -> String {
        struct Created: Decodable { let secret: String }
        let data = try await send("POST", "hubs", secret: nil)
        return try JSONDecoder().decode(Created.self, from: data).secret
    }

    func deleteHub(secret: String) async throws {
        try await send("DELETE", "hubs/me", secret: secret)
    }

    /// Tokens left out stay as they are on the relay; `.some(nil)` removes one.
    func putDevice(
        secret: String,
        deviceId: String,
        pushToStartToken: String?? = nil,
        widgetToken: String?? = nil
    ) async throws {
        var body: [String: Any?] = ["environment": Self.environment]
        if let pushToStartToken { body["push_to_start_token"] = pushToStartToken }
        if let widgetToken { body["widget_token"] = widgetToken }
        try await send("PUT", "devices/\(deviceId)", secret: secret, body: body)
    }

    func deleteDevice(secret: String, deviceId: String) async throws {
        try await send("DELETE", "devices/\(deviceId)", secret: secret)
    }

    /// Replaces all the push tokens of the device's controls.
    func putControls(secret: String, deviceId: String, tokens: [String]) async throws {
        try await send("PUT", "devices/\(deviceId)/controls", secret: secret, body: ["tokens": tokens])
    }

    func putActivity(secret: String, deviceId: String, activityId: String, token: String, sceneId: Int?) async throws {
        try await send(
            "PUT", "devices/\(deviceId)/activities/\(activityId)", secret: secret,
            body: ["token": token, "scene_id": sceneId]
        )
    }

    func deleteActivity(secret: String, deviceId: String, activityId: String) async throws {
        try await send("DELETE", "devices/\(deviceId)/activities/\(activityId)", secret: secret)
    }

    @discardableResult
    private func send(_ method: String, _ path: String, secret: String?, body: [String: Any?]? = nil) async throws -> Data {
        var request = URLRequest(url: Self.baseURL.appending(path: path))
        request.httpMethod = method
        request.timeoutInterval = 15
        if let secret { request.setValue("Bearer \(secret)", forHTTPHeaderField: "Authorization") }
        if let body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            // Null values stay in the body: `null` removes a token on the relay.
            request.httpBody = try JSONSerialization.data(withJSONObject: body.mapValues { $0 ?? NSNull() })
        }
        let (data, response) = try await session.data(for: request)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        guard (200..<300).contains(status) else { throw RelayError(status: status) }
        return data
    }
}
