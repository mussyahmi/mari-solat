import XCTest
@testable import Teras

final class HijriTest: XCTestCase {
    func testOfsetDariApi() {
        let h = Hijri.dariApi("1448-06-22", hariIni: "2026-12-02")
        XCTAssertEqual(h.pada("2026-12-02")?.2, 22)
    }
}
