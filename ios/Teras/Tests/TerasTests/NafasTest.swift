import XCTest
@testable import Teras

/// Matematik nafas istighfar (app/istighfar/page.tsx web): 4 saat tarik, 6 saat hembus.
final class NafasTest: XCTestCase {
    func testFasa() {
        XCTAssertEqual(Nafas.fasa(0), .masuk)
        XCTAssertEqual(Nafas.fasa(3.99), .masuk)
        XCTAssertEqual(Nafas.fasa(4), .keluar)
        XCTAssertEqual(Nafas.fasa(9.99), .keluar)
        XCTAssertEqual(Nafas.fasa(10), .masuk)
    }

    func testSelesai() {
        XCTAssertEqual(Nafas.selesai(59.9, jumlah: 6), 5)
        XCTAssertEqual(Nafas.selesai(60, jumlah: 6), 6)
        XCTAssertEqual(Nafas.selesai(70, jumlah: 6), 6)
        XCTAssertEqual(Nafas.selesai(0, jumlah: 6), 0)
    }

    func testSkala() {
        XCTAssertEqual(Nafas.skala(0), 0.55, accuracy: 1e-9)
        XCTAssertEqual(Nafas.skala(4), 1.0, accuracy: 1e-9)
        XCTAssertEqual(Nafas.skala(2), 0.775, accuracy: 1e-9)
        XCTAssertEqual(Nafas.skala(7), 0.775, accuracy: 1e-9)
        XCTAssertEqual(Nafas.skala(10), 0.55, accuracy: 1e-9)
    }

    func testJumlahNafas() {
        XCTAssertEqual(Nafas.jumlah(tempoh: 30), 3)
        XCTAssertEqual(Nafas.jumlah(tempoh: 60), 6)
    }
}
