import Foundation

/// Lima kategori dalam setiap waktu fardu, seperti KATEGORI dalam lib/kategori.ts. Nama sama dalam BM dan EN.
public enum Kategori: String, CaseIterable, Sendable {
    case fadhilat = "Fadhilat", ikhtiar = "Ikhtiar", jawaz = "Jawaz", karahah = "Karahah", tahrim = "Tahrim"
    public var nama: String { rawValue }
}

public struct Julat: Equatable, Sendable {
    public let dari: Date
    public let ke: Date
}

/// Sempadan tetap: 15 | 15 | baki | 20 | 5 minit (`julatKategori`).
public func julatKategori(mula: Date, tamat: Date) -> [(Kategori, Julat)] {
    let f: TimeInterval = 15 * 60, k: TimeInterval = 20 * 60, t: TimeInterval = 5 * 60
    return [
        (.fadhilat, Julat(dari: mula, ke: mula + f)),
        (.ikhtiar, Julat(dari: mula + f, ke: mula + f + f)),
        (.jawaz, Julat(dari: mula + f + f, ke: tamat - k)),
        (.karahah, Julat(dari: tamat - k, ke: tamat - t)),
        (.tahrim, Julat(dari: tamat - t, ke: tamat)),
    ]
}

/// Satu julat waktu fardu: nama waktu serta mula dan tamatnya.
public struct JulatSolat: Equatable, Sendable {
    public let waktu: Waktu
    public let dari: Date
    public let ke: Date
}

/// Setiap julat waktu fardu di sekitar `kini`, mengikut urutan (`senaraiJulat` web). Isyak muncul dua kali
/// (berakhir pada Subuh hari ini, dan bermula malam ini) jadi hari jiran digunakan; jika tiada, waktu
/// hari ini dianjak sehari.
public func senaraiJulat(_ hari: WaktuHari, semalam: WaktuHari?, esok: WaktuHari?) -> [JulatSolat] {
    let sehari: TimeInterval = 86_400
    let isyakSemalam = semalam?.pada(.isyak) ?? hari.pada(.isyak) - sehari
    let subuhEsok = esok?.pada(.subuh) ?? hari.pada(.subuh) + sehari
    return [
        JulatSolat(waktu: .isyak, dari: isyakSemalam, ke: hari.pada(.subuh)),
        JulatSolat(waktu: .subuh, dari: hari.pada(.subuh), ke: hari.pada(.syuruk)),
        JulatSolat(waktu: .zohor, dari: hari.pada(.zohor), ke: hari.pada(.asar)),
        JulatSolat(waktu: .asar, dari: hari.pada(.asar), ke: hari.pada(.maghrib)),
        JulatSolat(waktu: .maghrib, dari: hari.pada(.maghrib), ke: hari.pada(.isyak)),
        JulatSolat(waktu: .isyak, dari: hari.pada(.isyak), ke: subuhEsok),
    ]
}

/// Julat waktu fardu yang merangkumi `kini`, atau nil di luar waktu fardu (Syuruk hingga Zohor).
public func julatSemasa(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> JulatSolat? {
    senaraiJulat(hari, semalam: semalam, esok: esok).first { kini >= $0.dari && kini < $0.ke }
}

/// Julat fardu pertama yang bermula selepas `kini`, atau nil jika tiada lagi dalam senarai.
public func julatSeterusnya(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> (waktu: Waktu, mula: Date)? {
    senaraiJulat(hari, semalam: semalam, esok: esok).first { $0.dari > kini }.map { ($0.waktu, $0.dari) }
}

/// Kategori semasa dan bila ia bertukar, atau nil di luar waktu fardu.
public func kategoriSemasa(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> (kategori: Kategori, tamat: Date)? {
    guard let j = julatSemasa(hari, kini: kini, semalam: semalam, esok: esok) else { return nil }
    return julatKategori(mula: j.dari, tamat: j.ke).first { kini >= $0.1.dari && kini < $0.1.ke }.map { ($0.0, $0.1.ke) }
}

/// Malam yang berkait dengan `kini`: Maghrib hingga Subuh, dan permulaan sepertiga terakhirnya.
public struct Malam: Equatable, Sendable {
    public let maghrib: Date
    public let subuh: Date
    public let dari: Date
}

/// Sebelum Subuh hari ini, malam yang berjalan bermula pada Maghrib semalam; selain itu Maghrib hari ini
/// hingga Subuh esok. Hari jiran tiada: waktu hari ini dianjak sehari (seperti `sepertigaMalam` web).
public func sepertigaMalam(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> Malam {
    let sehari: TimeInterval = 86_400
    let subuhIni = hari.pada(.subuh)
    let selepasTengahMalam = kini < subuhIni
    let maghrib = selepasTengahMalam ? (semalam?.pada(.maghrib) ?? hari.pada(.maghrib) - sehari) : hari.pada(.maghrib)
    let subuh = selepasTengahMalam ? subuhIni : (esok?.pada(.subuh) ?? subuhIni + sehari)
    return Malam(maghrib: maghrib, subuh: subuh, dari: subuh - subuh.timeIntervalSince(maghrib) / 3)
}
