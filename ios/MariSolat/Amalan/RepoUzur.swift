import FirebaseFirestore
import Foundation
import Teras

/// Repositori Firestore rekod uzur (haid / nifas): `users/{uid}/uzur/{id}`, format sama dengan web.
/// Peraturan Firestore mewajibkan `dicipta` (Timestamp) pada setiap tulisan, jadi cap masa asal
/// disimpan dari snapshot dan dihantar semula semasa ubah.
final class RepoUzur: @unchecked Sendable {
    private let db: Firestore
    private let kunci = NSLock()
    private var dicipta: [String: Timestamp] = [:]

    init(db: Firestore = Firestore.firestore()) { self.db = db }

    private func koleksi(_ uid: String) -> CollectionReference {
        db.collection("users").document(uid).collection("uzur")
    }

    private static func dariDokumen(_ d: QueryDocumentSnapshot) -> Uzur? {
        let x = d.data(with: .estimate)
        guard let jenis = x["jenis"] as? String, let mula = x["mula"] as? String,
              let tamat = x["tamat"] as? String else { return nil }
        return Uzur(id: d.documentID, jenis: jenis, mula: mula, tamat: tamat)
    }

    func senarai(uid: String) -> AsyncThrowingStream<[Uzur], Error> {
        AsyncThrowingStream { sambung in
            let reg = koleksi(uid).addSnapshotListener { [self] snap, err in
                if let err { sambung.finish(throwing: err); return }
                let docs = snap?.documents ?? []
                var baru: [String: Timestamp] = [:]
                for d in docs { if let t = d.data(with: .estimate)["dicipta"] as? Timestamp { baru[d.documentID] = t } }
                kunci.lock(); dicipta = baru; kunci.unlock()
                sambung.yield(docs.compactMap(Self.dariDokumen).sorted { $0.mula < $1.mula })
            }
            sambung.onTermination = { _ in reg.remove() }
        }
    }

    /// Satu kumpulan tulis: simpan rekod, padam rekod lain yang bertindih. `id` nil = rekod baharu.
    func simpan(uid: String, id: String?, jenis: String, mula: String, tamat: String, senarai: [Uzur]) async throws {
        let lajur = koleksi(uid)
        let ref = id.map { lajur.document($0) } ?? lajur.document()
        let rekod = Uzur(id: ref.documentID, jenis: jenis, mula: mula, tamat: tamat)
        kunci.lock(); let asal = id.flatMap { dicipta[$0] }; kunci.unlock()
        let b = db.batch()
        b.setData([
            "jenis": jenis, "mula": mula, "tamat": tamat,
            "dicipta": (asal as Any?) ?? FieldValue.serverTimestamp(),
        ], forDocument: ref)
        for lain in bertindih(senarai, rekod) { b.deleteDocument(lajur.document(lain)) }
        try await b.commit()
    }

    /// "Tamat awal": uzur berakhir semalam; rekod yang bermula hari ini atau kemudian dipadam.
    func tamatkan(uid: String, _ u: Uzur, hariIni: String, senarai: [Uzur]) async throws {
        guard let baru = tamatAwal(u, hariIni: hariIni) else { try await padam(uid: uid, id: u.id); return }
        if baru.tamat != u.tamat {
            try await simpan(uid: uid, id: u.id, jenis: baru.jenis, mula: baru.mula, tamat: baru.tamat, senarai: senarai)
        }
    }

    func padam(uid: String, id: String) async throws {
        try await koleksi(uid).document(id).delete()
    }
}
