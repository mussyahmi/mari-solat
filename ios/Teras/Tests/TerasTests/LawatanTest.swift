import XCTest
@testable import Teras

final class LawatanTest: XCTestCase {
    func testKunciIkutZonPeranti() {
        let t = Date(timeIntervalSince1970: 1_765_800_000) // 2025-12-15 12:00 UTC
        XCTAssertEqual(kunciLawatan(t, zon: TimeZone(identifier: "Asia/Kuala_Lumpur")!), "2025-12-15")
        XCTAssertEqual(kunciLawatan(t.addingTimeInterval(12 * 3600), zon: TimeZone(identifier: "Asia/Kuala_Lumpur")!), "2025-12-16")
        XCTAssertEqual(kunciLawatan(t.addingTimeInterval(12 * 3600), zon: TimeZone(identifier: "UTC")!), "2025-12-16")
        XCTAssertEqual(kunciLawatan(t.addingTimeInterval(-13 * 3600), zon: TimeZone(identifier: "America/Los_Angeles")!), "2025-12-14")
    }

    func testPerluRekod() {
        let zon = TimeZone(identifier: "Asia/Kuala_Lumpur")!
        let t = Date(timeIntervalSince1970: 1_765_800_000)
        XCTAssertTrue(perluRekodLawatan(terakhir: nil, kini: t, zon: zon))
        XCTAssertTrue(perluRekodLawatan(terakhir: "2025-12-14", kini: t, zon: zon))
        XCTAssertFalse(perluRekodLawatan(terakhir: "2025-12-15", kini: t, zon: zon))
    }

    func testUa() {
        XCTAssertEqual(uaLawatan(versi: "2.3.0", model: "iPhone18,3", namaOS: "iOS", versiOS: "26.1"),
                       "MariSolat ios 2.3.0; iPhone18,3; iOS 26.1")
        XCTAssertEqual(uaLawatan(versi: String(repeating: "x", count: 500), model: "m", namaOS: "iOS", versiOS: "1").count, 400)
    }
}
