import Foundation
import CoreLocation

// MARK: - GPS Tracker iOS Native Implementation
// 此 Swift 文件通过 UTS 原生混编机制，被 index.uts 直接调用

@objc public class GpsTrackerIOS: NSObject, CLLocationManagerDelegate {

    // MARK: - Singleton
    @objc public static let shared = GpsTrackerIOS()

    // MARK: - State
    private var running = false
    private var uploadInFlight = false
    private var locationManager: CLLocationManager?
    private var uploadTimer: Timer?
    private var pendingRecords: [[String: Any]] = []
    private var callback: (([String: Any]) -> Void)?

    // MARK: - Config
    private var intervalMs: Int = 15000
    private var baseUrl: String = ""
    private var tokenStr: String = ""
    private var employeeId: Int = 0
    private var trackMode: Int = 1
    private var workStartTime: String = "09:00"
    private var workEndTime: String = "17:30"

    private let PLUGIN_VERSION = "2026.03.22-uts-ios-v1"
    private let MAX_QUEUE_SIZE = 300
    private let UPLOAD_BATCH_SIZE = 20
    private let UPLOAD_TRIGGER_SIZE = 4
    private let UPLOAD_INTERVAL_SEC: TimeInterval = 60.0

    private override init() {
        super.init()
    }

    // MARK: - Public API

    @objc public func startTracking(options: [String: Any], cb: @escaping ([String: Any]) -> Void) -> [String: Any] {
        self.callback = cb
        applyOptions(options)

        var result: [String: Any] = ["pluginVersion": PLUGIN_VERSION]

        if baseUrl.isEmpty || tokenStr.isEmpty || employeeId <= 0 {
            let msg = "参数无效: baseUrl/token/employeeId 缺失"
            emitStart(success: false, message: msg)
            result["success"] = false
            result["message"] = msg
            return result
        }

        if running {
            let _ = stopTracking()
            self.callback = cb
        }

        running = true
        uploadInFlight = false
        pendingRecords = []

        initLocationEngine()
        startUploadWorker()
        emitStart(success: true, message: "UTS iOS 原生定位与上传已启动")

        result["success"] = true
        result["message"] = "started"
        return result
    }

    @objc public func stopTracking() -> [String: Any] {
        running = false
        triggerUpload()
        stopUploadWorker()
        stopLocationEngine()

        let event = buildEvent(type: "stop", extra: ["success": true, "message": "stopped"])
        emitEvent(event)

        return ["success": true, "pluginVersion": PLUGIN_VERSION, "message": "stopped"]
    }

    @objc public func getVersion() -> String {
        return PLUGIN_VERSION
    }

    @objc public func getState() -> [String: Any] {
        return [
            "running": running,
            "queueSize": pendingRecords.count,
            "pluginVersion": PLUGIN_VERSION,
            "interval": intervalMs,
            "workStartTime": workStartTime,
            "workEndTime": workEndTime
        ]
    }

    // MARK: - Location Engine

    private func initLocationEngine() {
        if locationManager == nil {
            locationManager = CLLocationManager()
        }
        guard let mgr = locationManager else { return }

        mgr.delegate = self
        mgr.desiredAccuracy = kCLLocationAccuracyBest
        mgr.distanceFilter = kCLDistanceFilterNone
        mgr.allowsBackgroundLocationUpdates = true
        mgr.pausesLocationUpdatesAutomatically = false
        if #available(iOS 11.0, *) {
            mgr.showsBackgroundLocationIndicator = true
        }

        let status: CLAuthorizationStatus
        if #available(iOS 14.0, *) {
            status = mgr.authorizationStatus
        } else {
            status = CLLocationManager.authorizationStatus()
        }
        if status == .notDetermined || status == .authorizedWhenInUse {
            mgr.requestAlwaysAuthorization()
        }

        mgr.startUpdatingLocation()
        NSLog("[iOS定位] CLLocationManager 已启动")
    }

    private func stopLocationEngine() {
        locationManager?.stopUpdatingLocation()
        NSLog("[iOS定位] CLLocationManager 已停止")
    }

    // MARK: - CLLocationManagerDelegate

    public func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard running else { return }
        for location in locations {
            handleLocation(location)
        }
    }

    public func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        guard running else { return }
        emitError("定位错误: \(error.localizedDescription)")
    }

    public func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        let status: CLAuthorizationStatus
        if #available(iOS 14.0, *) {
            status = manager.authorizationStatus
        } else {
            status = CLLocationManager.authorizationStatus()
        }
        NSLog("[iOS定位] 授权状态变更: \(status.rawValue)")
    }

    // MARK: - Location Handling

    private func handleLocation(_ location: CLLocation) {
        let lat = location.coordinate.latitude
        let lng = location.coordinate.longitude
        guard isValidCoordinate(lat: lat, lng: lng) else { return }
        guard isInAllowedTrackingTime() else { return }
        guard employeeId > 0 else { return }

        let ts = location.timestamp.timeIntervalSince1970 * 1000
        let speedKmh = max(0, location.speed * 3.6)

        let record: [String: Any] = [
            "employeeId": employeeId,
            "gpsLat": lat,
            "gpsLng": lng,
            "address": "",
            "accuracy": location.horizontalAccuracy,
            "speed": speedKmh,
            "recordTime": formatDateTime(ts),
            "trackMode": trackMode > 0 ? trackMode : 1,
            "isSynced": 0
        ]

        pendingRecords.append(record)
        if pendingRecords.count > MAX_QUEUE_SIZE {
            pendingRecords.removeFirst()
        }

        let event = buildEvent(type: "location", extra: [
            "latitude": lat,
            "longitude": lng,
            "accuracy": location.horizontalAccuracy,
            "speed": speedKmh,
            "altitude": location.altitude,
            "queueSize": pendingRecords.count
        ])
        emitEvent(event)

        if pendingRecords.count >= UPLOAD_TRIGGER_SIZE {
            triggerUpload()
        }
    }

    // MARK: - Upload

    private func startUploadWorker() {
        stopUploadWorker()
        uploadTimer = Timer.scheduledTimer(withTimeInterval: UPLOAD_INTERVAL_SEC, repeats: true) { [weak self] _ in
            self?.triggerUpload()
        }
    }

    private func stopUploadWorker() {
        uploadTimer?.invalidate()
        uploadTimer = nil
    }

    private func triggerUpload() {
        guard running, !pendingRecords.isEmpty else { return }
        DispatchQueue.global(qos: .utility).async { [weak self] in
            self?.tryUploadBatch()
        }
    }

    private func tryUploadBatch() {
        guard !uploadInFlight, !pendingRecords.isEmpty, !baseUrl.isEmpty, !tokenStr.isEmpty else { return }
        uploadInFlight = true
        defer { uploadInFlight = false }

        while running && !pendingRecords.isEmpty {
            let count = min(UPLOAD_BATCH_SIZE, pendingRecords.count)
            let batch = Array(pendingRecords.prefix(count))
            guard postBatch(batch) else { break }
            pendingRecords.removeFirst(count)
            emitUpload(success: true, count: count, queueSize: pendingRecords.count, message: "upload ok")
        }
    }

    private func postBatch(_ batch: [[String: Any]]) -> Bool {
        let endpoint = trimTrailingSlash(baseUrl) + "/system/gps/batch-upload"
        guard let url = URL(string: endpoint) else {
            emitUpload(success: false, count: batch.count, queueSize: pendingRecords.count, message: "invalid URL")
            return false
        }

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.timeoutInterval = 15.0
        request.setValue("application/json; charset=UTF-8", forHTTPHeaderField: "Content-Type")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue(buildAuthHeader(tokenStr), forHTTPHeaderField: "Authorization")
        request.httpBody = buildBatchJson(batch).data(using: .utf8)

        let semaphore = DispatchSemaphore(value: 0)
        var success = false

        let task = URLSession.shared.dataTask(with: request) { [weak self] data, response, error in
            defer { semaphore.signal() }
            if let error = error {
                self?.emitUpload(success: false, count: batch.count, queueSize: self?.pendingRecords.count ?? 0, message: "network error: \(error.localizedDescription)")
                return
            }
            let statusCode = (response as? HTTPURLResponse)?.statusCode ?? 0
            let body = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
            let ok = statusCode == 200 && body.contains("\"code\":200")
            if !ok {
                self?.emitUpload(success: false, count: batch.count, queueSize: self?.pendingRecords.count ?? 0, message: "http=\(statusCode) body=\(body)")
            }
            success = ok
        }
        task.resume()
        semaphore.wait()
        return success
    }

    private func buildBatchJson(_ batch: [[String: Any]]) -> String {
        var out = "["
        for (i, item) in batch.enumerated() {
            let eid = item["employeeId"] as? Int ?? 0
            let lat = item["gpsLat"] as? Double ?? 0
            let lng = item["gpsLng"] as? Double ?? 0
            let acc = item["accuracy"] as? Double ?? 0
            let spd = item["speed"] as? Double ?? 0
            let tm = item["trackMode"] as? Int ?? 1
            let addr = escapeJsonString(item["address"] as? String ?? "")
            let rt = item["recordTime"] as? String ?? ""
            let safeRT = escapeJsonString(rt.isEmpty ? formatDateTime(Date().timeIntervalSince1970 * 1000) : rt)

            out += "{\"employeeId\":\(eid),\"gpsLat\":\(lat),\"gpsLng\":\(lng),\"address\":\"\(addr)\",\"accuracy\":\(acc),\"speed\":\(spd),\"recordTime\":\"\(safeRT)\",\"trackMode\":\(tm),\"isSynced\":0}"
            if i < batch.count - 1 { out += "," }
        }
        out += "]"
        return out
    }

    // MARK: - Events

    private func emitStart(success: Bool, message: String) {
        emitEvent(buildEvent(type: "start", extra: ["success": success, "message": message]))
    }

    private func emitUpload(success: Bool, count: Int, queueSize: Int, message: String) {
        emitEvent(buildEvent(type: "upload", extra: ["success": success, "count": count, "queueSize": queueSize, "message": message]))
    }

    private func emitError(_ message: String) {
        emitEvent(buildEvent(type: "error", extra: ["message": message]))
    }

    private func emitEvent(_ event: [String: Any]) {
        DispatchQueue.main.async { [weak self] in
            self?.callback?(event)
        }
    }

    private func buildEvent(type: String, extra: [String: Any] = [:]) -> [String: Any] {
        var event: [String: Any] = [
            "type": type,
            "pluginVersion": PLUGIN_VERSION,
            "timestamp": Date().timeIntervalSince1970 * 1000
        ]
        for (k, v) in extra { event[k] = v }
        return event
    }

    // MARK: - Utils

    private func applyOptions(_ options: [String: Any]) {
        intervalMs = normalizeInterval(options["interval"] as? Int ?? 15000)
        baseUrl = trimTrailingSlash(options["baseUrl"] as? String ?? "")
        tokenStr = options["token"] as? String ?? ""
        employeeId = options["employeeId"] as? Int ?? 0
        trackMode = options["trackMode"] as? Int ?? 1
        workStartTime = options["workStartTime"] as? String ?? "09:00"
        workEndTime = options["workEndTime"] as? String ?? "17:30"
    }

    private func normalizeInterval(_ value: Int) -> Int {
        return value < 5000 ? 15000 : value
    }

    private func isValidCoordinate(lat: Double, lng: Double) -> Bool {
        return lat != 0 && lng != 0 && lat.isFinite && lng.isFinite
    }

    private func isInAllowedTrackingTime() -> Bool {
        let cal = Calendar.current
        let now = Date()
        let h = cal.component(.hour, from: now)
        let m = cal.component(.minute, from: now)
        let currentMinutes = h * 60 + m

        let morningStart = parseMinutes(workStartTime, fallback: 9 * 60)
        let morningEnd = 11 * 60 + 30
        let afternoonStart = 13 * 60 + 30
        let afternoonEnd = parseMinutes(workEndTime, fallback: 17 * 60 + 30)

        return (currentMinutes >= morningStart && currentMinutes <= morningEnd) ||
               (currentMinutes >= afternoonStart && currentMinutes <= afternoonEnd)
    }

    private func parseMinutes(_ hhmm: String, fallback: Int) -> Int {
        let parts = hhmm.split(separator: ":").map { String($0) }
        guard parts.count == 2, let h = Int(parts[0]), let m = Int(parts[1]) else { return fallback }
        return h * 60 + m
    }

    private func formatDateTime(_ timestampMs: Double) -> String {
        let date = Date(timeIntervalSince1970: timestampMs / 1000)
        let f = DateFormatter()
        f.dateFormat = "yyyy-MM-dd HH:mm:ss"
        f.timeZone = TimeZone.current
        return f.string(from: date)
    }

    private func trimTrailingSlash(_ input: String) -> String {
        var out = input.trimmingCharacters(in: .whitespaces)
        while out.hasSuffix("/") { out = String(out.dropLast()) }
        return out
    }

    private func buildAuthHeader(_ raw: String) -> String {
        return raw.hasPrefix("Bearer ") ? raw : "Bearer " + raw
    }

    private func escapeJsonString(_ input: String) -> String {
        return input
            .replacingOccurrences(of: "\\", with: "\\\\")
            .replacingOccurrences(of: "\"", with: "\\\"")
            .replacingOccurrences(of: "\n", with: "\\n")
            .replacingOccurrences(of: "\r", with: "\\r")
    }
}
