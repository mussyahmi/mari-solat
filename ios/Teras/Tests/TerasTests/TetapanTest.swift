import XCTest
@testable import Teras

final class TetapanTest: XCTestCase {
    private func stor() -> (StorTetapan, UserDefaults) {
        let d = UserDefaults(suiteName: UUID().uuidString)!
        return (StorTetapan(defaults: d), d)
    }
    private func asas() -> Tetapan {
        Tetapan(zon: "WLY01", namaZon: "Kuala Lumpur", zonManual: false)
    }
    private let sgr = Zon(jakimCode: "SGR01", negeri: "Selangor", daerah: "Gombak")
    private let wly = Zon(jakimCode: "WLY01", negeri: "WP", daerah: "Kuala Lumpur")

    // PilihZon
    func testZonManualMenangPengesanan() {
        var t = asas(); t.zonManual = true
        XCTAssertEqual(putuskanZon(t, dikesan: sgr), t)
    }
    func testAutoDitukar() {
        let h = putuskanZon(asas(), dikesan: sgr)
        XCTAssertEqual(h.zon, "SGR01"); XCTAssertEqual(h.namaZon, "Gombak"); XCTAssertFalse(h.zonManual)
    }
    func testSamaTiadaPerubahan() { XCTAssertEqual(putuskanZon(asas(), dikesan: wly), asas()) }
    func testTiadaKesananTiadaPerubahan() { XCTAssertEqual(putuskanZon(asas(), dikesan: nil), asas()) }
    func testPilihManualMenetapkan() {
        var t = asas(); pilihManual(&t, sgr)
        XCTAssertEqual(t.zon, "SGR01"); XCTAssertTrue(t.zonManual)
    }
    func testKesanSemulaBerjayaBuangManual() {
        var t = asas(); t.zonManual = true
        XCTAssertTrue(kesanSemula(&t, dikesan: sgr))
        XCTAssertEqual(t.zon, "SGR01"); XCTAssertEqual(t.namaZon, "Gombak"); XCTAssertFalse(t.zonManual)
    }
    func testKesanSemulaZonSamaTetapBuangManual() {
        var t = asas(); t.zonManual = true
        XCTAssertTrue(kesanSemula(&t, dikesan: wly))
        XCTAssertFalse(t.zonManual)
    }
    func testKesanSemulaGagalKekalManual() {
        var t = asas(); t.zonManual = true
        let asal = t
        XCTAssertFalse(kesanSemula(&t, dikesan: nil))
        XCTAssertEqual(t, asal)
    }

    // StorTetapan
    func testLalaiDanBulatPergi() {
        let (s, _) = stor()
        let a = s.baca()
        XCTAssertNil(a.zon)
        XCTAssertEqual(Set(a.azanWaktu.filter { $0.value }.keys), Set(Waktu.fardu))
        s.ubah { $0.zon = "SGR01"; $0.gelap = true; $0.azanWaktu = [.subuh: true] }
        let b = s.baca()
        XCTAssertEqual(b.zon, "SGR01"); XCTAssertEqual(b.gelap, true)
        XCTAssertEqual(Set(b.azanWaktu.filter { $0.value }.keys), [.subuh])
        s.ubah { $0.gelap = nil }
        XCTAssertNil(s.baca().gelap)
    }
    func testUbahDisimpanDanDibacaSemula() {
        let (s, d) = stor()
        s.ubah { pilihManual(&$0, sgr); $0.bahasa = "en"; $0.azanAktif = true; $0.privasiDilihat = "2026-12-01" }
        let s2 = StorTetapan(defaults: d)
        let t = s2.baca()
        XCTAssertEqual(t.zon, "SGR01"); XCTAssertEqual(t.namaZon, "Gombak"); XCTAssertTrue(t.zonManual)
        XCTAssertEqual(t.bahasa, "en"); XCTAssertTrue(t.azanAktif); XCTAssertEqual(t.privasiDilihat, "2026-12-01")
        XCTAssertEqual(d.string(forKey: "msolat_zone_code"), "SGR01")
        XCTAssertEqual(d.bool(forKey: "msolat_manual_zone"), true)
    }
    func testWaktuTakDikenaliDiabaikan() {
        let (_, d) = stor()
        d.set(["SUBUH", "BUKAN"], forKey: "msolat_azan_waktu")
        let t = StorTetapan(defaults: d).baca()
        XCTAssertEqual(t.azanWaktu[.subuh], true)
        XCTAssertEqual(t.azanWaktu.filter { $0.value }.count, 1)
    }
    func testBahasaTakSahKembaliLalai() {
        let (_, d) = stor()
        d.set("fr", forKey: "msolat_bahasa"); d.set("  ", forKey: "msolat_aksen")
        let t = StorTetapan(defaults: d).baca()
        XCTAssertEqual(t.bahasa, "ms"); XCTAssertEqual(t.aksen, "ungu")
    }

    // aliran
    func testDuaPelangganMenerimaPerubahan() async {
        let (s, _) = stor()
        var i1 = s.aliran().makeAsyncIterator()
        var i2 = s.aliran().makeAsyncIterator()
        let a1 = await i1.next(), a2 = await i2.next()
        XCTAssertNil(a1?.zon); XCTAssertNil(a2?.zon)
        s.ubah { $0.zon = "JHR01" }
        let b1 = await i1.next(), b2 = await i2.next()
        XCTAssertEqual(b1?.zon, "JHR01"); XCTAssertEqual(b2?.zon, "JHR01")
    }
    func testPelangganDitamatkanDibuang() async {
        let (s, _) = stor()
        XCTAssertEqual(s.bilanganPelanggan, 0)
        var tugas: Task<Void, Never>? = Task { for await _ in s.aliran() {} }
        for _ in 0..<100 where s.bilanganPelanggan == 0 { await Task.yield(); try? await Task.sleep(nanoseconds: 10_000_000) }
        XCTAssertEqual(s.bilanganPelanggan, 1)
        tugas?.cancel(); await tugas?.value; tugas = nil
        for _ in 0..<100 where s.bilanganPelanggan != 0 { try? await Task.sleep(nanoseconds: 10_000_000) }
        XCTAssertEqual(s.bilanganPelanggan, 0)
    }
}

final class NamaZonTest: XCTestCase {
    let jadual = ["WLY01": "Kuala Lumpur, Putrajaya"]

    func testRasmiDanGanti() {
        XCTAssertEqual(namaZonRasmi("WLY01", ganti: "W.P. Kuala Lumpur", jadual: jadual), "Kuala Lumpur, Putrajaya")
        XCTAssertEqual(namaZonRasmi("XXX99", ganti: "Daerah", jadual: jadual), "Daerah")
    }

    func testMigrasiGantiNamaDaerah() {
        let t = Tetapan(zon: "WLY01", namaZon: "W.P. Kuala Lumpur")
        XCTAssertEqual(migrasiNamaZon(t, jadual: jadual).namaZon, "Kuala Lumpur, Putrajaya")
    }

    func testMigrasiKekalkanKodTakDikenali() {
        let t = Tetapan(zon: "XXX99", namaZon: "Tempat")
        XCTAssertEqual(migrasiNamaZon(t, jadual: jadual), t)
    }

    func testDikesanSimpanNamaRasmi() {
        let z = Zon(jakimCode: "WLY01", negeri: "WP", daerah: "W.P. Kuala Lumpur")
        XCTAssertEqual(putuskanZon(Tetapan(), dikesan: z, jadual: jadual).namaZon, "Kuala Lumpur, Putrajaya")
    }
}
