import XCTest
@testable import Teras

final class UrusTest: XCTestCase {
    private func draf(_ jenis: String) -> DrafAmalan {
        DrafAmalan(nama: "  Tahajud  ", jenis: jenis, sasaran: 3, unit: "  ", item: [ItemZikir(id: "z1", nama: "Selawat")],
                   jadual: .hijriTarikh([13, 15]), mula: "2026-12-01", warna: 4)
    }

    func testBaruLalai() {
        let d = DrafAmalan.baru(hariIni: "2026-12-21", unitLalai: "muka surat")
        XCTAssertEqual(d.jenis, "sasaran"); XCTAssertEqual(d.sasaran, 1)
        XCTAssertEqual(d.unit, "muka surat"); XCTAssertEqual(d.mula, "2026-12-21")
        XCTAssertNil(d.warna); XCTAssertEqual(d.jadual, .hari([1, 4]))
        XCTAssertFalse(sahDraf(d)) // nama kosong
    }

    func testSasaranDokumen() {
        let a = amalanDariDraf(draf("sasaran"), id: "x", susunan: 5, unitGanti: "kali")
        XCTAssertEqual(a.kePeta().keys.sorted(), ["jenis", "mula", "nama", "sasaran", "susunan", "unit", "warna"])
        XCTAssertEqual(a.nama, "Tahajud"); XCTAssertEqual(a.unit, "kali"); XCTAssertEqual(a.sasaran, 3)
        XCTAssertEqual(a.susunan, 5); XCTAssertEqual(a.warna, 4)
    }

    func testZikirDokumen() {
        let a = amalanDariDraf(draf("zikir"), id: "x", susunan: 1, unitGanti: "kali")
        XCTAssertEqual(a.kePeta().keys.sorted(), ["item", "jenis", "mula", "nama", "susunan", "warna"])
        XCTAssertEqual(a.item, [ItemZikir(id: "z1", nama: "Selawat")])
    }

    func testJadualDokumen() {
        let a = amalanDariDraf(draf("jadual"), id: "x", susunan: 1, unitGanti: "kali")
        XCTAssertEqual(a.kePeta().keys.sorted(), ["jadual", "jenis", "mula", "nama", "susunan", "warna"])
        let j = a.kePeta()["jadual"] as? [String: Any]
        XCTAssertEqual(j?["jenis"] as? String, "hijri"); XCTAssertEqual(j?["tarikh"] as? [Int], [13, 15])
    }

    func testSolatDokumenTanpaMedanLain() {
        var d = draf("solat"); d.warna = nil
        let a = amalanDariDraf(d, id: "x", susunan: 8, unitGanti: "kali")
        // Warna disimpan sekarang (susunan 8, seperti web) supaya menyusun semula tidak menukarnya.
        XCTAssertEqual(a.kePeta().keys.sorted(), ["jenis", "mula", "nama", "susunan", "warna"])
        XCTAssertEqual(a.warna, 8)
    }

    func testUbahKekalkanQuranDanPenanda() {
        let asal = Amalan(id: "q", nama: "Quran", jenis: "sasaran", sasaran: 1, unit: "muka surat",
                          penanda: Penanda(surah: 2, ayat: 5), quran: true, warna: 0, mula: "2026-01-01", susunan: 2)
        let a = amalanDariDraf(DrafAmalan.dari(asal, unitLalai: "x"), id: "q", susunan: 2, unitGanti: "kali", asal: asal)
        XCTAssertEqual(a.quran, true); XCTAssertEqual(a.penanda, Penanda(surah: 2, ayat: 5))
    }

    func testDariAmalanWarnaDalamJulat() {
        let a = Amalan(id: "a", nama: "A", jenis: "sasaran", sasaran: 1, unit: "kali", mula: "2026-01-01", susunan: 8)
        XCTAssertEqual(DrafAmalan.dari(a, unitLalai: "x").warna, 2)
        let b = Amalan(id: "b", nama: "B", jenis: "solat", mula: "2026-01-01", susunan: -3)
        XCTAssertEqual(DrafAmalan.dari(b, unitLalai: "x").warna, 3)
    }

    func testPengesahan() {
        var d = draf("sasaran")
        XCTAssertTrue(sahDraf(d))
        d.sasaran = 0; XCTAssertFalse(sahDraf(d))
        d.sasaran = nil; XCTAssertFalse(sahDraf(d))
        d = draf("zikir"); d.item = []; XCTAssertFalse(sahDraf(d))
        d = draf("jadual"); d.jadual = .hari([]); XCTAssertFalse(sahDraf(d))
        d.jadual = .hijriTarikh([]); XCTAssertFalse(sahDraf(d))
        d.jadual = .syawal; XCTAssertTrue(sahDraf(d))
        d.jadual = .harian; XCTAssertTrue(sahDraf(d))
        d = draf("solat"); d.nama = "   "; XCTAssertFalse(sahDraf(d))
        XCTAssertTrue(sahDraf(draf("solat")))
    }

    func testItemZikir() {
        let a = tambahItemZikir([], nama: "  Satu ", id: "1")
        XCTAssertEqual(a, [ItemZikir(id: "1", nama: "Satu")])
        XCTAssertEqual(tambahItemZikir(a, nama: "   ", id: "2"), a)
        let b = tambahItemZikir(a, nama: "Dua", id: "2")
        XCTAssertEqual(alihItemZikir(b, 1, -1).map(\.id), ["2", "1"])
        XCTAssertEqual(alihItemZikir(b, 0, -1), b)
        XCTAssertEqual(alihItemZikir(b, 1, 1), b)
    }

    func testJadualBaruDanTogol() {
        XCTAssertEqual(jadualBaru("hari"), .hari([1, 4]))
        XCTAssertEqual(jadualBaru("hijri"), .hijriTarikh([13, 14, 15]))
        XCTAssertEqual(jadualBaru("syawal"), .syawal)
        XCTAssertEqual(jadualBaru("harian"), .harian)
        XCTAssertEqual(togolNilai([1, 4], 2), [1, 4, 2])
        XCTAssertEqual(togolNilai([1, 4, 2], 4), [1, 2])
    }

    func testSusunanBaru() {
        XCTAssertEqual(susunanBaru([]), 0)
        let s = [Amalan(id: "a", nama: "", jenis: "solat", mula: "x", susunan: -3),
                 Amalan(id: "b", nama: "", jenis: "jadual", mula: "x", susunan: 4)]
        XCTAssertEqual(susunanBaru(s), 5)
        XCTAssertEqual(susunanBaru([s[0]]), 0)
    }

    private func senarai(_ n: [Int]) -> [Amalan] {
        n.enumerated().map { Amalan(id: "a\($0.offset)", nama: "", jenis: "jadual", mula: "x", susunan: $0.element) }
    }

    func testTukarSusunanBiasa() {
        let s = senarai([3, 4, 5])
        XCTAssertEqual(tukarSusunan(s, 1, -1), ["a1": 3, "a0": 4])
        XCTAssertEqual(tukarSusunan(s, 1, 1), ["a1": 5, "a2": 4])
        XCTAssertNil(tukarSusunan(s, 0, -1))
        XCTAssertNil(tukarSusunan(s, 2, 1))
    }

    func testTukarSusunanSamaNombor() {
        let s = senarai([2, 2, 2])
        // naik: a1 -> 2, jiran a0 digerakkan ke 2 - (-1) = 3
        XCTAssertEqual(tukarSusunan(s, 1, -1), ["a1": 2, "a0": 3])
        // turun: jiran a2 digerakkan ke 2 - 1 = 1
        XCTAssertEqual(tukarSusunan(s, 1, 1), ["a1": 2, "a2": 1])
    }

    func testButangSenarai() {
        XCTAssertFalse(bolehNaik(0)); XCTAssertFalse(bolehNaik(2)); XCTAssertTrue(bolehNaik(3))
        XCTAssertFalse(bolehTurun(4, jumlah: 5)); XCTAssertTrue(bolehTurun(3, jumlah: 5))
        let solat = Amalan(id: "s", nama: "S", jenis: "solat", mula: "x", susunan: 0)
        let zikir = Amalan(id: "z", nama: "Z", jenis: "zikir", mula: "x", susunan: 1)
        let quran = Amalan(id: "q", nama: "Membaca Al-Quran", jenis: "sasaran", sasaran: 1, quran: true, mula: "x", susunan: 2)
        let biasa = Amalan(id: "b", nama: "Puasa", jenis: "jadual", mula: "x", susunan: 3)
        XCTAssertTrue(amalanDisemat(solat)); XCTAssertTrue(amalanDisemat(zikir))
        XCTAssertTrue(amalanDisemat(quran)); XCTAssertFalse(amalanDisemat(biasa))
        XCTAssertFalse(bolehPadam(solat)); XCTAssertFalse(bolehPadam(zikir))
        XCTAssertFalse(bolehPadam(quran)); XCTAssertTrue(bolehPadam(biasa))
    }

    func testUbahTanpaUnitKosongDanQuranFalseTidakDitulis() {
        let a = Amalan(id: "a", nama: "A", jenis: "sasaran", sasaran: 1, quran: false, mula: "2026-01-01", susunan: 0)
        XCTAssertEqual(DrafAmalan.dari(a, unitLalai: "muka surat").unit, "")
        let h = amalanDariDraf(DrafAmalan.dari(a, unitLalai: "x"), id: "a", susunan: 0, unitGanti: "kali", asal: a)
        XCTAssertNil(h.quran); XCTAssertNil(h.kePeta()["quran"]); XCTAssertEqual(h.unit, "kali")
    }
}
