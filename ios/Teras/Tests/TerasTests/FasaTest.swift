import XCTest
@testable import Teras

/// Port SeterusnyaTest.fasa_mengikutWaktuSolat (Android): fasa hari untuk basuhan latar.
final class FasaTest: XCTestCase {
    func testFasaMengikutWaktuSolat() throws {
        let h = try XCTUnwrap(binaBulan(Fixtur.data("solat-SGR01-2026-12.json")).first { $0.tarikh == "2026-12-02" })
        let pada = { (j: Int, m: Int) in kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 2, hour: j, minute: m))! }
        XCTAssertEqual(fasaPada(h, kini: pada(3, 0)), .malam)
        XCTAssertEqual(fasaPada(h, kini: h.pada(.imsak).addingTimeInterval(60)), .fajar)
        XCTAssertEqual(fasaPada(h, kini: h.pada(.subuh)), .subuh)
        XCTAssertEqual(fasaPada(h, kini: h.pada(.syuruk)), .syuruk)
        XCTAssertEqual(fasaPada(h, kini: pada(11, 0)), .siang)
        XCTAssertEqual(fasaPada(h, kini: h.pada(.asar)), .petang)
        XCTAssertEqual(fasaPada(h, kini: h.pada(.maghrib)), .maghrib)
        XCTAssertEqual(fasaPada(h, kini: h.pada(.isyak)), .malam)
    }
}
