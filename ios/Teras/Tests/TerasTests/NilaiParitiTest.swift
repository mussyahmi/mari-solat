import XCTest
@testable import Teras

final class NilaiParitiTest: XCTestCase {
    private func peta(_ x: Any?) -> [String: Any] { x as! [String: Any] }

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

    private func samaPetak(_ nama: String, _ tarikh: String, _ jangka: Petak, _ sebenar: Petak?) {
        if case .separa(let a) = jangka, case .separa(let b)? = sebenar {
            XCTAssertEqual(a, b, accuracy: 1e-9, "\(nama) \(tarikh)")
        } else {
            XCTAssertEqual(jangka, sebenar, "\(nama) \(tarikh)")
        }
    }

    func testSemuaKesFixturSamaDenganWeb() throws {
        let root = peta(try JSONSerialization.jsonObject(with: Fixtur.data("amalan.json")))
        let hariIni = root["hariIni"] as! String
        let kes = root["kes"] as! [[String: Any]]
        XCTAssertEqual(kes.count, 11)
        let hijri = Hijri(ofset: 0)
        var disemak = 0
        for o in kes {
            let nama = o["nama"] as! String
            let am = peta(o["amalan"])
            let a = Amalan.dariPeta(id: am["id"] as! String, am)
            var log: LogTahun = [:]
            for (t, v) in peta(o["log"]) { log[t] = LogHari.dariPeta(peta(v)) }
            let dari = o["dari"] as! String
            let hingga = o["hingga"] as! String
            let jangka = peta(o["jangka"])
            let uzur = (o["uzur"] as! [Any]).map { x -> Uzur in
                let u = peta(x)
                return Uzur(id: u["id"] as! String, jenis: u["jenis"] as! String,
                            mula: u["mula"] as! String, tamat: u["tamat"] as! String)
            }
            let hasil = nilai(a, log, dari: dari, hingga: hingga, hariIni: hariIni, hijri: hijri, uzur: uzur)

            let jp = peta(jangka["petak"])
            XCTAssertEqual(Set(jp.keys), Set(hasil.petak.keys), "\(nama) kunci petak")
            for (t, v) in jp { samaPetak(nama, t, petak(v), hasil.petak[t]); disemak += 1 }

            var jb: [String: Int] = [:]
            for (t, v) in peta(jangka["bakiMasuk"]) { jb[t] = (v as! NSNumber).intValue }
            XCTAssertEqual(jb, hasil.bakiMasuk, "\(nama) bakiMasuk")

            let bs = (jangka["bakiSebelumHariIni"] as! NSNumber).intValue
            XCTAssertEqual(bs, bakiSebelum(a, log, hariIni, hariIni: hariIni, hijri: hijri), "\(nama) bakiSebelum")
        }
        print("KES \(kes.count) PETAK \(disemak)")
    }

    func testKePetaTanpaNull() {
        XCTAssertEqual(LogHari().kePeta().count, 0)
        let p = LogHari(jumlah: 3).kePeta()
        XCTAssertEqual(Set(p.keys), ["jumlah"])
        XCTAssertEqual(p["jumlah"] as? Int, 3)
    }

    func testCadanganBetul() {
        let c = cadangan(hariIni: "2026-12-02", bahasa: "ms")
        XCTAssertEqual(c.map(\.nama), ["Solat 5 waktu", "Zikir selepas solat", "Membaca Al-Quran"])
        XCTAssertEqual(c.map(\.warna), [2, 1, 0])
        XCTAssertEqual(c[1].item!.map(\.nama), ["Subhanallah 33x", "Alhamdulillah 33x", "Allahu Akbar 33x", "Ayatul Kursi"])
        XCTAssertEqual(cadangan(hariIni: "2026-12-02", bahasa: "en")[2].nama, "Reading the Quran")
        XCTAssertTrue(c.allSatisfy { $0.id == "" })
        XCTAssertEqual(unitPapar("muka surat", bahasa: "en"), "pages")
        XCTAssertEqual(unitPapar("muka surat", bahasa: "en", n: 1), "page")
    }

    func testSusunAmalan() {
        let s = [
            Amalan(id: "a", nama: "a", jenis: "sasaran", mula: "2026-01-01", susunan: 0),
            Amalan(id: "b", nama: "b", jenis: "zikir", mula: "2026-01-01", susunan: 5),
            Amalan(id: "c", nama: "c", jenis: "solat", mula: "2026-01-01", susunan: 9),
            Amalan(id: "d", nama: "d", jenis: "zikir", mula: "2026-01-01", susunan: 1),
        ]
        XCTAssertEqual(susunAmalan(s).map(\.id), ["c", "d", "b", "a"])
    }

    func testAdalahLalaiDanQuran() {
        XCTAssertTrue(adalahQuran(Amalan(id: "", nama: "Baca QURan", jenis: "sasaran", mula: "x", susunan: 0)))
        XCTAssertFalse(adalahQuran(Amalan(id: "", nama: "Baca QURan", jenis: "zikir", mula: "x", susunan: 0)))
        XCTAssertTrue(adalahLalai(Amalan(id: "", nama: "x", jenis: "solat", mula: "x", susunan: 0)))
        XCTAssertFalse(adalahLalai(Amalan(id: "", nama: "x", jenis: "sasaran", mula: "x", susunan: 0)))
    }

    func testKadarZikirDanSlotLengkap() {
        let l = LogHari(slot: ["subuh": ["a", "b"], "zohor": ["a"]], n: 2)
        XCTAssertEqual(kadarZikir(l, 4), 3.0 / 10.0, accuracy: 1e-12)
        XCTAssertEqual(kadarZikir(nil, 4), 0)
        XCTAssertEqual(kadarZikir(l, 0), 0)
        XCTAssertTrue(slotLengkap(l, "subuh", 4))
        XCTAssertFalse(slotLengkap(l, "zohor", 4))
        XCTAssertFalse(slotLengkap(nil, "subuh", 0))
    }
}
