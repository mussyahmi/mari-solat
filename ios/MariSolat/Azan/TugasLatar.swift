import BackgroundTasks
import Foundation

/// Segar semula waktu dan jadual azan di latar kira-kira setiap 6 jam, supaya tetingkap 12 hari
/// terus bergerak walaupun aplikasi tidak dibuka.
enum TugasLatar {
    static let id = "app.marisolat.segarkan"

    /// Mesti dipanggil sebelum pelancaran aplikasi selesai.
    static func daftar(_ bekas: Bekas) {
        BGTaskScheduler.shared.register(forTaskWithIdentifier: id, using: nil) { tugas in
            jadual()
            let kerja = Task {
                await bekas.segarkan()
                await bekas.penjadual.jadualSemula()
                tugas.setTaskCompleted(success: !Task.isCancelled)
            }
            tugas.expirationHandler = { kerja.cancel() }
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
