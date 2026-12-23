import XCTest
@testable import Teras

/// Pariti dengan fixtur muka-surat.json (dijana daripada lib/mukaSurat.ts): 1208 kes.
final class MukaSuratTest: XCTestCase {
    private struct P: Decodable { let surah: Int; let ayat: Int
        var penanda: Penanda { Penanda(surah: surah, ayat: ayat) } }
    private struct Kes: Decodable { let penanda: P; let muka: Int; let tambah: P; let tolak: P }
    private struct Fail: Decodable { let jumlah: Int; let kes: [Kes] }

    func testSemuaKes() throws {
        let f = try JSONDecoder().decode(Fail.self, from: Fixtur.data("muka-surat.json"))
        XCTAssertEqual(f.jumlah, JUMLAH_MUKA)
        XCTAssertEqual(f.kes.count, 1208)
        for k in f.kes {
            let p = k.penanda.penanda
            XCTAssertEqual(mukaBagi(p), k.muka, "muka \(p)")
            XCTAssertEqual(tambahMuka(p), k.tambah.penanda, "tambah \(p)")
            XCTAssertEqual(tolakMuka(p), k.tolak.penanda, "tolak \(p)")
        }
    }
}
