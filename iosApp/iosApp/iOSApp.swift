import SwiftUI
import ComposeApp

@main
struct iOSApp: App {

    init() {
        let swiftFactory = SwiftLibDependencyFactoryImpl()
        SwiftDependencyProvider.shared.factory = swiftFactory

        KoinHelperKt.doInitKoin()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}