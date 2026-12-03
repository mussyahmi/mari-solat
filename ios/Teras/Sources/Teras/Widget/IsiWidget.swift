import Foundation

/// Satu waktu fardu dalam senarai widget.
public struct WaktuMasa: Equatable, Sendable {
    public let waktu: Waktu
    public let masa: Date

    public init(waktu: Waktu, masa: Date) { self.waktu = waktu; self.masa = masa }
}

/// Apa yang dilukis widget: waktu seterusnya, masanya, dan lima waktu fardu hari yang berkaitan.
public struct IsiWidget: Equatable, Sendable {
    public let waktu: Waktu
    public let masa: Date
    public let senarai: [WaktuMasa]

    public init(waktu: Waktu, masa: Date, senarai: [WaktuMasa]) {
        self.waktu = waktu; self.masa = masa; self.senarai = senarai
    }

    /// Waktu fardu pertama pada atau selepas waktu seterusnya (Syuruk menyorot Zohor), seperti grid Hari ini.
    public var disorot: Waktu {
        (senarai.first { $0.masa >= masa } ?? senarai.first)?.waktu ?? waktu
    }
}

/// Waktu seterusnya dan lima waktu fardu harinya. Selepas Isyak senarai itu ialah hari ESOK,
/// supaya Subuh yang disorot ialah Subuh esok (pepijat Android). Nil jika esok tiada dalam simpanan.
public func isiWidget(hariIni: WaktuHari, esok: WaktuHari?, kini: Date) -> IsiWidget? {
    guard let s = seterusnya(hariIni: hariIni, esok: esok, kini: kini) else { return nil }
    let hari = s.esok ? (esok ?? hariIni) : hariIni
    return IsiWidget(waktu: s.waktu, masa: s.masa, senarai: Waktu.fardu.map { WaktuMasa(waktu: $0, masa: hari.pada($0)) })
}

/// Isi widget pada `kini`, memilih hari MYT dan hari esoknya daripada `hari` (cth. hasil `julat`).
public func isiPada(_ kini: Date, hari: [WaktuHari]) -> IsiWidget? {
    let t = tarikhMyt(kini)
    guard let i = hari.firstIndex(where: { $0.tarikh == t }) else { return nil }
    return isiWidget(hariIni: hari[i], esok: i + 1 < hari.count ? hari[i + 1] : nil, kini: kini)
}

/// Masa entri timeline: `kini`, kemudian setiap sempadan selepasnya dalam `hari` (biasanya dua hari).
/// Sempadan = setiap waktu dalam `urutanSeterusnya` (fardu dan Syuruk), kerana di situlah waktu
/// seterusnya berubah; Isyak juga menukar senarai ke hari esok. Tengah malam tidak mengubah isi.
public func entriTimeline(hari: [WaktuHari], kini: Date) -> [Date] {
    let sempadan = hari.flatMap { h in urutanSeterusnya.map { h.pada($0) } }.filter { $0 > kini }.sorted()
    return [kini] + sempadan
}

/// Warna widget bagi aksen dan mod, sama dengan `warnaWidget` Android: kad, teks, teks redup dan palet.
public struct WarnaWidget: Equatable, Sendable {
    public let kad: RGB
    public let teks: RGB
    public let redup: RGB
    public let w: [RGB]
    public let lembut: [RGB]
}

public func warnaWidget(aksen: String, gelap: Bool) -> WarnaWidget {
    let h = ronaAksen(aksen)
    return gelap
        ? WarnaWidget(kad: oklch(0.215, 0.026, h), teks: oklch(0.965, 0.010, h), redup: oklch(0.74, 0.025, h),
                      w: PaletRGB.wGelap, lembut: PaletRGB.lembutGelap)
        : WarnaWidget(kad: oklch(1.0, 0.0, 0.0), teks: oklch(0.205, 0.030, h), redup: oklch(0.50, 0.030, h),
                      w: PaletRGB.wCerah, lembut: PaletRGB.lembutCerah)
}

/// Teks widget. Peta Swift (bukan .lproj) kerana sambungan widget tidak berkongsi `T.teks`
/// aplikasi dan mesti ikut `Tetapan.bahasa`, bukan bahasa telefon (sama corak dengan TeksAzan).
public enum TeksWidget {
    private static let peta: [String: [String: String]] = [
        "ms": [
            "dalam": "dalam",
            "pilihZon": "Buka MariSolat untuk memilih zon",
            "kemasKini": "Buka MariSolat untuk mengemas kini waktu",
            "penerangan": "Waktu solat seterusnya dan baki masa",
        ],
        "en": [
            "dalam": "in",
            "pilihZon": "Open MariSolat to choose a zone",
            "kemasKini": "Open MariSolat to update the times",
            "penerangan": "Next prayer time and time remaining",
        ],
    ]

    private static func t(_ k: String, _ b: String) -> String { (peta[b] ?? peta["ms"]!)[k]! }

    /// Sebelum pemasa detik: "dalam 1:05:22" / "in 1:05:22".
    public static func dalam(bahasa: String) -> String { t("dalam", bahasa) }
    public static func pilihZon(bahasa: String) -> String { t("pilihZon", bahasa) }
    /// Ada zon tetapi tiada waktu di cakera (cache lapuk atau belum dimuat).
    public static func kemasKini(bahasa: String) -> String { t("kemasKini", bahasa) }
    public static func penerangan(bahasa: String) -> String { t("penerangan", bahasa) }
}
