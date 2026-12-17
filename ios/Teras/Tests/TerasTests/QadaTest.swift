import XCTest
@testable import Teras

final class QadaTest: XCTestCase {
    let hariIni = "2026-12-09"
    let kini = "2026-12-09T13:00:00.000Z"

    func k(_ a: Int, _ b: Int = 0, _ c: Int = 0, _ d: Int = 0, _ e: Int = 0) -> KiraQada {
        KiraQada(subuh: a, zohor: b, asar: c, maghrib: d, isyak: e)
    }

    func rekod(kira: KiraQada = .kosong, streak: Int = 0, logTerakhir: String = "",
               logHariIni: KiraQada = .kosong, sebelumLog: KiraQada? = nil) -> RekodQada {
        var r = RekodQada.baharu
        r.kira = kira; r.streak = streak; r.logTerakhir = logTerakhir
        r.logHariIni = logHariIni; r.sebelumLog = sebelumLog
        return r
    }

    func testHariAntara() {
        XCTAssertEqual(hariAntara("", "2026-12-09"), 999)
        XCTAssertEqual(hariAntara("2026-12-07", "2026-12-09"), 2)
        XCTAssertEqual(hariAntara("2026-11-30", "2026-12-01"), 1)
    }

    func testTarikhTempatan() {
        var kal = Calendar(identifier: .gregorian)
        kal.timeZone = TimeZone(identifier: "Asia/Kuala_Lumpur")!
        let d = kal.date(from: DateComponents(year: 2026, month: 12, day: 9, hour: 1))!
        XCTAssertEqual(tarikhTempatan(d, kalendar: kal), "2026-12-09")
    }

    /// Peranti dengan kalendar Islam (Tetapan > Bahasa & Rantau > Kalendar): kunci tetap Gregorian.
    func islam(_ zon: String = "Asia/Kuala_Lumpur") -> Calendar {
        var k = Calendar(identifier: .islamicUmmAlQura)
        k.timeZone = TimeZone(identifier: zon)!
        return k
    }

    func testTarikhTempatanKalendarIslam() {
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 9, hour: 1))!
        XCTAssertEqual(tarikhTempatan(d, kalendar: islam()), "2026-12-09")
        XCTAssertEqual(tarikhTempatan(d, kalendar: Calendar(identifier: .buddhist)).prefix(4), "2026")
        // Zon kalendar tetap digunakan: 01:00 MYT = 8 Dis di London.
        XCTAssertEqual(tarikhTempatan(d, kalendar: islam("Europe/London")), "2026-12-08")
    }

    func testPetaRekod() {
        let kosong = RekodQada(peta: [:])
        XCTAssertEqual(kosong.kadarHarian, 1)
        XCTAssertEqual(kosong.kira, .kosong); XCTAssertEqual(kosong.jumlahAwal, 0)
        XCTAssertEqual(kosong.streak, 0); XCTAssertEqual(kosong.logTerakhir, "")
        XCTAssertNil(kosong.solatDikemaskini); XCTAssertEqual(kosong.masaDikemaskini, "")
        XCTAssertEqual(kosong.logHariIni, .kosong); XCTAssertNil(kosong.sebelumLog)
        let m = kosong.peta()
        XCTAssertEqual(Set(m.keys), ["subuh", "zohor", "asar", "maghrib", "isyak", "dailyRate",
            "initialTotal", "streak", "lastLogDate", "lastUpdatedPrayer", "lastUpdatedAt",
            "todayLog", "preLogCounts"])
        XCTAssertTrue(m["lastUpdatedPrayer"] is NSNull)
        XCTAssertTrue(m["preLogCounts"] is NSNull)
        XCTAssertEqual(m["dailyRate"] as? Int, 1)
        XCTAssertEqual((m["todayLog"] as? [String: Int])?.count, 5)
        XCTAssertEqual(RekodQada(peta: ["subuh": "x", "zohor": 4]).kira, k(0, 4))
        var r = rekod(kira: k(1, 2, 3, 4, 5), streak: 2, logTerakhir: "2026-12-09", logHariIni: k(1), sebelumLog: k(9))
        r.solatDikemaskini = "subuh"; r.masaDikemaskini = kini; r.jumlahAwal = 20; r.kadarHarian = 3
        XCTAssertEqual(RekodQada(peta: r.peta()), r)
    }

    func testAngkaNSNumber() {
        let r = RekodQada(peta: ["subuh": NSNumber(value: 1), "zohor": NSNumber(value: 0),
                                 "asar": NSNumber(value: 5), "maghrib": 3.0,
                                 "isyak": NSNumber(value: true), "dailyRate": NSNumber(value: 1),
                                 "initialTotal": NSNumber(value: 0), "streak": NSNumber(value: 1)])
        XCTAssertEqual(r.kira, k(1, 0, 5, 3, 0))
        XCTAssertEqual(r.streak, 1); XCTAssertEqual(r.jumlahAwal, 0); XCTAssertEqual(r.kadarHarian, 1)
        XCTAssertEqual(RekodQada(peta: ["dailyRate": true]).kadarHarian, 1)
        XCTAssertEqual(RekodQada(peta: ["streak": Double.nan, "subuh": 1e30]).streak, 0)
    }
}
