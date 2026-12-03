import Foundation

/// Teks pemberitahuan azan, sama dengan Android `NotifAzan.kt`. Peta Swift (bukan .lproj)
/// kerana pemberitahuan dibina di luar mana-mana view, ikut `Tetapan.bahasa`.
public enum TeksAzan {
    private struct Teks {
        let tajuk: (String) -> String
        let isi: (String) -> String
        let berhenti: String
        let peringatanAkhir: String
    }

    private static let peta: [String: Teks] = [
        "ms": Teks(
            tajuk: { "Waktu \($0)" },
            isi: { "Sudah masuk waktu \($0)." },
            berhenti: "Berhenti",
            peringatanAkhir: "Buka MariSolat untuk meneruskan azan"),
        "en": Teks(
            tajuk: { "\($0) time" },
            isi: { "It is now time for \($0)." },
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

    public static func tajuk(_ w: Waktu, bahasa: String) -> String { teks(bahasa).tajuk(nama(w)) }
    public static func isi(_ w: Waktu, bahasa: String) -> String { teks(bahasa).isi(nama(w)) }
    public static func berhenti(bahasa: String) -> String { teks(bahasa).berhenti }
    public static let tajukPeringatanAkhir = "MariSolat"
    public static func peringatanAkhir(bahasa: String) -> String { teks(bahasa).peringatanAkhir }
}
