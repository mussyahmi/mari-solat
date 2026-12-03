import XCTest

final class FixturTest: XCTestCase {
    func testDuaFailAda() {
        XCTAssertFalse(Fixtur.data("amalan.json").isEmpty)
        XCTAssertFalse(Fixtur.data("solat-SGR01-2026-12.json").isEmpty)
    }
}
