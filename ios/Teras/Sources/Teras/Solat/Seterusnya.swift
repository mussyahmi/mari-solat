import Foundation

public struct Seterusnya: Equatable, Sendable {
    public let waktu: Waktu
    public let masa: Date
    public let esok: Bool
}

/// Waktu yang dikira detik, sama dengan `urutan` di web dan Android (tiada Imsak dan Dhuha).
public let urutanSeterusnya: [Waktu] = [.subuh, .syuruk, .zohor, .asar, .maghrib, .isyak]

/// Waktu pertama selepas `kini`, atau Subuh esok; nil jika esok tiada dalam simpanan.
public func seterusnya(hariIni: WaktuHari, esok: WaktuHari?, kini: Date) -> Seterusnya? {
    for w in urutanSeterusnya {
        let m = hariIni.pada(w)
        if m > kini { return Seterusnya(waktu: w, masa: m, esok: false) }
    }
    return esok.map { Seterusnya(waktu: .subuh, masa: $0.pada(.subuh), esok: true) }
}

/// Baki untuk kad: "1j 4m 22s", "4m 02s", "5s"; di bawah sesaat `sekejap`.
/// Format sama dengan `formatBakiRingkas` Android dan `jamMinitSaat` web.
public func formatBaki(_ saat: Int, jam: String, minit: String, sekejap: String) -> String {
    if saat < 1 { return sekejap }
    let j = saat / 3600, m = (saat % 3600) / 60, s = saat % 60
    var o = ""
    if j > 0 { o += "\(j)\(jam) " }
    if j > 0 || m > 0 { o += "\(m)\(minit) " }
    o += (j > 0 || m > 0) ? String(format: "%02d", s) : "\(s)"
    return o + "s"
}
