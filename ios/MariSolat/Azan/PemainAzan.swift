import AVFoundation
import Observation
import Teras
import UIKit
import UserNotifications

/// Delegat pemberitahuan. Bila azan tiba semasa aplikasi aktif: sepanduk tanpa bunyi sistem, dan
/// mp3 penuh dimainkan dengan sesi `.ambient` (suis senyap membisukannya). Tidak pernah bermain
/// bila aplikasi tidak aktif; di latar, sistem memainkan klip 30 saat.
@MainActor @Observable
final class PemainAzan: NSObject, UNUserNotificationCenterDelegate, AVAudioPlayerDelegate {
    /// Waktu yang sedang dimainkan, untuk sepanduk Berhenti.
    private(set) var sedangMain: Waktu?
    @ObservationIgnored private var pemain: AVAudioPlayer?

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter, willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        let nama = notification.request.content.userInfo["waktu"] as? String
        return await MainActor.run {
            guard let nama, let w = Waktu(rawValue: nama) else { return [.banner, .list] }
            guard UIApplication.shared.applicationState == .active else {
                // Tidak sepatutnya berlaku; biar sistem memainkan klip.
                return [.banner, .list, .sound]
            }
            main(w)
            return [.banner, .list]
        }
    }

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse
    ) async {}

    func main(_ w: Waktu) {
        guard UIApplication.shared.applicationState == .active else {
            logAzan.notice("pemain: aplikasi tidak aktif, tidak bermain")
            return
        }
        henti()
        let fail = w == .subuh ? "azan_subuh" : "azan_standard"
        guard let url = Bundle.main.url(forResource: fail, withExtension: "mp3") else {
            logAzan.error("pemain: \(fail, privacy: .public).mp3 tiada dalam bundle")
            return
        }
        do {
            let sesi = AVAudioSession.sharedInstance()
            try sesi.setCategory(.ambient)
            try sesi.setActive(true)
            let p = try AVAudioPlayer(contentsOf: url)
            p.delegate = self
            p.play()
            pemain = p
            sedangMain = w
            logAzan.notice("pemain: main \(fail, privacy: .public).mp3 tempoh=\(p.duration, privacy: .public)s sedangMain=\(p.isPlaying, privacy: .public) kategori=\(sesi.category.rawValue, privacy: .public)")
        } catch {
            logAzan.error("pemain: gagal \(error.localizedDescription, privacy: .public)")
        }
    }

    func henti() {
        guard let p = pemain else { return }
        p.stop()
        pemain = nil
        sedangMain = nil
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
        logAzan.notice("pemain: dihentikan")
    }

    nonisolated func audioPlayerDidFinishPlaying(_ player: AVAudioPlayer, successfully flag: Bool) {
        Task { @MainActor in
            guard self.pemain === player else { return }
            self.pemain = nil
            self.sedangMain = nil
            try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
            logAzan.notice("pemain: selesai")
        }
    }
}
