import Foundation
import Security

/// The relay secret of each hub, kept in the keychain of this device.
enum RelaySecrets {
    private static let service = "me.wehrfritz.equilibrium.relay"

    private static func query(_ hubId: String) -> [CFString: Any] {
        [kSecClass: kSecClassGenericPassword, kSecAttrService: service, kSecAttrAccount: hubId]
    }

    static func secret(hubId: String) -> String? {
        var item: CFTypeRef?
        let status = SecItemCopyMatching(query(hubId).merging([kSecReturnData: true]) { $1 } as CFDictionary, &item)
        guard status == errSecSuccess, let data = item as? Data else { return nil }
        return String(data: data, encoding: .utf8)
    }

    static func save(_ secret: String, hubId: String) {
        let data = Data(secret.utf8)
        let status = SecItemUpdate(query(hubId) as CFDictionary, [kSecValueData: data] as CFDictionary)
        if status == errSecItemNotFound {
            let attributes = query(hubId).merging([
                kSecValueData: data,
                kSecAttrAccessible: kSecAttrAccessibleAfterFirstUnlock,
            ]) { $1 }
            SecItemAdd(attributes as CFDictionary, nil)
        }
    }

    static func remove(hubId: String) {
        SecItemDelete(query(hubId) as CFDictionary)
    }
}

enum RelayDevice {
    private static let key = "relayDeviceId"

    private static let defaults = UserDefaults(suiteName: AppGroup.identifier) ?? .standard

    /// A random id for this install, stable until the app is deleted.
    static var id: String {
        if let id = defaults.string(forKey: key) { return id }
        let id = UUID().uuidString
        defaults.set(id, forKey: key)
        return id
    }
}
