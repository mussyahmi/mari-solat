import XCTest
@testable import Teras

/// Jadual yang sama dengan `SegerakQadaTest.kt` Android.
final class SegerakQadaTest: XCTestCase {
    let hariIni = "2026-12-09"

    func rekod(kira: Int = 0, streak: Int = 0, logTerakhir: String = "", logHariIni: Int = 0) -> RekodQada {
        var r = RekodQada.baharu
        r.kira = KiraQada(subuh: kira); r.streak = streak; r.logTerakhir = logTerakhir
        r.logHariIni = KiraQada(subuh: logHariIni)
        return r
    }

    func t(wujud: Bool = true, tempatan: Bool = false, cache: Bool = false, diterima: Bool = true,
           simpan: Bool = false, taip: Bool = false) -> TindakanSnapshot {
        tindakanSnapshot(wujud: wujud, tulisanTempatan: tempatan, dariCache: cache, cacheDiterima: diterima,
                         menyimpan: simpan, menaip: taip)
    }

    func testTindakanSnapshot() {
        XCTAssertEqual(t(), .guna)
        // Dokumen tiada menurut pelayan: rekod baharu digunakan.
        XCTAssertEqual(t(wujud: false), .guna)
        // Gema tulisan sendiri diabaikan, walaupun sedang menyimpan.
        XCTAssertEqual(t(tempatan: true), .abai)
        XCTAssertEqual(t(tempatan: true, simpan: true), .abai)
        // "Tiada" daripada cache sahaja (luar talian) tidak pernah menjadi baki sifar.
        XCTAssertEqual(t(wujud: false, cache: true), .abai)
        XCTAssertEqual(t(wujud: false, cache: true, diterima: false), .abai)
        // Cache sebelum pelayan menjawab: sandaran sahaja.
        XCTAssertEqual(t(cache: true, diterima: false), .sandaran)
        XCTAssertEqual(t(cache: true, diterima: false, simpan: true), .sandaran)
        // Selepas pelayan menjawab, cache (sambungan terputus) digunakan.
        XCTAssertEqual(t(cache: true), .guna)
        // Simpanan berjalan atau baki sedang ditaip: dipegang.
        XCTAssertEqual(t(simpan: true), .tahan)
        XCTAssertEqual(t(taip: true), .tahan)
        XCTAssertEqual(t(wujud: false, taip: true), .tahan)
    }

    func testPatutTulisSemula() {
        let m = rekod(streak: 3, logTerakhir: "2026-12-01")
        XCTAssertTrue(patutTulisSemula(tulisSemula: true, dariCache: false, mentah: m, terakhir: nil))
        XCTAssertFalse(patutTulisSemula(tulisSemula: false, dariCache: false, mentah: m, terakhir: nil))
        // Cache mungkin lapuk: tiada tulisan.
        XCTAssertFalse(patutTulisSemula(tulisSemula: true, dariCache: true, mentah: m, terakhir: nil))
        // Dokumen mentah yang sama sudah ditulis semula: tidak berulang.
        XCTAssertFalse(patutTulisSemula(tulisSemula: true, dariCache: false, mentah: m, terakhir: m))
        XCTAssertTrue(patutTulisSemula(tulisSemula: true, dariCache: false, mentah: m,
                                       terakhir: rekod(streak: 2, logTerakhir: "2026-12-01")))
    }

    func testLupakanSebelumCabaran() {
        let lama = rekod(kira: 8, streak: 2, logTerakhir: hariIni, logHariIni: 2)
        // Snapshot sama (gema yang disahkan pelayan): dikekalkan.
        XCTAssertFalse(lupakanSebelumCabaran(lama: lama, baru: lama, hariIni: hariIni))
        // Baki sahaja berubah (Ubah baki di peranti lain): dikekalkan.
        XCTAssertFalse(lupakanSebelumCabaran(lama: lama, baru: rekod(kira: 20, streak: 2, logTerakhir: hariIni, logHariIni: 2),
                                             hariIni: hariIni))
        // Log hari ini diubah di peranti lain.
        XCTAssertTrue(lupakanSebelumCabaran(lama: lama, baru: rekod(kira: 7, streak: 2, logTerakhir: hariIni, logHariIni: 3),
                                            hariIni: hariIni))
        // Dibatalkan di peranti lain.
        XCTAssertTrue(lupakanSebelumCabaran(lama: lama, baru: rekod(kira: 10, streak: 1, logTerakhir: "", logHariIni: 2),
                                            hariIni: hariIni))
        // Log pertama hari ini di peranti lain (tiada log tempatan sebelumnya).
        XCTAssertTrue(lupakanSebelumCabaran(lama: rekod(kira: 10), baru: lama, hariIni: hariIni))
        // Hari baharu.
        XCTAssertTrue(lupakanSebelumCabaran(lama: lama, baru: lama, hariIni: "2026-12-10"))
    }

    func testTamatSegerak() {
        XCTAssertEqual(tamatSegerak(adaSandaran: true, rekodDimuat: false), .gunaSandaran)
        XCTAssertEqual(tamatSegerak(adaSandaran: true, rekodDimuat: true), .gunaSandaran)
        XCTAssertEqual(tamatSegerak(adaSandaran: false, rekodDimuat: false), .gagal)
        XCTAssertEqual(tamatSegerak(adaSandaran: false, rekodDimuat: true), .tunggu)
    }

    func testSaatTungguPelayan() {
        XCTAssertEqual(saatTungguPelayan, 10)
    }

    func testPatutPasangSemula() {
        XCTAssertFalse(patutPasangSemula(hariPasang: hariIni, hariIni: hariIni, menyimpan: false, menaip: false))
        XCTAssertTrue(patutPasangSemula(hariPasang: "2026-11-30", hariIni: "2026-12-01", menyimpan: false, menaip: false))
        XCTAssertFalse(patutPasangSemula(hariPasang: "2026-11-30", hariIni: "2026-12-01", menyimpan: true, menaip: false))
        XCTAssertFalse(patutPasangSemula(hariPasang: "2026-11-30", hariIni: "2026-12-01", menyimpan: false, menaip: true))
    }
}
