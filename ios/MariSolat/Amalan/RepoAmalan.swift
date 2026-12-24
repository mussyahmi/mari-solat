import FirebaseFirestore
import Foundation
import Teras

/// Repositori Firestore Jejak Ibadah: format sama dengan web dan Android.
final class RepoAmalan: @unchecked Sendable {
    private let db: Firestore

    init(db: Firestore = Firestore.firestore()) { self.db = db }

    private func koleksi(_ uid: String) -> CollectionReference {
        db.collection("users").document(uid).collection("amalan")
    }

    func amalan(uid: String) -> AsyncThrowingStream<[Amalan], Error> {
        AsyncThrowingStream { sambung in
            let reg = koleksi(uid).addSnapshotListener { snap, err in
                if let err { sambung.finish(throwing: err); return }
                sambung.yield(snap?.documents.compactMap { Amalan.dariDokumen(id: $0.documentID, $0.data()) } ?? [])
            }
            sambung.onTermination = { _ in reg.remove() }
        }
    }

    /// Dokumen satu tahun: peta tarikh ke log.
    func log(uid: String, id: String, tahun: Int) -> AsyncThrowingStream<[String: LogHari], Error> {
        AsyncThrowingStream { sambung in
            let reg = koleksi(uid).document(id).collection("tahun").document(String(tahun))
                .addSnapshotListener { snap, err in
                    if let err { sambung.finish(throwing: err); return }
                    var hasil: [String: LogHari] = [:]
                    for (k, v) in snap?.data() ?? [:] {
                        if let m = v as? [String: Any] { hasil[k] = LogHari.dariPeta(m) }
                    }
                    sambung.yield(hasil)
                }
            sambung.onTermination = { _ in reg.remove() }
        }
    }

    /// `tahun/{yyyy}` dengan `merge`, hanya hari itu ditulis.
    func tulis(uid: String, id: String, tarikh: String, log: LogHari) async throws {
        try await koleksi(uid).document(id).collection("tahun").document(String(tarikh.prefix(4)))
            .setData([tarikh: log.kePeta()], merge: true)
    }

    /// Nyahtanda satu waktu sahaja (arrayRemove), supaya tanda lain dari peranti lain tidak ditimpa.
    func buangSolat(uid: String, id: String, tarikh: String, slot: String) async throws {
        try await koleksi(uid).document(id).collection("tahun").document(String(tarikh.prefix(4)))
            .setData([tarikh: ["solat": FieldValue.arrayRemove([slot])]], merge: true)
    }

    func kemasPenanda(uid: String, id: String, surah: Int, ayat: Int) async throws {
        try await koleksi(uid).document(id).updateData(["penanda": ["surah": surah, "ayat": ayat]])
    }

    /// Tulis senarai zikir sahaja (`updateDoc({ item })` web).
    func kemasItem(uid: String, id: String, item: [ItemZikir]) async throws {
        try await koleksi(uid).document(id).updateData(["item": item.map { ["id": $0.id, "nama": $0.nama] }])
    }

    /// Id baharu (Firestore) untuk amalan yang belum disimpan.
    func idBaharu(uid: String) -> String { koleksi(uid).document().documentID }

    /// Cipta atau ganti dokumen amalan penuh (`setDoc` web, tanpa merge).
    func simpan(uid: String, amalan a: Amalan) async throws {
        try await koleksi(uid).document(a.id).setData(a.kePeta())
    }

    /// Padam semua dokumen `tahun` dahulu, kemudian amalan itu (susunan web).
    func padam(uid: String, id: String) async throws {
        let rujuk = koleksi(uid).document(id)
        let tahun = try await rujuk.collection("tahun").getDocuments()
        for d in tahun.documents { try await d.reference.delete() }
        try await rujuk.delete()
    }

    /// Kemas kini `susunan` (dan `warna` amalan lama yang belum menyimpannya) dalam satu batch.
    func tukarSusunan(uid: String, susunan: [String: Int], warna: [String: Int] = [:]) async throws {
        let b = db.batch()
        for (id, n) in susunan {
            var medan: [String: Any] = ["susunan": n]
            if let w = warna[id] { medan["warna"] = w }
            b.updateData(medan, forDocument: koleksi(uid).document(id))
        }
        try await b.commit()
    }

    /// Sekali setiap uid setiap proses; dilepaskan jika gagal.
    /// Dibaca terus dari pelayan: cache kosong semasa luar talian akan menambah lalai berganda
    /// apabila talian pulih. Luar talian = ralat, kunci dilepaskan dan pemanggil cuba lagi kemudian.
    func pastikanLalai(uid: String, bahasa: String? = nil) async throws {
        let (tugas, saya) = Self.daftar(uid) { [self] in
            let sedia = try await koleksi(uid).getDocuments(source: .server).documents
                .compactMap { Amalan.dariDokumen(id: $0.documentID, $0.data()) }
            let bhs = bahasa ?? StorTetapan(defaults: UserDefaults(suiteName: "group.my.marisolat") ?? .standard).baca().bahasa
            let perlu = lalaiYangPerlu(sedia, hariIni: tarikhMyt(), bahasa: bhs)
            if !perlu.isEmpty {
                let b = db.batch()
                for a in perlu { b.setData(a.kePeta(), forDocument: koleksi(uid).document()) }
                try await b.commit()
            }
        }
        do { try await tugas.value } catch {
            if saya { Self.lepas(uid) }
            throw error
        }
    }

    private static let kunci = NSLock()
    nonisolated(unsafe) private static var sedang: [String: Task<Void, Error>] = [:]

    private static func daftar(_ uid: String, _ kerja: @escaping @Sendable () async throws -> Void) -> (Task<Void, Error>, Bool) {
        kunci.lock(); defer { kunci.unlock() }
        if let ada = sedang[uid] { return (ada, false) }
        let t = Task { try await kerja() }
        sedang[uid] = t
        return (t, true)
    }

    private static func lepas(_ uid: String) {
        kunci.lock(); defer { kunci.unlock() }
        sedang[uid] = nil
    }
}
