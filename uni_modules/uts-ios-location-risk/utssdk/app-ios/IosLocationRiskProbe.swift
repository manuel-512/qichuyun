import Foundation
import CoreLocation

@objc public class IosLocationRiskProbe: NSObject, CLLocationManagerDelegate {

    @objc public static let shared = IosLocationRiskProbe()

    private var manager: CLLocationManager?
    private var callback: (([String: Any]) -> Void)?
    private var timeoutWorkItem: DispatchWorkItem?

    private override init() {
        super.init()
    }

    @objc public func isSupported() -> Bool {
        if #available(iOS 15.0, *) {
            return true
        }
        return false
    }

    @objc public func requestEvidence(cb: @escaping ([String: Any]) -> Void) -> [String: Any] {
        guard isSupported() else {
            let result = unsupported()
            cb(result)
            return result
        }

        DispatchQueue.main.async { [weak self] in
            guard let self = self else { return }
            self.timeoutWorkItem?.cancel()
            self.callback = cb

            if self.manager == nil {
                self.manager = CLLocationManager()
            }
            guard let manager = self.manager else {
                self.finish([
                    "success": false,
                    "supported": true,
                    "reason": "MANAGER_UNAVAILABLE"
                ])
                return
            }

            manager.delegate = self
            manager.desiredAccuracy = kCLLocationAccuracyBest
            manager.requestLocation()

            let item = DispatchWorkItem { [weak self] in
                self?.finish([
                    "success": false,
                    "supported": true,
                    "reason": "TIMEOUT"
                ])
            }
            self.timeoutWorkItem = item
            DispatchQueue.main.asyncAfter(deadline: .now() + 2.5, execute: item)
        }

        return [
            "success": true,
            "supported": true,
            "pending": true
        ]
    }

    public func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let location = locations.last else {
            finish([
                "success": false,
                "supported": true,
                "reason": "EMPTY_LOCATION"
            ])
            return
        }
        finish(buildEvidence(location: location))
    }

    public func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        finish([
            "success": false,
            "supported": true,
            "reason": "LOCATION_FAILED",
            "message": error.localizedDescription
        ])
    }

    private func buildEvidence(location: CLLocation) -> [String: Any] {
        var result: [String: Any] = [
            "success": true,
            "supported": true,
            "sourceInfoAvailable": false,
            "latitude": location.coordinate.latitude,
            "longitude": location.coordinate.longitude,
            "altitude": location.altitude,
            "horizontalAccuracy": location.horizontalAccuracy,
            "verticalAccuracy": location.verticalAccuracy,
            "speed": location.speed,
            "course": location.course,
            "timestampMillis": Int64(location.timestamp.timeIntervalSince1970 * 1000),
            "timestampAgeMillis": Int64(Date().timeIntervalSince(location.timestamp) * 1000)
        ]

        if #available(iOS 15.0, *) {
            result["speedAccuracy"] = location.speedAccuracy
            result["courseAccuracy"] = location.courseAccuracy
            if let source = location.sourceInformation {
                result["sourceInfoAvailable"] = true
                result["simulatedBySoftware"] = source.isSimulatedBySoftware
                result["producedByAccessory"] = source.isProducedByAccessory
            }
        }

        return result
    }

    private func finish(_ result: [String: Any]) {
        timeoutWorkItem?.cancel()
        timeoutWorkItem = nil
        let cb = callback
        callback = nil
        cb?(result)
    }

    private func unsupported() -> [String: Any] {
        return [
            "success": false,
            "supported": false,
            "reason": "IOS_SOURCE_INFORMATION_UNSUPPORTED"
        ]
    }
}
