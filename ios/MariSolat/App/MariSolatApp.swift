import FirebaseCore
import GoogleSignIn
import SwiftUI
import Teras
import UserNotifications

@main
struct MariSolatApp: App {
    @State private var akaun: Akaun
    @State private var tema: Tema
    @Environment(\.scenePhase) private var fasa
    private let bekas = Bekas.kongsi

    init() {
        FirebaseApp.configure()
        _akaun = State(initialValue: Akaun())
        _tema = State(initialValue: Tema(stor: Bekas.kongsi.tetapan))
        UNUserNotificationCenter.current().delegate = Bekas.kongsi.pemain
        TugasLatar.daftar(Bekas.kongsi)
        Bekas.kongsi.mulakan()
    }

    var body: some Scene {
        WindowGroup {
            Kerangka()
                .environment(tema)
                .environment(akaun)
                .onOpenURL { GIDSignIn.sharedInstance.handle($0) }
        }
        .onChange(of: fasa) { _, f in
            switch f {
            case .active: bekas.aktif()
            case .background: bekas.pemain.henti()
            default: break
            }
        }
    }
}
