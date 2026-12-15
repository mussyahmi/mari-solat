import FirebaseCore
import SwiftUI
import Teras
import UIKit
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
        }
        .onChange(of: fasa) { _, f in
            switch f {
            case .active:
                bekas.aktif()
                Task { await RekodLawatan.rekod(defaults: UserDefaults(suiteName: "group.my.marisolat")!, zon: bekas.tetapan.baca().zon) }
            case .background: bekas.pemain.henti()
            default: break
            }
        }
        // Skrin kekal hidup semasa aplikasi di depan (WakeLock.tsx web); sistem tetap tidur bila dikunci.
        .onChange(of: fasa, initial: true) { _, f in
            UIApplication.shared.isIdleTimerDisabled = f == .active
        }
    }
}
