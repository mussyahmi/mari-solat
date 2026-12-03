import XCTest
@testable import Teras

final class PetaTest: XCTestCase {
    func testLogHariPusingan() {
        let l = LogHari(slot: ["subuh": ["a"]], n: 4)
        XCTAssertEqual(LogHari.dariPeta(l.kePeta()), l)
        XCTAssertEqual(Set(l.kePeta().keys), ["slot", "n"])
    }

    func testJumlahPelbagaiNombor() {
        XCTAssertEqual(LogHari.dariPeta(["jumlah": Int64(3)]).jumlah, 3)
        XCTAssertEqual(LogHari.dariPeta(["jumlah": 3.0]).jumlah, 3)
        XCTAssertEqual(LogHari.dariPeta(["jumlah": NSNumber(value: 3)]).jumlah, 3)
        XCTAssertNil(LogHari.dariPeta(["jumlah": true]).jumlah)
    }

    /// Nombor besar dari Firestore tidak boleh meranapkan aplikasi; tepu seperti `toInt()` Kotlin.
    func testNomborLuarJulatTepu() {
        XCTAssertEqual(LogHari.dariPeta(["jumlah": 1e20]).jumlah, Int.max)
        XCTAssertEqual(LogHari.dariPeta(["jumlah": NSNumber(value: 1e20)]).jumlah, Int.max)
        XCTAssertEqual(LogHari.dariPeta(["jumlah": -1e20]).jumlah, Int.min)
        XCTAssertEqual(LogHari.dariPeta(["n": 2.9]).n, 2)
        XCTAssertNil(LogHari.dariPeta(["jumlah": Double.infinity]).jumlah)
        XCTAssertNil(LogHari.dariPeta(["jumlah": Double.nan]).jumlah)
        XCTAssertEqual(Amalan.dariPeta(id: "x", ["nama": "a", "jenis": "solat", "mula": "2026-01-01", "susunan": 1e20]).susunan, Int.max)
    }

    func testAmalanPusingan() {
        let semua = [
            Amalan(id: "x", nama: "Zikir", jenis: "zikir", item: [ItemZikir(id: "i1", nama: "A")], warna: 1, mula: "2026-01-01", susunan: -3),
            Amalan(id: "x", nama: "Quran", jenis: "sasaran", sasaran: 2, unit: "muka surat", penanda: Penanda(surah: 2, ayat: 255), quran: true, mula: "2026-01-01", susunan: 2),
            Amalan(id: "x", nama: "Puasa", jenis: "jadual", jadual: .hari([1, 4]), mula: "2026-01-01", susunan: 3),
            Amalan(id: "x", nama: "Bidh", jenis: "jadual", jadual: .hijriTarikh([13, 14]), mula: "2026-01-01", susunan: 4),
            Amalan(id: "x", nama: "Syawal", jenis: "jadual", jadual: .syawal, mula: "2026-01-01", susunan: 5),
            Amalan(id: "x", nama: "Harian", jenis: "jadual", jadual: .harian, mula: "2026-01-01", susunan: 6),
            Amalan(id: "x", nama: "Solat", jenis: "solat", mula: "2026-01-01", susunan: 0),
        ]
        for a in semua { XCTAssertEqual(Amalan.dariPeta(id: "x", a.kePeta()), a) }
    }

    func testBentukSamaDenganWeb() {
        let m = Amalan(id: "x", nama: "Q", jenis: "sasaran", sasaran: 1, jadual: .hijriTarikh([13]), penanda: Penanda(surah: 1, ayat: 2), mula: "2026-01-01", susunan: 0).kePeta()
        XCTAssertNil(m["id"])
        XCTAssertNil(m["unit"])
        XCTAssertEqual(m["penanda"] as? [String: Int], ["surah": 1, "ayat": 2])
        let j = m["jadual"] as! [String: Any]
        XCTAssertEqual(j["jenis"] as? String, "hijri")
        XCTAssertEqual(j["tarikh"] as? [Int], [13])
    }

    func testDokumenTidakSahDilangkau() {
        XCTAssertNil(Amalan.dariDokumen(id: "a", ["nama": "x", "mula": "", "jenis": "solat"]))
        XCTAssertNil(Amalan.dariDokumen(id: "a", ["nama": "x", "mula": "2026-01-01"]))
        XCTAssertNotNil(Amalan.dariDokumen(id: "a", ["nama": "x", "mula": "2026-01-01", "jenis": "solat"]))
    }

    func testLalaiMengikutWeb() {
        let sedia = [
            Amalan(id: "1", nama: "Solat", jenis: "solat", mula: "2026-01-01", susunan: -2),
            Amalan(id: "2", nama: "Lain", jenis: "sasaran", mula: "2026-01-01", susunan: 5),
        ]
        let perlu = lalaiYangPerlu(sedia, hariIni: "2026-12-02", bahasa: "ms")
        XCTAssertEqual(perlu.map(\.jenis), ["zikir", "sasaran"])
        XCTAssertEqual(perlu.map(\.susunan), [-4, -3])
        XCTAssertEqual(lalaiYangPerlu(sedia + cadangan(hariIni: "2026-12-02", bahasa: "ms").dropFirst(), hariIni: "2026-12-02", bahasa: "ms").count, 0)
        XCTAssertEqual(lalaiYangPerlu([], hariIni: "2026-12-02", bahasa: "en").map(\.susunan), [-3, -2, -1])
    }
}
