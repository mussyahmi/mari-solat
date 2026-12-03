import XCTest
@testable import Teras

private struct LuarTalian: Error {}

final class StorWaktuTest: XCTestCase {
    private var akar: URL!

    override func setUp() {
        akar = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try! FileManager.default.createDirectory(at: akar.appendingPathComponent("waktu"), withIntermediateDirectories: true)
    }
    override func tearDown() { try? FileManager.default.removeItem(at: akar) }

    private func fail(_ nama: String) -> URL { akar.appendingPathComponent("waktu/\(nama)") }
    private func seed(_ nama: String, _ d: Data) { try! d.write(to: fail(nama)) }

    private func dis() -> Data { Fixtur.data("solat-SGR01-2026-12.json") }
    /// Jan 2027 dibina dari fixtur Dis dengan menulis semula year dan month_number.
    private func jan() -> Data {
        var s = String(data: dis(), encoding: .utf8)!
        s = s.replacingOccurrences(of: "\"year\":2026", with: "\"year\":2027")
            .replacingOccurrences(of: "\"month_number\":12", with: "\"month_number\":1")
        return Data(s.utf8)
    }

    private func kini(_ t: Int, _ b: Int, _ h: Int) -> Date {
        kalendarMYT.date(from: DateComponents(year: t, month: b, day: h, hour: 12))!
    }

    func testJulatRentasBulan() async {
        seed("SGR01-2026-12.json", dis()); seed("SGR01-2027-01.json", jan())
        let stor = StorWaktu(akar: akar) { _, _, _ in throw LuarTalian() }
        let r = await stor.julat(zon: "SGR01", dari: "2026-12-31", bilangan: 3)
        XCTAssertEqual(r.map(\.tarikh), ["2026-12-31", "2027-01-01", "2027-01-02"])
    }

    func testHariTanpaRangkaian() async {
        seed("SGR01-2026-12.json", dis())
        let stor = StorWaktu(akar: akar) { _, _, _ in throw LuarTalian() }
        let h = await stor.hari(zon: "SGR01", tarikh: "2026-12-02")
        XCTAssertNotNil(h)
        let tiada = await stor.hari(zon: "SGR01", tarikh: "2027-03-01")
        XCTAssertNil(tiada)
    }

    func testFailRosakDianggapTiada() async {
        seed("SGR01-2026-12.json", Data("{rosak".utf8))
        let stor = StorWaktu(akar: akar) { _, _, _ in throw LuarTalian() }
        let h = await stor.hari(zon: "SGR01", tarikh: "2026-12-02")
        XCTAssertNil(h)
    }

    func testSegarkanSerentakTidakMemadamFail() async throws {
        let d = dis(), j = jan()
        let stor = StorWaktu(akar: akar) { _, _, b in
            try await Task.sleep(nanoseconds: 20_000_000)
            return b == 12 ? d : j
        }
        let k = kini(2026, 12, 2)
        async let a = stor.segarkan(zon: "SGR01", kini: k)
        async let b = stor.segarkan(zon: "SGR01", kini: k)
        let (x, y) = try await (a, b)
        XCTAssertTrue(x || y)
        XCTAssertTrue(FileManager.default.fileExists(atPath: fail("SGR01-2026-12.json").path))
        XCTAssertTrue(FileManager.default.fileExists(atPath: fail("SGR01-2027-01.json").path))
        let tmp = try FileManager.default.contentsOfDirectory(atPath: akar.appendingPathComponent("waktu").path)
            .filter { $0.hasSuffix(".tmp") }
        XCTAssertTrue(tmp.isEmpty)
    }

    func testSegarkanAmbilBulanIniDanDepanSekali() async throws {
        let d = dis(), j = jan()
        let p = Panggilan()
        let stor = StorWaktu(akar: akar) { z, t, b in await p.tambah("\(z)-\(t)-\(b)"); return b == 12 ? d : j }
        let k = kini(2026, 12, 31)
        let baharu = try await stor.segarkan(zon: "SGR01", kini: k)
        XCTAssertTrue(baharu)
        let senarai1 = await p.senarai
        XCTAssertEqual(senarai1, ["SGR01-2026-12", "SGR01-2027-1"])
        let lagi = try await stor.segarkan(zon: "SGR01", kini: k)
        XCTAssertFalse(lagi)
        let senarai2 = await p.senarai
        XCTAssertEqual(senarai2.count, 2)
    }

    func testSegarkanGagalSatuSimpanYangLain() async throws {
        let d = dis()
        let stor = StorWaktu(akar: akar) { _, _, b in if b == 1 { throw LuarTalian() }; return d }
        _ = try await stor.segarkan(zon: "SGR01", kini: kini(2026, 12, 31))
        XCTAssertTrue(FileManager.default.fileExists(atPath: fail("SGR01-2026-12.json").path))
        XCTAssertFalse(FileManager.default.fileExists(atPath: fail("SGR01-2027-01.json").path))
    }

    func testBadanTidakSahTidakDitulis() async throws {
        let d = dis()
        let stor = StorWaktu(akar: akar) { _, _, b in b == 1 ? Data("{bukan json".utf8) : d }
        _ = try await stor.segarkan(zon: "SGR01", kini: kini(2026, 12, 31))
        XCTAssertFalse(FileManager.default.fileExists(atPath: fail("SGR01-2027-01.json").path))
    }

    func testPastikanHanyaHariHilang() async {
        seed("SGR01-2026-12.json", dis())
        let p = Panggilan()
        let d = dis()
        let stor = StorWaktu(akar: akar) { _, t, b in await p.tambah("\(t)-\(b)"); return d }
        let ada = await stor.pastikan(zon: "SGR01", tarikh: "2026-12-02")
        XCTAssertTrue(ada)
        let s1 = await p.senarai
        XCTAssertTrue(s1.isEmpty)
        // hari yang tiada: bulan diambil
        let nov = String(data: d, encoding: .utf8)!.replacingOccurrences(of: "\"month_number\":12", with: "\"month_number\":11")
        let stor2 = StorWaktu(akar: akar) { _, _, _ in Data(nov.utf8) }
        let ada2 = await stor2.pastikan(zon: "SGR01", tarikh: "2026-11-30")
        XCTAssertTrue(ada2)
        XCTAssertTrue(FileManager.default.fileExists(atPath: fail("SGR01-2026-11.json").path))
    }
}

private actor Panggilan {
    var senarai: [String] = []
    func tambah(_ s: String) { senarai.append(s) }
}
