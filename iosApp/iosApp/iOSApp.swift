import SwiftUI
import UIKit
import Shared

@main
struct iOSApp: App {
    init() {
        IosKoinKt.startIosKoin()
    }

    var body: some Scene {
        WindowGroup {
            HabitTabs()
        }
    }
}

struct HabitTabs: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UITabBarController {
        let tabs = UITabBarController()
        let habits = UIHostingController(rootView: ContentView())
        habits.tabBarItem = UITabBarItem(title: "Habits", image: nil, tag: 0)
        tabs.viewControllers = [habits]
        return tabs
    }

    func updateUIViewController(_ uiViewController: UITabBarController, context: Context) {}
}
