import XCTest
@testable import Teras

final class ZikirTest: XCTestCase {
    private let a = ItemZikir(id: "a", nama: "Tasbih")
    private let b = ItemZikir(id: "b", nama: "Tahmid")
    private let c = ItemZikir(id: "c", nama: "Takbir")

    func testTambahPangkasDanKosong() {
        XCTAssertEqual(tambahItemZikir([a], nama: "  Selawat ", id: "z").map(\.nama), ["Tasbih", "Selawat"])
        XCTAssertEqual(tambahItemZikir([a], nama: "   "), [a])
    }

    func testNamaSemula() {
        XCTAssertEqual(namaSemulaItemZikir([a, b], "b", "  Hamdalah ").map(\.nama), ["Tasbih", "Hamdalah"])
        XCTAssertEqual(namaSemulaItemZikir([a, b], "b", "   "), [a, b])
        XCTAssertEqual(namaSemulaItemZikir([a, b], "x", "Lain"), [a, b])
    }

    func testAlih() {
        XCTAssertEqual(alihItemZikir([a, b, c], 1, -1), [b, a, c])
        XCTAssertEqual(alihItemZikir([a, b, c], 1, 1), [a, c, b])
        XCTAssertEqual(alihItemZikir([a, b, c], 0, -1), [a, b, c])
        XCTAssertEqual(alihItemZikir([a, b, c], 2, 1), [a, b, c])
    }

    func testSuntinganPantasGunaTindihan() {
        // Dua alih berturut-turut sebelum snapshot kembali: kedua bermula daripada tindihan, bukan senarai pelayan.
        let pelayan: [ItemZikir]? = [a, b, c]
        var tempatan: [ItemZikir]?
        tempatan = alihItemZikir(itemEfektif(pelayan, tempatan) ?? [], 0, 1)
        tempatan = alihItemZikir(itemEfektif(pelayan, tempatan) ?? [], 1, 1)
        XCTAssertEqual(tempatan, [b, c, a])
        // Buang kemudian tambah pantas: zikir yang dibuang tidak hidup semula.
        var t2 = buangItemZikir(itemEfektif(pelayan, nil) ?? [], "b")
        t2 = tambahItemZikir(itemEfektif(pelayan, t2) ?? [], nama: "D", id: "d")
        XCTAssertEqual(t2.map(\.id), ["a", "c", "d"])
        // Tindihan dilepaskan hanya apabila snapshot sama.
        XCTAssertEqual(tindihanSelepasSnapshot([a, b, c], [b, c, a]), [b, c, a])
        XCTAssertNil(tindihanSelepasSnapshot([b, c, a], [b, c, a]))
        XCTAssertNil(tindihanSelepasSnapshot([a], nil))
    }

    func testBuangTidakMengosongkanSenarai() {
        XCTAssertEqual(buangItemZikir([a, b, c], "b"), [a, c])
        XCTAssertEqual(buangItemZikir([a], "a"), [a])
        XCTAssertEqual(buangItemZikir([a, b], "x"), [a, b])
    }

    func testLogSelepasSenarai() {
        let log = LogHari(slot: ["subuh": ["a", "b"], "zohor": ["c"]], n: 3)
        let baru = logSelepasSenarai(log, [a, c])
        XCTAssertEqual(baru?.n, 2)
        XCTAssertEqual(baru?.slot?["subuh"], ["a"])
        XCTAssertEqual(baru?.slot?["zohor"], ["c"])
        XCTAssertEqual(baru?.slot?["asar"], [])
        XCTAssertEqual(Set(baru?.slot?.keys.map { $0 } ?? []), Set(SLOT))
        // Tiada tanda hari ini: tiada tulisan.
        XCTAssertNil(logSelepasSenarai(nil, [a]))
        XCTAssertNil(logSelepasSenarai(LogHari(jumlah: 2), [a]))
    }

    func testBuangDanPulih() {
        let senarai = [a, b, c]
        let log = LogHari(slot: ["subuh": ["a", "b"], "isyak": ["b", "c"]], n: 3)
        let p = petikanBuang(senarai, log, hariIni: true)
        XCTAssertEqual(p.item, senarai)
        XCTAssertEqual(p.slot?["subuh"], ["a", "b"])
        let selepas = buangItemZikir(senarai, "b")
        XCTAssertEqual(logSelepasSenarai(log, selepas)?.slot?["subuh"], ["a"])
        // Pulih: senarai dan tanda hari ini kembali tepat (susunan dan n).
        let pulih = logPulih(p)
        XCTAssertEqual(pulih?.slot, log.slot)
        XCTAssertEqual(pulih?.n, 3)
        XCTAssertEqual(p.item.map(\.id), ["a", "b", "c"])
    }

    func testPetikanHariLepasTiadaLog() {
        let log = LogHari(slot: ["subuh": ["a"]], n: 2)
        let p = petikanBuang([a, b], log, hariIni: false)
        XCTAssertNil(p.slot)
        XCTAssertNil(logPulih(p))
    }

    func testTandaSemuaDanKosongkan() {
        let item = [a, b]
        let log = LogHari(slot: ["subuh": ["a"], "zohor": ["a", "b"]], n: 2)
        let penuh = tulisSlotZikir(log, "subuh", item.map(\.id), item.map(\.id))
        XCTAssertEqual(penuh.slot?["subuh"], ["a", "b"])
        XCTAssertEqual(penuh.slot?["zohor"], ["a", "b"])
        XCTAssertEqual(penuh.n, 2)
        let kosong = tulisSlotZikir(penuh, "zohor", [], item.map(\.id))
        XCTAssertEqual(kosong.slot?["zohor"], [])
        XCTAssertEqual(kosong.slot?["subuh"], ["a", "b"])
        // id yang tiada dalam senarai dibuang.
        XCTAssertEqual(tulisSlotZikir(nil, "asar", ["a", "x"], ["a"]).slot?["asar"], ["a"])
    }

    func testBilWaktuSiap() {
        let log = LogHari(slot: ["subuh": ["a", "b"], "zohor": ["a"], "asar": ["a", "b"]], n: 2)
        XCTAssertEqual(bilWaktuSiap(log, 2), 2)
        XCTAssertEqual(bilWaktuSiap(nil, 2), 0)
        // Hari ini dinilai dengan senarai semasa: item baharu menjadikan waktu belum lengkap.
        XCTAssertEqual(bilWaktuSiap(logHariIniMengikut(log, 3), 3), 0)
    }

    func testSlotSekarang() {
        func d(_ s: String) -> Date { ISO8601DateFormatter().date(from: s)! }
        let masa: [Waktu: Date] = [.subuh: d("2026-12-21T05:50:00+08:00"), .zohor: d("2026-12-21T13:10:00+08:00"),
                                   .asar: d("2026-12-21T16:30:00+08:00"), .maghrib: d("2026-12-21T19:05:00+08:00"),
                                   .isyak: d("2026-12-21T20:20:00+08:00")]
        XCTAssertNil(slotSekarang(masa, kini: d("2026-12-21T05:00:00+08:00")))
        XCTAssertEqual(slotSekarang(masa, kini: d("2026-12-21T05:50:00+08:00")), "subuh")
        XCTAssertEqual(slotSekarang(masa, kini: d("2026-12-21T14:00:00+08:00")), "zohor")
        XCTAssertEqual(slotSekarang(masa, kini: d("2026-12-21T23:00:00+08:00")), "isyak")
        XCTAssertNil(slotSekarang([:], kini: d("2026-12-21T23:00:00+08:00")))
    }
}
