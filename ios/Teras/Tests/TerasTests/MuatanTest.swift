import XCTest
@testable import Teras

private struct LuarTalian: Error {}

/// Port Android MuatanTest.
final class MuatanTest: XCTestCase {
    private var akar: URL!

    override func setUp() {
        akar = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try! FileManager.default.createDirectory(at: akar.appendingPathComponent("waktu"), withIntermediateDirectories: true)
    }
    override func tearDown() { try? FileManager.default.removeItem(at: akar) }

    private func dis() -> Data { Fixtur.data("solat-SGR01-2026-12.json") }
    private let jan = Data("""
    {"zone":"SGR01","year":2027,"month":"JAN","month_number":1,"prayers":[
    {"day":1,"hijri":"1448-07-22","imsak":1798764000,"fajr":1798764600,"syuruk":1798768800,"dhuha":1798770300,"dhuhr":1798790600,"asr":1798802700,"maghrib":1798812000,"isha":1798816400}]}
    """.utf8)
    private var nov: Data {
        Data(String(data: jan, encoding: .utf8)!
            .replacingOccurrences(of: "\"year\":2027", with: "\"year\":2026")
            .replacingOccurrences(of: "\"month_number\":1,", with: "\"month_number\":11,")
            .replacingOccurrences(of: "\"day\":1,", with: "\"day\":30,").utf8)
    }
    private func seedDis() { try! dis().write(to: akar.appendingPathComponent("waktu/SGR01-2026-12.json")) }

    func testHariIniDariCakeraWalaupunBulanDepanTiadaDanRangkaianTergantung() async throws {
        seedDis()
        // Rangkaian tidak pernah menjawab: kad Hari ini tetap mesti keluar serta-merta.
        let stor = StorWaktu(akar: akar) { _, _, _ in
            try await Task.sleep(nanoseconds: 3_600_000_000_000); return Data()
        }
        let jangka = expectation(description: "pancaran pertama")
        var pertama: Muatan?
        let kerja = Task {
            for await m in aliranMuatan(stor: stor, zon: "SGR01", tarikh: "2026-12-31") {
                pertama = m; jangka.fulfill(); break
            }
        }
        await fulfillment(of: [jangka], timeout: 1)
        kerja.cancel()
        XCTAssertEqual(pertama?.hari?.tarikh, "2026-12-31")
        XCTAssertNil(pertama?.esok)
    }

    func testEsokTibaKemudianDipancarSemula() async {
        seedDis()
        let d = dis(), j = jan
        let stor = StorWaktu(akar: akar) { _, _, b in
            try await Task.sleep(nanoseconds: 50_000_000); return b == 1 ? j : d
        }
        var semua: [Muatan] = []
        for await m in aliranMuatan(stor: stor, zon: "SGR01", tarikh: "2026-12-31") { semua.append(m) }
        XCTAssertEqual(semua.count, 2)
        XCTAssertNil(semua[0].esok)
        XCTAssertEqual(semua[1].esok?.tarikh, "2027-01-01")
    }

    func testEsokGagalLuarTalianKekalSatuPancaran() async {
        seedDis()
        let stor = StorWaktu(akar: akar) { _, _, _ in throw LuarTalian() }
        var semua: [Muatan] = []
        for await m in aliranMuatan(stor: stor, zon: "SGR01", tarikh: "2026-12-31") { semua.append(m) }
        XCTAssertEqual(semua.count, 1)
        XCTAssertNotNil(semua[0].hari)
    }

    func testHariDipilihTiadaDiambilDahulu() async {
        seedDis()
        let n = nov
        let p = Panggilan()
        let stor = StorWaktu(akar: akar) { _, _, b in await p.tambah("\(b)"); return n }
        var pertama: Muatan?
        for await m in aliranMuatan(stor: stor, zon: "SGR01", tarikh: "2026-11-30") { pertama = m; break }
        let senarai = await p.senarai
        XCTAssertEqual(senarai, ["11"])
        XCTAssertNotNil(pertama?.hari)
        XCTAssertNotNil(pertama?.esok) // 1 Dis dari cakera
    }

    func testHariDipilihTiadaGagalPancarKosong() async {
        let stor = StorWaktu(akar: akar) { _, _, _ in throw LuarTalian() }
        var semua: [Muatan] = []
        for await m in aliranMuatan(stor: stor, zon: "SGR01", tarikh: "2026-12-02") { semua.append(m) }
        XCTAssertEqual(semua, [Muatan(hari: nil, esok: nil)])
    }
}

private actor Panggilan {
    var senarai: [String] = []
    func tambah(_ s: String) { senarai.append(s) }
}
