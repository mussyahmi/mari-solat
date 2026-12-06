import XCTest
@testable import Teras

final class PelanAzanTest: XCTestCase {
    private var asalTz = NSTimeZone.default

    override func setUp() { asalTz = NSTimeZone.default }
    override func tearDown() { NSTimeZone.default = asalTz }

    private func dis() -> [WaktuHari] { try! binaBulan(Fixtur.data("solat-SGR01-2026-12.json")) }
    /// Jan 2027 dibina dari fixtur Dis (sama seperti StorWaktuTest).
    private func jan() -> [WaktuHari] {
        let s = String(data: Fixtur.data("solat-SGR01-2026-12.json"), encoding: .utf8)!
            .replacingOccurrences(of: "\"year\":2026", with: "\"year\":2027")
            .replacingOccurrences(of: "\"month_number\":12", with: "\"month_number\":1")
        return try! binaBulan(Data(s.utf8))
    }
    /// 40 hari tersimpan: 2 Dis 2026 hingga 10 Jan 2027.
    private func empatPuluhHari() -> [WaktuHari] { Array((dis() + jan()).dropFirst(1).prefix(40)) }

    private func myt(_ t: Int, _ b: Int, _ h: Int, _ j: Int, _ m: Int = 0) -> Date {
        kalendarMYT.date(from: DateComponents(year: t, month: b, day: h, hour: j, minute: m))!
    }

    private func jam(_ d: Date) -> String {
        let f = DateFormatter()
        f.calendar = kalendarMYT
        f.timeZone = MYT
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "HH:mm"
        return f.string(from: d)
    }

    private let aktif = Tetapan(zon: "SGR01", azanAktif: true)

    func testTidakMelebihi61() {
        let hari = empatPuluhHari()
        XCTAssertEqual(hari.count, 40)
        let pelan = pelanAzan(hari: hari, t: aktif, kini: myt(2026, 12, 2, 0, 30))
        XCTAssertLessThanOrEqual(pelan.count, 61)
        XCTAssertEqual(pelan.count, 61) // 12 hari x 5 + peringatan akhir
        XCTAssertEqual(pelan.last?.id, "azan-akhir")
        XCTAssertNil(pelan.last?.bunyi)
        XCTAssertNil(pelan.last?.waktu)
        XCTAssertEqual(Set(pelan.map(\.id)).count, pelan.count)
        // Peringatan akhir 1 minit selepas azan terakhir.
        let azanTerakhir = pelan[pelan.count - 2]
        XCTAssertEqual(pelan.last!.masa.timeIntervalSince(azanTerakhir.masa), 60)
        XCTAssertEqual(azanTerakhir.id, "azan-2026-12-13-isyak")
    }

    func testWaktuDimatikanTiadaDalamPelan() {
        var t = aktif
        t.azanWaktu[.asar] = false
        let pelan = pelanAzan(hari: empatPuluhHari(), t: t, kini: myt(2026, 12, 2, 0, 30))
        XCTAssertFalse(pelan.isEmpty)
        XCTAssertFalse(pelan.contains { $0.id.hasSuffix("-asar") })
        XCTAssertFalse(pelan.contains { $0.waktu == .asar })
    }

    func testZonMasaPerantiNewYork() {
        NSTimeZone.default = TimeZone(identifier: "America/New_York")!
        let pelan = pelanAzan(hari: empatPuluhHari(), t: aktif, kini: myt(2026, 12, 2, 12))
        let subuh = pelan.first { $0.waktu == .subuh }!
        XCTAssertEqual(subuh.id, "azan-2026-12-03-subuh")
        XCTAssertEqual(jam(subuh.masa), "05:53")
        XCTAssertEqual(pelan.first?.id, "azan-2026-12-02-zohor")
    }

    func testHanyaMasaHadapan() {
        let kini = myt(2026, 12, 2, 14)
        let pelan = pelanAzan(hari: empatPuluhHari(), t: aktif, kini: kini)
        XCTAssertEqual(pelan.first?.id, "azan-2026-12-02-asar")
        XCTAssertTrue(pelan.allSatisfy { $0.masa > kini })
    }

    func testAzanMatiTiadaPermintaan() {
        var t = aktif
        t.azanAktif = false
        XCTAssertEqual(pelanAzan(hari: empatPuluhHari(), t: t, kini: myt(2026, 12, 2, 0, 30)), [])
    }

    func testBunyiDanTeks() {
        let pelan = pelanAzan(hari: empatPuluhHari(), t: aktif, kini: myt(2026, 12, 2, 0, 30))
        let subuh = pelan.first { $0.waktu == .subuh }!
        XCTAssertEqual(subuh.bunyi, "azan_subuh.caf")
        XCTAssertTrue(subuh.tajuk.hasPrefix("Waktu Subuh · "), subuh.tajuk)
        XCTAssertEqual(subuh.isi, "Sudah masuk waktu Subuh.")
        XCTAssertEqual(pelan.first { $0.waktu == .maghrib }!.bunyi, "azan_standard.caf")
        XCTAssertEqual(pelan.last!.tajuk, "MariSolat")
        XCTAssertEqual(pelan.last!.isi, "Buka MariSolat untuk meneruskan azan")
        var en = aktif
        en.bahasa = "en"
        XCTAssertEqual(pelanAzan(hari: empatPuluhHari(), t: en, kini: myt(2026, 12, 2, 0, 30)).last!.isi,
                       "Open MariSolat to keep the azan going")
    }

    func testTeksIkutBahasa() {
        XCTAssertEqual(TeksAzan.tajuk(.zohor, bahasa: "en"), "Zohor time")
        XCTAssertEqual(TeksAzan.isi(.zohor, bahasa: "en"), "It is now time for Zohor.")
        XCTAssertEqual(TeksAzan.tajuk(.zohor, bahasa: "ms"), "Waktu Zohor")
        XCTAssertEqual(TeksAzan.isi(.isyak, bahasa: "ms"), "Sudah masuk waktu Isyak.")
        XCTAssertEqual(TeksAzan.berhenti(bahasa: "en"), "Stop")
        XCTAssertEqual(TeksAzan.berhenti(bahasa: "ms"), "Berhenti")
        // Bahasa tidak dikenali jatuh ke BM.
        XCTAssertEqual(TeksAzan.tajuk(.asar, bahasa: "xx"), "Waktu Asar")
    }

    func testTeksDenganMasaDanZon() {
        let masa = myt(2026, 12, 6, 13, 7)
        XCTAssertEqual(TeksAzan.tajuk(.zohor, masa: masa, bahasa: "ms"), "Waktu Zohor · 1:07 PM")
        XCTAssertEqual(TeksAzan.tajuk(.zohor, masa: masa, bahasa: "en"), "Zohor time · 1:07 PM")
        XCTAssertEqual(TeksAzan.isi(.zohor, zon: "Sepang", bahasa: "ms"), "Sudah masuk waktu Zohor bagi Sepang.")
        XCTAssertEqual(TeksAzan.isi(.zohor, zon: "Sepang", bahasa: "en"), "It is now time for Zohor in Sepang.")
        // Tiada nama zon: ayat asal.
        XCTAssertEqual(TeksAzan.isi(.zohor, zon: nil, bahasa: "ms"), "Sudah masuk waktu Zohor.")
        XCTAssertEqual(TeksAzan.isi(.zohor, zon: "  ", bahasa: "en"), "It is now time for Zohor.")
    }

    func testPelanMembawaMasaDanZon() {
        var t = aktif
        t.namaZon = "Sepang"
        let p = pelanAzan(hari: empatPuluhHari(), t: t, kini: myt(2026, 12, 2, 0, 30)).first!
        XCTAssertTrue(p.tajuk.hasPrefix("Waktu Subuh · "))
        XCTAssertTrue(p.tajuk.hasSuffix(" AM"))
        XCTAssertEqual(p.isi, "Sudah masuk waktu Subuh bagi Sepang.")
    }

    func testIdBasiHanyaAzanYangTiadaDalamPelanBaharu() {
        let lama = ["azan-2026-12-02-asar", "azan-2026-12-02-isyak", "azan-akhir", "uji-azan", "lain"]
        let baharu = ["azan-2026-12-02-isyak", "azan-akhir", "azan-2026-12-03-subuh"]
        XCTAssertEqual(idBasi(lama: lama, baharu: baharu), ["azan-2026-12-02-asar"])
        XCTAssertEqual(idBasi(lama: lama, baharu: []), ["azan-2026-12-02-asar", "azan-2026-12-02-isyak", "azan-akhir"])
        XCTAssertEqual(idBasi(lama: [], baharu: baharu), [])
    }
}
