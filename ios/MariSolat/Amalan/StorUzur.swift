import Foundation
import Observation
import Teras

/// Rekod uzur pengguna semasa, dikongsi Jejak Ibadah dan Hari ini. Dikosongkan serta-merta apabila
/// log keluar atau bertukar akaun, supaya tiada keadaan kelabu untuk pelawat yang belum log masuk.
@MainActor @Observable
final class StorUzur {
    private(set) var senarai: [Uzur] = []
    /// Dipakai butang untuk menyekat ketikan berganda semasa tulisan berjalan.
    private(set) var sibuk = false

    @ObservationIgnored private let repo = RepoUzur()
    @ObservationIgnored private var uid: String?
    @ObservationIgnored private var tugas: Task<Void, Never>?

    func penggunaBerubah(_ baru: String?) {
        guard baru != uid else { return }
        tugas?.cancel()
        uid = baru
        senarai = []
        guard let baru else { return }
        let repo = repo
        tugas = Task { [weak self] in
            do {
                for try await s in repo.senarai(uid: baru) {
                    guard let self, self.uid == baru else { return }
                    self.senarai = s
                }
            } catch {
                print("StorUzur: pantau gagal: \(error)")
                if self?.uid == baru { self?.senarai = [] }
            }
        }
    }

    /// Jalankan tulisan; true jika berjaya. Panggilan semasa `sibuk` diabaikan.
    private func jalan(_ kerja: @escaping @Sendable (String) async throws -> Void) async -> Bool {
        guard let uid, !sibuk else { return false }
        sibuk = true
        defer { sibuk = false }
        do { try await kerja(uid); return true } catch {
            print("StorUzur: tulis gagal: \(error)")
            return false
        }
    }

    func simpan(id: String?, jenis: String, mula: String, tamat: String) async -> Bool {
        let repo = repo, s = senarai
        return await jalan { try await repo.simpan(uid: $0, id: id, jenis: jenis, mula: mula, tamat: tamat, senarai: s) }
    }

    func tamatkan(_ u: Uzur, hariIni: String) async -> Bool {
        let repo = repo, s = senarai
        return await jalan { try await repo.tamatkan(uid: $0, u, hariIni: hariIni, senarai: s) }
    }

    func padam(id: String) async -> Bool {
        let repo = repo
        return await jalan { try await repo.padam(uid: $0, id: id) }
    }
}
