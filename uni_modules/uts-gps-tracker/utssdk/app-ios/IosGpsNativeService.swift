import Foundation
import CoreLocation
import UIKit

@objc public class IosGpsNativeService: NSObject, CLLocationManagerDelegate {

    @objc public static let shared = IosGpsNativeService()

    private let stateQueue = DispatchQueue(label: "cn.qichu.gps.ios.state")
    private let uploadQueue = DispatchQueue(label: "cn.qichu.gps.ios.upload", qos: .utility)
    private let ENABLE_JS_EVENT_BRIDGE = false

    private var running = false
    private var uploadInFlight = false
    private var awaitingAuthorization = false
    private var locationUpdatesStarted = false
    private var whenInUseAuthorizationRequested = false
    private var lastAcceptedTimestampMs: Double = 0
    private var authorizationStatusRawSnapshot = 0
    private var authorizationStatusNameSnapshot = "notDetermined"

    private var locationManager: CLLocationManager?
    private var uploadTimer: DispatchSourceTimer?
    private var pendingRecords: [[String: Any]] = []
    private var callback: (([String: Any]) -> Void)?
    private var lifecycleObservers: [NSObjectProtocol] = []
    private var backgroundTaskId: UIBackgroundTaskIdentifier = .invalid

    private var intervalMs = 15000
    private var baseUrl = ""
    private var tokenStr = ""
    private var employeeId = 0
    private var trackMode = 1
    private var workStartTime = "09:00"
    private var workEndTime = "17:30"
    private var morningEndTime = "11:30"
    private var afternoonStartTime = "13:30"
    private var allowMorning = true
    private var allowAfternoon = true

    private let PLUGIN_VERSION = "2026.04.28-uts-ios-v5-native-service"
    private let MAX_QUEUE_SIZE = 300
    private let UPLOAD_BATCH_SIZE = 20
    private let UPLOAD_TRIGGER_SIZE = 4
    private let UPLOAD_INTERVAL_SEC: TimeInterval = 60.0
    private let MIN_ACCEPT_ACCURACY: CLLocationAccuracy = 500

    private lazy var queueFileURL: URL = {
        let fileManager = FileManager.default
        let baseDir = fileManager.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? fileManager.urls(for: .cachesDirectory, in: .userDomainMask).first!
        let dir = baseDir.appendingPathComponent("QiChuGps", isDirectory: true)
        if !fileManager.fileExists(atPath: dir.path) {
            try? fileManager.createDirectory(at: dir, withIntermediateDirectories: true, attributes: nil)
        }
        return dir.appendingPathComponent("pending-records.json", isDirectory: false)
    }()

    private lazy var networkSession: URLSession = {
        let configuration = URLSessionConfiguration.default
        configuration.timeoutIntervalForRequest = 20
        configuration.timeoutIntervalForResource = 40
        configuration.requestCachePolicy = .reloadIgnoringLocalCacheData
        configuration.allowsCellularAccess = true
        if #available(iOS 11.0, *) {
            configuration.waitsForConnectivity = true
        }
        if #available(iOS 13.0, *) {
            configuration.allowsExpensiveNetworkAccess = true
            configuration.allowsConstrainedNetworkAccess = true
        }
        return URLSession(configuration: configuration)
    }()

    private override init() {
        super.init()
    }

    deinit {
        unregisterLifecycleObservers()
    }

    func startTracking(options: [String: Any], cb: @escaping ([String: Any]) -> Void) -> [String: Any] {
        if isRunning() {
            _ = stopTracking()
        }

        applyOptions(options)
        callback = ENABLE_JS_EVENT_BRIDGE ? cb : nil

        guard CLLocationManager.locationServicesEnabled() else {
            let message = "系统定位服务未开启"
            emitStart(success: false, message: message)
            return [
                "success": false,
                "message": message,
                "pluginVersion": PLUGIN_VERSION
            ]
        }

        guard !baseUrl.isEmpty, !tokenStr.isEmpty, employeeId > 0 else {
            let message = "参数无效: baseUrl/token/employeeId 缺失"
            emitStart(success: false, message: message)
            return [
                "success": false,
                "message": message,
                "pluginVersion": PLUGIN_VERSION
            ]
        }

        let restoredRecords = loadPersistedRecordsFromDisk()
        stateQueue.sync {
            running = true
            uploadInFlight = false
            awaitingAuthorization = false
            locationUpdatesStarted = false
            whenInUseAuthorizationRequested = false
            lastAcceptedTimestampMs = 0
            pendingRecords = restoredRecords
        }

        registerLifecycleObservers()
        startUploadWorker()
        initLocationEngine()

        emitStart(success: true, message: "iOS 原生 GPS 服务已启动")
        return [
            "success": true,
            "message": "started",
            "queueSize": restoredRecords.count,
            "pluginVersion": PLUGIN_VERSION
        ]
    }

    func stopTracking() -> [String: Any] {
        stateQueue.sync {
            running = false
            awaitingAuthorization = false
            locationUpdatesStarted = false
            whenInUseAuthorizationRequested = false
            lastAcceptedTimestampMs = 0
        }

        stopUploadWorker()
        stopLocationEngine()
        flushPendingSynchronously(reason: "stop")
        unregisterLifecycleObservers()

        emitEvent(buildEvent(type: "stop", extra: [
            "success": true,
            "message": "stopped"
        ]))
        callback = nil

        return [
            "success": true,
            "message": "stopped",
            "pluginVersion": PLUGIN_VERSION
        ]
    }

    func getVersion() -> String {
        return PLUGIN_VERSION
    }

    func getState() -> [String: Any] {
        let snapshot = stateQueue.sync { () -> [String: Any] in
            return [
                "running": running,
                "queueSize": pendingRecords.count,
                "interval": intervalMs,
                "workStartTime": workStartTime,
                "workEndTime": workEndTime,
                "morningEndTime": morningEndTime,
                "afternoonStartTime": afternoonStartTime,
                "allowMorning": allowMorning,
                "allowAfternoon": allowAfternoon,
                "awaitingAuthorization": awaitingAuthorization,
                "locationUpdatesStarted": locationUpdatesStarted,
                "authorizationStatusRaw": authorizationStatusRawSnapshot,
                "authorizationStatusName": authorizationStatusNameSnapshot,
                "backgroundLocationEnabled": authorizationStatusNameSnapshot == "authorizedAlways",
                "pluginVersion": PLUGIN_VERSION
            ]
        }
        return snapshot
    }

    private func initLocationEngine() {
        DispatchQueue.main.async { [weak self] in
            guard let self = self else { return }
            if self.locationManager == nil {
                self.locationManager = CLLocationManager()
            }
            guard let manager = self.locationManager else { return }

            manager.delegate = self
            manager.desiredAccuracy = kCLLocationAccuracyBest
            manager.distanceFilter = 5
            manager.pausesLocationUpdatesAutomatically = false
            manager.activityType = .otherNavigation
            if #available(iOS 11.0, *) {
                manager.showsBackgroundLocationIndicator = self.shouldShowBackgroundIndicator()
            }

            let status = self.currentAuthorizationStatus(manager: manager)
            self.handleAuthorizationChange(status, manager: manager, emitEventImmediately: true)
        }
    }

    private func stopLocationEngine() {
        DispatchQueue.main.async { [weak self] in
            guard let self = self else { return }
            guard let manager = self.locationManager else { return }
            manager.stopUpdatingLocation()
            if CLLocationManager.significantLocationChangeMonitoringAvailable() {
                manager.stopMonitoringSignificantLocationChanges()
            }
            if #available(iOS 9.0, *) {
                manager.allowsBackgroundLocationUpdates = false
            }
            manager.delegate = nil
            self.stateQueue.async {
                self.locationUpdatesStarted = false
                self.awaitingAuthorization = false
            }
        }
    }

    private func registerLifecycleObservers() {
        DispatchQueue.main.async { [weak self] in
            guard let self = self else { return }
            if !self.lifecycleObservers.isEmpty {
                return
            }
            let center = NotificationCenter.default
            let didBecomeActive = center.addObserver(
                forName: UIApplication.didBecomeActiveNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.handleDidBecomeActive()
            }
            let didEnterBackground = center.addObserver(
                forName: UIApplication.didEnterBackgroundNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.handleDidEnterBackground()
            }
            let willTerminate = center.addObserver(
                forName: UIApplication.willTerminateNotification,
                object: nil,
                queue: .main
            ) { [weak self] _ in
                self?.handleWillTerminate()
            }
            self.lifecycleObservers = [didBecomeActive, didEnterBackground, willTerminate]
        }
    }

    private func unregisterLifecycleObservers() {
        DispatchQueue.main.async { [weak self] in
            guard let self = self else { return }
            guard !self.lifecycleObservers.isEmpty else { return }
            let center = NotificationCenter.default
            self.lifecycleObservers.forEach { center.removeObserver($0) }
            self.lifecycleObservers.removeAll()
        }
    }

    private func handleDidBecomeActive() {
        guard isRunning() else { return }
        guard let manager = locationManager else { return }
        let status = currentAuthorizationStatus(manager: manager)
        updateAuthorizationSnapshot(status)
        if status == .authorizedAlways || status == .authorizedWhenInUse {
            stateQueue.async {
                self.locationUpdatesStarted = false
            }
            startUpdatingLocationIfNeeded(manager: manager, status: status)
        }
    }

    private func handleDidEnterBackground() {
        guard isRunning() else { return }
        guard let manager = locationManager else { return }
        let status = currentAuthorizationStatus(manager: manager)
        updateAuthorizationSnapshot(status)

        if status != .authorizedAlways {
            manager.stopUpdatingLocation()
            if CLLocationManager.significantLocationChangeMonitoringAvailable() {
                manager.stopMonitoringSignificantLocationChanges()
            }
            stateQueue.async {
                self.locationUpdatesStarted = false
            }
        }

        triggerUpload(reason: "enter-background")
    }

    private func handleWillTerminate() {
        guard isRunning() else { return }
        triggerUpload(reason: "terminate")
    }

    private func startUpdatingLocationIfNeeded(manager: CLLocationManager, status: CLAuthorizationStatus) {
        let shouldStart = stateQueue.sync { () -> Bool in
            if locationUpdatesStarted {
                return false
            }
            locationUpdatesStarted = true
            awaitingAuthorization = false
            return true
        }
        guard shouldStart else { return }

        if #available(iOS 9.0, *) {
            manager.allowsBackgroundLocationUpdates = shouldEnableBackgroundUpdates(status)
        }
        if #available(iOS 11.0, *) {
            manager.showsBackgroundLocationIndicator = shouldEnableBackgroundUpdates(status)
        }

        manager.startUpdatingLocation()
    }

    public func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard isRunning() else { return }
        for location in locations {
            handleLocation(location)
        }
    }

    public func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        guard isRunning() else { return }
        let nsError = error as NSError
        if nsError.domain == kCLErrorDomain, nsError.code == CLError.locationUnknown.rawValue {
            return
        }
        emitError("定位失败: \(error.localizedDescription)")
    }

    public func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        handleAuthorizationChange(currentAuthorizationStatus(manager: manager), manager: manager, emitEventImmediately: true)
    }

    public func locationManager(_ manager: CLLocationManager, didChangeAuthorization status: CLAuthorizationStatus) {
        handleAuthorizationChange(status, manager: manager, emitEventImmediately: true)
    }

    private func handleAuthorizationChange(_ status: CLAuthorizationStatus, manager: CLLocationManager, emitEventImmediately: Bool) {
        updateAuthorizationSnapshot(status)
        if emitEventImmediately {
            emitAuth(status)
        }
        guard isRunning() else { return }

        switch status {
        case .authorizedAlways, .authorizedWhenInUse:
            startUpdatingLocationIfNeeded(manager: manager, status: status)
        case .notDetermined:
            stateQueue.async {
                self.awaitingAuthorization = true
                self.locationUpdatesStarted = false
            }
            emitError("iOS 原生定位等待系统授权，当前不主动拉起权限弹窗")
        case .denied, .restricted:
            manager.stopUpdatingLocation()
            if CLLocationManager.significantLocationChangeMonitoringAvailable() {
                manager.stopMonitoringSignificantLocationChanges()
            }
            stateQueue.async {
                self.awaitingAuthorization = false
                self.locationUpdatesStarted = false
            }
            emitError("定位权限未开启，请在系统设置中允许定位")
        @unknown default:
            emitError("定位权限状态未知")
        }
    }

    private func handleLocation(_ location: CLLocation) {
        guard isRunning() else { return }
        let coordinate = location.coordinate
        let latitude = coordinate.latitude
        let longitude = coordinate.longitude
        guard isValidCoordinate(lat: latitude, lng: longitude) else { return }
        guard location.horizontalAccuracy >= 0, location.horizontalAccuracy <= MIN_ACCEPT_ACCURACY else { return }
        guard isInAllowedTrackingTime() else { return }
        guard employeeId > 0 else { return }

        let timestampMs = location.timestamp.timeIntervalSince1970 * 1000
        let minGap = Double(max(5000, intervalMs - 1000))
        let accepted = stateQueue.sync { () -> Bool in
            if lastAcceptedTimestampMs > 0, timestampMs - lastAcceptedTimestampMs < minGap {
                return false
            }
            lastAcceptedTimestampMs = timestampMs
            return true
        }
        guard accepted else { return }

        let speedKmh = location.speed > 0 ? Double(round(location.speed * 3.6 * 100) / 100) : 0
        let record: [String: Any] = [
            "employeeId": employeeId,
            "gpsLat": latitude,
            "gpsLng": longitude,
            "address": "",
            "accuracy": location.horizontalAccuracy,
            "speed": speedKmh,
            "recordTime": formatDateTime(timestampMs),
            "trackMode": trackMode > 0 ? trackMode : 1,
            "isSynced": 0
        ]

        let queueSize = stateQueue.sync { () -> Int in
            pendingRecords.append(record)
            if pendingRecords.count > MAX_QUEUE_SIZE {
                pendingRecords.removeFirst(pendingRecords.count - MAX_QUEUE_SIZE)
            }
            persistPendingRecordsToDiskLocked()
            return pendingRecords.count
        }

        emitEvent(buildEvent(type: "location", extra: [
            "latitude": latitude,
            "longitude": longitude,
            "accuracy": location.horizontalAccuracy,
            "speed": speedKmh,
            "altitude": location.altitude,
            "queueSize": queueSize
        ]))

        if queueSize >= UPLOAD_TRIGGER_SIZE {
            triggerUpload(reason: "threshold")
        }
    }

    private func startUploadWorker() {
        stopUploadWorker()

        let timer = DispatchSource.makeTimerSource(queue: uploadQueue)
        timer.schedule(deadline: .now() + UPLOAD_INTERVAL_SEC, repeating: UPLOAD_INTERVAL_SEC)
        timer.setEventHandler { [weak self] in
            self?.tryUploadBatchLoop(force: false, reason: "timer")
        }
        uploadTimer = timer
        timer.resume()
    }

    private func stopUploadWorker() {
        uploadTimer?.cancel()
        uploadTimer = nil
    }

    private func triggerUpload(reason: String) {
        uploadQueue.async { [weak self] in
            self?.tryUploadBatchLoop(force: true, reason: reason)
        }
    }

    private func flushPendingSynchronously(reason: String) {
        uploadQueue.sync { [weak self] in
            self?.tryUploadBatchLoop(force: true, reason: reason)
        }
    }

    private func tryUploadBatchLoop(force: Bool, reason: String) {
        guard beginUpload(force: force) else { return }
        defer { finishUpload() }

        while true {
            let batch = stateQueue.sync { () -> [[String: Any]] in
                if pendingRecords.isEmpty {
                    return []
                }
                let endIndex = min(UPLOAD_BATCH_SIZE, pendingRecords.count)
                return Array(pendingRecords.prefix(endIndex))
            }

            if batch.isEmpty {
                return
            }

            let success = postBatch(batch)

            if !success {
                return
            }

            let remain = stateQueue.sync { () -> Int in
                let removeCount = min(batch.count, pendingRecords.count)
                if removeCount > 0 {
                    pendingRecords.removeFirst(removeCount)
                    persistPendingRecordsToDiskLocked()
                }
                return pendingRecords.count
            }
            emitUpload(success: true, count: batch.count, queueSize: remain, message: reason)

            if !force {
                return
            }
        }
    }

    private func beginUpload(force: Bool) -> Bool {
        return stateQueue.sync {
            if uploadInFlight { return false }
            if pendingRecords.isEmpty { return false }
            if !force && !running { return false }
            uploadInFlight = true
            return true
        }
    }

    private func finishUpload() {
        stateQueue.async {
            self.uploadInFlight = false
        }
    }

    private func postBatch(_ batch: [[String: Any]]) -> Bool {
        let normalized = normalizeBatch(batch)
        guard JSONSerialization.isValidJSONObject(normalized) else {
            emitUpload(success: false, count: batch.count, queueSize: queueSize(), message: "上传数据格式无效")
            return false
        }

        let endpoint = trimTrailingSlash(baseUrl) + "/system/gps/batch-upload"
        guard let url = URL(string: endpoint) else {
            emitUpload(success: false, count: batch.count, queueSize: queueSize(), message: "上传地址无效")
            return false
        }

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.timeoutInterval = 20.0
        request.setValue("application/json; charset=UTF-8", forHTTPHeaderField: "Content-Type")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue(buildAuthHeader(tokenStr), forHTTPHeaderField: "Authorization")
        request.httpBody = try? JSONSerialization.data(withJSONObject: normalized, options: [])

        let semaphore = DispatchSemaphore(value: 0)
        var uploadSuccess = false
        var requestTask: URLSessionDataTask?

        requestTask = networkSession.dataTask(with: request) { [weak self] data, response, error in
            defer { semaphore.signal() }

            if let error = error {
                self?.emitUpload(success: false, count: batch.count, queueSize: self?.queueSize() ?? 0, message: "network error: \(error.localizedDescription)")
                return
            }

            let statusCode = (response as? HTTPURLResponse)?.statusCode ?? 0
            let body = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
            let ok = statusCode == 200 && body.contains("\"code\":200")
            if !ok {
                self?.emitUpload(success: false, count: batch.count, queueSize: self?.queueSize() ?? 0, message: "http=\(statusCode) body=\(body)")
            }
            uploadSuccess = ok
        }
        requestTask?.resume()

        let waitResult = semaphore.wait(timeout: .now() + .seconds(30))
        if waitResult == .timedOut {
            requestTask?.cancel()
            emitUpload(success: false, count: batch.count, queueSize: queueSize(), message: "upload timeout")
            return false
        }

        return uploadSuccess
    }

    private func normalizeBatch(_ batch: [[String: Any]]) -> [[String: Any]] {
        return batch.map { item in
            return [
                "employeeId": intFromAny(item["employeeId"], default: employeeId),
                "gpsLat": doubleFromAny(item["gpsLat"], default: 0),
                "gpsLng": doubleFromAny(item["gpsLng"], default: 0),
                "address": (item["address"] as? String) ?? "",
                "accuracy": doubleFromAny(item["accuracy"], default: 0),
                "speed": doubleFromAny(item["speed"], default: 0),
                "recordTime": (item["recordTime"] as? String) ?? formatDateTime(Date().timeIntervalSince1970 * 1000),
                "trackMode": intFromAny(item["trackMode"], default: trackMode > 0 ? trackMode : 1),
                "isSynced": 0
            ]
        }
    }

    private func beginBackgroundTask(name: String) -> UIBackgroundTaskIdentifier {
        var identifier: UIBackgroundTaskIdentifier = .invalid
        let block = { [weak self] in
            identifier = UIApplication.shared.beginBackgroundTask(withName: name) {
                guard let self = self else { return }
                let current = self.backgroundTaskId
                if current != .invalid {
                    UIApplication.shared.endBackgroundTask(current)
                    self.backgroundTaskId = .invalid
                }
            }
        }
        if Thread.isMainThread {
            block()
        } else {
            DispatchQueue.main.sync(execute: block)
        }
        backgroundTaskId = identifier
        return identifier
    }

    private func endBackgroundTask(_ identifier: UIBackgroundTaskIdentifier) {
        guard identifier != .invalid else { return }
        let block = {
            UIApplication.shared.endBackgroundTask(identifier)
        }
        if Thread.isMainThread {
            block()
        } else {
            DispatchQueue.main.async(execute: block)
        }
        backgroundTaskId = .invalid
    }

    private func loadPersistedRecordsFromDisk() -> [[String: Any]] {
        guard let data = try? Data(contentsOf: queueFileURL), !data.isEmpty else {
            return []
        }
        let json = try? JSONSerialization.jsonObject(with: data, options: [])
        return json as? [[String: Any]] ?? []
    }

    private func persistPendingRecordsToDiskLocked() {
        let fileManager = FileManager.default
        if pendingRecords.isEmpty {
            try? fileManager.removeItem(at: queueFileURL)
            return
        }
        guard JSONSerialization.isValidJSONObject(pendingRecords) else { return }
        if let data = try? JSONSerialization.data(withJSONObject: pendingRecords, options: []) {
            try? data.write(to: queueFileURL, options: .atomic)
        }
    }

    private func queueSize() -> Int {
        return stateQueue.sync { pendingRecords.count }
    }

    private func isRunning() -> Bool {
        return stateQueue.sync { running }
    }

    private func emitStart(success: Bool, message: String) {
        emitEvent(buildEvent(type: "start", extra: [
            "success": success,
            "message": message
        ]))
    }

    private func emitUpload(success: Bool, count: Int, queueSize: Int, message: String) {
        emitEvent(buildEvent(type: "upload", extra: [
            "success": success,
            "count": count,
            "queueSize": queueSize,
            "message": message
        ]))
    }

    private func emitError(_ message: String) {
        emitEvent(buildEvent(type: "error", extra: ["message": message]))
    }

    private func emitAuth(_ status: CLAuthorizationStatus) {
        emitEvent(buildEvent(type: "auth", extra: [
            "statusRaw": Int(status.rawValue),
            "statusName": authorizationStatusName(status),
            "message": "定位权限状态已更新"
        ]))
    }

    private func emitEvent(_ event: [String: Any]) {
        guard ENABLE_JS_EVENT_BRIDGE else { return }
        let callbackSnapshot = callback
        guard let eventCallback = callbackSnapshot else { return }
        DispatchQueue.main.async {
            eventCallback(event)
        }
    }

    private func currentAuthorizationStatus(manager: CLLocationManager) -> CLAuthorizationStatus {
        if #available(iOS 14.0, *) {
            return manager.authorizationStatus
        }
        return CLLocationManager.authorizationStatus()
    }

    private func updateAuthorizationSnapshot(_ status: CLAuthorizationStatus) {
        stateQueue.async {
            self.authorizationStatusRawSnapshot = Int(status.rawValue)
            self.authorizationStatusNameSnapshot = self.authorizationStatusName(status)
        }
    }

    private func authorizationStatusName(_ status: CLAuthorizationStatus) -> String {
        switch status {
        case .authorizedAlways:
            return "authorizedAlways"
        case .authorizedWhenInUse:
            return "authorizedWhenInUse"
        case .denied:
            return "denied"
        case .restricted:
            return "restricted"
        case .notDetermined:
            return "notDetermined"
        @unknown default:
            return "unknown"
        }
    }

    private func shouldEnableBackgroundUpdates(_ status: CLAuthorizationStatus) -> Bool {
        guard status == .authorizedAlways else { return false }
        guard let modes = Bundle.main.object(forInfoDictionaryKey: "UIBackgroundModes") as? [String] else {
            return false
        }
        return modes.contains("location")
    }

    private func shouldShowBackgroundIndicator() -> Bool {
        guard let modes = Bundle.main.object(forInfoDictionaryKey: "UIBackgroundModes") as? [String] else {
            return false
        }
        return modes.contains("location")
    }

    private func requestWhenInUseAuthorizationIfNeeded(manager: CLLocationManager) {
        let shouldRequest = stateQueue.sync { () -> Bool in
            if whenInUseAuthorizationRequested { return false }
            whenInUseAuthorizationRequested = true
            return true
        }
        guard shouldRequest else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.3) {
            manager.requestWhenInUseAuthorization()
        }
    }

    private func buildEvent(type: String, extra: [String: Any] = [:]) -> [String: Any] {
        var event: [String: Any] = [
            "type": type,
            "pluginVersion": PLUGIN_VERSION,
            "timestamp": Date().timeIntervalSince1970 * 1000
        ]
        for (key, value) in extra {
            event[key] = value
        }
        return event
    }

    private func applyOptions(_ options: [String: Any]) {
        intervalMs = normalizeInterval(intFromAny(options["interval"], default: 15000))
        baseUrl = trimTrailingSlash((options["baseUrl"] as? String) ?? "")
        tokenStr = (options["token"] as? String) ?? ""
        employeeId = intFromAny(options["employeeId"], default: 0)
        trackMode = intFromAny(options["trackMode"], default: 1)
        workStartTime = (options["workStartTime"] as? String) ?? "09:00"
        workEndTime = (options["workEndTime"] as? String) ?? "17:30"
        morningEndTime = (options["morningEndTime"] as? String) ?? "11:30"
        afternoonStartTime = (options["afternoonStartTime"] as? String) ?? "13:30"
        allowMorning = boolFromAny(options["allowMorning"], default: true)
        allowAfternoon = boolFromAny(options["allowAfternoon"], default: true)
    }

    private func intFromAny(_ value: Any?, default def: Int) -> Int {
        if let number = value as? Int { return number }
        if let number = value as? Int32 { return Int(number) }
        if let number = value as? Int64 { return Int(number) }
        if let number = value as? Double { return Int(number) }
        if let number = value as? NSNumber { return number.intValue }
        if let text = value as? String, let number = Int(text) { return number }
        return def
    }

    private func doubleFromAny(_ value: Any?, default def: Double) -> Double {
        if let number = value as? Double { return number }
        if let number = value as? Float { return Double(number) }
        if let number = value as? Int { return Double(number) }
        if let number = value as? NSNumber { return number.doubleValue }
        if let text = value as? String, let number = Double(text) { return number }
        return def
    }

    private func boolFromAny(_ value: Any?, default def: Bool) -> Bool {
        if let flag = value as? Bool { return flag }
        if let number = value as? NSNumber { return number.boolValue }
        if let text = value as? String {
            let lower = text.lowercased()
            if lower == "true" || lower == "1" { return true }
            if lower == "false" || lower == "0" { return false }
        }
        return def
    }

    private func normalizeInterval(_ value: Int) -> Int {
        if value < 5000 {
            return 15000
        }
        return value
    }

    private func isValidCoordinate(lat: Double, lng: Double) -> Bool {
        return lat != 0 && lng != 0 && lat.isFinite && lng.isFinite
    }

    private func isInAllowedTrackingTime() -> Bool {
        let calendar = Calendar.current
        let now = Date()
        let currentMinutes = calendar.component(.hour, from: now) * 60 + calendar.component(.minute, from: now)

        let morningStart = parseMinutes(workStartTime, fallback: 9 * 60)
        let morningEnd = parseMinutes(morningEndTime, fallback: 11 * 60 + 30)
        let afternoonStart = parseMinutes(afternoonStartTime, fallback: 13 * 60 + 30)
        let afternoonEnd = parseMinutes(workEndTime, fallback: 17 * 60 + 30)

        let inMorning = allowMorning && currentMinutes >= morningStart && currentMinutes <= morningEnd
        let inAfternoon = allowAfternoon && currentMinutes >= afternoonStart && currentMinutes <= afternoonEnd
        return inMorning || inAfternoon
    }

    private func parseMinutes(_ hhmm: String, fallback: Int) -> Int {
        let parts = hhmm.split(separator: ":").map { String($0) }
        guard parts.count == 2, let hh = Int(parts[0]), let mm = Int(parts[1]) else {
            return fallback
        }
        return hh * 60 + mm
    }

    private func formatDateTime(_ timestampMs: Double) -> String {
        let date = Date(timeIntervalSince1970: timestampMs / 1000)
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "zh_CN")
        formatter.timeZone = TimeZone.current
        formatter.dateFormat = "yyyy-MM-dd HH:mm:ss"
        return formatter.string(from: date)
    }

    private func trimTrailingSlash(_ input: String) -> String {
        var output = input.trimmingCharacters(in: .whitespacesAndNewlines)
        while output.hasSuffix("/") {
            output = String(output.dropLast())
        }
        return output
    }

    private func buildAuthHeader(_ raw: String) -> String {
        if raw.hasPrefix("Bearer ") {
            return raw
        }
        return "Bearer " + raw
    }
}
