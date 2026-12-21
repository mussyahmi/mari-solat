import XCTest
@testable import Teras

final class DasarPrivasiTest: XCTestCase {
    private var url: URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("MariSolat/Resources/privasi.json")
    }

    private func muat() throws -> DasarPrivasi { try DasarPrivasi.nyahkod(Data(contentsOf: url)) }

    func testBerkuatSamaDenganPrivasiBerkuat() throws {
        XCTAssertEqual(try muat().berkuat, PRIVASI_BERKUAT)
    }

    func testEnamBahagianDwiBahasa() throws {
        let p = try muat()
        XCTAssertEqual(p.ms.bahagian.count, 6)
        XCTAssertEqual(p.en.bahagian.count, 6)
        XCTAssertEqual(p.ms.bahagian.map { $0.titik.count }, p.en.bahagian.map { $0.titik.count })
        XCTAssertTrue(p.emel.contains("@"))
        XCTAssertEqual(p.untuk("en"), p.en)
        XCTAssertEqual(p.untuk("ms"), p.ms)
    }

    func testTiadaSengkangPanjang() throws {
        XCTAssertFalse(try String(contentsOf: url, encoding: .utf8).contains("\u{2014}"))
    }
}
