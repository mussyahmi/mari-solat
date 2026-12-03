import FirebaseCore
import GoogleSignIn
import SwiftUI
import Teras
import UserNotifications

@main
struct MariSolatApp: App {
    @State private var akaun: Akaun
    @Environment(\.scenePhase) private var fasa
    private let bekas = Bekas.kongsi

    init() {
        FirebaseApp.configure()
        _akaun = State(initialValue: Akaun())
        UNUserNotificationCenter.current().delegate = Bekas.kongsi.pemain
        TugasLatar.daftar(Bekas.kongsi)
        Bekas.kongsi.mulakan()
    }

    var body: some Scene {
        WindowGroup {
            Group {
                #if DEBUG
                ScrollView {
                    JejakSementara()
                    UjiAzanSementara()
                }
                #else
                Text("MariSolat")
                #endif
            }
            .overlay(alignment: .top) {
                SepandukAzan(pemain: bekas.pemain, bahasa: bekas.tetapan.baca().bahasa)
                    .animation(.default, value: bekas.pemain.sedangMain)
            }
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
