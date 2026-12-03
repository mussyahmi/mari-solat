import XCTest
@testable import Teras

final class TindakanTest: XCTestCase {
    func testTogolSolatTambahDanBuangMengikutSusunanSlot() throws {
        let a = try togolSolat(nil, .asar)
        XCTAssertEqual(a.solat, ["asar"])
        let b = try togolSolat(a, .subuh)
        XCTAssertEqual(b.solat, ["subuh", "asar"])
        XCTAssertEqual(try togolSolat(b, .zohor).solat, ["subuh", "zohor", "asar"])
        XCTAssertEqual(try togolSolat(b, .subuh).solat, ["asar"])
        XCTAssertEqual(try togolSolat(a, .asar).solat, [])
    }

    func testZohorKemudianSubuhTulisMengikutSlot() throws {
        let l = try togolSolat(try togolSolat(nil, .zohor), .subuh)
        XCTAssertEqual(l.solat, ["subuh", "zohor"])
    }

    func testTogolSolatMengekalkanMedanLain() throws {
        XCTAssertEqual(try togolSolat(LogHari(jumlah: 2, solat: ["subuh"]), .zohor).jumlah, 2)
    }

    func testTogolSolatTolakBukanFardu() {
        XCTAssertThrowsError(try togolSolat(nil, .syuruk))
    }

    func testTogolZikirLogKosongTulisLimaSlot() throws {
        let l = try togolZikir(nil, .subuh, "z1", ["z1", "z2", "z3", "z4"])
        XCTAssertEqual(l.slot!["subuh"], ["z1"])
        XCTAssertEqual(Set(l.slot!.keys), Set(SLOT))
        XCTAssertEqual(l.slot!["isyak"], [])
        XCTAssertEqual(l.n, 4)
    }

    func testTogolZikirBuangDanKekalSlotLain() throws {
        let ids = ["z1", "z2"]
        var l = try togolZikir(nil, .subuh, "z1", ids)
        l = try togolZikir(l, .subuh, "z2", ids)
        l = try togolZikir(l, .isyak, "z1", ids)
        XCTAssertEqual(l.slot!["subuh"], ["z1", "z2"])
        l = try togolZikir(l, .subuh, "z1", ids)
        XCTAssertEqual(l.slot!["subuh"], ["z2"])
        XCTAssertEqual(l.slot!["isyak"], ["z1"])
    }

    func testTogolZikirBuangIdYangTiadaDalamSenarai() throws {
        let asal = LogHari(slot: ["subuh": ["lama", "z1"], "zohor": ["lama"]], n: 3)
        let l = try togolZikir(asal, .asar, "z1", ["z1", "z2"])
        XCTAssertEqual(l.slot!["subuh"], ["lama", "z1"])
        XCTAssertEqual(l.slot!["asar"], ["z1"])
        XCTAssertEqual(l.n, 2)
        let m = try togolZikir(asal, .subuh, "z2", ["z1", "z2"])
        XCTAssertEqual(m.slot!["subuh"], ["z1", "z2"])
    }

    func testTogolZikirTolakBukanFardu() {
        XCTAssertThrowsError(try togolZikir(nil, .imsak, "z", ["z"]))
    }

    func testOverlayLogEfektif() {
        let pelayan = LogHari(solat: ["subuh", "zohor"])
        let tunda = LogHari(solat: ["subuh"])
        XCTAssertEqual(logEfektif(pelayan, tunda), tunda)
        XCTAssertEqual(logEfektif(pelayan, nil), pelayan)
    }

    func testOverlayDibersihkanSelepasBerjaya() {
        let a = LogHari(solat: ["subuh"])
        let b = LogHari(solat: ["subuh", "asar"])
        XCTAssertEqual(bersihkanTertunda(["k": a], "k", a), [:])
        XCTAssertEqual(bersihkanTertunda(["k": b], "k", a), ["k": b])
    }

    func testSenarioWebTandaZohorTidakDipadam() throws {
        let selepasWeb = LogHari(solat: ["subuh", "zohor"])
        let hasil = try togolSolat(logEfektif(selepasWeb, nil), .asar)
        XCTAssertEqual(hasil.solat, ["subuh", "zohor", "asar"])
    }

    func testUbahJumlahLantaiSifar() {
        XCTAssertEqual(ubahJumlah(LogHari(jumlah: 1), -3).jumlah, 0)
        XCTAssertEqual(ubahJumlah(nil, 1).jumlah, 1)
        XCTAssertEqual(ubahJumlah(LogHari(jumlah: 2), 1).jumlah, 3)
    }

    func testTogolSelesai() {
        XCTAssertEqual(togolSelesai(nil).selesai, true)
        XCTAssertEqual(togolSelesai(LogHari(selesai: true)).selesai, false)
    }

    func testTarikhHariIniMyt() {
        // 17:00 UTC pada 1 Dis = 01:00 MYT pada 2 Dis
        let kini = Date(timeIntervalSince1970: 1_796_144_400) // 2026-12-01T17:00:00Z
        XCTAssertEqual(tarikhMyt(kini), "2026-12-02")
    }

    func testTahunDimuat() {
        XCTAssertEqual(tahunDimuat("2025-11-03", "2026-12-02"), [2025, 2026])
        XCTAssertEqual(tahunDimuat("2026-12-02", "2026-12-02"), [2026])
    }

    func testRingkasHari() {
        XCTAssertNil(ringkasHari([.tiada]))
        XCTAssertEqual(ringkasHari([.penuh, .qada(2), .tiada]), 1.0)
        XCTAssertEqual(ringkasHari([.penuh, .separa(0.9)]), 0.5)
        XCTAssertEqual(ringkasHari([.terlepas, .kosong]), 0.0)
    }
}
