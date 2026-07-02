import Foundation
import Security
import UIKit

@objc public class TrustedDeviceIOS: NSObject {

    @objc public static let shared = TrustedDeviceIOS()
    private var lastError = ""

    private let keyTag = "cn.qichucloud.attendance.trusted-device.v1"
    private let publicKeyHeader = Data([
        0x30, 0x59,
        0x30, 0x13,
        0x06, 0x07, 0x2A, 0x86, 0x48, 0xCE, 0x3D, 0x02, 0x01,
        0x06, 0x08, 0x2A, 0x86, 0x48, 0xCE, 0x3D, 0x03, 0x01, 0x07,
        0x03, 0x42, 0x00
    ])

    private override init() {
        super.init()
    }

    @objc public func isSupported() -> Bool {
        if #available(iOS 10.0, *) {
            return true
        }
        return false
    }

    @objc public func ensureKeyPair() -> Bool {
        if privateKey() != nil {
            lastError = ""
            return true
        }
        if createKeyPair() != nil {
            lastError = ""
            return true
        }
        if lastError.isEmpty {
            lastError = "create_key_failed"
        }
        return false
    }

    @objc public func getPublicKey() -> String {
        guard ensureKeyPair(), let privateKey = privateKey() else {
            if lastError.isEmpty {
                lastError = "private_key_missing"
            }
            return ""
        }
        guard let publicKey = SecKeyCopyPublicKey(privateKey) else {
            lastError = "public_key_missing"
            return ""
        }
        var error: Unmanaged<CFError>?
        guard let external = SecKeyCopyExternalRepresentation(publicKey, &error) as Data? else {
            lastError = describeError(error, fallback: "public_key_export_failed")
            return ""
        }

        let spki = wrapP256PublicKey(external)
        lastError = ""
        return spki.base64EncodedString()
    }

    @objc public func sign(challenge: String) -> String {
        guard ensureKeyPair(), let privateKey = privateKey() else {
            if lastError.isEmpty {
                lastError = "private_key_missing"
            }
            return ""
        }
        guard let data = challenge.data(using: .utf8) else {
            lastError = "challenge_encode_failed"
            return ""
        }

        let algorithm = SecKeyAlgorithm.ecdsaSignatureMessageX962SHA256
        guard SecKeyIsAlgorithmSupported(privateKey, .sign, algorithm) else {
            lastError = "sign_algorithm_unsupported"
            return ""
        }

        var error: Unmanaged<CFError>?
        guard let signature = SecKeyCreateSignature(privateKey, algorithm, data as CFData, &error) as Data? else {
            lastError = describeError(error, fallback: "sign_failed")
            return ""
        }
        lastError = ""
        return signature.base64EncodedString()
    }

    @objc public func getDeviceIdentifier() -> String {
        return UIDevice.current.identifierForVendor?.uuidString ?? ""
    }

    @objc public func getLastError() -> String {
        return lastError
    }

    private func privateKey() -> SecKey? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassKey,
            kSecAttrApplicationTag as String: keyTagData(),
            kSecAttrKeyType as String: kSecAttrKeyTypeECSECPrimeRandom,
            kSecReturnRef as String: true
        ]

        var item: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &item)
        guard status == errSecSuccess else {
            return nil
        }
        return (item as! SecKey)
    }

    private func createKeyPair() -> SecKey? {
        let privateAttributes: [String: Any] = [
            kSecAttrIsPermanent as String: true,
            kSecAttrApplicationTag as String: keyTagData(),
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        ]

        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeECSECPrimeRandom,
            kSecAttrKeySizeInBits as String: 256,
            kSecPrivateKeyAttrs as String: privateAttributes
        ]

        var error: Unmanaged<CFError>?
        let key = SecKeyCreateRandomKey(attributes as CFDictionary, &error)
        if key == nil {
            lastError = describeError(error, fallback: "create_key_failed")
        }
        return key
    }

    private func keyTagData() -> Data {
        return keyTag.data(using: .utf8) ?? Data()
    }

    private func wrapP256PublicKey(_ rawPublicKey: Data) -> Data {
        if rawPublicKey.count == 65 && rawPublicKey.first == 0x04 {
            return publicKeyHeader + rawPublicKey
        }
        return rawPublicKey
    }

    private func describeError(_ error: Unmanaged<CFError>?, fallback: String) -> String {
        guard let error = error else {
            return fallback
        }
        let message = error.takeRetainedValue().localizedDescription
        if message.isEmpty {
            return fallback
        }
        return "\(fallback):\(message)"
    }
}
