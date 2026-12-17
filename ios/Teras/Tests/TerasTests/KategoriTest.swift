import XCTest
@testable import Teras

/// Port Android KategoriTest.
final class KategoriTest: XCTestCase {
    private let bulan = try! binaBulan(Fixtur.data("solat-SGR01-2026-12.json"))
    private func hari(_ d: Int) -> WaktuHari { bulan.first { $0.tarikh == String(format: "2026-12-%02d", d) }! }

    func testSelepasZohorFadhilatKemudianIkhtiar() {
        let h = hari(2), zohor = h.pada(.zohor)
        let r = kategoriSemasa(h, kini: zohor + 60, semalam: hari(1), esok: hari(3))!
        XCTAssertEqual(r.kategori, .fadhilat)
        XCTAssertEqual(r.tamat, zohor + 15 * 60)
        XCTAssertEqual(kategoriSemasa(h, kini: zohor + 16 * 60, semalam: nil, esok: nil)?.kategori, .ikhtiar)
    }

    func testSebelumAsarKarahahDanTahrim() {
        let h = hari(2), asar = h.pada(.asar)
        XCTAssertEqual(kategoriSemasa(h, kini: asar - 600, semalam: nil, esok: nil)?.kategori, .karahah)
        XCTAssertEqual(kategoriSemasa(h, kini: asar - 120, semalam: nil, esok: nil)?.kategori, .tahrim)
    }

    func testAntaraSyurukDanZohorTiadaKategori() {
        let h = hari(2)
        XCTAssertNil(kategoriSemasa(h, kini: h.pada(.syuruk) + 600, semalam: nil, esok: nil))
    }

    func testSepertigaMalamDuaPertigaSelepasMaghrib() {
        let h = hari(2)
        let kini = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 2, hour: 21))!
        let j = sepertigaMalam(h, kini: kini, semalam: hari(1), esok: hari(3))
        let jumlah = hari(3).pada(.subuh).timeIntervalSince(h.pada(.maghrib))
        XCTAssertEqual(j.subuh, hari(3).pada(.subuh))
        XCTAssertEqual(j.dari, hari(3).pada(.subuh) - jumlah / 3)
    }
}
