import Foundation

/// Uzur syar'i (haid / nifas): julat tarikh di mana amalan Solat tidak dinilai.
/// Port `lib/uzur.ts`. Tarikh "yyyy-MM-dd", julat inklusif.
public struct Uzur: Equatable, Sendable {
    public var id: String
    public var jenis: String   // "haid" | "nifas"
    public var mula: String
    public var tamat: String

    public init(id: String, jenis: String, mula: String, tamat: String) {
        self.id = id; self.jenis = jenis; self.mula = mula; self.tamat = tamat
    }
}

/// Panjang lalai, inklusif: tamat = mula + panjang - 1.
public let PANJANG_LALAI: [String: Int] = ["haid": 7, "nifas": 40]
/// Had paling panjang; menghalang salah taip tahun.
public let PANJANG_MAKS = 60

/// Rekod uzur yang meliputi tarikh ini, jika ada.
public func uzurPada(_ senarai: [Uzur], _ s: String) -> Uzur? {
    senarai.first { $0.mula <= s && s <= $0.tamat }
}

/// Butang Haid / Nifas dipaparkan melainkan disembunyikan; hari dalam satu rekod tetap memaparkan pil
/// supaya rekod boleh diurus.
public func tunjukButangUzur(sembunyi: Bool, hariDalamRekod: Bool) -> Bool {
    !sembunyi || hariDalamRekod
}

public func tamatLalai(_ jenis: String, _ mula: String) -> String {
    tambahHari(mula, (PANJANG_LALAI[jenis] ?? 7) - 1)
}

public func sahUzur(_ u: Uzur, hariIni: String) -> Bool {
    if u.jenis != "haid" && u.jenis != "nifas" { return false }
    if u.mula > hariIni || u.mula > u.tamat { return false }
    return u.tamat <= tambahHari(u.mula, PANJANG_MAKS - 1)
}

/// Id rekod lain yang bertindih dengan `baru` (rekod itu sendiri dikecualikan).
public func bertindih(_ senarai: [Uzur], _ baru: Uzur) -> [String] {
    senarai.filter { $0.id != baru.id && $0.mula <= baru.tamat && baru.mula <= $0.tamat }.map(\.id)
}

/// "Tamat awal": uzur berakhir semalam. nil bermakna rekod dipadam (bermula hari ini atau kemudian).
public func tamatAwal(_ u: Uzur, hariIni: String) -> Uzur? {
    let semalam = tambahHari(hariIni, -1)
    let tamat = min(u.tamat, semalam)
    if tamat < u.mula { return nil }
    var x = u
    x.tamat = tamat
    return x
}

/// Rekod yang berakhir semalam: hari ini hari pertama bersih.
public func hariSelepasUzur(_ senarai: [Uzur], _ s: String) -> Uzur? {
    let semalam = tambahHari(s, -1)
    return senarai.first { $0.tamat == semalam }
}
