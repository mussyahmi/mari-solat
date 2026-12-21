import XCTest
@testable import Teras

final class TeksJadualTest: XCTestCase {
    private func peta(_ x: Any?) -> [String: Any] { x as! [String: Any] }

    private func jadual(_ x: Any?) -> Jadual? {
        guard let o = x as? [String: Any] else { return nil }
        switch o["jenis"] as! String {
        case "harian": return .harian
        case "hari": return .hari(o["hari"] as! [Int])
        case "hijri": return .hijriTarikh(o["tarikh"] as! [Int])
        default: return .syawal
        }
    }

    private func isiTemplat(_ t: String, _ x: String) -> String { t.replacingOccurrences(of: "{}", with: x) }

    private func teks(_ j: Jadual?, kata k: [String: Any]) -> String {
        let hari = k["hari"] as! [String]
        return teksJadual(
            j,
            setiapHari: k["setiapHari"] as! String,
            namaHari: { hari[$0] },
            hijri: { self.isiTemplat(k["hijri"] as! String, $0) },
            syawal: { self.isiTemplat(k["syawal"] as! String, String($0)) }
        )
    }

    func testSemuaKesFixturSamaDenganWeb() throws {
        let root = peta(try JSONSerialization.jsonObject(with: Fixtur.data("jadual.json")))
        let kata = peta(root["kata"])
        var disemak = 0
        for o in root["kes"] as! [[String: Any]] {
            let k = peta(kata[o["bahasa"] as! String])
            XCTAssertEqual(teks(jadual(o["jadual"]), kata: k), o["jangka"] as? String, o["nama"] as! String)
            disemak += 1
        }
        XCTAssertGreaterThanOrEqual(disemak, 22)
    }

    /// Kata dalam Localizable.strings aplikasi mesti sama dengan kata web dalam fixtur.
    func testRentetanAplikasiSamaDenganKataWeb() throws {
        let kata = peta(peta(try JSONSerialization.jsonObject(with: Fixtur.data("jadual.json")))["kata"])
        let akar = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("MariSolat/Resources")
        for b in ["ms", "en"] {
            let fail = akar.appendingPathComponent("\(b).lproj/Localizable.strings")
            let isi = try String(contentsOf: fail, encoding: .utf8)
            func nilai(_ kunci: String) -> String {
                let re = try! NSRegularExpression(pattern: "^\"\(NSRegularExpression.escapedPattern(for: kunci))\" = \"(.*)\";$",
                                                  options: .anchorsMatchLines)
                let m = re.firstMatch(in: isi, range: NSRange(isi.startIndex..., in: isi))!
                return String(isi[Range(m.range(at: 1), in: isi)!])
            }
            let k = peta(kata[b])
            XCTAssertEqual(nilai("jejak_jadual_setiap_hari"), k["setiapHari"] as? String, b)
            XCTAssertEqual(nilai("jejak_jadual_hijri").replacingOccurrences(of: "%1$@", with: "{}"), k["hijri"] as? String, b)
            XCTAssertEqual(nilai("jejak_jadual_syawal").replacingOccurrences(of: "%1$ld", with: "{}"), k["syawal"] as? String, b)
            XCTAssertEqual((0..<7).map { nilai("nama_hari.\($0)") }, k["hari"] as? [String], b)
        }
    }
}
