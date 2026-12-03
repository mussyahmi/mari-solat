import XCTest
@testable import Teras

/// Port android/.../widget/IsiWidgetTest.kt, ditambah entri timeline.
final class IsiWidgetTest: XCTestCase {
    private func bulan() throws -> [WaktuHari] { try binaBulan(Fixtur.data("solat-SGR01-2026-12.json")) }
    private func hari(_ d: Int) throws -> WaktuHari { try bulan().first { $0.tarikh == String(format: "2026-12-%02d", d) }! }
    private func pada(_ j: Int, _ m: Int = 0, hari d: Int = 2) -> Date {
        kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: d, hour: j, minute: m))!
    }

    func testSelepasIsyakSenaraiEsok() throws {
        let i = try XCTUnwrap(isiWidget(hariIni: hari(2), esok: hari(3), kini: pada(21)))
        XCTAssertEqual(i.waktu, .subuh)
        XCTAssertEqual(i.masa, try hari(3).pada(.subuh))
        XCTAssertEqual(i.senarai.map(\.waktu), Waktu.fardu)
        // Selepas Isyak, lima waktu itu ialah esok: Subuh yang disorot ialah Subuh esok.
        XCTAssertEqual(i.senarai.first { $0.waktu == .subuh }?.masa, try hari(3).pada(.subuh))
        XCTAssertEqual(i.senarai.last?.masa, try hari(3).pada(.isyak))
        XCTAssertEqual(i.disorot, .subuh)
    }

    func testTengahHariSenaraiHariIni() throws {
        let i = try XCTUnwrap(isiWidget(hariIni: hari(2), esok: hari(3), kini: pada(12)))
        XCTAssertEqual(i.waktu, .zohor)
        XCTAssertEqual(i.masa, try hari(2).pada(.zohor))
        XCTAssertEqual(i.senarai.first?.masa, try hari(2).pada(.subuh))
        XCTAssertEqual(i.disorot, .zohor)
    }

    /// Selepas Subuh yang seterusnya ialah Syuruk (bukan fardu): sorotan jatuh pada Zohor.
    func testSelepasSubuhSyurukSorotZohor() throws {
        let k = try hari(2).pada(.subuh).addingTimeInterval(60)
        let i = try XCTUnwrap(isiWidget(hariIni: hari(2), esok: hari(3), kini: k))
        XCTAssertEqual(i.waktu, .syuruk)
        XCTAssertEqual(i.disorot, .zohor)
    }

    func testTanpaEsokSelepasIsyakNil() throws {
        XCTAssertNil(isiWidget(hariIni: try hari(2), esok: nil, kini: pada(21)))
    }

    /// Satu entri sekarang, kemudian satu pada setiap sempadan yang mengubah isi widget
    /// (Subuh, Syuruk, Zohor, Asar, Maghrib, Isyak) bagi dua hari yang diberi.
    func testEntriSetiapSempadan() throws {
        let h2 = try hari(2), h3 = try hari(3)
        let kini = pada(12)
        let e = entriTimeline(hari: [h2, h3], kini: kini)
        let jangka = [kini, h2.pada(.zohor), h2.pada(.asar), h2.pada(.maghrib), h2.pada(.isyak)]
            + urutanSeterusnya.map { h3.pada($0) }
        XCTAssertEqual(e, jangka)
        XCTAssertEqual(e, e.sorted())
    }

    func testEntriTepatPadaSempadanTidakBerganda() throws {
        let h2 = try hari(2), h3 = try hari(3)
        let kini = h2.pada(.asar)
        let e = entriTimeline(hari: [h2, h3], kini: kini)
        XCTAssertEqual(e.first, kini)
        XCTAssertEqual(e.filter { $0 == kini }.count, 1)
        XCTAssertEqual(e.count, 1 + 2 + 6) // kini, Maghrib, Isyak, enam esok
    }

    func testEntriTanpaHari() { XCTAssertEqual(entriTimeline(hari: [], kini: pada(12)), [pada(12)]) }

    /// Isi setiap entri: selepas Isyak hari 2 widget sudah menunjuk Subuh hari 3.
    func testIsiPadaSetiapEntri() throws {
        let semua = [try hari(2), try hari(3), try hari(4)]
        let isyak = semua[0].pada(.isyak)
        let i = try XCTUnwrap(isiPada(isyak, hari: semua))
        XCTAssertEqual(i.waktu, .subuh)
        XCTAssertEqual(i.masa, semua[1].pada(.subuh))
        // Selepas tengah malam MYT (hari 3), masih Subuh hari 3, senarai hari 3.
        let malam = pada(0, 30, hari: 3)
        let j = try XCTUnwrap(isiPada(malam, hari: semua))
        XCTAssertEqual(j.masa, semua[1].pada(.subuh))
        XCTAssertEqual(j.senarai.last?.masa, semua[1].pada(.isyak))
        XCTAssertNil(isiPada(pada(12, hari: 9), hari: semua))
    }

    func testTeksWidget() {
        XCTAssertEqual(TeksWidget.dalam(bahasa: "ms"), "dalam")
        XCTAssertEqual(TeksWidget.dalam(bahasa: "en"), "in")
        XCTAssertEqual(TeksWidget.pilihZon(bahasa: "en"), "Open MariSolat to choose a zone")
        XCTAssertEqual(TeksWidget.pilihZon(bahasa: "xx"), "Buka MariSolat untuk memilih zon")
        XCTAssertEqual(TeksWidget.kemasKini(bahasa: "ms"), "Buka MariSolat untuk mengemas kini waktu")
        XCTAssertEqual(TeksWidget.kemasKini(bahasa: "en"), "Open MariSolat to update the times")
        for b in ["ms", "en"] {
            for s in [TeksWidget.dalam(bahasa: b), TeksWidget.pilihZon(bahasa: b), TeksWidget.kemasKini(bahasa: b),
                      TeksWidget.penerangan(bahasa: b)] {
                XCTAssertFalse(s.contains("\u{2014}"))
            }
        }
    }

    /// Warna widget sama dengan token aplikasi: kad putih (cerah), rona aksen pada teks.
    func testWarnaWidget() {
        let c = warnaWidget(aksen: "ungu", gelap: false)
        XCTAssertEqual(c.kad, oklch(1, 0, 0))
        XCTAssertEqual(c.teks, oklch(0.205, 0.030, 295))
        XCTAssertEqual(c.redup, oklch(0.50, 0.030, 295))
        let g = warnaWidget(aksen: "hijau", gelap: true)
        XCTAssertEqual(g.kad, oklch(0.215, 0.026, 162))
        XCTAssertEqual(g.w[indeksWaktu(.subuh)], oklch(0.76, 0.14, 295))
        XCTAssertEqual(warnaWidget(aksen: "tiada", gelap: false), c)
    }
}
