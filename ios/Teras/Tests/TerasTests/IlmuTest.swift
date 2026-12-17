import XCTest
@testable import Teras

/// Memuat ilmu.json sebenar aplikasi melalui laluan relatif fail ini (Teras tidak boleh menyalin
/// fail itu ke sumber ujian; satu salinan sahaja dalam ios/MariSolat/Resources).
final class IlmuTest: XCTestCase {
    private var url: URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("MariSolat/Resources/ilmu.json")
    }

    private func muat() throws -> Ilmu {
        try Ilmu.nyahkod(Data(contentsOf: url))
    }

    /// Struktur sama dalam kedua-dua bahasa: jenis rukun, kehadiran nota dan dalil ikut kedudukan.
    func testStrukturSamaDwiBahasa() throws {
        let i = try muat()
        XCTAssertEqual(i.rukun.ms.senarai.map(\.type), i.rukun.en.senarai.map(\.type))
        XCTAssertEqual(i.rukun.ms.senarai.map { $0.note != nil }, i.rukun.en.senarai.map { $0.note != nil })
        XCTAssertEqual(i.syaratWajib.ms.senarai.map { $0.note != nil }, i.syaratWajib.en.senarai.map { $0.note != nil })
        XCTAssertEqual(i.syaratSah.ms.senarai.map { $0.quote != nil }, i.syaratSah.en.senarai.map { $0.quote != nil })
    }

    func testTiadaSengkangPanjang() throws {
        let teks = try String(contentsOf: url, encoding: .utf8)
        XCTAssertFalse(teks.contains("\u{2014}"))
    }

    func testEmpatHalamanAdaDanBilanganSamaDwiBahasa() throws {
        let i = try muat()
        XCTAssertEqual(i.rukun.ms.senarai.count, i.rukun.en.senarai.count)
        XCTAssertEqual(i.syaratWajib.ms.senarai.count, i.syaratWajib.en.senarai.count)
        XCTAssertEqual(i.syaratSah.ms.senarai.count, i.syaratSah.en.senarai.count)
        XCTAssertEqual(i.pembatal.ms.senarai.count, i.pembatal.en.senarai.count)
        XCTAssertEqual(i.rukun.ms.senarai.count, 13)
        XCTAssertEqual(i.syaratWajib.ms.senarai.count, 7)
        XCTAssertEqual(i.syaratSah.ms.senarai.count, 5)
        XCTAssertEqual(i.pembatal.ms.senarai.count, 11)
    }

    func testTeksTidakKosongDalamKeduaBahasa() throws {
        let i = try muat()
        for h in [i.rukun.ms, i.rukun.en] {
            XCTAssertFalse(h.tajuk.isEmpty); XCTAssertFalse(h.lede.isEmpty)
            XCTAssertFalse(h.semua.isEmpty); XCTAssertFalse(h.notaTamaninah.isEmpty)
            XCTAssertTrue(h.senarai.allSatisfy { !$0.name.isEmpty && ["fi'li", "qauli", "qalbi"].contains($0.type) })
        }
        for h in [i.syaratWajib.ms, i.syaratWajib.en] {
            XCTAssertFalse(h.tajuk.isEmpty); XCTAssertFalse(h.lede.isEmpty)
            XCTAssertFalse(h.tonton.isEmpty); XCTAssertFalse(h.tajukVideo.isEmpty)
            XCTAssertTrue(h.senarai.allSatisfy { !$0.name.isEmpty })
        }
        for h in [i.syaratSah.ms, i.syaratSah.en] {
            XCTAssertFalse(h.tajuk.isEmpty); XCTAssertFalse(h.lede.isEmpty)
            XCTAssertFalse(h.selepasTajuk.isEmpty); XCTAssertFalse(h.selepasIsi.isEmpty)
            XCTAssertTrue(h.senarai.allSatisfy { !$0.name.isEmpty && !$0.desc.isEmpty })
        }
        for h in [i.pembatal.ms, i.pembatal.en] {
            XCTAssertFalse(h.tajuk.isEmpty); XCTAssertFalse(h.lede.isEmpty)
            XCTAssertTrue(h.senarai.allSatisfy { !$0.isEmpty })
        }
    }

    func testUntukMemilihBahasa() throws {
        let i = try muat()
        XCTAssertEqual(i.rukun.untuk("en").tajuk, i.rukun.en.tajuk)
        XCTAssertEqual(i.rukun.untuk("ms").tajuk, i.rukun.ms.tajuk)
    }
}
