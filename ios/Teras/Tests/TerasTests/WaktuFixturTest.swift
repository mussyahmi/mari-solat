import XCTest
@testable import Teras

/// Fixtur pariti waktu.json (dijana web, dikongsi dengan Android): kategori, julat seterusnya dan sepertiga malam.
final class WaktuFixturTest: XCTestCase {
    private func peta(_ x: Any?) -> [String: Any] { x as! [String: Any] }
    private func tarikh(_ s: Double) -> Date { Date(timeIntervalSince1970: s) }

    /// Tarikh hanya perlu unik dalam kes; `pada` dibaca daripada epoch.
    private func hari(_ x: Any?, _ tarikh: String) -> WaktuHari? {
        guard let o = x as? [String: Any] else { return nil }
        func d(_ k: String) -> Date { self.tarikh((o[k] as! NSNumber).doubleValue) }
        return WaktuHari(tarikh: tarikh, hijri: "", masa: [
            .subuh: d("subuh"), .syuruk: d("syuruk"), .zohor: d("zohor"),
            .asar: d("asar"), .maghrib: d("maghrib"), .isyak: d("isyak"),
        ])
    }

    func testSemuaKes() throws {
        let root = peta(try JSONSerialization.jsonObject(with: Fixtur.data("waktu.json")))
        var disemak = 0
        for o in root["kes"] as! [[String: Any]] {
            let nama = o["nama"] as! String
            let kini = tarikh((o["kini"] as! NSNumber).doubleValue)
            let semalam = hari(o["semalam"], "semalam"), h = hari(o["hariIni"], "hariIni")!, esok = hari(o["esok"], "esok")
            let j = peta(o["jangka"])

            let semasa = julatSemasa(h, kini: kini, semalam: semalam, esok: esok)
            if let e = j["semasa"] as? [String: Any] {
                XCTAssertEqual(semasa?.waktu.rawValue, e["nama"] as? String, nama)
                XCTAssertEqual(semasa?.dari.timeIntervalSince1970, (e["mula"] as! NSNumber).doubleValue, nama)
                XCTAssertEqual(semasa?.ke.timeIntervalSince1970, (e["tamat"] as! NSNumber).doubleValue, nama)
            } else {
                XCTAssertNil(semasa, nama)
            }

            let kat = kategoriSemasa(h, kini: kini, semalam: semalam, esok: esok)
            XCTAssertEqual(kat?.kategori.rawValue.lowercased(), j["kategori"] as? String, nama)
            if let semasa, let julat = j["julat"] as? [String: Any] {
                for (k, w) in julatKategori(mula: semasa.dari, tamat: semasa.ke) {
                    let e = peta(julat[k.rawValue.lowercased()])
                    XCTAssertEqual(w.dari.timeIntervalSince1970, (e["dari"] as! NSNumber).doubleValue, "\(nama) \(k)")
                    XCTAssertEqual(w.ke.timeIntervalSince1970, (e["ke"] as! NSNumber).doubleValue, "\(nama) \(k)")
                }
            } else {
                XCTAssertNil(j["julat"] as? [String: Any], nama)
            }

            let sterus = julatSeterusnya(h, kini: kini, semalam: semalam, esok: esok)
            if let e = j["seterusnya"] as? [String: Any] {
                XCTAssertEqual(sterus?.waktu.rawValue, e["nama"] as? String, nama)
                XCTAssertEqual(sterus?.mula.timeIntervalSince1970, (e["mula"] as! NSNumber).doubleValue, nama)
            } else {
                XCTAssertNil(sterus, nama)
            }

            let m = sepertigaMalam(h, kini: kini, semalam: semalam, esok: esok)
            let s = peta(j["sepertiga"])
            XCTAssertEqual(m.maghrib.timeIntervalSince1970, (s["maghrib"] as! NSNumber).doubleValue, nama)
            XCTAssertEqual(m.subuh.timeIntervalSince1970, (s["subuh"] as! NSNumber).doubleValue, nama)
            XCTAssertEqual(m.dari.timeIntervalSince1970, (s["dari"] as! NSNumber).doubleValue, accuracy: 0.5, nama)
            disemak += 1
        }
        XCTAssertGreaterThanOrEqual(disemak, 12)
    }
}
