import FirebaseFirestore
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

    /// `users/{uid}.sembunyiUzur`; sebelum dimuat dianggap dipaparkan (false).
    private(set) var sembunyi = false

    @ObservationIgnored private var daftarSembunyi: ListenerRegistration?
    @ObservationIgnored private let repo = RepoUzur()
    @ObservationIgnored private var uid: String?
    @ObservationIgnored private var tugas: Task<Void, Never>?

    func penggunaBerubah(_ baru: String?) {
        guard baru != uid else { return }
        tugas?.cancel()
        daftarSembunyi?.remove()
        daftarSembunyi = nil
        uid = baru
        senarai = []
        sembunyi = false
        guard let baru else { return }
        daftarSembunyi = Firestore.firestore().document("users/\(baru)").addSnapshotListener { [weak self] snap, _ in
            let nilai = snap?.data()?["sembunyiUzur"] as? Bool ?? false
            Task { @MainActor in
                guard let self, self.uid == baru else { return }
                self.sembunyi = nilai
            }
        }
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
    /// [selaras]: selepas berjaya, selaraskan qada automatik (hari haid / nifas tidak dikira; rekod yang
    /// meliputi hari yang sudah ditambah mengeluarkannya). Kegagalan penyelarasan tidak menggagalkan tulisan.
    private func jalan(selaras: Bool = false, _ kerja: @escaping @Sendable (String) async throws -> Void) async -> Bool {
        guard let uid, !sibuk else { return false }
        sibuk = true
        do { try await kerja(uid) } catch {
            sibuk = false
            print("StorUzur: tulis gagal: \(error)")
            return false
        }
        // Butang dibuka sebaik tulisan selesai; penyelarasan qada tidak perlu menunggu pengguna.
        sibuk = false
        if selaras {
            do { _ = try await QadaAutoIO.selaraskan(uid: uid) } catch { print("StorUzur: qada automatik gagal: \(error)") }
        }
        return true
    }

    /// Sembunyi atau papar semula butang Haid / Nifas pada akaun (semua peranti).
    func setSembunyi(_ nilai: Bool) async -> Bool {
        await jalan { uid in
            try await Firestore.firestore().document("users/\(uid)").setData(["sembunyiUzur": nilai], merge: true)
        }
    }

    func simpan(id: String?, jenis: String, mula: String, tamat: String) async -> Bool {
        let repo = repo, s = senarai
        return await jalan(selaras: true) { try await repo.simpan(uid: $0, id: id, jenis: jenis, mula: mula, tamat: tamat, senarai: s) }
    }

    func tamatkan(_ u: Uzur, hariIni: String) async -> Bool {
        let repo = repo, s = senarai
        return await jalan(selaras: true) { try await repo.tamatkan(uid: $0, u, hariIni: hariIni, senarai: s) }
    }

    func padam(id: String) async -> Bool {
        let repo = repo
        return await jalan(selaras: true) { try await repo.padam(uid: $0, id: id) }
    }
}
