import FirebaseAuth
import FirebaseFirestore
import Teras

private func padamLaluan(_ db: Firestore, _ laluan: [String]) async throws {
    var i = 0
    while i < laluan.count {
        let blok = laluan[i..<min(i + 500, laluan.count)]
        let b = db.batch()
        for p in blok { b.deleteDocument(db.document(p)) }
        try await b.commit()
        i += 500
    }
}

private func idDokumen(_ q: Query, _ awalan: String) async throws -> [String] {
    try await q.getDocuments().documents.map { "\(awalan)/\($0.documentID)" }
}

private func jalankanPadam(_ db: Firestore, _ user: User) async throws {
    let uid = user.uid
    let amalan = try await db.collection("users/\(uid)/amalan").getDocuments().documents.map(\.documentID)
    var tahun: [String: [String]] = [:]
    for id in amalan {
        tahun[id] = try await db.collection("users/\(uid)/amalan/\(id)/tahun").getDocuments().documents.map(\.documentID)
    }
    let uzur = try await db.collection("users/\(uid)/uzur").getDocuments().documents.map(\.documentID)
    var lain: [String] = []
    lain += try await idDokumen(db.collection("aliases").whereField("uid", isEqualTo: uid), "aliases")
    for k in kunciBulan(Date(), bilangan: 24) { lain.append("challenge/\(k)/participants/\(uid)") }
    lain += try await idDokumen(db.collection("fcm_tokens").whereField("uid", isEqualTo: uid), "fcm_tokens")
    let laluan = laluanPadam(uid: uid, amalanIds: amalan, tahunPerAmalan: tahun, uzurIds: uzur, lain: lain)
    // users/{uid} terakhir dan berasingan supaya kegagalan awal tidak meninggalkan akaun separuh dipadam.
    try await padamLaluan(db, Array(laluan.dropLast()))
    try await padamLaluan(db, Array(laluan.suffix(1)))
    try await user.delete()
}

/// Padam semua data pengguna kemudian akaun Firebase. Jika log masuk terlalu lama,
/// `sahkanSemula` diminta (Google) dan penghapusan akaun diulang sekali.
func padamAkaun(db: Firestore, user: User, sahkanSemula: () async throws -> AuthCredential) async throws {
    do {
        try await jalankanPadam(db, user)
    } catch let e as NSError where e.domain == AuthErrorDomain && e.code == AuthErrorCode.requiresRecentLogin.rawValue {
        try await user.reauthenticate(with: try await sahkanSemula())
        try await user.delete()
    }
}
