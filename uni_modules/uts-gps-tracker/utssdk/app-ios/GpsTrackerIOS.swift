import Foundation

@objc public class GpsTrackerIOS: NSObject {

    @objc public static let shared = GpsTrackerIOS()

    private let service = IosGpsNativeService.shared

    private override init() {
        super.init()
    }

    @objc public func startTracking(options: [String: Any], cb: @escaping ([String: Any]) -> Void) -> [String: Any] {
        return service.startTracking(options: options, cb: cb)
    }

    @objc public func stopTracking() -> [String: Any] {
        return service.stopTracking()
    }

    @objc public func getVersion() -> String {
        return service.getVersion()
    }

    @objc public func getState() -> [String: Any] {
        return service.getState()
    }
}
