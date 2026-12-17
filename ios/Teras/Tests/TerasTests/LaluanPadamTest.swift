import XCTest
@testable import Teras

final class LaluanPadamTest: XCTestCase {
    func testSusunanLaluan() {
        let l = laluanPadam(uid: "u1", amalanIds: ["a", "b"],
                            tahunPerAmalan: ["a": ["2025", "2026"], "b": ["2026"]],
                            uzurIds: ["z1", "z2"],
                            lain: ["aliases/x", "fcm_tokens/t1"])
        XCTAssertEqual(l.last, "users/u1")
        for id in ["a", "b"] {
            let doc = l.firstIndex(of: "users/u1/amalan/\(id)")
            XCTAssertNotNil(doc)
            for t in l.filter({ $0.hasPrefix("users/u1/amalan/\(id)/tahun/") }) {
                XCTAssertLessThan(l.firstIndex(of: t)!, doc!)
            }
        }
        XCTAssertEqual(l.filter { $0.hasPrefix("users/u1/amalan/a/tahun/") }.count, 2)
        func i(_ s: String) -> Int { l.firstIndex(of: s)! }
        XCTAssertLessThan(i("users/u1/amalan/b"), i("users/u1/qada/counts"))
        XCTAssertLessThan(i("users/u1/amalan/b"), i("users/u1/uzur/z1"))
        XCTAssertLessThan(i("users/u1/uzur/z2"), i("users/u1/qada/counts"))
        XCTAssertLessThan(i("users/u1/qada/counts"), i("users/u1/moderation/daily"))
        XCTAssertLessThan(i("users/u1/moderation/daily"), i("aliases/x"))
        XCTAssertLessThan(i("fcm_tokens/t1"), i("users/u1"))
    }

    func testKunciBulan() {
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 2, hour: 12))!
        let k = kunciBulan(d)
        XCTAssertEqual(k.count, 26)
        XCTAssertEqual(k.first, "2027-01")
        XCTAssertEqual(k[1], "2026-12")
        XCTAssertEqual(k.last, "2024-12")
        XCTAssertEqual(k[12], "2026-01")
    }

    func testKunciBulanHujungBulan() {
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 3, day: 31, hour: 12))!
        XCTAssertEqual(kunciBulan(d, bilangan: 2), ["2026-04", "2026-03", "2026-02", "2026-01"])
    }

    func testKeadaanKekalJikaPenggunaSama() {
        XCTAssertEqual(keadaanUntuk(.akaunKekal, uidPadam: "A", uidSemasa: "A"), .akaunKekal)
    }

    func testKeadaanDisetSemulaJikaPenggunaBerbeza() {
        for k in [KeadaanPadam.akaunKekal, .gagal, .siap] {
            XCTAssertEqual(keadaanUntuk(k, uidPadam: "A", uidSemasa: "B"), .sedia)
        }
    }

    func testBelumLogMasukSiapKekal() {
        XCTAssertEqual(keadaanUntuk(.siap, uidPadam: "A", uidSemasa: nil), .siap)
    }
}
