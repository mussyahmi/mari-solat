import XCTest
@testable import Teras

final class WaktuTest: XCTestCase {
    private var asalTz = NSTimeZone.default

    override func setUp() { asalTz = NSTimeZone.default }
    override func tearDown() { NSTimeZone.default = asalTz }

    private func jam(_ h: WaktuHari, _ w: Waktu) -> String {
        let f = DateFormatter()
        f.calendar = kalendarMYT
        f.timeZone = MYT
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "HH:mm"
        return f.string(from: h.pada(w))
    }

    func testBinaBulanSGR01SamaDenganWeb() throws {
        let hari = try binaBulan(Fixtur.data("solat-SGR01-2026-12.json"))
        XCTAssertEqual(hari.count, 31)
        let d = try XCTUnwrap(hari.first { $0.tarikh == "2026-12-02" })
        XCTAssertEqual(jam(d, .imsak), "05:43")
        XCTAssertEqual(jam(d, .subuh), "05:53")
        XCTAssertEqual(jam(d, .syuruk), "07:02")
        XCTAssertEqual(jam(d, .dhuha), "07:25")
        XCTAssertEqual(jam(d, .zohor), "13:05")
        XCTAssertEqual(jam(d, .asar), "16:28")
        XCTAssertEqual(jam(d, .maghrib), "19:03")
        XCTAssertEqual(jam(d, .isyak), "20:17")
        XCTAssertEqual(d.hijri, "1448-06-22")
        // Codable pergi-balik
        let balik = try JSONDecoder().decode(WaktuHari.self, from: JSONEncoder().encode(d))
        XCTAssertEqual(balik, d)
    }

    func testTakBergantungZonMasaPeranti() throws {
        NSTimeZone.default = TimeZone(identifier: "Europe/London")!
        let d = try binaBulan(Fixtur.data("solat-SGR01-2026-12.json"))[1]
        XCTAssertEqual(jam(d, .subuh), "05:53")
        XCTAssertEqual(d.tarikh, "2026-12-02")
    }

    func testApiRalatBilaStatusBukanOK() async {
        let api = ApiSolat(ambil: { _ in Data(#"{"status":"error"}"#.utf8) })
        do {
            let data = try await api.bulan(zon: "SGR01", tahun: 2026, bulan: 12)
            _ = try binaBulan(data)
            XCTFail("patut ralat")
        } catch {}
        XCTAssertThrowsError(try binaBulan(Data(#"{"status":"error"}"#.utf8)))
    }

    func testSenaraiZonDanZonTerdekat() async throws {
        let api = ApiSolat(ambil: { url in
            if url.path == "/zones" {
                return Data(#"[{"jakimCode":"SGR01","negeri":"Selangor","daerah":"Gombak"}]"#.utf8)
            }
            XCTAssertEqual(url.path, "/zones/3.1/101.7")
            return Data(#"{"zone":"WLY01","state":"Wilayah","district":"KL"}"#.utf8)
        })
        let s = try await api.senaraiZon()
        XCTAssertEqual(s, [Zon(jakimCode: "SGR01", negeri: "Selangor", daerah: "Gombak")])
        let z = try await api.zonTerdekat(lat: 3.1, lng: 101.7)
        XCTAssertEqual(z.jakimCode, "WLY01")
    }
}
