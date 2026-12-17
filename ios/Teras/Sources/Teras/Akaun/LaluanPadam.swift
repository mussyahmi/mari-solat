import Foundation

/// Keadaan padam akaun (cermin `PadamKeadaan` Android).
public enum KeadaanPadam: Equatable, Sendable { case sedia, memadam, siap, akaunKekal, gagal }

/// Pengguna lain log masuk selepas keadaan lama: set semula supaya mesej tidak bocor.
/// Semasa belum log masuk (uid nil), keadaan kekal supaya mesej "siap" masih kelihatan.
public func keadaanUntuk(_ k: KeadaanPadam, uidPadam: String?, uidSemasa: String?) -> KeadaanPadam {
    if let uidSemasa, uidSemasa != uidPadam { return .sedia }
    return k
}

/// `yyyy-MM` bulan ini dan [bilangan] bulan sebelumnya dalam MYT (seperti `monthKey()` web).
public func kunciBulan(_ kini: Date, bilangan: Int = 24) -> [String] {
    let k = kalendarMYT
    // Bulan depan juga (-1): peranti lain mungkin dalam zon yang sudah masuk bulan baharu.
    return (-1...bilangan).map { i in
        let d = k.date(byAdding: .month, value: -i, to: kini)!
        let c = k.dateComponents([.year, .month], from: d)
        return String(format: "%04d-%02d", c.year!, c.month!)
    }
}

/// Laluan dokumen yang dipadam, mengikut urutan: tahun, amalan, uzur, qada, moderation,
/// `lain` (alias/peserta/token), kemudian users/{uid}.
public func laluanPadam(uid: String, amalanIds: [String], tahunPerAmalan: [String: [String]],
                        uzurIds: [String], lain: [String]) -> [String] {
    let u = "users/\(uid)"
    var l: [String] = []
    for id in amalanIds { for t in tahunPerAmalan[id] ?? [] { l.append("\(u)/amalan/\(id)/tahun/\(t)") } }
    for id in amalanIds { l.append("\(u)/amalan/\(id)") }
    for id in uzurIds { l.append("\(u)/uzur/\(id)") }
    l.append("\(u)/qada/counts")
    l.append("\(u)/moderation/daily")
    l.append(contentsOf: lain)
    l.append(u)
    return l
}
