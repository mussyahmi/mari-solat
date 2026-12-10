import Foundation

/// Nama samaran tanpa nama sebenar: kata nama haiwan + kata sifat (cth. "KucingTenang").
/// Senarai sama dengan web (`ALIAS_ADJ`/`ALIAS_NOUN`) dan Android.
public let SIFAT_SAMARAN = [
    "Berani", "Bijak", "Cekal", "Gigih", "Ikhlas", "Mulia", "Sabar", "Setia", "Tabah", "Warak",
    "Rajin", "Tekun", "Amanah", "Soleh", "Tawadu", "Jujur", "Redha", "Syukur", "Khusyuk", "Tawakkal",
    "Lembut", "Dermawan", "Adil", "Teguh", "Tulus", "Kasih", "Istiqamah", "Sayang", "Murni", "Suci",
]

public let NAMA_SAMARAN = [
    "Harimau", "Helang", "Kancil", "Singa", "Badak", "Gajah", "Rusa", "Merpati", "Lebah", "Unta",
    "Monyet", "Zirafah", "Penyu", "Kucing", "Merak", "Musang", "Kumbang", "Kuda", "Jerung", "Sotong",
    "Kambing", "Ketam", "Beruang", "Arnab", "Tupai", "Kijang", "Kerbau", "Itik", "Landak", "Haruan",
]

/// Jana satu nama samaran rawak.
public func janaSamaran<G: RandomNumberGenerator>(_ g: inout G) -> String {
    NAMA_SAMARAN.randomElement(using: &g)! + SIFAT_SAMARAN.randomElement(using: &g)!
}

public func janaSamaran() -> String {
    var g = SystemRandomNumberGenerator()
    return janaSamaran(&g)
}

/// Calon pertama yang bebas dalam [cuba] percubaan; jika semua bertembung, calon biasa terakhir.
public func calonBebas(cuba: Int = 15, jana: () -> String = { janaSamaran() },
                       bebas: (String) async throws -> Bool) async rethrows -> String {
    for _ in 0..<cuba {
        let c = jana()
        if try await bebas(c) { return c }
    }
    return jana()
}

/// Kunci bulan `yyyy-MM` mengikut masa tempatan (seperti `monthKey()` web). Sentiasa Gregorian:
/// hanya zon waktu [kalendar] yang digunakan.
public func kunciBulanTempatan(_ kini: Date, kalendar: Calendar = kalendarTempatan) -> String {
    let c = gregorian(dalamZon: kalendar.timeZone).dateComponents([.year, .month], from: kini)
    return String(format: "%04d-%02d", c.year!, c.month!)
}

/// Kunci bulan cabaran yang mungkin: bulan tempatan dan bulan MYT (berbeza hanya di sempadan
/// bulan bila zon peranti bukan MYT). Sama seperti `kunciBulanCabaran()` web.
public func kunciBulanCabaran(_ kini: Date, kalendar: Calendar = kalendarTempatan) -> [String] {
    let tempatan = kunciBulanTempatan(kini, kalendar: kalendar)
    let myt = kunciBulanTempatan(kini, kalendar: kalendarMYT)
    return tempatan == myt ? [tempatan] : [tempatan, myt]
}
