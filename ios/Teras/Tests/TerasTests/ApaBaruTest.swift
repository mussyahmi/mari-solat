import XCTest
@testable import Teras

final class ApaBaruTest: XCTestCase {
    private var url: URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("MariSolat/Resources/changelog.json")
    }

    private func json(_ s: String) -> Data { Data(s.utf8) }

    func testFailTerbinaDalamDimuat() throws {
        let e = try muatApaBaru(Data(contentsOf: url))
        XCTAssertFalse(e.isEmpty)
        XCTAssertFalse(e[0].versi.isEmpty)
    }

    func testTiadaSengkangPanjang() throws {
        XCTAssertFalse(try String(contentsOf: url, encoding: .utf8).contains("\u{2014}"))
    }

    func testEntriHanyaPembaikanTanpaPerubahan() throws {
        let e = try muatApaBaru(json(#"{"entri":[{"versi":"2.6.1","tarikh":"2026-12-21","perubahan":{"ms":[],"en":[]},"baiki":{"ms":["a"],"en":["b"]}}]}"#))
        XCTAssertEqual(e.count, 1)
        let k = e[0].kumpulan("ms")
        XCTAssertEqual(k.count, 1)
        XCTAssertEqual(k[0].jenis, .baiki)
        XCTAssertEqual(e[0].kumpulan("en")[0].baris, ["b"])
    }

    func testBaikiDanTajukTiadaMasihDinyahkod() throws {
        let e = try muatApaBaru(json(#"{"entri":[{"versi":"1.0.0","tarikh":"2026-01-02","perubahan":{"ms":["x"],"en":["y"]}}]}"#))
        XCTAssertNil(e[0].tajuk)
        XCTAssertEqual(e[0].baiki.ms, [])
        XCTAssertEqual(e[0].kumpulan("ms").map(\.jenis), [.baharu])
    }

    func testPerubahanTiadaJuga() throws {
        let e = try muatApaBaru(json(#"{"entri":[{"versi":"1.0.0","tarikh":"2026-01-02"}]}"#))
        XCTAssertEqual(e.count, 1)
        XCTAssertTrue(e[0].kumpulan("ms").isEmpty)
    }

    func testEntriRosakDilangkauYangLainKekal() throws {
        let e = try muatApaBaru(json(#"{"entri":[{"versi":"1"},{"versi":"2.0.0","tarikh":"2026-01-02"},7]}"#))
        XCTAssertEqual(e.map(\.versi), ["2.0.0"])
    }

    func testFailRosakMelontar() {
        XCTAssertThrowsError(try muatApaBaru(json("bukan json")))
        XCTAssertThrowsError(try muatApaBaru(json(#"{"lain":[]}"#)))
    }

    func testTajukDwiBahasa() throws {
        let e = try muatApaBaru(json(#"{"entri":[{"versi":"1.0.0","tarikh":"2026-01-02","tajuk":{"ms":"Tajuk","en":"Title"}}]}"#))
        XCTAssertEqual(e[0].tajuk?.untuk("en"), "Title")
        XCTAssertEqual(e[0].tajuk?.untuk("ms"), "Tajuk")
    }

    func testHalaman() {
        let semua = (1...12).map { EntriApaBaru(versi: "\($0)", tarikh: "2026-01-01") }
        XCTAssertEqual(jumlahHalamanApaBaru(12), 3)
        XCTAssertEqual(jumlahHalamanApaBaru(0), 1)
        XCTAssertEqual(halaman(semua, ke: 1).map(\.versi), ["1", "2", "3", "4", "5"])
        XCTAssertEqual(halaman(semua, ke: 3).map(\.versi), ["11", "12"])
        XCTAssertEqual(halaman(semua, ke: 99).map(\.versi), ["11", "12"])
        XCTAssertEqual(halaman(semua, ke: 0).first?.versi, "1")
        XCTAssertTrue(halaman([], ke: 1).isEmpty)
    }

    func testTarikhPaparan() {
        XCTAssertEqual(tarikhPaparan("2026-12-21", bahasa: "ms"), "21 Disember 2026")
        XCTAssertEqual(tarikhPaparan("2026-03-05", bahasa: "en"), "5 March 2026")
        XCTAssertEqual(tarikhPaparan("rosak", bahasa: "ms"), "rosak")
    }
}
