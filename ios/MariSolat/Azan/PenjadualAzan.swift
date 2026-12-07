import Foundation
import os
import Teras
import UIKit
import UserNotifications
import WidgetKit

let logAzan = Logger(subsystem: "my.marisolat", category: "azan")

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
        let (dibuang, dijadual) = await JadualAzan.laksana(tetapan: tetapan, waktu: waktu, pusat: pusat, log: logAzan)
        WidgetCenter.shared.reloadAllTimelines()
        let menunggu = await pusat.pendingNotificationRequests()
        logAzan.notice("jadualSemula: \(dibuang) dibuang, \(dijadual) dijadual, \(menunggu.count) menunggu; asar=\(menunggu.contains { $0.identifier.hasSuffix("-asar") }, privacy: .public)")
    }

    static func permintaan(_ p: PermintaanAzan, pencetus: UNNotificationTrigger? = nil) -> UNNotificationRequest {
        JadualAzan.permintaan(p, pencetus: pencetus)
    }

    /// Salin klip azan ke `Library/Sounds` Kumpulan Aplikasi, supaya pemberitahuan yang dijadualkan
    /// oleh widget (sambungan, bukan bundle aplikasi) masih menjumpai bunyinya. Sekali sahaja.
    static func salinBunyi() {
        let fm = FileManager.default
        guard let akar = fm.containerURL(forSecurityApplicationGroupIdentifier: JadualAzan.kumpulan) else { return }
        let dir = akar.appendingPathComponent("Library/Sounds", isDirectory: true)
        try? fm.createDirectory(at: dir, withIntermediateDirectories: true)
        for nama in Set(Waktu.fardu.map(bunyiAzan)) {
            guard let asal = Bundle.main.url(forResource: nama, withExtension: nil) else { continue }
            let ke = dir.appendingPathComponent(nama)
            let saizAsal = (try? fm.attributesOfItem(atPath: asal.path)[.size] as? Int) ?? -1
            let saizKe = (try? fm.attributesOfItem(atPath: ke.path)[.size] as? Int) ?? -2
            guard saizAsal != saizKe else { continue }
            try? fm.removeItem(at: ke)
            do { try fm.copyItem(at: asal, to: ke) } catch {
                logAzan.error("salin bunyi \(nama, privacy: .public): \(error.localizedDescription, privacy: .public)")
            }
        }
    }
}
