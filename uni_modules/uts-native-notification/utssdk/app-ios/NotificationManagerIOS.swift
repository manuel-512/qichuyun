import Foundation
import UserNotifications
import UIKit

@objc public class NotificationManagerIOS: NSObject, UNUserNotificationCenterDelegate {

    @objc public static let shared = NotificationManagerIOS()

    private let center = UNUserNotificationCenter.current()
    private let pluginVersion = "1.0.0-ios"

    private override init() {
        super.init()
        center.delegate = self
    }

    @objc public func getVersion() -> String {
        return pluginVersion
    }

    @objc public func checkPermission() -> Bool {
        let semaphore = DispatchSemaphore(value: 0)
        var allowed = false
        center.getNotificationSettings { settings in
            switch settings.authorizationStatus {
            case .authorized, .provisional, .ephemeral:
                allowed = true
            default:
                allowed = false
            }
            semaphore.signal()
        }
        _ = semaphore.wait(timeout: .now() + .seconds(2))
        return allowed
    }

    @objc public func requestPermission() {
        center.getNotificationSettings { [weak self] settings in
            guard let self = self else { return }
            switch settings.authorizationStatus {
            case .notDetermined:
                self.center.requestAuthorization(options: [.alert, .sound, .badge]) { _, _ in }
            case .denied:
                DispatchQueue.main.async {
                    self.openSettings()
                }
            default:
                break
            }
        }
    }

    @objc public func showPending(options: [String: Any]) {
        let businessType = readString(options, "businessType", "pending")
        let employeeName = readString(options, "employeeName", "员工")
        let count = readInt(options, "count", 1)

        let typeName = businessTypeName(businessType)
        let title: String
        let body: String
        if businessType == "pending" {
            title = "您有 \(count) 条待审批"
            body = "您有 \(count) 条待审批申请，点击查看"
        } else {
            title = "您有 \(count) 条\(typeName)待审批"
            body = "\(employeeName)提交了\(typeName)申请，点击查看"
        }
        let userInfo: [AnyHashable: Any] = [
            "notification_type": "pending_approval",
            "business_type": businessType,
            "count": count
        ]
        scheduleNotification(identifier: "pending_approval", title: title, body: body, userInfo: userInfo)
    }

    @objc public func hidePending(options: [String: Any]) {
        removeNotification(identifier: "pending_approval")
    }

    @objc public func showResult(options: [String: Any]) {
        let count = readInt(options, "count", 1)
        let title = "您有 \(count) 条已审批通知"
        let body = "您有 \(count) 条审批结果等待查看，点击查看详情"
        let userInfo: [AnyHashable: Any] = [
            "notification_type": "approval_result",
            "business_type": readString(options, "businessType", "approval_result"),
            "count": count
        ]
        scheduleNotification(identifier: "approval_result", title: title, body: body, userInfo: userInfo)
    }

    @objc public func hideResult(options: [String: Any]) {
        removeNotification(identifier: "approval_result")
    }

    @objc public func hideAll() {
        center.removeAllPendingNotificationRequests()
        center.removeAllDeliveredNotifications()
        setBadgeNumber(0)
    }

    @objc public func setBadgeNumber(_ count: NSNumber) {
        let badgeCount = min(99, max(0, count.intValue))
        DispatchQueue.main.async {
            UIApplication.shared.applicationIconBadgeNumber = badgeCount
        }
    }

    @objc public func showBusiness(options: [String: Any]) {
        let businessType = readString(options, "businessType", "customer_business")
        let title = readString(options, "title", "Customer reminder")
        let body = readString(options, "content", "You have customer business to handle.")
        let count = readInt(options, "count", 1)
        let businessId = readInt(options, "businessId", 0)
        let customerId = readInt(options, "customerId", businessId)
        let userInfo: [AnyHashable: Any] = [
            "notification_type": "customer_business",
            "business_type": businessType,
            "business_id": businessId,
            "customer_id": customerId,
            "count": count
        ]
        scheduleNotification(identifier: "customer_business", title: title, body: body, userInfo: userInfo)
    }

    @objc public func hideBusiness(options: [String: Any]) {
        removeNotification(identifier: "customer_business")
    }

    private func scheduleNotification(identifier: String, title: String, body: String, userInfo: [AnyHashable: Any]) {
        center.delegate = self
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default
        content.userInfo = userInfo
        content.threadIdentifier = identifier

        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 1, repeats: false)
        let request = UNNotificationRequest(identifier: identifier, content: content, trigger: trigger)
        center.removePendingNotificationRequests(withIdentifiers: [identifier])
        center.removeDeliveredNotifications(withIdentifiers: [identifier])
        center.add(request, withCompletionHandler: nil)
    }

    private func removeNotification(identifier: String) {
        center.removePendingNotificationRequests(withIdentifiers: [identifier])
        center.removeDeliveredNotifications(withIdentifiers: [identifier])
    }

    private func readString(_ options: [String: Any], _ key: String, _ fallback: String) -> String {
        if let value = options[key] as? String, !value.isEmpty {
            return value
        }
        return fallback
    }

    private func readInt(_ options: [String: Any], _ key: String, _ fallback: Int) -> Int {
        if let value = options[key] as? Int {
            return value
        }
        if let value = options[key] as? Double {
            return Int(value)
        }
        if let value = options[key] as? NSNumber {
            return value.intValue
        }
        if let value = options[key] as? String, let parsed = Int(value) {
            return parsed
        }
        return fallback
    }

    private func businessTypeName(_ businessType: String) -> String {
        switch businessType {
        case "leave": return "请假"
        case "makeup": return "补卡"
        case "dayoff": return "调休"
        case "pending": return "待审批"
        case "approval_result": return "已审批"
        default: return "申请"
        }
    }

    private func openSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        if UIApplication.shared.canOpenURL(url) {
            UIApplication.shared.open(url, options: [:], completionHandler: nil)
        }
    }

    // MARK: - UNUserNotificationCenterDelegate
    public func userNotificationCenter(_ center: UNUserNotificationCenter,
                                       willPresent notification: UNNotification,
                                       withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        if #available(iOS 14.0, *) {
            completionHandler([.banner, .sound, .list])
        } else {
            completionHandler([.alert, .sound])
        }
    }

    public func userNotificationCenter(_ center: UNUserNotificationCenter,
                                       didReceive response: UNNotificationResponse,
                                       withCompletionHandler completionHandler: @escaping () -> Void) {
        completionHandler()
    }
}
