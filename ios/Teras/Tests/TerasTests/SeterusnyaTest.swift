import XCTest
@testable import Teras

final class SeterusnyaTest: XCTestCase {
    private func bulan() throws -> [WaktuHari] { try binaBulan(Fixtur.data("solat-SGR01-2026-12.json")) }
    private func hari(_ d: Int) throws -> WaktuHari { try bulan().first { $0.tarikh == String(format: "2026-12-%02d", d) }! }
    private func pada(_ j: Int, _ m: Int = 0) -> Date {
        kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 2, hour: j, minute: m))!
    }

    func testSebelumZohor() throws {
        let s = try XCTUnwrap(seterusnya(hariIni: hari(2), esok: hari(3), kini: pada(12)))
        XCTAssertEqual(s.waktu, .zohor)
        XCTAssertEqual(s.masa, try hari(2).pada(.zohor))
        XCTAssertFalse(s.esok)
    }

    func testSelepasIsyakSubuhEsok() throws {
        let s = try XCTUnwrap(seterusnya(hariIni: hari(2), esok: hari(3), kini: pada(21)))
        XCTAssertEqual(s.waktu, .subuh)
        XCTAssertEqual(s.masa, try hari(3).pada(.subuh))
        XCTAssertTrue(s.esok)
    }

    func testSelepasIsyakTanpaEsokNil() throws {
        XCTAssertNil(seterusnya(hariIni: try hari(2), esok: nil, kini: pada(21)))
    }

    func testKadSelepasIsyakTanpaEsokGantiSubuhHariIniTambahSehari() throws {
        let s = seterusnyaKad(hariIni: try hari(2), esok: nil, kini: pada(21))
        XCTAssertEqual(s.waktu, .subuh)
        XCTAssertTrue(s.esok)
        XCTAssertEqual(s.masa, try hari(2).pada(.subuh).addingTimeInterval(86_400))
    }

    func testKadSelepasIsyakDenganEsokPakaiEsok() throws {
        let s = seterusnyaKad(hariIni: try hari(2), esok: try hari(3), kini: pada(21))
        XCTAssertEqual(s.masa, try hari(3).pada(.subuh))
        XCTAssertTrue(s.esok)
    }

    func testKadSebelumIsyakSamaSepertiBiasa() throws {
        XCTAssertEqual(seterusnyaKad(hariIni: try hari(2), esok: nil, kini: pada(12)).waktu, .zohor)
    }

    func testAwalPagiSubukBukanImsak() throws {
        XCTAssertEqual(seterusnya(hariIni: try hari(2), esok: try hari(3), kini: pada(3))?.waktu, .subuh)
    }

    func testSelepasSyurukZohorBukanDhuha() throws {
        let k = try hari(2).pada(.syuruk).addingTimeInterval(60)
        XCTAssertEqual(seterusnya(hariIni: try hari(2), esok: try hari(3), kini: k)?.waktu, .zohor)
    }

    func testFormatBaki() {
        XCTAssertEqual(formatBaki(3862, jam: "j", minit: "m", sekejap: "sebentar lagi"), "1j 4m 22s")
        XCTAssertEqual(formatBaki(3605, jam: "h", minit: "m", sekejap: "any moment"), "1h 0m 05s")
        XCTAssertEqual(formatBaki(242, jam: "j", minit: "m", sekejap: "sebentar lagi"), "4m 02s")
        XCTAssertEqual(formatBaki(5, jam: "j", minit: "m", sekejap: "sebentar lagi"), "5s")
        XCTAssertEqual(formatBaki(0, jam: "j", minit: "m", sekejap: "sebentar lagi"), "sebentar lagi")
        XCTAssertEqual(formatBaki(-3, jam: "h", minit: "m", sekejap: "any moment"), "any moment")
    }
}
