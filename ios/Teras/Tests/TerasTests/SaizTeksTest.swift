import XCTest
@testable import Teras

final class SaizTeksTest: XCTestCase {
    func testJadual() {
        XCTAssertEqual(SaizTeks.skala("kecil"), 0.875)
        XCTAssertEqual(SaizTeks.skala("sederhana"), 0.9375)
        XCTAssertEqual(SaizTeks.skala("normal"), 1.0)
    }
    func testTidakDikenaliJatuhKeNormal() {
        XCTAssertEqual(SaizTeks.skala(nil), 1.0)
        XCTAssertEqual(SaizTeks.skala("besar"), 1.0)
        XCTAssertEqual(SaizTeks.sah("besar"), "normal")
        XCTAssertEqual(SaizTeks.sah("kecil"), "kecil")
    }
    func testHadDynamicType() {
        XCTAssertEqual(SaizTeks.faktorDinamik(0.8), 1.0)
        XCTAssertEqual(SaizTeks.faktorDinamik(1.2), 1.2)
        XCTAssertEqual(SaizTeks.faktorDinamik(3.0), 1.35)
    }
    func testDisimpanDanDibaca() {
        let d = UserDefaults(suiteName: UUID().uuidString)!
        let s = StorTetapan(defaults: d)
        XCTAssertEqual(s.baca().saizTeks, "normal")
        s.ubah { $0.saizTeks = "kecil" }
        XCTAssertEqual(s.baca().saizTeks, "kecil")
        XCTAssertEqual(d.string(forKey: "msolat_saiz_teks"), "kecil")
    }
}
