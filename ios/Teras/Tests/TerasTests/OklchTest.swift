import XCTest
@testable import Teras

/// Port OklchTest Android: nilai masuk dan keluar yang sama, toleransi 1/255 bagi setiap saluran.
final class OklchTest: XCTestCase {
    private func semak(_ c: RGB, _ hex: Int, file: StaticString = #filePath, line: UInt = #line) {
        let kanal = [(c.r, hex >> 16 & 0xFF), (c.g, hex >> 8 & 0xFF), (c.b, hex & 0xFF)]
        for (a, b) in kanal {
            XCTAssertLessThanOrEqual(abs(Int((a * 255).rounded()) - b), 1, "\(c) bukan #\(String(hex, radix: 16))", file: file, line: line)
        }
    }

    func testPrimaryUngu() { semak(oklch(0.50, 0.150, 295), 0x6B4CAE) }
    func testW1Ungu() { semak(oklch(0.58, 0.19, 295), 0x855BDC) }
    func testPutih() { semak(oklch(1.0, 0.0, 0.0), 0xFFFFFF) }

    func testCampurLabSeparuh() {
        let a = labDariOklch(0.4, 0.1, 30), b = labDariOklch(0.8, 0.1, 210)
        let m = a.campur(b, 0.45)
        XCTAssertEqual(m.l, 0.4 * 0.45 + 0.8 * 0.55, accuracy: 1e-9)
        XCTAssertEqual(m.a, a.a * 0.45 + b.a * 0.55, accuracy: 1e-9)
    }

    func testDikepit() {
        let c = oklch(0.9, 0.4, 145) // di luar gamut sRGB
        for v in [c.r, c.g, c.b] { XCTAssert((0...1).contains(v)) }
    }
}
