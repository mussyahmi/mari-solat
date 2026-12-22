import Foundation

/// Nama rasmi zon (daripada /zones `daerah`), dimuat sekali daripada `zon.json` dalam bundle
/// (sumber sama dengan lib/namaZon.ts web). Tiada fail = jadual kosong, nama simpanan kekal.
public enum NamaZon {
    public static let jadual: [String: String] = {
        guard let url = Bundle.main.url(forResource: "zon", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let j = try? JSONDecoder().decode([String: String].self, from: data) else { return [:] }
        return j
    }()
}

/// Nama rasmi bagi kod zon; jika kod tiada dalam senarai, `ganti` (cth nama daerah API).
public func namaZonRasmi(_ kod: String?, ganti: String?, jadual: [String: String] = NamaZon.jadual) -> String? {
    if let kod, let n = jadual[kod], !n.isEmpty { return n }
    return ganti
}

/// Migrasi senyap: nama simpanan yang berbeza daripada nama rasmi bagi kod simpanan diganti.
/// Kod tidak dikenali (atau tiada kod) mengekalkan nama simpanan.
public func migrasiNamaZon(_ t: Tetapan, jadual: [String: String] = NamaZon.jadual) -> Tetapan {
    guard let kod = t.zon, let n = jadual[kod], !n.isEmpty, t.namaZon != n else { return t }
    var h = t
    h.namaZon = n
    return h
}
