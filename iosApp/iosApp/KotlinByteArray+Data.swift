import Foundation
import SharedLogic

extension KotlinByteArray {
    /// Copies the Kotlin `ByteArray` into a Swift `Data`. Kotlin `ByteArray` is not
    /// bridged automatically, so image payloads have to be marshalled by hand.
    func toData() -> Data {
        let count = Int(size)
        guard count > 0 else { return Data() }
        var data = Data(count: count)
        data.withUnsafeMutableBytes { raw in
            let dst = raw.bindMemory(to: Int8.self)
            for i in 0..<count { dst[i] = get(index: Int32(i)) }
        }
        return data
    }
}
