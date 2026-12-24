import XCTest
@testable import Teras

/// Pariti dengan fixtur qada-auto.json (dijana daripada lib/qadaAuto.ts web).
final class QadaAutoTest: XCTestCase {
    private typealias Peta = [String: [String]]
    private struct TetapanJ: Decodable { let hidup: Bool; let mula: String }
    private struct UzurJ: Decodable { let id: String; let jenis: String; let mula: String; let tamat: String }
    private struct MasukJ: Decodable {
        let tetapan: TetapanJ?; let lejar: LejarQadaAuto; let logSolat: Peta
        let uzur: [UzurJ]; let mulaSolat: String?; let hingga: String
    }
    private struct RancangJ: Decodable { let tambah: Peta; let buang: Peta; let lejar: LejarQadaAuto }
    private struct KesRancang: Decodable { let nama: String; let masuk: MasukJ; let keluar: RancangJ }
    private struct KesSelesai: Decodable { let hariIni: String; let subuh: String?; let kini: String; let jawapan: String }
    private struct KesNotis: Decodable { let baru: Peta; let hariIni: String; let bahasa: String; let jawapan: String? }
    private struct KesBuang: Decodable { let tarikh: String; let slot: String; let bahasa: String; let jawapan: String }
    private struct Kiraan: Decodable { let counts: [String: Int]; let initialTotal: Int }
    private struct KesKiraan: Decodable { let counts: [String: Int]; let initialTotal: Int; let r: RancangJ; let jawapan: Kiraan }
    private struct Fail: Decodable {
        let rancang: [KesRancang]; let selesai: [KesSelesai]; let notis: [KesNotis]
        let buang: [KesBuang]; let kiraan: [KesKiraan]
    }

    private func muat() throws -> Fail { try JSONDecoder().decode(Fail.self, from: Fixtur.data("qada-auto.json")) }
    private func masa(_ s: String) -> Date { ISO8601DateFormatter().date(from: s)! }
    private func rancangan(_ r: RancangJ) -> Rancangan { Rancangan(tambah: r.tambah, buang: r.buang, lejar: r.lejar) }

    func testRancang() throws {
        let f = try muat()
        XCTAssertFalse(f.rancang.isEmpty)
        for k in f.rancang {
            let m = k.masuk
            let r = rancangQadaAuto(
                tetapan: m.tetapan.map { TetapanQadaAuto(hidup: $0.hidup, mula: $0.mula) },
                lejar: m.lejar, logSolat: m.logSolat,
                uzur: m.uzur.map { Uzur(id: $0.id, jenis: $0.jenis, mula: $0.mula, tamat: $0.tamat) },
                mulaSolat: m.mulaSolat, hingga: m.hingga)
            XCTAssertEqual(r.tambah, k.keluar.tambah, "\(k.nama) tambah")
            XCTAssertEqual(r.buang, k.keluar.buang, "\(k.nama) buang")
            XCTAssertEqual(r.lejar, k.keluar.lejar, "\(k.nama) lejar")
        }
    }

    func testSelesaiHingga() throws {
        let f = try muat()
        XCTAssertFalse(f.selesai.isEmpty)
        for k in f.selesai {
            XCTAssertEqual(selesaiHingga(hariIni: k.hariIni, subuhHariIni: k.subuh.map(masa), kini: masa(k.kini)),
                           k.jawapan, "\(k.hariIni) \(k.kini)")
        }
    }

    func testNotis() throws {
        let f = try muat()
        XCTAssertFalse(f.notis.isEmpty)
        for k in f.notis {
            XCTAssertEqual(teksNotis(baru: k.baru, hariIni: k.hariIni, bahasa: k.bahasa), k.jawapan, "\(k.baru) \(k.bahasa)")
        }
    }

    func testBuang() throws {
        let f = try muat()
        XCTAssertFalse(f.buang.isEmpty)
        for k in f.buang {
            XCTAssertEqual(teksBuang(tarikh: k.tarikh, slot: k.slot, bahasa: k.bahasa), k.jawapan)
        }
    }

    func testKiraan() throws {
        let f = try muat()
        XCTAssertFalse(f.kiraan.isEmpty)
        for k in f.kiraan {
            let h = terapkanKiraan(k.counts, k.initialTotal, rancangan(k.r))
            XCTAssertEqual(h.counts, k.jawapan.counts, "counts \(k.counts)")
            XCTAssertEqual(h.initialTotal, k.jawapan.initialTotal, "initialTotal \(k.counts)")
        }
    }

    func testPilihBuangUtamakanTarikhDitulis() {
        let b = ["2026-12-20": ["subuh"], "2026-12-22": ["asar", "isyak"]]
        XCTAssertEqual(pilihBuang(b, tarikhDitulis: "2026-12-22")?.tarikh, "2026-12-22")
        XCTAssertEqual(pilihBuang(b, tarikhDitulis: "2026-12-22")?.slot, "asar")
        XCTAssertEqual(pilihBuang(b, tarikhDitulis: "2026-12-21")?.tarikh, "2026-12-20")
        XCTAssertNil(pilihBuang([:], tarikhDitulis: "2026-12-22"))
        XCTAssertNil(pilihBuang(["2026-12-22": []], tarikhDitulis: "2026-12-22"))
    }

    func testTahunMulaLogJatuhKeTahunHingga() {
        XCTAssertEqual(tahunMulaLog(mula: "2025-03-01", hingga: "2026-12-23"), 2025)
        XCTAssertEqual(tahunMulaLog(mula: "", hingga: "2026-12-23"), 2026)
        XCTAssertEqual(tahunMulaLog(mula: "abcd", hingga: "2026-12-23"), 2026)
    }
}
