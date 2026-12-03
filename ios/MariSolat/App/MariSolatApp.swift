import FirebaseCore
import GoogleSignIn
import SwiftUI
import Teras

@main
struct MariSolatApp: App {
    @State private var akaun: Akaun

    init() {
        FirebaseApp.configure()
        _akaun = State(initialValue: Akaun())
    }

    var body: some Scene {
        WindowGroup {
            Group {
                #if DEBUG
                JejakSementara()
                #else
                Text("MariSolat")
                #endif
            }
            .environment(akaun)
            .onOpenURL { GIDSignIn.sharedInstance.handle($0) }
        }
    }
}
