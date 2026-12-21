import XCTest
@testable import Teras

/// Peraturan kiraan tasbih (app/tasbih/page.tsx web) dan senarai zikir sebenar aplikasi.
final class TasbihTest: XCTestCase {
    private var url: URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("MariSolat/Resources/tasbih.json")
    }

    private func senarai() throws -> [PresetTasbih] { try muatPreset(Data(contentsOf: url)) }

    func testLapanPresetBebasTerakhir() throws {
        let p = try senarai()
        XCTAssertEqual(p.count, 8)
        XCTAssertEqual(p.first?.id, "selawat")
        XCTAssertEqual(p.last?.id, "bebas")
        XCTAssertEqual(p.last?.target, 0)
        XCTAssertNil(p.last?.arabic)
    }

    func testTiadaSengkangPanjang() throws {
        XCTAssertFalse(try String(contentsOf: url, encoding: .utf8).contains("\u{2014}"))
    }

    func testPusinganLengkapPadaKetikanTepat() throws {
        let p = try senarai()
        var k = KeadaanTasbih(aktif: "subhanallah")
        for i in 1...32 {
            XCTAssertFalse(k.tambah(presets: p), "ketik \(i)")
            XCTAssertEqual(k.kiraan["subhanallah"], i)
        }
        XCTAssertTrue(k.tambah(presets: p))
        XCTAssertEqual(k.kiraan["subhanallah"], 0)
        XCTAssertEqual(k.pusingan["subhanallah"], 1)
        XCTAssertFalse(k.tambah(presets: p))
        XCTAssertEqual(k.kiraan["subhanallah"], 1)
    }

    func testTolakTidakKurangDariSifar() {
        var k = KeadaanTasbih()
        k.tolak()
        XCTAssertEqual(k.kiraan["selawat", default: 0], 0)
        k.kiraan["selawat"] = 2
        k.tolak()
        XCTAssertEqual(k.kiraan["selawat"], 1)
    }

    func testKosongkanHanyaYangAktif() {
        var k = KeadaanTasbih(aktif: "selawat")
        k.kiraan = ["selawat": 5, "bebas": 9]
        k.pusingan = ["selawat": 2, "bebas": 1]
        k.kosongkan()
        XCTAssertEqual(k.kiraan["selawat"], 0)
        XCTAssertEqual(k.pusingan["selawat"], 0)
        XCTAssertEqual(k.kiraan["bebas"], 9)
        XCTAssertEqual(k.pusingan["bebas"], 1)
    }

    func testBebasTidakPernahLengkap() throws {
        let p = try senarai()
        var k = KeadaanTasbih(aktif: "bebas")
        for _ in 0..<500 { XCTAssertFalse(k.tambah(presets: p)) }
        XCTAssertEqual(k.kiraan["bebas"], 500)
        XCTAssertEqual(k.pusingan["bebas", default: 0], 0)
    }

    func testPulihNilBukanJsonDanKosong() {
        XCTAssertEqual(KeadaanTasbih.pulih(nil), KeadaanTasbih())
        XCTAssertEqual(KeadaanTasbih.pulih(Data("bukan json {".utf8)), KeadaanTasbih())
        XCTAssertEqual(KeadaanTasbih.pulih(Data("[1,2]".utf8)), KeadaanTasbih())
        XCTAssertEqual(KeadaanTasbih.pulih(Data("{\"counts\":\"x\"}".utf8)), KeadaanTasbih())
        XCTAssertEqual(KeadaanTasbih().aktif, "selawat")
    }

    func testPulihBentukWebDanBulatBalik() throws {
        let web = #"{"active":"bebas","counts":{"bebas":7},"cycles":{"selawat":2}}"#
        let k = KeadaanTasbih.pulih(Data(web.utf8))
        XCTAssertEqual(k.aktif, "bebas")
        XCTAssertEqual(k.kiraan, ["bebas": 7])
        XCTAssertEqual(k.pusingan, ["selawat": 2])
        XCTAssertEqual(KeadaanTasbih.pulih(try k.kod()), k)
        // Medan hilang: guna lalai, seperti web.
        XCTAssertEqual(KeadaanTasbih.pulih(Data(#"{"active":"bebas"}"#.utf8)).kiraan, [:])
    }

    func testIdAktifTidakDikenaliKembaliKePertama() throws {
        let p = try senarai()
        let data = Data(#"{"active":"hilang","counts":{"hilang":4}}"#.utf8)
        let k = KeadaanTasbih.pulih(data, presets: p)
        XCTAssertEqual(k.aktif, "selawat")
        XCTAssertEqual(k.kiraan["hilang"], 4)
        XCTAssertEqual(KeadaanTasbih.pulih(Data(#"{"active":"bebas"}"#.utf8), presets: p).aktif, "bebas")
    }
}
