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

/// Julat waktu fardu yang merangkumi `kini`. Isyak melintasi tengah malam, jadi hari jiran
/// digunakan; jika tiada, waktu hari ini dianjak sehari.
public func julatSemasa(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> Julat? {
    let sehari: TimeInterval = 86_400
    let isyakSemalam = semalam?.pada(.isyak) ?? hari.pada(.isyak) - sehari
    let subuhEsok = esok?.pada(.subuh) ?? hari.pada(.subuh) + sehari
    return [
        Julat(dari: isyakSemalam, ke: hari.pada(.subuh)),
        Julat(dari: hari.pada(.subuh), ke: hari.pada(.syuruk)),
        Julat(dari: hari.pada(.zohor), ke: hari.pada(.asar)),
        Julat(dari: hari.pada(.asar), ke: hari.pada(.maghrib)),
        Julat(dari: hari.pada(.maghrib), ke: hari.pada(.isyak)),
        Julat(dari: hari.pada(.isyak), ke: subuhEsok),
    ].first { kini >= $0.dari && kini < $0.ke }
}

/// Kategori semasa dan bila ia bertukar, atau nil di luar waktu fardu.
public func kategoriSemasa(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> (kategori: Kategori, tamat: Date)? {
    guard let j = julatSemasa(hari, kini: kini, semalam: semalam, esok: esok) else { return nil }
    return julatKategori(mula: j.dari, tamat: j.ke).first { kini >= $0.1.dari && kini < $0.1.ke }.map { ($0.0, $0.1.ke) }
}

/// Satu pertiga malam yang akan datang atau sedang berjalan: dari Maghrib hingga Subuh
/// berikutnya; selepas tengah malam, malam yang bermula semalam.
public func sepertigaMalam(_ hari: WaktuHari, kini: Date, esok: WaktuHari?) -> Julat? {
    let subuhIni = hari.pada(.subuh)
    let selepasTengahMalam = kini < subuhIni
    let tamat: Date
    if selepasTengahMalam { tamat = subuhIni } else { guard let e = esok else { return nil }; tamat = e.pada(.subuh) }
    let mula = selepasTengahMalam ? hari.pada(.maghrib) - 86_400 : hari.pada(.maghrib)
    let jumlah = tamat.timeIntervalSince(mula)
    if jumlah <= 0 { return nil }
    return Julat(dari: tamat - jumlah / 3, ke: tamat)
}
