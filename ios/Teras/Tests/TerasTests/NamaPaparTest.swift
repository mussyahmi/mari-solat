import XCTest
@testable import Teras

/// Pariti dengan fixtur nama-papar.json (dijana daripada namaPapar web).
final class NamaPaparTest: XCTestCase {
    private struct Kes: Decodable { let nama: String; let bahasa: String; let papar: String }
    private struct Fail: Decodable { let kes: [Kes] }

    func testSemuaKes() throws {
        let f = try JSONDecoder().decode(Fail.self, from: Fixtur.data("nama-papar.json"))
        XCTAssertFalse(f.kes.isEmpty)
        for k in f.kes {
            XCTAssertEqual(namaPapar(k.nama, bahasa: k.bahasa), k.papar, "\(k.nama) (\(k.bahasa))")
        }
    }
}
