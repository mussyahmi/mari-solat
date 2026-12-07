import XCTest
@testable import Teras

private struct LuarTalian: Error {}

private final class Bendera: @unchecked Sendable {
    private let kunci = NSLock()
    private var v = false
    func naik() { kunci.lock(); v = true; kunci.unlock() }
    var nilai: Bool { kunci.lock(); defer { kunci.unlock() }; return v }
}

final class ZonLatarTest: XCTestCase {
    private var akar: URL!
    private let sgr = Zon(jakimCode: "SGR01", negeri: "Selangor", daerah: "Gombak")
    private let wly = Zon(jakimCode: "WLY01", negeri: "WP", daerah: "Kuala Lumpur")
    /// Dalam bulan fixtur (Dis 2026), supaya waktu SGR01 "hari ini" wujud.
    private let kini = kalendarMYT.date(from: DateComponents(year: 2026, month: 12, day: 2, hour: 12))!

    override func setUp() {
        akar = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try! FileManager.default.createDirectory(at: akar, withIntermediateDirectories: true)
    }
    override func tearDown() { try? FileManager.default.removeItem(at: akar) }

    private func stor(_ t: Tetapan) -> (StorTetapan, StorSemakanZon) {
        let d = UserDefaults(suiteName: UUID().uuidString)!
        let s = StorTetapan(defaults: d)
        s.ubah { $0 = t }
        return (s, StorSemakanZon(defaults: d))
    }
    private func waktu(ada: Bool) -> StorWaktu {
        StorWaktu(akar: akar) { zon, _, _ in
            guard ada, zon == "SGR01" else { throw LuarTalian() }
            return Fixtur.data("solat-SGR01-2026-12.json")
        }
    }
    private func auto() -> Tetapan { Tetapan(zon: "WLY01", namaZon: "Kuala Lumpur", zonManual: false) }

    // jarak
    func testJarakKlKeShahAlam() {
        // KLCC ke Shah Alam lebih kurang 25 km.
        let d = jarakKm(lat1: 3.1579, lng1: 101.7116, lat2: 3.0733, lng2: 101.5185)
        XCTAssertEqual(d, 23.4, accuracy: 1.5)
        XCTAssertEqual(jarakKm(lat1: 3, lng1: 101, lat2: 3, lng2: 101), 0, accuracy: 1e-9)
    }

    // perluLokasiWidget
    func testManualTidakMintaLokasi() {
        var t = auto(); t.zonManual = true
        XCTAssertFalse(perluLokasiWidget(t, izin: true, akhir: nil, kini: kini))
    }
    func testTanpaIzinWidgetTidakMintaLokasi() {
        XCTAssertFalse(perluLokasiWidget(auto(), izin: false, akhir: nil, kini: kini))
    }
    func testBelumPernahSemakMintaLokasi() {
        XCTAssertTrue(perluLokasiWidget(auto(), izin: true, akhir: nil, kini: kini))
    }
    func testSemakanBaharuDilangkau() {
        let a = SemakanZon(lat: 3, lng: 101, zon: "WLY01", masa: kini.addingTimeInterval(-60))
        XCTAssertFalse(perluLokasiWidget(auto(), izin: true, akhir: a, kini: kini))
    }
    func testSemakanLamaMintaLagi() {
        let a = SemakanZon(lat: 3, lng: 101, zon: "WLY01", masa: kini.addingTimeInterval(-SELANG_SEMAK_ZON))
        XCTAssertTrue(perluLokasiWidget(auto(), izin: true, akhir: a, kini: kini))
    }
    func testSemakanZonLainMintaLagi() {
        let a = SemakanZon(lat: 3, lng: 101, zon: "SGR01", masa: kini)
        XCTAssertTrue(perluLokasiWidget(auto(), izin: true, akhir: a, kini: kini))
    }
    func testJamDiundurMintaLagi() {
        let a = SemakanZon(lat: 3, lng: 101, zon: "WLY01", masa: kini.addingTimeInterval(3600))
        XCTAssertTrue(perluLokasiWidget(auto(), izin: true, akhir: a, kini: kini))
    }

    // perluTanyaZon
    func testDekatZonSamaTidakTanya() {
        let a = SemakanZon(lat: 3.1579, lng: 101.7116, zon: "WLY01", masa: kini)
        XCTAssertFalse(perluTanyaZon(akhir: a, lat: 3.16, lng: 101.715, zonSemasa: "WLY01"))
    }
    func testJauhTanya() {
        let a = SemakanZon(lat: 3.1579, lng: 101.7116, zon: "WLY01", masa: kini)
        XCTAssertTrue(perluTanyaZon(akhir: a, lat: 3.0733, lng: 101.5185, zonSemasa: "WLY01"))
    }
    func testZonSemasaLainTanya() {
        let a = SemakanZon(lat: 3, lng: 101, zon: "SGR01", masa: kini)
        XCTAssertTrue(perluTanyaZon(akhir: a, lat: 3, lng: 101, zonSemasa: "WLY01"))
        XCTAssertTrue(perluTanyaZon(akhir: nil, lat: 3, lng: 101, zonSemasa: "WLY01"))
        XCTAssertTrue(perluTanyaZon(akhir: a, lat: 3, lng: 101, zonSemasa: nil))
    }

    // masaMuatWidget
    func testMasaMuatWidget() {
        XCTAssertNil(masaMuatWidget(kini: kini, adaEntri: true, auto: false))
        XCTAssertEqual(masaMuatWidget(kini: kini, adaEntri: false, auto: false), kini.addingTimeInterval(3600))
        XCTAssertEqual(masaMuatWidget(kini: kini, adaEntri: true, auto: true), kini.addingTimeInterval(SELANG_MUAT_WIDGET_AUTO))
    }

    // denganHad
    func testDenganHadSiap() async {
        let r = await denganHad(1) { 7 }
        XCTAssertEqual(r, 7)
    }
    func testDenganHadTamatMasa() async {
        let mula = Date()
        let r: Int? = await denganHad(0.1) {
            // Tidak menghormati pembatalan: tetap mesti kembali tepat pada masanya.
            await withCheckedContinuation { (c: CheckedContinuation<Void, Never>) in
                DispatchQueue.global().asyncAfter(deadline: .now() + 2) { c.resume() }
            }
            return 1
        }
        XCTAssertNil(r)
        XCTAssertLessThan(Date().timeIntervalSince(mula), 1.5)
    }

    // StorSemakanZon
    func testStorSemakanPusingBalik() {
        let s = StorSemakanZon(defaults: UserDefaults(suiteName: UUID().uuidString)!)
        XCTAssertNil(s.baca())
        let a = SemakanZon(lat: 3.1, lng: 101.6, zon: "WLY01", masa: kini)
        s.simpan(a)
        XCTAssertEqual(s.baca(), a)
    }

    // kemasZonLatar
    func testZonBertukarSelepasWaktuDisimpan() async {
        let (t, s) = stor(auto())
        let w = waktu(ada: true)
        let z = await kemasZonLatar(tetapan: t, waktu: w, semakan: s, lat: 3.07, lng: 101.52, kini: kini) { [sgr] _, _ in sgr }
        XCTAssertEqual(z, sgr)
        XCTAssertEqual(t.baca().zon, "SGR01")
        XCTAssertEqual(t.baca().namaZon, "Gombak")
        XCTAssertFalse(t.baca().zonManual)
        let hari = await w.hari(zon: "SGR01", tarikh: "2026-12-02")
        XCTAssertNotNil(hari)
        XCTAssertEqual(s.baca()?.zon, "SGR01")
    }
    func testTiadaWaktuZonKekal() async {
        let (t, s) = stor(auto())
        let z = await kemasZonLatar(tetapan: t, waktu: waktu(ada: false), semakan: s, lat: 3.07, lng: 101.52, kini: kini) { [sgr] _, _ in sgr }
        XCTAssertNil(z)
        XCTAssertEqual(t.baca(), auto())
    }
    func testApiGagalTiadaPerubahan() async {
        let (t, s) = stor(auto())
        let z = await kemasZonLatar(tetapan: t, waktu: waktu(ada: true), semakan: s, lat: 3.07, lng: 101.52, kini: kini) { _, _ in nil }
        XCTAssertNil(z)
        XCTAssertEqual(t.baca(), auto())
        XCTAssertNil(s.baca())
    }
    func testManualTidakDisentuh() async {
        var m = auto(); m.zonManual = true
        let (t, s) = stor(m)
        let ditanya = Bendera()
        let z = await kemasZonLatar(tetapan: t, waktu: waktu(ada: true), semakan: s, lat: 3.07, lng: 101.52, kini: kini) { [sgr] _, _ in
            ditanya.naik(); return sgr
        }
        XCTAssertNil(z)
        XCTAssertFalse(ditanya.nilai)
        XCTAssertEqual(t.baca(), m)
    }
    func testZonSamaTiadaPerubahan() async {
        let (t, s) = stor(auto())
        let z = await kemasZonLatar(tetapan: t, waktu: waktu(ada: true), semakan: s, lat: 3.15, lng: 101.71, kini: kini) { [wly] _, _ in wly }
        XCTAssertNil(z)
        XCTAssertEqual(t.baca(), auto())
        XCTAssertEqual(s.baca()?.zon, "WLY01")
    }
    func testDekatSemakanLaluTidakTanyaApi() async {
        let (t, s) = stor(auto())
        let lama = SemakanZon(lat: 3.15, lng: 101.71, zon: "WLY01", masa: kini.addingTimeInterval(-3600))
        s.simpan(lama)
        let ditanya = Bendera()
        let z = await kemasZonLatar(tetapan: t, waktu: waktu(ada: true), semakan: s, lat: 3.151, lng: 101.711, kini: kini) { [sgr] _, _ in
            ditanya.naik(); return sgr
        }
        XCTAssertNil(z)
        XCTAssertFalse(ditanya.nilai)
        // Titik asal kekal, masa dikemas kini.
        XCTAssertEqual(s.baca(), SemakanZon(lat: 3.15, lng: 101.71, zon: "WLY01", masa: kini))
    }

    // umumSemula
    func testUmumSemulaMenghantarNilaiDariProsesLain() async {
        let d = UserDefaults(suiteName: UUID().uuidString)!
        let s = StorTetapan(defaults: d)
        var i = s.aliran().makeAsyncIterator()
        _ = await i.next()
        // Proses lain (widget) menulis terus ke UserDefaults yang sama.
        StorTetapan(defaults: d).ubah { $0.zon = "SGR01" }
        s.umumSemula()
        let b = await i.next()
        XCTAssertEqual(b?.zon, "SGR01")
    }
}
