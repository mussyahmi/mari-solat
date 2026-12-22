import XCTest
@testable import Teras

final class PrivasiTest: XCTestCase {
    private let lama = Date(timeIntervalSince1970: 1_700_000_000) // Nov 2023
    private let baharu = Date(timeIntervalSince1970: 1_800_000_000) // Jan 2027, selepas 3 Dis 2026

    func testBelumLogMasukTidakPernahTunjuk() {
        XCTAssertEqual(keputusanPrivasi(masuk: false, akaun: nil, peranti: nil, dicipta: lama), .sembunyi)
        XCTAssertEqual(keputusanPrivasi(masuk: false, akaun: "2025-01-01", peranti: PRIVASI_BERKUAT, dicipta: baharu), .sembunyi)
    }
    func testAkaunSamaDenganSemasaSembunyi() {
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: PRIVASI_BERKUAT, peranti: nil, dicipta: lama), .sembunyi)
    }
    func testAkaunLamaTiadaNilaiTunjuk() {
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: nil, peranti: nil, dicipta: lama), .tunjuk)
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: "2025-01-01", peranti: "2025-01-01", dicipta: lama), .tunjuk)
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: nil, peranti: nil, dicipta: nil), .tunjuk)
    }
    func testMigrasiNilaiPerantiTandaDiam() {
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: nil, peranti: PRIVASI_BERKUAT, dicipta: lama), .tandaDiam)
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: "2025-01-01", peranti: PRIVASI_BERKUAT, dicipta: lama), .tandaDiam)
    }
    func testAkaunBaharuTandaDiam() {
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: nil, peranti: nil, dicipta: baharu), .tandaDiam)
    }
    func testSempadanTarikhMyt() {
        // 2026-12-02 17:00 UTC = 3 Dis 01:00 MYT: dikira akaun baharu.
        let sempadan = ISO8601DateFormatter().date(from: "2026-12-02T17:00:00Z")!
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: nil, peranti: nil, dicipta: sempadan), .tandaDiam)
        let sebelum = ISO8601DateFormatter().date(from: "2026-12-02T15:59:00Z")!
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: nil, peranti: nil, dicipta: sebelum), .tunjuk)
    }
    func testTandaDilihatDisimpan() {
        let nama = "privasi-\(UUID().uuidString)"
        let d = UserDefaults(suiteName: nama)!
        defer { d.removePersistentDomain(forName: nama) }
        let s = StorTetapan(defaults: d)
        XCTAssertNil(s.baca().privasiDilihat)
        s.ubah { $0.privasiDilihat = PRIVASI_BERKUAT }
        XCTAssertEqual(keputusanPrivasi(masuk: true, akaun: nil, peranti: s.baca().privasiDilihat, dicipta: nil), .tandaDiam)
    }
}
