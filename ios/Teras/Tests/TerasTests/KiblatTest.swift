import XCTest
@testable import Teras

/// Port android/.../kiblat/KiblatTest.kt.
final class KiblatTest: XCTestCase {
    func testBearingKualaLumpur() { XCTAssertEqual(bearingKiblat(lat: 3.139, lng: 101.6869), 292.54, accuracy: 0.01) }
    func testBearingJohorBahru() { XCTAssertEqual(bearingKiblat(lat: 1.4927, lng: 103.7414), 292.97, accuracy: 0.01) }

    func testSelisihNegatif() { XCTAssertEqual(selisih(292, 10), -78, accuracy: 1e-9) }
    func testSelisihMelintasiUtara() { XCTAssertEqual(selisih(10, 350), 20, accuracy: 1e-9) }
    func testSelisihSetengahPusingan() { XCTAssertEqual(selisih(0, 180), -180, accuracy: 1e-9) }

    /// Had 5 darjah, sama dengan app/arah-kiblat/page.tsx.
    func testMenghadapDalamToleransi() {
        XCTAssertTrue(menghadap(5.0))
        XCTAssertTrue(menghadap(-4.9))
        XCTAssertFalse(menghadap(5.1))
        XCTAssertFalse(menghadap(-5.1))
    }

    func testNamaArahMs() {
        XCTAssertEqual(namaArah(292.54, bahasa: "ms"), "Barat laut")
        XCTAssertEqual(namaArah(359, bahasa: "ms"), "Utara")
        XCTAssertEqual(namaArah(90, bahasa: "ms"), "Timur")
    }

    func testNamaArahEn() {
        XCTAssertEqual(namaArah(292.54, bahasa: "en"), "Northwest")
        XCTAssertEqual(namaArah(0, bahasa: "en"), "North")
    }

    func testPurataSudutMelintasiNol() {
        // 359 ke 1 mesti bergerak 2 darjah ke hadapan, bukan 358 ke belakang.
        XCTAssertEqual(lancarkanSudut(359, 1, alfa: 0.5), 0, accuracy: 1e-9)
    }
}
