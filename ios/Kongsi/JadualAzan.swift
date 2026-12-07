import Foundation
import os
import Teras
import UserNotifications

/**
 * Teras penjadualan azan, dikongsi oleh aplikasi (`PenjadualAzan`) dan widget (selepas widget
 * menukar zon automatik). Tiada UIApplication di sini kerana sambungan tidak boleh memakainya.
 * Klip `.caf` disalin ke `Library/Sounds` Kumpulan Aplikasi oleh aplikasi (`salinBunyi`), supaya
 * bunyi dijumpai walaupun pemberitahuan dijadualkan dari sambungan.
 */
enum JadualAzan {
    static let kumpulan = "group.my.marisolat"

    /// Tambah pelan baharu, kemudian buang id `azan-` yang basi. Pulangkan (dibuang, dijadual).
    @discardableResult
    static func laksana(tetapan: StorTetapan, waktu: StorWaktu, pusat: UNUserNotificationCenter,
                        log: Logger) async -> (dibuang: Int, dijadual: Int) {
        let t = tetapan.baca()
        let kini = Date()
        var hari: [WaktuHari] = []
        if let zon = t.zon, t.azanAktif {
            hari = await waktu.julat(zon: zon, dari: tarikhMyt(kini), bilangan: HARI_PELAN_AZAN)
        }
        let pelan = pelanAzan(hari: hari, t: t, kini: kini)

        // Tambah dahulu (id sama menggantikan), kemudian buang yang basi sahaja: jika kerja terpotong
        // separuh jalan, jadual lama masih utuh dan bukan separuh kosong.
        for p in pelan {
            do { try await pusat.add(permintaan(p)) } catch {
                log.error("gagal tambah \(p.id, privacy: .public): \(error.localizedDescription, privacy: .public)")
            }
        }
        let lama = await pusat.pendingNotificationRequests().map(\.identifier)
        let basi = idBasi(lama: lama, baharu: pelan.map(\.id))
        pusat.removePendingNotificationRequests(withIdentifiers: basi)
        return (basi.count, pelan.count)
    }

    static func permintaan(_ p: PermintaanAzan, pencetus: UNNotificationTrigger? = nil) -> UNNotificationRequest {
        let c = UNMutableNotificationContent()
        c.title = p.tajuk
        c.body = p.isi
        c.sound = p.bunyi.map { UNNotificationSound(named: UNNotificationSoundName($0)) }
        c.interruptionLevel = .active
        if let w = p.waktu { c.userInfo = ["waktu": w.rawValue] }
        return UNNotificationRequest(identifier: p.id, content: c, trigger: pencetus ?? Self.pencetus(p.masa))
    }

    /// Komponen dalam MYT (bukan zon peranti), dengan zon masa dilekatkan supaya tepat di mana-mana.
    static func pencetus(_ masa: Date) -> UNCalendarNotificationTrigger {
        var k = kalendarMYT.dateComponents([.year, .month, .day, .hour, .minute, .second], from: masa)
        k.calendar = kalendarMYT
        k.timeZone = MYT
        return UNCalendarNotificationTrigger(dateMatching: k, repeats: false)
    }
}
