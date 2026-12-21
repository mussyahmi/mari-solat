import XCTest
@testable import Teras

final class ButiranTest: XCTestCase {
    private func a(_ id: String, mula: String, jenis: String = "sasaran", jadual: Jadual? = nil, sasaran: Int? = nil) -> Amalan {
        Amalan(id: id, nama: id, jenis: jenis, sasaran: sasaran, jadual: jadual, mula: mula, susunan: 0)
    }

    func testAwalNavigasiAmbilMulaTerawal() {
        let s = [a("x", mula: "2026-03-01"), a("y", mula: "2025-11-20"), a("z", mula: "2026-01-05")]
        XCTAssertEqual(awalNavigasi(s, hariIni: "2026-12-21"), "2025-11-20")
        // Tiada amalan, atau mula selepas hari ini: berhenti pada hari ini (seperti `reduce` web).
        XCTAssertEqual(awalNavigasi([], hariIni: "2026-12-21"), "2026-12-21")
        XCTAssertEqual(awalNavigasi([a("x", mula: "2027-01-01")], hariIni: "2026-12-21"), "2026-12-21")
    }

    func testPengawalBelumMasuk() {
        let tz = MYT
        var k = Calendar(identifier: .gregorian); k.timeZone = tz
        func jam(_ h: Int, _ m: Int) -> Date { k.date(from: DateComponents(year: 2026, month: 12, day: 21, hour: h, minute: m))! }
        let masa: [Waktu: Date] = [.subuh: jam(5, 50), .zohor: jam(13, 10), .asar: jam(16, 20), .maghrib: jam(19, 5), .isyak: jam(20, 20)]
        let kini = jam(14, 0)
        // Hari ini: Asar, Maghrib dan Isyak belum masuk; Subuh dan Zohor sudah.
        XCTAssertFalse(solatBelumMasuk(.zohor, masa: masa, kini: kini, dipilih: "2026-12-21", hariIni: "2026-12-21"))
        XCTAssertTrue(solatBelumMasuk(.isyak, masa: masa, kini: kini, dipilih: "2026-12-21", hariIni: "2026-12-21"))
        XCTAssertTrue(solatBelumMasuk(.asar, masa: masa, kini: kini, dipilih: "2026-12-21", hariIni: "2026-12-21"))
        // Tepat pada waktunya sudah masuk.
        XCTAssertFalse(solatBelumMasuk(.asar, masa: masa, kini: jam(16, 20), dipilih: "2026-12-21", hariIni: "2026-12-21"))
        // Hari lepas: dibenarkan.
        XCTAssertFalse(solatBelumMasuk(.isyak, masa: masa, kini: kini, dipilih: "2026-12-20", hariIni: "2026-12-21"))
        // Tiada data waktu: dibenarkan.
        XCTAssertFalse(solatBelumMasuk(.isyak, masa: [:], kini: kini, dipilih: "2026-12-21", hariIni: "2026-12-21"))
    }

    func testWaktuSemasaSepertiWeb() {
        var k = Calendar(identifier: .gregorian); k.timeZone = MYT
        func jam(_ h: Int, _ m: Int) -> Date { k.date(from: DateComponents(year: 2026, month: 12, day: 21, hour: h, minute: m))! }
        let masa: [Waktu: Date] = [.subuh: jam(5, 50), .syuruk: jam(7, 10), .zohor: jam(13, 10), .asar: jam(16, 20), .maghrib: jam(19, 5), .isyak: jam(20, 20)]
        XCTAssertNil(waktuSemasa(masa, kini: jam(4, 0)))
        XCTAssertEqual(waktuSemasa(masa, kini: jam(6, 0)), .subuh)
        // Antara Syuruk dan Zohor tiada waktu fardu berjalan.
        XCTAssertNil(waktuSemasa(masa, kini: jam(9, 0)))
        XCTAssertEqual(waktuSemasa(masa, kini: jam(17, 0)), .asar)
        XCTAssertEqual(waktuSemasa(masa, kini: jam(23, 0)), .isyak)
        XCTAssertNil(waktuSemasa([:], kini: jam(12, 0)))
    }

    func testPudarJikaTidakDijadualkan() {
        let h = Hijri(ofset: 0)
        // 2026-12-21 ialah Isnin (1).
        let selasa = a("p", mula: "2026-01-01", jenis: "jadual", jadual: .hari([2]))
        let isnin = a("q", mula: "2026-01-01", jenis: "jadual", jadual: .hari([1]))
        XCTAssertTrue(pudarPada(selasa, "2026-12-21", h))
        XCTAssertFalse(pudarPada(isnin, "2026-12-21", h))
        // Sebelum mula: pudar juga.
        XCTAssertTrue(pudarPada(a("r", mula: "2026-12-22"), "2026-12-21", h))
        XCTAssertFalse(pudarPada(a("r", mula: "2026-12-21"), "2026-12-21", h))
        // Solat tidak pernah dipudarkan oleh senarai ini (kadnya sentiasa dipaparkan).
        XCTAssertFalse(pudarPada(a("s", mula: "2026-12-22", jenis: "solat"), "2026-12-21", h))
    }

    func testKemajuanSasaran() {
        // Tanpa baki: perlu = sasaran.
        var k = kemajuanSasaran(sasaran: 5, baki: 0, dibuat: 2)
        XCTAssertEqual(k.perlu, 5); XCTAssertEqual(k.kadar, 0.4, accuracy: 1e-9)
        XCTAssertFalse(k.siap); XCTAssertFalse(k.amaran); XCTAssertFalse(k.tunjukPerlu)
        // Dengan baki: perlu = sasaran + baki, baris "Perlu n" dipaparkan.
        k = kemajuanSasaran(sasaran: 5, baki: 3, dibuat: 4)
        XCTAssertEqual(k.perlu, 8); XCTAssertEqual(k.kadar, 0.5, accuracy: 1e-9)
        XCTAssertTrue(k.tunjukPerlu); XCTAssertFalse(k.siap); XCTAssertFalse(k.amaran)
        // Melebihi sasaran tetapi belum melunas baki: bar amaran.
        k = kemajuanSasaran(sasaran: 5, baki: 3, dibuat: 6)
        XCTAssertTrue(k.amaran); XCTAssertFalse(k.siap)
        // Siap: kadar dihadkan 1; baris Perlu tidak dipaparkan.
        k = kemajuanSasaran(sasaran: 5, baki: 3, dibuat: 12)
        XCTAssertEqual(k.kadar, 1); XCTAssertTrue(k.siap); XCTAssertFalse(k.tunjukPerlu)
        k = kemajuanSasaran(sasaran: 5, baki: 0, dibuat: 5)
        XCTAssertTrue(k.siap); XCTAssertFalse(k.amaran)
    }

    func testBarisSyawal() {
        let h = Hijri(ofset: 0)
        let syawal = a("sy", mula: "2025-01-01", jenis: "jadual", jadual: .syawal)
        let harian = a("hr", mula: "2025-01-01", jenis: "jadual", jadual: .harian)
        // Syawal 1447 bermula 2026-03-20 (hampir); gunakan kiraSyawal sebagai sumber kebenaran.
        let log: LogTahun = ["2026-03-25": LogHari(selesai: true), "2026-03-26": LogHari(selesai: true), "2026-03-27": LogHari(selesai: false)]
        XCTAssertEqual(barisSyawal(syawal, log, "2026-03-26", h), kiraSyawal(log, "2026-03-26", h))
        XCTAssertEqual(barisSyawal(syawal, log, "2026-03-26", h), 2)
        XCTAssertNil(barisSyawal(harian, log, "2026-03-26", h))
        XCTAssertNil(barisSyawal(a("sas", mula: "2025-01-01"), log, "2026-03-26", h))
        XCTAssertEqual(SASARAN_SYAWAL, 6)
    }
}
