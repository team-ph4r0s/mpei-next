import SwiftUI
import UserNotifications
import Shared

@main
struct iOSApp: App {
    @Environment(\.scenePhase) private var scenePhase
    private let notificationDelegate = NotificationDelegate()

    init() {
        UNUserNotificationCenter.current().delegate = notificationDelegate
        BackgroundRefresh.register()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .ignoresSafeArea(.all)
                .onOpenURL { url in
                    let rawUri = url.absoluteString
                    if DeepLinkRouter.shared.parse(rawUri: rawUri) != nil {
                        DeepLinkQueue.shared.enqueue(rawUri: rawUri)
                    }
                }
        }
        .onChange(of: scenePhase) { phase in
            if phase == .background {
                BackgroundRefresh.schedule()
            }
        }
    }
}
