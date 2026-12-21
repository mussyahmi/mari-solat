import Foundation

/// Teks jadual satu amalan, seperti `teksJadual` web. Kata setiap bahasa dihantar masuk
/// (aplikasi mengambilnya daripada Localizable.strings); hari disusun Isnin hingga Ahad.
public func teksJadual(
    _ j: Jadual?,
    setiapHari: String,
    namaHari: (Int) -> String,
    hijri: (String) -> String,
    syawal: (Int) -> String
) -> String {
    switch j {
    case .none, .some(.harian): return setiapHari
    case .some(.hari(let h)):
        return h.sorted { ($0 + 6) % 7 < ($1 + 6) % 7 }.map(namaHari).joined(separator: ", ")
    case .some(.hijriTarikh(let t)):
        return hijri(t.sorted().map(String.init).joined(separator: ", "))
    case .some(.syawal): return syawal(SASARAN_SYAWAL)
    }
}
