import XCTest
@testable import Teras

final class UzurTest: XCTestCase {
    private func peta(_ x: Any?) -> [String: Any] { x as! [String: Any] }

    private func uzur(_ x: Any?) -> Uzur {
        let o = peta(x)
        return Uzur(id: o["id"] as? String ?? "", jenis: o["jenis"] as! String,
                    mula: o["mula"] as! String, tamat: o["tamat"] as! String)
    }

    func testSemuaKesFixturSamaDenganWeb() throws {
        let root = peta(try JSONSerialization.jsonObject(with: Fixtur.data("uzur.json")))
        let hariIni = root["hariIni"] as! String
        var disemak = 0

        for o in root["tamatLalai"] as! [[String: Any]] {
            XCTAssertEqual(tamatLalai(o["jenis"] as! String, o["mula"] as! String), o["jangka"] as? String)
            disemak += 1
        }
        for o in root["sah"] as! [[String: Any]] {
            XCTAssertEqual(sahUzur(uzur(o["u"]), hariIni: hariIni), o["jangka"] as? Bool, "\(o["u"]!)")
            disemak += 1
        }
        for o in root["bertindih"] as! [[String: Any]] {
            let sedia = (o["sedia"] as! [Any]).map(uzur)
            let hasil = bertindih(sedia, uzur(o["baru"]))
            XCTAssertEqual(Set(hasil), Set(o["jangka"] as! [String]), o["nama"] as! String)
            disemak += 1
        }
        for o in root["tamatAwal"] as! [[String: Any]] {
            let hasil = tamatAwal(uzur(o["u"]), hariIni: hariIni)
            if let j = o["jangka"], !(j is NSNull) { XCTAssertEqual(hasil, uzur(j), o["nama"] as! String) }
            else { XCTAssertNil(hasil, o["nama"] as! String) }
            disemak += 1
        }
        for o in root["hariSelepasUzur"] as! [[String: Any]] {
            let sedia = (o["senarai"] as! [Any]).map(uzur)
            let hasil = hariSelepasUzur(sedia, o["s"] as! String)?.id
            XCTAssertEqual(hasil, o["jangka"] as? String, o["nama"] as! String)
            disemak += 1
        }
        XCTAssertGreaterThan(disemak, 15)
    }

    func testUzurPadaDanPemalar() {
        let s = [Uzur(id: "a", jenis: "haid", mula: "2026-12-01", tamat: "2026-12-07")]
        XCTAssertEqual(uzurPada(s, "2026-12-07")?.id, "a")
        XCTAssertNil(uzurPada(s, "2026-12-08"))
        XCTAssertEqual(PANJANG_LALAI["haid"], 7)
        XCTAssertEqual(PANJANG_LALAI["nifas"], 40)
        XCTAssertEqual(PANJANG_MAKS, 60)
    }

    func testTunjukButangUzur() {
        XCTAssertTrue(tunjukButangUzur(sembunyi: false, hariDalamRekod: false))
        XCTAssertTrue(tunjukButangUzur(sembunyi: false, hariDalamRekod: true))
        XCTAssertFalse(tunjukButangUzur(sembunyi: true, hariDalamRekod: false))
        XCTAssertTrue(tunjukButangUzur(sembunyi: true, hariDalamRekod: true))
    }
}
