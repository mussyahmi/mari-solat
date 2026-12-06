import Foundation

/// Teks pemberitahuan azan, sama dengan Android `NotifAzan.kt`. Peta Swift (bukan .lproj)
/// kerana pemberitahuan dibina di luar mana-mana view, ikut `Tetapan.bahasa`.
public enum TeksAzan {
    private struct Teks {
        let tajuk: (String) -> String
        let isi: (String) -> String
        let isiZon: (String, String) -> String
        let berhenti: String
        let peringatanAkhir: String
    }

    private static let peta: [String: Teks] = [
        "ms": Teks(
            tajuk: { "Waktu \($0)" },
            isi: { "Sudah masuk waktu \($0)." },
            isiZon: { "Sudah masuk waktu \($0) bagi \($1)." },
            berhenti: "Berhenti",
            peringatanAkhir: "Buka MariSolat untuk meneruskan azan"),
        "en": Teks(
            tajuk: { "\($0) time" },
            isi: { "It is now time for \($0)." },
            isiZon: { "It is now time for \($0) in \($1)." },
            berhenti: "Stop",
            peringatanAkhir: "Open MariSolat to keep the azan going"),
    ]

    private static func teks(_ bahasa: String) -> Teks { peta[bahasa] ?? peta["ms"]! }

    /// Nama paparan waktu; sama dalam BM dan BI.
    public static func nama(_ w: Waktu) -> String {
        switch w {
        case .imsak: return "Imsak"
        case .subuh: return "Subuh"
        case .syuruk: return "Syuruk"
        case .dhuha: return "Dhuha"
        case .zohor: return "Zohor"
        case .asar: return "Asar"
        case .maghrib: return "Maghrib"
        case .isyak: return "Isyak"
        }
    }

    /// "5:54 AM" dalam MYT, sama seperti paparan masa dalam aplikasi.
    private static let formatJam: DateFormatter = {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US_POSIX")
        f.timeZone = MYT
        f.dateFormat = "h:mm a"
        return f
    }()

    /// Tajuk, dengan masa waktu jika diberi: "Waktu Zohor · 1:07 PM".
    public static func tajuk(_ w: Waktu, masa: Date? = nil, bahasa: String) -> String {
        let asas = teks(bahasa).tajuk(nama(w))
        guard let masa else { return asas }
        return "\(asas) · \(formatJam.string(from: masa))"
    }

    /// Isi, dengan nama zon jika ada: "Sudah masuk waktu Zohor bagi Sepang."
    public static func isi(_ w: Waktu, zon: String? = nil, bahasa: String) -> String {
        let t = teks(bahasa)
        guard let zon = zon?.trimmingCharacters(in: .whitespaces), !zon.isEmpty else { return t.isi(nama(w)) }
        return t.isiZon(nama(w), zon)
    }
    public static func berhenti(bahasa: String) -> String { teks(bahasa).berhenti }
    public static let tajukPeringatanAkhir = "MariSolat"
    public static func peringatanAkhir(bahasa: String) -> String { teks(bahasa).peringatanAkhir }
}
