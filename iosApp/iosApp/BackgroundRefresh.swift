import BackgroundTasks
import Foundation
import Shared
import UserNotifications

/// Guards `BGTask.setTaskCompleted(success:)` so it is called at most once across racing
/// completion and expiration callbacks from different threads.
private final class RefreshCompletionGuard {
    private let lock = NSLock()
    private var isCompleted = false

    func complete(success: Bool, task: BGAppRefreshTask) {
        lock.lock()
        let shouldComplete = !isCompleted
        if shouldComplete {
            isCompleted = true
        }
        lock.unlock()

        if shouldComplete {
            task.setTaskCompleted(success: success)
        }
    }
}

/// Presents local notifications (class reminders and schedule change alerts) while the app is in the foreground.
final class NotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound, .list])
    }
}

/// The refresh of the app in the background: iOS wakes the app up from time to time (it decides when: usually a few times a
/// day, more often for the apps that are opened often), and the app looks for the changes in the schedule and plans the
/// reminders again. The work itself is in Kotlin (`runBackgroundRefresh` of the module `:shared`).
enum BackgroundRefresh {
    /// Must be the same as the one in `BGTaskSchedulerPermittedIdentifiers` of Info.plist (see project.yml).
    static let identifier = "ru.mpei.hub.refresh"

    /// Not earlier than in this time after the previous one; iOS can make it later.
    private static let minimumInterval: TimeInterval = 6 * 60 * 60

    /// Must be called before the app finishes launching (App.init).
    static func register() {
        BGTaskScheduler.shared.register(forTaskWithIdentifier: identifier, using: nil) { task in
            guard let refreshTask = task as? BGAppRefreshTask else {
                task.setTaskCompleted(success: false)
                return
            }
            handle(refreshTask)
        }
    }

    /// Asks iOS for the next refresh; it is called when the app goes to the background and after every refresh.
    static func schedule() {
        let request = BGAppRefreshTaskRequest(identifier: identifier)
        request.earliestBeginDate = Date(timeIntervalSinceNow: minimumInterval)
        // it fails in the simulator and when the background refresh is off in the settings: nothing to do about it
        try? BGTaskScheduler.shared.submit(request)
    }

    private static func handle(_ task: BGAppRefreshTask) {
        schedule()
        let completionGuard = RefreshCompletionGuard()
        let cancel = IosBackgroundKt.runBackgroundRefresh { success in
            completionGuard.complete(success: success.boolValue, task: task)
        }
        task.expirationHandler = { [weak task] in
            _ = cancel()
            if let task = task {
                completionGuard.complete(success: false, task: task)
            }
        }
    }
}
