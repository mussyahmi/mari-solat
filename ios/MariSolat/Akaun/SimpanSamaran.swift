import FirebaseFirestore
import Teras

enum HasilSamaran { case berjaya, diambil }

/// Baca `users/{uid}.alias`; nil jika tiada atau gagal baca.
func bacaSamaran(db: Firestore, uid: String) async -> String? {
    let a = try? await db.document("users/\(uid)").getDocument().data()?["alias"] as? String
    return (a?.isEmpty ?? true) ? nil : a
}

/// Calon yang `aliases/{calon}` belum wujud (sehingga 15 percubaan).
func calonSamaranBebas(db: Firestore) async -> String {
    await calonBebas { c in
        guard let d = try? await db.document("aliases/\(c)").getDocument() else { return true }
        return !d.exists
    }
}

/// Simpan samaran baharu dalam satu batch (sama dengan `saveAlias` web): alias, users,
/// peserta cabaran bulan ini jika ada, dan semua mesej sembang milik uid.
func simpanSamaran(db: Firestore, uid: String, baru: String, lama: String?) async throws -> HasilSamaran {
    let rujukBaru = db.document("aliases/\(baru)")
    let ada = try await rujukBaru.getDocument()
    if ada.exists, (ada.data()?["uid"] as? String) != uid { return .diambil }

    let b = db.batch()
    if let lama, lama != baru {
        let rujukLama = db.document("aliases/\(lama)")
        if try await rujukLama.getDocument().exists { b.deleteDocument(rujukLama) }
    }
    b.setData(["uid": uid], forDocument: rujukBaru)
    b.setData(["alias": baru], forDocument: db.document("users/\(uid)"), merge: true)
    for bulan in kunciBulanCabaran(Date()) {
        let peserta = db.document("challenge/\(bulan)/participants/\(uid)")
        if try await peserta.getDocument().exists { b.updateData(["alias": baru], forDocument: peserta) }
    }
    let sembang = try await db.collection("chat").whereField("uid", isEqualTo: uid).getDocuments()
    for d in sembang.documents { b.updateData(["alias": baru], forDocument: d.reference) }
    try await b.commit()
    return .berjaya
}
