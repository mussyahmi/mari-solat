import XCTest
@testable import Teras

final class PrivasiTest: XCTestCase {
    func testPemasanganBaharuTandaSenyap() {
        XCTAssertEqual(keputusanPrivasi(dilihat: nil, pertamaKali: true), .tandaDiam)
    }
    func testSamaDenganSemasaSembunyi() {
        XCTAssertEqual(keputusanPrivasi(dilihat: PRIVASI_BERKUAT, pertamaKali: false), .sembunyi)
        XCTAssertEqual(keputusanPrivasi(dilihat: PRIVASI_BERKUAT, pertamaKali: true), .sembunyi)
    }
    func testTarikhLamaTunjuk() {
        XCTAssertEqual(keputusanPrivasi(dilihat: "2025-01-01", pertamaKali: false), .tunjuk)
    }
    func testTiadaNilaiBukanPertamaKaliTunjuk() {
        XCTAssertEqual(keputusanPrivasi(dilihat: nil, pertamaKali: false), .tunjuk)
    }
    func testTandaDilihatDisimpan() {
        let nama = "privasi-\(UUID().uuidString)"
        let d = UserDefaults(suiteName: nama)!
        defer { d.removePersistentDomain(forName: nama) }
        let s = StorTetapan(defaults: d)
        XCTAssertNil(s.baca().privasiDilihat)
        s.ubah { $0.privasiDilihat = PRIVASI_BERKUAT }
        XCTAssertEqual(keputusanPrivasi(dilihat: s.baca().privasiDilihat, pertamaKali: false), .sembunyi)
    }
}
