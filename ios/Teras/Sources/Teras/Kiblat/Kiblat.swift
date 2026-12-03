import Foundation

/// Kaabah, Makkah. Sama dengan lib/kiblat.ts dan android/.../kiblat/Kiblat.kt.
private let KAABAH_LAT = 21.422487
private let KAABAH_LNG = 39.826206

private func rad(_ d: Double) -> Double { d * .pi / 180 }
private func norm360(_ d: Double) -> Double { (d.truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360) }

/// Bearing bulatan besar dari satu titik ke Kaabah, darjah dari utara sebenar.
public func bearingKiblat(lat: Double, lng: Double) -> Double {
    let f1 = rad(lat), f2 = rad(KAABAH_LAT), dl = rad(KAABAH_LNG - lng)
    let y = sin(dl)
    let x = cos(f1) * tan(f2) - sin(f1) * cos(dl)
    return norm360(atan2(y, x) * 180 / .pi)
}

/// Beza bertanda bearing - heading dalam [-180, 180).
public func selisih(_ bearing: Double, _ heading: Double) -> Double { norm360(bearing - heading + 180) - 180 }

/// Menghadap kiblat dalam 5 darjah, sama dengan halaman /arah-kiblat web.
public func menghadap(_ selisih: Double) -> Bool { abs(selisih) <= 5 }

/// Pelicinan laluan rendah pada bulatan: bergerak `alfa` ke arah `baru` ikut jalan terpendek.
public func lancarkanSudut(_ lama: Double, _ baru: Double, alfa: Double) -> Double {
    norm360(lama + alfa * selisih(baru, lama))
}

private let MATA_ANGIN: [String: [String]] = [
    "ms": ["Utara", "Timur laut", "Timur", "Tenggara", "Selatan", "Barat daya", "Barat", "Barat laut"],
    "en": ["North", "Northeast", "East", "Southeast", "South", "Southwest", "West", "Northwest"],
]

/// Nama arah lapan mata angin bagi `bearing`, dalam `bahasa` ("ms" lalai).
public func namaArah(_ bearing: Double, bahasa: String) -> String {
    let s = MATA_ANGIN[bahasa] ?? MATA_ANGIN["ms"]!
    return s[Int((norm360(bearing) / 45).rounded()) % 8]
}
