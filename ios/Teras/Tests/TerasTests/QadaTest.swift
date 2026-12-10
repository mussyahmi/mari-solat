import XCTest
@testable import Teras

final class QadaTest: XCTestCase {
    let hariIni = "2026-12-09"
    let kini = "2026-12-09T13:00:00.000Z"

    func k(_ a: Int, _ b: Int = 0, _ c: Int = 0, _ d: Int = 0, _ e: Int = 0) -> KiraQada {
        KiraQada(subuh: a, zohor: b, asar: c, maghrib: d, isyak: e)
    }

    func rekod(kira: KiraQada = .kosong, streak: Int = 0, logTerakhir: String = "",
               logHariIni: KiraQada = .kosong, sebelumLog: KiraQada? = nil) -> RekodQada {
        var r = RekodQada.baharu
        r.kira = kira; r.streak = streak; r.logTerakhir = logTerakhir
        r.logHariIni = logHariIni; r.sebelumLog = sebelumLog
        return r
    }

    func testHariAntara() {
        XCTAssertEqual(hariAntara("", "2026-12-09"), 999)
        XCTAssertEqual(hariAntara("2026-12-07", "2026-12-09"), 2)
        XCTAssertEqual(hariAntara("2026-11-30", "2026-12-01"), 1)
    }

    func testTarikhTempatan() {
        var kal = Calendar(identifier: .gregorian)
        kal.timeZone = TimeZone(identifier: "Asia/Kuala_Lumpur")!
        let d = kal.date(from: DateComponents(year: 2026, month: 12, day: 9, hour: 1))!
        XCTAssertEqual(tarikhTempatan(d, kalendar: kal), "2026-12-09")
    }

    /// Peranti dengan kalendar Islam (Tetapan > Bahasa & Rantau > Kalendar): kunci tetap Gregorian.
    func islam(_ zon: String = "Asia/Kuala_Lumpur") -> Calendar {
        var k = Calendar(identifier: .islamicUmmAlQura)
        k.timeZone = TimeZone(identifier: zon)!
        return k
    }

    func testTarikhTempatanKalendarIslam() {
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 9, hour: 1))!
        XCTAssertEqual(tarikhTempatan(d, kalendar: islam()), "2026-12-09")
        XCTAssertEqual(tarikhTempatan(d, kalendar: Calendar(identifier: .buddhist)).prefix(4), "2026")
        // Zon kalendar tetap digunakan: 01:00 MYT = 8 Dis di London.
        XCTAssertEqual(tarikhTempatan(d, kalendar: islam("Europe/London")), "2026-12-08")
    }

    func testPilihanBulanKalendarIslam() {
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 9, hour: 12))!
        let a = pilihanBulan(kini: d, kalendar: islam())
        XCTAssertEqual(a.first, "2026-12"); XCTAssertEqual(a.last, "2026-04"); XCTAssertEqual(a.count, 9)
    }

    func testAnggaranSiapKalendarIslam() {
        let d = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 9, hour: 12))!
        let a = anggaranSiap(jumlah: 30, kadar: 1, bahasa: "ms", kini: d, kalendar: islam())!
        XCTAssertEqual(tarikhTempatan(a.tarikh, kalendar: kalendarMYT), "2027-01-08")
    }

    func testBolehBatal() {
        XCTAssertTrue(bolehBatal(rekod(logTerakhir: hariIni), hariIni: hariIni))
        // Selepas tengah malam (dan merentas bulan): log semalam tidak boleh dibatalkan.
        XCTAssertFalse(bolehBatal(rekod(logTerakhir: "2026-11-30"), hariIni: "2026-12-01"))
        XCTAssertFalse(bolehBatal(rekod(logTerakhir: ""), hariIni: hariIni))
    }

    func testMuatRekod() {
        var r = muatRekod(rekod(streak: 3, logTerakhir: "2026-12-07"), hariIni: hariIni)
        XCTAssertEqual(r.rekod.streak, 3); XCTAssertFalse(r.tulisSemula)
        r = muatRekod(rekod(streak: 3, logTerakhir: "2026-12-06"), hariIni: hariIni)
        XCTAssertEqual(r.rekod.streak, 0); XCTAssertTrue(r.tulisSemula)
        r = muatRekod(rekod(streak: 0, logTerakhir: "2026-12-06"), hariIni: hariIni)
        XCTAssertEqual(r.rekod.streak, 0); XCTAssertFalse(r.tulisSemula)
        r = muatRekod(rekod(streak: 4, logTerakhir: "2026-11-30"), hariIni: "2026-12-01")
        XCTAssertEqual(r.rekod.streak, 0); XCTAssertTrue(r.tulisSemula)
        r = muatRekod(rekod(logTerakhir: "2026-12-08", logHariIni: k(2), sebelumLog: k(5)), hariIni: hariIni)
        XCTAssertEqual(r.rekod.logHariIni, .kosong); XCTAssertNil(r.rekod.sebelumLog)
        r = muatRekod(rekod(logTerakhir: "2026-12-09", logHariIni: k(2), sebelumLog: k(5)), hariIni: hariIni)
        XCTAssertEqual(r.rekod.logHariIni, k(2)); XCTAssertEqual(r.rekod.sebelumLog, k(5))
    }

    func testLogQada() {
        // A
        let a = logQada(rekod(kira: k(10), streak: 3, logTerakhir: "2026-12-08"),
                        input: k(1), hariIni: hariIni, kini: kini)
        XCTAssertEqual(a.rekod.kira, k(9))
        XCTAssertEqual(a.rekod.logHariIni, k(1))
        XCTAssertEqual(a.rekod.sebelumLog, k(10))
        XCTAssertEqual(a.rekod.streak, 4)
        XCTAssertEqual(a.rekod.logTerakhir, hariIni)
        XCTAssertEqual(a.rekod.solatDikemaskini, "subuh")
        XCTAssertEqual(a.rekod.masaDikemaskini, kini)
        XCTAssertEqual(a.dikurang, 1); XCTAssertEqual(a.deltaCabaran, 1)
        XCTAssertTrue(a.patutKemaskiniCabaran); XCTAssertTrue(a.logPertamaHariIni)
        // B
        let b = logQada(a.rekod, input: k(2), hariIni: hariIni, kini: kini)
        XCTAssertEqual(b.rekod.kira, k(8))
        XCTAssertEqual(b.rekod.logHariIni, k(2))
        XCTAssertEqual(b.rekod.sebelumLog, k(10))
        XCTAssertEqual(b.rekod.streak, 4)
        XCTAssertEqual(b.dikurang, 2); XCTAssertEqual(b.deltaCabaran, 1)
        XCTAssertTrue(b.patutKemaskiniCabaran); XCTAssertFalse(b.logPertamaHariIni)
        // C
        let c = logQada(rekod(kira: k(5), streak: 5, logTerakhir: "2026-12-06"),
                        input: k(1), hariIni: hariIni, kini: kini)
        XCTAssertEqual(c.rekod.streak, 1)
        // D
        let d = logQada(rekod(kira: k(5), streak: 7, logTerakhir: "2026-11-30"),
                        input: k(1), hariIni: "2026-12-01", kini: kini)
        XCTAssertEqual(d.rekod.streak, 1)
        // E
        let e = logQada(rekod(kira: k(1)), input: k(3), hariIni: hariIni, kini: kini)
        XCTAssertEqual(e.rekod.kira, k(0)); XCTAssertEqual(e.dikurang, 1); XCTAssertEqual(e.deltaCabaran, 1)
        // F
        var asalF = rekod(streak: 2, logTerakhir: "2026-12-08")
        asalF.solatDikemaskini = "asar"
        let f = logQada(asalF, input: .kosong, hariIni: hariIni, kini: kini)
        XCTAssertEqual(f.rekod.streak, 3); XCTAssertEqual(f.rekod.logTerakhir, hariIni)
        XCTAssertEqual(f.dikurang, 0); XCTAssertEqual(f.deltaCabaran, 0)
        XCTAssertTrue(f.patutKemaskiniCabaran)
        XCTAssertEqual(f.rekod.solatDikemaskini, "asar")
        // G
        let g = logQada(b.rekod, input: k(1), hariIni: hariIni, kini: kini)
        XCTAssertEqual(g.rekod.kira, k(9)); XCTAssertEqual(g.deltaCabaran, -1)
        // H
        let h = logQada(rekod(kira: k(3, 2)), input: k(1, 1), hariIni: hariIni, kini: kini)
        XCTAssertEqual(h.rekod.solatDikemaskini, "subuh, zohor")
        // N
        let n = logQada(a.rekod, input: k(1), hariIni: "2026-12-10", kini: kini)
        XCTAssertEqual(n.rekod.kira, k(8)); XCTAssertEqual(n.rekod.sebelumLog, k(9))
        XCTAssertEqual(n.rekod.streak, 5); XCTAssertTrue(n.logPertamaHariIni)
    }

    func testQadaSatu() {
        XCTAssertNil(qadaSatu(rekod(), solat: .subuh, delta: 1, hariIni: hariIni))
        let a = logQada(rekod(kira: k(10), streak: 3, logTerakhir: "2026-12-08"),
                        input: k(1), hariIni: hariIni, kini: kini).rekod
        XCTAssertEqual(qadaSatu(a, solat: .subuh, delta: 1, hariIni: hariIni), k(2))
        XCTAssertEqual(qadaSatu(a, solat: .subuh, delta: -1, hariIni: hariIni), k(0))
        XCTAssertNil(qadaSatu(a, solat: .zohor, delta: -1, hariIni: hariIni))
        let penuh = rekod(kira: .kosong, logTerakhir: hariIni, logHariIni: k(2))
        XCTAssertNil(qadaSatu(penuh, solat: .subuh, delta: 1, hariIni: hariIni))
    }

    func testKemaskiniCabaran() {
        func doc(_ s: Int, _ l: Int, _ a: Int, _ t: Int, _ d: String) -> PesertaCabaran {
            PesertaCabaran(uid: "u1", alias: "Helang Sabar", streak: s, longestStreak: l,
                           activeDays: a, totalQada: t, lastLogDate: d, qadaDone: false)
        }
        func cab(_ ada: PesertaCabaran?, delta: Int, kira: KiraQada = k(9), awal: Int = 0,
                 hari: String = "2026-12-09", bulan: String = "2026-12") -> PesertaCabaran {
            kemaskiniCabaran(ada, uid: "u1", alias: "Helang Sabar", delta: delta, kiraBaru: kira,
                             jumlahAwal: awal, hariIni: hari, bulan: bulan)
        }
        var p = cab(nil, delta: 1)
        XCTAssertEqual([p.streak, p.longestStreak, p.activeDays, p.totalQada], [1, 1, 1, 1])
        XCTAssertEqual(p.lastLogDate, "2026-12-09"); XCTAssertFalse(p.qadaDone)
        XCTAssertEqual(p.uid, "u1"); XCTAssertEqual(p.alias, "Helang Sabar")
        p = cab(doc(2, 5, 3, 10, "2026-12-08"), delta: 2)
        XCTAssertEqual([p.streak, p.longestStreak, p.activeDays, p.totalQada], [3, 5, 4, 12])
        p = cab(doc(3, 5, 4, 12, "2026-12-09"), delta: -1)
        XCTAssertEqual([p.streak, p.longestStreak, p.activeDays, p.totalQada], [3, 5, 4, 11])
        p = cab(doc(9, 9, 20, 50, "2026-11-30"), delta: 2, hari: "2026-12-01")
        XCTAssertEqual([p.streak, p.longestStreak, p.activeDays, p.totalQada], [1, 1, 1, 2])
        p = cab(doc(4, 4, 6, 9, "2026-12-05"), delta: 1)
        XCTAssertEqual([p.streak, p.longestStreak, p.activeDays, p.totalQada], [1, 4, 7, 10])
        XCTAssertTrue(cab(nil, delta: 1, kira: .kosong, awal: 5).qadaDone)
        XCTAssertFalse(cab(nil, delta: 1, kira: .kosong, awal: 0).qadaDone)
    }

    func testBatalLog() {
        var r = rekod(kira: k(8), streak: 4, logTerakhir: "2026-12-09", logHariIni: k(2), sebelumLog: k(10))
        var u = batalLog(r)
        XCTAssertEqual(u.kira, k(10)); XCTAssertEqual(u.streak, 3)
        XCTAssertEqual(u.logTerakhir, ""); XCTAssertNil(u.sebelumLog)
        XCTAssertEqual(u.logHariIni, k(2))
        r.sebelumLog = nil
        XCTAssertEqual(batalLog(r).kira, k(8))
        r.streak = 0
        XCTAssertEqual(batalLog(r).streak, 0)
        u = batalLog(r); XCTAssertEqual(u.logTerakhir, "")
    }

    func testUbahKiraKadar() {
        let r = ubahKira(rekod(kira: k(2)), solat: .subuh, nilai: -3, kini: kini)
        XCTAssertEqual(r.kira.subuh, 0)
        XCTAssertEqual(r.solatDikemaskini, "subuh"); XCTAssertEqual(r.masaDikemaskini, kini)
        XCTAssertEqual(ubahKadar(.baharu, delta: -1).kadarHarian, 1)
        XCTAssertEqual(ubahKadar(.baharu, delta: 1).kadarHarian, 2)
    }

    func testAnggaranSiap() {
        var kal = Calendar.current
        kal.timeZone = TimeZone.current
        let sekarang = Date(timeIntervalSince1970: 1_796_000_000)
        XCTAssertNil(anggaranSiap(jumlah: 0, kadar: 1, bahasa: "ms", kini: sekarang))
        var a = anggaranSiap(jumlah: 1, kadar: 1, bahasa: "ms", kini: sekarang)!
        XCTAssertEqual(a.label, "Esok"); XCTAssertEqual(a.nilai, 1)
        a = anggaranSiap(jumlah: 10, kadar: 1, bahasa: "ms", kini: sekarang)!
        XCTAssertEqual(a.nilai, 10); XCTAssertEqual(a.unit, "hari"); XCTAssertEqual(a.label, "10 hari lagi")
        XCTAssertEqual(a.tarikh, kal.date(byAdding: .day, value: 10, to: sekarang)!)
        a = anggaranSiap(jumlah: 60, kadar: 1, bahasa: "ms", kini: sekarang)!
        XCTAssertEqual(a.nilai, 2); XCTAssertEqual(a.label, "2 bulan lagi"); XCTAssertEqual(a.unit, "bulan")
        a = anggaranSiap(jumlah: 65, kadar: 1, bahasa: "ms", kini: sekarang)!
        XCTAssertEqual(a.label, "2 bulan 5 hari lagi")
        a = anggaranSiap(jumlah: 400, kadar: 1, bahasa: "ms", kini: sekarang)!
        XCTAssertEqual(a.label, "1 tahun 1 bulan lagi"); XCTAssertEqual(a.nilai, 1); XCTAssertEqual(a.unit, "tahun")
        a = anggaranSiap(jumlah: 400, kadar: 1, bahasa: "en", kini: sekarang)!
        XCTAssertEqual(a.label, "1 year 1 month to go"); XCTAssertEqual(a.unit, "year")
        a = anggaranSiap(jumlah: 3, kadar: 2, bahasa: "ms", kini: sekarang)!
        XCTAssertEqual(a.nilai, 2)
    }

    func testPilihanBulan() {
        var kal = Calendar(identifier: .gregorian)
        kal.timeZone = TimeZone(identifier: "Asia/Kuala_Lumpur")!
        func tarikh(_ y: Int, _ m: Int, _ d: Int) -> Date {
            kal.date(from: DateComponents(year: y, month: m, day: d, hour: 12))!
        }
        let a = pilihanBulan(kini: tarikh(2026, 12, 9), kalendar: kal)
        XCTAssertEqual(a.count, 9)
        XCTAssertEqual(a.first, "2026-12"); XCTAssertEqual(a.last, "2026-04")
        XCTAssertEqual(a[1], "2026-11")
        XCTAssertEqual(pilihanBulan(kini: tarikh(2026, 4, 15), kalendar: kal), ["2026-04"])
        let b = pilihanBulan(kini: tarikh(2029, 1, 1), kalendar: kal)
        XCTAssertEqual(b.count, 24); XCTAssertEqual(b.first, "2029-01")
    }

    func testJumlahBersama() {
        func p(_ a: Int, _ t: Int) -> PesertaCabaran {
            PesertaCabaran(uid: "", alias: "", streak: 0, longestStreak: 0, activeDays: a,
                           totalQada: t, lastLogDate: "", qadaDone: false)
        }
        let j = jumlahBersama([p(3, 10), p(0, 5), p(2, 4)])
        XCTAssertEqual(j.peserta, 2); XCTAssertEqual(j.qada, 14); XCTAssertEqual(j.hari, 5)
    }

    func testPetaRekod() {
        let kosong = RekodQada(peta: [:])
        XCTAssertEqual(kosong.kadarHarian, 1)
        XCTAssertEqual(kosong.kira, .kosong); XCTAssertEqual(kosong.jumlahAwal, 0)
        XCTAssertEqual(kosong.streak, 0); XCTAssertEqual(kosong.logTerakhir, "")
        XCTAssertNil(kosong.solatDikemaskini); XCTAssertEqual(kosong.masaDikemaskini, "")
        XCTAssertEqual(kosong.logHariIni, .kosong); XCTAssertNil(kosong.sebelumLog)
        let m = kosong.peta()
        XCTAssertEqual(Set(m.keys), ["subuh", "zohor", "asar", "maghrib", "isyak", "dailyRate",
            "initialTotal", "streak", "lastLogDate", "lastUpdatedPrayer", "lastUpdatedAt",
            "todayLog", "preLogCounts"])
        XCTAssertTrue(m["lastUpdatedPrayer"] is NSNull)
        XCTAssertTrue(m["preLogCounts"] is NSNull)
        XCTAssertEqual(m["dailyRate"] as? Int, 1)
        XCTAssertEqual((m["todayLog"] as? [String: Int])?.count, 5)
        XCTAssertEqual(RekodQada(peta: ["subuh": "x", "zohor": 4]).kira, k(0, 4))
        var r = rekod(kira: k(1, 2, 3, 4, 5), streak: 2, logTerakhir: "2026-12-09", logHariIni: k(1), sebelumLog: k(9))
        r.solatDikemaskini = "subuh"; r.masaDikemaskini = kini; r.jumlahAwal = 20; r.kadarHarian = 3
        XCTAssertEqual(RekodQada(peta: r.peta()), r)
    }

    func testPetaPeserta() {
        let p = PesertaCabaran(uid: "u", alias: "A", streak: 1, longestStreak: 2, activeDays: 3,
                               totalQada: 4, lastLogDate: "2026-12-09", qadaDone: true)
        XCTAssertEqual(PesertaCabaran(peta: p.peta()), p)
        XCTAssertEqual(Set(p.peta().keys), ["uid", "alias", "streak", "longestStreak", "activeDays",
                                            "totalQada", "lastLogDate", "qadaDone"])
    }

    func testAngkaNSNumber() {
        let r = RekodQada(peta: ["subuh": NSNumber(value: 1), "zohor": NSNumber(value: 0),
                                 "asar": NSNumber(value: 5), "maghrib": 3.0,
                                 "isyak": NSNumber(value: true), "dailyRate": NSNumber(value: 1),
                                 "initialTotal": NSNumber(value: 0), "streak": NSNumber(value: 1)])
        XCTAssertEqual(r.kira, k(1, 0, 5, 3, 0))
        XCTAssertEqual(r.streak, 1); XCTAssertEqual(r.jumlahAwal, 0); XCTAssertEqual(r.kadarHarian, 1)
        XCTAssertEqual(RekodQada(peta: ["dailyRate": true]).kadarHarian, 1)
        XCTAssertEqual(RekodQada(peta: ["streak": Double.nan, "subuh": 1e30]).streak, 0)
        let p = PesertaCabaran(peta: ["streak": NSNumber(value: 1), "longestStreak": NSNumber(value: 0),
                                      "activeDays": NSNumber(value: 5), "totalQada": 3.0,
                                      "qadaDone": true])
        XCTAssertEqual([p.streak, p.longestStreak, p.activeDays, p.totalQada], [1, 0, 5, 3])
        XCTAssertTrue(p.qadaDone)
    }
}
