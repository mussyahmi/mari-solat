import Foundation

public enum Waktu: String, CaseIterable, Codable, Sendable {
    case imsak, subuh, syuruk, dhuha, zohor, asar, maghrib, isyak

    public static let fardu: [Waktu] = [.subuh, .zohor, .asar, .maghrib, .isyak]
}

public let MYT = TimeZone(identifier: "Asia/Kuala_Lumpur")!

/// Kalendar Gregorian dalam MYT. Jangan guna Calendar.current.
public var kalendarMYT: Calendar {
    var k = Calendar(identifier: .gregorian)
    k.timeZone = MYT
    return k
}

/// Kalendar Gregorian dalam zon waktu peranti, untuk tarikh dan kunci bulan yang dikongsi dengan web
/// (`localDateStr`, `monthKey()`). Jangan guna Calendar.current: ia mengikut tetapan Kalendar
/// peranti (Islam, Buddha, Jepun), lalu menulis kunci seperti "1448-06" yang web tidak dapat baca.
public var kalendarTempatan: Calendar { gregorian(dalamZon: .current) }

/// Kalendar Gregorian dalam zon [zon].
public func gregorian(dalamZon zon: TimeZone) -> Calendar {
    var k = Calendar(identifier: .gregorian)
    k.timeZone = zon
    return k
}

public struct ApiRalat: Error, Equatable {
    public let mesej: String
    public init(_ mesej: String) { self.mesej = mesej }
}

public struct WaktuHari: Codable, Equatable, Sendable {
    public let tarikh: String   // "yyyy-MM-dd"
    public let hijri: String    // "1448-06-22"
    public let masa: [Waktu: Date]

    public init(tarikh: String, hijri: String, masa: [Waktu: Date]) {
        self.tarikh = tarikh
        self.hijri = hijri
        self.masa = masa
    }

    public func pada(_ w: Waktu) -> Date { masa[w]! }
}

private struct ResponsBulan: Decodable {
    struct Hari: Decodable {
        let day: Int
        let hijri: String
        let fajr: Int64
        let syuruk: Int64
        let dhuhr: Int64
        let asr: Int64
        let maghrib: Int64
        let isha: Int64
    }
    let year: Int
    let month_number: Int
    let prayers: [Hari]
}

/// Parse respons bulan v2. Imsak dan dhuha dikira (sama dengan web), bukan diambil dari API.
public func binaBulan(_ json: Data) throws -> [WaktuHari] {
    let r: ResponsBulan
    do { r = try JSONDecoder().decode(ResponsBulan.self, from: json) }
    catch { throw ApiRalat("Respons tidak sah") }
    if r.prayers.isEmpty { throw ApiRalat("Respons kosong") }
    func at(_ saat: Int64) -> Date { Date(timeIntervalSince1970: TimeInterval(saat)) }
    return r.prayers.map { h in
        // Saat diabaikan: potong ke minit penuh.
        let subuh = h.fajr / 60
        let syuruk = h.syuruk / 60
        let offsetDhuha = (2 * (syuruk - subuh) + 3) / 6 // bundar separuh naik (nilai positif)
        return WaktuHari(
            tarikh: String(format: "%04d-%02d-%02d", r.year, r.month_number, h.day),
            hijri: h.hijri,
            masa: [
                .imsak: at((subuh - 10) * 60),
                .subuh: at(subuh * 60),
                .syuruk: at(syuruk * 60),
                .dhuha: at((syuruk + offsetDhuha) * 60),
                .zohor: at(h.dhuhr),
                .asar: at(h.asr),
                .maghrib: at(h.maghrib),
                .isyak: at(h.isha),
            ]
        )
    }
}
