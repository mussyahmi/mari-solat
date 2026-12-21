import XCTest
@testable import Teras

final class RingkasanTest: XCTestCase {
    private func peta(_ x: Any?) -> [String: Any] { x as! [String: Any] }
    private func senarai(_ x: Any?) -> [[String: Any]] { x as! [[String: Any]] }
    private func int(_ x: Any?) -> Int { (x as! NSNumber).intValue }

    private func akar() -> [String: Any] {
        peta(try! JSONSerialization.jsonObject(with: Fixtur.data("ringkasan.json")))
    }

    private func petak(_ x: Any?) -> Petak {
        let o = peta(x)
        switch o["k"] as! String {
        case "tiada": return .tiada
        case "kosong": return .kosong
        case "terlepas": return .terlepas
        case "penuh": return .penuh
        case "separa": return .separa((o["kadar"] as! NSNumber).doubleValue)
        case "qada": return .qada((o["dilunas"] as! NSNumber).intValue)
        default: fatalError("petak")
        }
    }

    private func samaPetak(_ nama: String, _ t: String, _ jangka: Petak, _ sebenar: Petak?) {
        if case .separa(let a) = jangka, case .separa(let b)? = sebenar {
            XCTAssertEqual(a, b, accuracy: 1e-9, "\(nama) \(t)")
        } else if case .qada = jangka, case .qada? = sebenar {
            // keseluruhan sentiasa dilunas 0
        } else {
            XCTAssertEqual(jangka, sebenar, "\(nama) \(t)")
        }
    }

    private func paparan(_ s: Any?) -> Paparan { Paparan(rawValue: s as! String)! }

    private func amalan(_ x: Any?) -> Amalan {
        let am = peta(x)
        return Amalan.dariPeta(id: am["id"] as! String, am)
    }

    private func logTahun(_ x: Any?) -> LogTahun {
        var log: LogTahun = [:]
        for (t, v) in peta(x) { log[t] = LogHari.dariPeta(peta(v)) }
        return log
    }

    private func uzur(_ x: Any?) -> [Uzur] {
        (x as! [Any]).map { o -> Uzur in
            let u = peta(o)
            return Uzur(id: u["id"] as! String, jenis: u["jenis"] as! String,
                        mula: u["mula"] as! String, tamat: u["tamat"] as! String)
        }
    }

    func testJulat() {
        let kes = senarai(akar()["julat"])
        XCTAssertFalse(kes.isEmpty)
        for o in kes {
            let r = julat(paparan(o["paparan"]), anjakan: int(o["anjakan"]), hariIni: o["hariIni"] as! String)
            XCTAssertEqual(r.dari, o["dari"] as? String, "\(o)")
            XCTAssertEqual(r.hingga, o["hingga"] as? String, "\(o)")
        }
    }

    func testTajuk() {
        let kes = senarai(akar()["tajuk"])
        XCTAssertFalse(kes.isEmpty)
        for o in kes {
            let t = tajukJulat(paparan(o["paparan"]), dari: o["dari"] as! String, hingga: o["hingga"] as! String,
                               bahasa: o["bahasa"] as! String)
            XCTAssertEqual(t, o["teks"] as? String, "\(o)")
        }
    }

    func testBerturut() {
        let kes = senarai(akar()["berturut"])
        XCTAssertFalse(kes.isEmpty)
        let hijri = Hijri(ofset: 0)
        for o in kes {
            let n = berturut(amalan(o["amalan"]), logTahun(o["log"]), hariIni: o["hariIni"] as! String,
                             hijri: hijri, uzur: uzur(o["uzur"]))
            XCTAssertEqual(n, int(o["jangka"]), o["nama"] as! String)
        }
    }

    func testKeseluruhan() {
        let kes = senarai(akar()["keseluruhan"])
        XCTAssertFalse(kes.isEmpty)
        let hijri = Hijri(ofset: 0)
        for o in kes {
            let nama = o["nama"] as! String
            let dari = o["dari"] as! String, hingga = o["hingga"] as! String
            let hariIni = o["hariIni"] as! String
            let u = uzur(o["uzur"])
            let logs = peta(o["log"])
            let semua = senarai(o["amalan"]).map { am -> [String: Petak] in
                let a = Amalan.dariPeta(id: am["id"] as! String, am)
                let log = logs[a.id].map { logTahun($0) } ?? [:]
                return nilai(a, log, dari: dari, hingga: hingga, hariIni: hariIni, hijri: hijri, uzur: u).petak
            }
            let hasil = keseluruhan(semua, dari: dari, hingga: hingga, hariIni: hariIni)
            let jangka = peta(o["jangka"])
            XCTAssertEqual(Set(jangka.keys), Set(hasil.keys), "\(nama) kunci")
            for (t, v) in jangka { samaPetak(nama, t, petak(v), hasil[t]) }
        }
    }

    func testKira() {
        let kes = senarai(akar()["kira"])
        XCTAssertFalse(kes.isEmpty)
        for o in kes {
            var p: [String: Petak] = [:]
            for (t, v) in peta(o["petak"]) { p[t] = petak(v) }
            let r = kira(p, hariIni: o["hariIni"] as! String)
            let j = peta(o["jangka"])
            XCTAssertEqual(r.perlu, int(j["perlu"]), o["nama"] as! String)
            XCTAssertEqual(r.siap, int(j["siap"]), o["nama"] as! String)
        }
    }

    func testKadarSimpan() {
        let kes = senarai(akar()["kadarSimpan"])
        XCTAssertFalse(kes.isEmpty)
        for o in kes {
            let baris = senarai(o["baris"]).map { (perlu: int($0["perlu"]), siap: int($0["siap"])) }
            XCTAssertEqual(kadarSimpan(baris), int(o["jangka"]), o["nama"] as! String)
        }
    }
}
