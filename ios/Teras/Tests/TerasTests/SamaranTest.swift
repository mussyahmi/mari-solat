import XCTest
@testable import Teras

final class SamaranTest: XCTestCase {
    func testSenaraiDanBentuk() {
        XCTAssertEqual(SIFAT_SAMARAN.count, 30)
        XCTAssertEqual(NAMA_SAMARAN.count, 30)
        XCTAssertEqual(Set(SIFAT_SAMARAN).count, 30)
        XCTAssertEqual(Set(NAMA_SAMARAN).count, 30)
        for _ in 0..<200 {
            let s = janaSamaran()
            XCTAssertTrue(NAMA_SAMARAN.contains { n in
                s.hasPrefix(n) && SIFAT_SAMARAN.contains(String(s.dropFirst(n.count)))
            }, s)
        }
    }

    func testCalonBebasLangkahYangTerpakai() async {
        var senarai = ["A", "B", "C"]
        let c = await calonBebas(jana: { senarai.removeFirst() }, bebas: { $0 == "C" })
        XCTAssertEqual(c, "C")
    }

    func testCalonBebasKembaliBiasaBilaSemuaBertembung() async {
        var n = 0
        let c = await calonBebas(cuba: 15, jana: { n += 1; return "X\(n)" }, bebas: { _ in false })
        XCTAssertEqual(c, "X16")
    }

    func testKunciBulanTempatan() {
        var k = Calendar(identifier: .gregorian)
        k.timeZone = TimeZone(identifier: "Asia/Kuala_Lumpur")!
        let d = k.date(from: DateComponents(year: 2026, month: 12, day: 6))!
        XCTAssertEqual(kunciBulanTempatan(d, kalendar: k), "2026-12")
    }

    func testKunciBulanKalendarIslam() {
        var islam = Calendar(identifier: .islamicUmmAlQura)
        islam.timeZone = TimeZone(identifier: "Asia/Kuala_Lumpur")!
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 9, hour: 12))!
        XCTAssertEqual(kunciBulanTempatan(d, kalendar: islam), "2026-12")
        XCTAssertEqual(kunciBulanCabaran(d, kalendar: islam), ["2026-12"])
        XCTAssertEqual(kalendarTempatan.identifier, .gregorian)
        XCTAssertEqual(kalendarTempatan.timeZone, TimeZone.current)
    }

    func testKunciBulanCabaranSamaDiMalaysia() {
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 6, hour: 12))!
        XCTAssertEqual(kunciBulanCabaran(d, kalendar: kalendarMYT), ["2026-12"])
    }

    func testKunciBulanCabaranSempadanBulan() {
        // 31 Dis 20:00 di London = 1 Jan 04:00 di Malaysia: kedua-dua bulan diperiksa.
        var london = Calendar(identifier: .gregorian)
        london.timeZone = TimeZone(identifier: "Europe/London")!
        let d = london.date(from: DateComponents(year: 2026, month: 12, day: 31, hour: 20))!
        XCTAssertEqual(kunciBulanCabaran(d, kalendar: london), ["2026-12", "2027-01"])
    }
}
