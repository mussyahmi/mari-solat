import Foundation
import os
import Teras
import UIKit
import UserNotifications
import WidgetKit

let logAzan = Logger(subsystem: "app.marisolat", category: "azan")

/// Satu kerja pada satu masa: setiap panggilan menunggu yang sebelumnya selesai.
private actor Giliran {
    private var akhir: Task<Void, Never>?

    func tambah(_ kerja: @escaping @Sendable () async -> Void) -> Task<Void, Never> {
        let sebelum = akhir
        let t = Task { await sebelum?.value; await kerja() }
        akhir = t
        return t
    }
}

/// Pengecam tugas latar yang ditamatkan sekali sahaja (oleh kerja atau pengendali tamat masa).
@MainActor
private final class MasaLatar {
    var id: UIBackgroundTaskIdentifier = .invalid

    func tamat() {
        guard id != .invalid else { return }
        UIApplication.shared.endBackgroundTask(id)
        id = .invalid
    }
}

/// Jadualkan azan sebagai pemberitahuan setempat (klip 30 saat), paling banyak 61 menunggu.
final class PenjadualAzan: @unchecked Sendable {
    private let tetapan: StorTetapan
    private let waktu: StorWaktu
    private let pusat: UNUserNotificationCenter
    private let giliran = Giliran()

    init(tetapan: StorTetapan, waktu: StorWaktu, pusat: UNUserNotificationCenter = .current()) {
        self.tetapan = tetapan
        self.waktu = waktu
        self.pusat = pusat
    }

    /// Tambah pelan baharu, kemudian buang id `azan-` yang basi. Bersiri: panggilan serentak beratur.
    func jadualSemula() async {
        // Minta masa latar supaya pengguna yang terus menutup aplikasi tidak memotong kerja ini.
        // Tamat sama ada kerja selesai atau masa tamat dahulu, tepat sekali.
        let latar = await MainActor.run { () -> MasaLatar in
            let l = MasaLatar()
            l.id = UIApplication.shared.beginBackgroundTask(withName: "jadualSemula azan") { [l] in l.tamat() }
            return l
        }
        await giliran.tambah { [self] in await laksana() }.value
        await MainActor.run { latar.tamat() }
    }

    /// Minta izin pemberitahuan bila azan dihidupkan (suis dimiliki Tugas 12). Tiada lencana.
    func mintaIzin() async -> Bool {
        (try? await pusat.requestAuthorization(options: [.alert, .sound])) ?? false
    }

    func bilanganMenunggu() async -> Int {
        await pusat.pendingNotificationRequests().count
    }

    private func laksana() async {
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
            do { try await pusat.add(Self.permintaan(p)) } catch {
                logAzan.error("gagal tambah \(p.id, privacy: .public): \(error.localizedDescription, privacy: .public)")
            }
        }
        let lama = await pusat.pendingNotificationRequests().map(\.identifier)
        let basi = idBasi(lama: lama, baharu: pelan.map(\.id))
        pusat.removePendingNotificationRequests(withIdentifiers: basi)
        WidgetCenter.shared.reloadAllTimelines()
        let menunggu = await pusat.pendingNotificationRequests()
        logAzan.notice("jadualSemula: \(basi.count) dibuang, \(pelan.count) dijadual, \(menunggu.count) menunggu; asar=\(menunggu.contains { $0.identifier.hasSuffix("-asar") }, privacy: .public)")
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
