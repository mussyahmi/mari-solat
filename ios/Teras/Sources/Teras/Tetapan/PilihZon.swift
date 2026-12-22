import Foundation

/// Zon yang dikesan menggantikan zon semasa, kecuali pengguna memilih sendiri.
public func putuskanZon(_ t: Tetapan, dikesan: Zon?, jadual: [String: String] = NamaZon.jadual) -> Tetapan {
    guard let z = dikesan, !t.zonManual, t.zon != z.jakimCode else { return t }
    var h = t
    h.zon = z.jakimCode; h.namaZon = namaZonRasmi(z.jakimCode, ganti: z.daerah, jadual: jadual); h.zonManual = false
    return h
}

public func pilihManual(_ t: inout Tetapan, _ z: Zon) {
    t.zon = z.jakimCode; t.namaZon = z.daerah; t.zonManual = true
}

/// "Kesan semula": zon dikesan menggantikan zon semasa DAN bendera manual dibuang, tetapi hanya
/// jika pengesanan berjaya. Gagal (nil) = tiada perubahan dan mengembalikan false.
@discardableResult
public func kesanSemula(_ t: inout Tetapan, dikesan: Zon?, jadual: [String: String] = NamaZon.jadual) -> Bool {
    guard let z = dikesan else { return false }
    t.zon = z.jakimCode; t.namaZon = namaZonRasmi(z.jakimCode, ganti: z.daerah, jadual: jadual); t.zonManual = false
    return true
}
