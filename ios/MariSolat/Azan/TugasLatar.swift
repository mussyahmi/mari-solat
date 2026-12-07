import BackgroundTasks
import Foundation

/// Segar semula waktu dan jadual azan di latar kira-kira setiap 6 jam, supaya tetingkap 12 hari
/// terus bergerak walaupun aplikasi tidak dibuka. Ia juga jaring keselamatan bagi zon yang ditukar
/// oleh widget: `jadualSemula` sentiasa membaca zon semasa dari Kumpulan Aplikasi, jadi jika widget
/// gagal menjadual sendiri, azan tetap mengikut zon baharu pada larian seterusnya.
enum TugasLatar {
    static let id = "my.marisolat.segarkan"

    /// Mesti dipanggil sebelum pelancaran aplikasi selesai.
    static func daftar(_ bekas: Bekas) {
        BGTaskScheduler.shared.register(forTaskWithIdentifier: id, using: nil) { tugas in
            jadual()
            let selesai = SekaliSahaja { tugas.setTaskCompleted(success: $0) }
            // Pembatalan tidak sampai ke kerja dalam Giliran, jadi tamatkan tugas terus di sini.
            // Jadual separuh siap tetap selamat: penjadual menambah dahulu, membuang kemudian.
            tugas.expirationHandler = { selesai(false) }
            Task {
                await bekas.segarkan()
                await bekas.penjadual.jadualSemula()
                selesai(true)
            }
        }
    }

    static func jadual() {
        let r = BGAppRefreshTaskRequest(identifier: id)
        r.earliestBeginDate = Date(timeIntervalSinceNow: 6 * 60 * 60)
        do { try BGTaskScheduler.shared.submit(r) } catch {
            logAzan.error("tugas latar: \(error.localizedDescription, privacy: .public)")
        }
    }
}

/// Panggil `kerja` sekali sahaja, walaupun dipanggil dari dua benang.
private final class SekaliSahaja: @unchecked Sendable {
    private let kunci = NSLock()
    private var sudah = false
    private let kerja: (Bool) -> Void

    init(_ kerja: @escaping (Bool) -> Void) { self.kerja = kerja }

    func callAsFunction(_ berjaya: Bool) {
        kunci.lock()
        let pertama = !sudah
        sudah = true
        kunci.unlock()
        if pertama { kerja(berjaya) }
    }
}
