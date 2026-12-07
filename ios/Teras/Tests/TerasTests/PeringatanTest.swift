import XCTest
@testable import Teras

final class PeringatanTest: XCTestCase {
    /// 7 Disember 2026, 12:00 MYT.
    private let kini = Date(timeIntervalSince1970: 1_796_616_000)

    func testSenaraiSamaDenganWeb() {
        XCTAssertEqual(SEMUA_PERINGATAN.count, 58)
        XCTAssertEqual(Set(SEMUA_PERINGATAN.map(\.id)).count, 58, "id unik")
        XCTAssertEqual(SEMUA_PERINGATAN.first?.id, "q66:6")
        XCTAssertEqual(SEMUA_PERINGATAN.last?.id, "m6859")
        XCTAssertEqual(SEMUA_PERINGATAN.filter(\.quran).count, 36)
        XCTAssertTrue(SEMUA_PERINGATAN.allSatisfy { !$0.topik.isEmpty })
    }

    func testTopik() {
        XCTAssertEqual(TOPIK_PERINGATAN.map(\.id), [.keibubapaan, .sabar, .solat, .zikir, .quran, .rahmat])
        XCTAssertEqual(TOPIK_PERINGATAN.map(\.warna), [3, 4, 1, 0, 2, 5])
    }

    func testPautanDanRujukan() {
        let q = SEMUA_PERINGATAN.first { $0.id == "q25:74" }!
        XCTAssertEqual(q.pautan.absoluteString, "https://quran.com/25/74")
        XCTAssertEqual(q.rujukan(surah: "Al-Furqaan"), "Al-Furqaan 25:74")
        XCTAssertEqual(q.rujukan(surah: nil), "25:74")
        let m = SEMUA_PERINGATAN.first { $0.id == "m4223" }!
        XCTAssertEqual(m.pautan.absoluteString, "https://sunnah.com/muslim:1631")
        XCTAssertEqual(m.rujukan(surah: nil), "Sahih Muslim 1631")
        let b = SEMUA_PERINGATAN.first { $0.id == "b2554" }!
        XCTAssertEqual(b.pautan.absoluteString, "https://sunnah.com/bukhari:2554")
    }

    func testHariKeSamaDenganWeb() {
        // Web (TZ Asia/Kuala_Lumpur): Math.floor(tengah malam tempatan / 864e5) = 20793.
        XCTAssertEqual(hariKe(kini), 20793)
        XCTAssertEqual(hariKe(Date(timeIntervalSince1970: 1_796_572_800)), 20793, "00:00 MYT")
        XCTAssertEqual(hariKe(Date(timeIntervalSince1970: 1_796_572_799)), 20792, "23:59:59 MYT semalam")
    }

    func testPasanganHari() {
        XCTAssertEqual(pasanganHari(.keibubapaan, kini: kini).map(\.id), ["q31:13", "m4223"])
        XCTAssertEqual(pasanganHari(.keibubapaan, anjakan: 1, kini: kini).map(\.id), ["q14:40", "b527"])
        for t in IdTopik.allCases {
            let p = pasanganHari(t, kini: kini)
            XCTAssertEqual(p.count, 2)
            XCTAssertTrue(p[0].quran && !p[1].quran)
            XCTAssertTrue(p.allSatisfy { $0.topik.contains(t) })
        }
    }

    func testWarnaKad() {
        let p = SEMUA_PERINGATAN[0]
        XCTAssertEqual((0..<7).map { warnaKadPeringatan(p, kedudukan: $0) }, [3, 0, 1, 4, 5, 2, 3])
        XCTAssertEqual(warnaKadPeringatan(p, kedudukan: nil), 3)
    }

    func testSenaraiTapis() {
        XCTAssertEqual(senaraiPeringatan(.semua, simpanan: []).count, 58)
        XCTAssertEqual(senaraiPeringatan(.topik(.quran), simpanan: []).map(\.id),
                       ["q29:45", "q17:9", "q54:17", "q73:4", "q38:29", "q10:57", "b5027", "m1874"])
        XCTAssertEqual(senaraiPeringatan(.disimpan, simpanan: ["b527", "x", "q66:6"]).map(\.id), ["b527", "q66:6"])
    }

    func testHalaman() {
        let s = SEMUA_PERINGATAN
        let h1 = halamanPeringatan(s, halaman: 1)
        XCTAssertEqual(h1.jumlah, 10)
        XCTAssertEqual(h1.item.count, 6)
        XCTAssertEqual([h1.dari, h1.hingga, h1.bilangan], [1, 6, 58])
        let akhir = halamanPeringatan(Array(s.prefix(8)), halaman: 2)
        XCTAssertEqual([akhir.dari, akhir.hingga], [7, 8])
        // Halaman dikepit bila senarai mengecil.
        XCTAssertEqual(halamanPeringatan(Array(s.prefix(3)), halaman: 4).semasa, 1)
        let kosong = halamanPeringatan([], halaman: 1)
        XCTAssertEqual(kosong.jumlah, 1)
        XCTAssertTrue(kosong.item.isEmpty)
    }

    func testNomborHalaman() {
        XCTAssertEqual(nomborHalaman(semasa: 2, jumlah: 4), [1, 2, 3, 4])
        XCTAssertEqual(nomborHalaman(semasa: 1, jumlah: 10), [1, 2, nil, 10])
        XCTAssertEqual(nomborHalaman(semasa: 5, jumlah: 10), [1, nil, 4, 5, 6, nil, 10])
        XCTAssertEqual(nomborHalaman(semasa: 3, jumlah: 10), [1, 2, 3, 4, nil, 10])
        XCTAssertEqual(nomborHalaman(semasa: 10, jumlah: 10), [1, nil, 9, 10])
    }

    private func defaults() -> UserDefaults {
        let nama = "PeringatanTest.\(UUID().uuidString)"
        let d = UserDefaults(suiteName: nama)!
        d.removePersistentDomain(forName: nama)
        return d
    }

    func testStorTopikDanSimpanan() {
        let s = StorPeringatan(defaults: defaults())
        XCTAssertEqual(s.topik(), .keibubapaan)
        s.tetapkanTopik(.zikir)
        XCTAssertEqual(s.topik(), .zikir)
        XCTAssertEqual(s.togol("q66:6"), ["q66:6"])
        XCTAssertEqual(s.togol("b527"), ["b527", "q66:6"])
        XCTAssertEqual(s.togol("q66:6"), ["b527"])
        XCTAssertEqual(s.simpanan(), ["b527"])
    }

    func testStorTopikTidakSah() {
        let d = defaults()
        d.set("lain", forKey: StorPeringatan.kunciTopik)
        XCTAssertEqual(StorPeringatan(defaults: d).topik(), .keibubapaan)
    }

    // MARK: - Teks

    private let jsonQuran = Data("""
    {"code":200,"data":[
      {"text":"وَٱلَّذِينَ","edition":{"identifier":"quran-uthmani"},"surah":{"englishName":"Al-Furqaan"}},
      {"text":"Dan juga mereka","edition":{"identifier":"ms.basmeih"},"surah":{"englishName":"Al-Furqaan"}},
      {"text":"And those who say","edition":{"identifier":"en.sahih"},"surah":{"englishName":"Al-Furqaan"}}
    ]}
    """.utf8)

    private func jsonHadis(_ t: String) -> Data {
        Data(#"{"metadata":{"name":"x"},"hadiths":[{"hadithnumber":1,"text":"  \#(t)\n"}]}"#.utf8)
    }

    func testHuraiQuran() throws {
        let t = try huraiQuran(jsonQuran)
        XCTAssertEqual(t, TeksPeringatan(arab: "وَٱلَّذِينَ", en: "And those who say", bm: "Dan juga mereka", surah: "Al-Furqaan"))
    }

    func testHuraiHadis() throws {
        XCTAssertEqual(try huraiHadis(jsonHadis("Telah menceritakan")), "Telah menceritakan")
        XCTAssertEqual(try huraiHadis(Data(#"{"hadiths":[]}"#.utf8)), "")
    }

    func testUrl() {
        XCTAssertEqual(urlQuran(surah: 25, ayat: 74).absoluteString,
                       "https://api.alquran.cloud/v1/ayah/25:74/editions/quran-uthmani,ms.basmeih,en.sahih")
        XCTAssertEqual(urlHadis(edisi: "ind-muslim", no: 4223).absoluteString,
                       "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ind-muslim/4223.json")
    }

    func testPengambilCacheDanHadis() async throws {
        let cache = CacheTeksPeringatan(defaults: defaults())
        let dipanggil = Kaunter()
        let jsonQuran = self.jsonQuran
        let en = jsonHadis("English"), ind = jsonHadis("Indonesia")
        let p = PengambilTeksPeringatan(cache: cache) { url in
            await dipanggil.tambah(url.absoluteString)
            if url.host == "api.alquran.cloud" { return jsonQuran }
            return url.path.contains("/eng-") ? en : ind
        }
        let h = SEMUA_PERINGATAN.first { $0.id == "m4223" }!
        let t = try await p.teks(h)
        XCTAssertEqual(t, TeksPeringatan(arab: nil, en: "English", bm: "Indonesia", surah: nil))
        XCTAssertEqual(cache.baca("m4223"), t, "disimpan untuk luar talian")
        _ = try await p.teks(h)
        let n = await dipanggil.senarai.count
        XCTAssertEqual(n, 2, "kali kedua dari cache")
        let urls = await dipanggil.senarai
        XCTAssertTrue(urls.contains("\(API_HADIS)/eng-muslim/4223.json"))
        XCTAssertTrue(urls.contains("\(API_HADIS)/ind-muslim/4223.json"))
    }

    func testHadisGunaSandaranBilaJsDelivrMenolak() async throws {
        let cache = CacheTeksPeringatan(defaults: defaults())
        let en = jsonHadis("English"), ind = jsonHadis("Indonesia")
        let p = PengambilTeksPeringatan(cache: cache) { url in
            // jsDelivr: 403 "Package size exceeded"; GitHub mentah berjaya.
            if url.host == "cdn.jsdelivr.net" { throw ApiRalat("HTTP 403") }
            XCTAssertEqual(url.host, "raw.githubusercontent.com")
            return url.path.contains("/eng-") ? en : ind
        }
        let t = try await p.teks(SEMUA_PERINGATAN.first { $0.id == "b2554" }!)
        XCTAssertEqual(t.en, "English")
        XCTAssertEqual(t.bm, "Indonesia")
    }

    func testPengambilGagalTidakDisimpan() async {
        let cache = CacheTeksPeringatan(defaults: defaults())
        let p = PengambilTeksPeringatan(cache: cache) { _ in throw ApiRalat("luar talian") }
        let q = SEMUA_PERINGATAN[0]
        do { _ = try await p.teks(q); XCTFail("sepatutnya gagal") } catch {}
        XCTAssertNil(cache.baca(q.id))
        let aktif = await p.bilanganAktif
        XCTAssertEqual(aktif, 0, "giliran dilepaskan selepas gagal")
    }

    func testPengambilHadSerentak() async throws {
        let cache = CacheTeksPeringatan(defaults: defaults())
        let kaunter = Kaunter()
        let jsonQuran = self.jsonQuran
        let p = PengambilTeksPeringatan(cache: cache, had: 2) { url in
            await kaunter.masuk()
            try await Task.sleep(for: .milliseconds(20))
            await kaunter.keluar()
            return jsonQuran
        }
        let ayat = Array(SEMUA_PERINGATAN.filter(\.quran).prefix(6))
        try await withThrowingTaskGroup(of: Void.self) { g in
            for a in ayat { g.addTask { _ = try await p.teks(a) } }
            // Permintaan pendua untuk id yang sama dikongsi.
            g.addTask { _ = try await p.teks(ayat[0]) }
            try await g.waitForAll()
        }
        let puncak = await kaunter.puncak
        let jumlah = await kaunter.jumlah
        XCTAssertLessThanOrEqual(puncak, 2)
        XCTAssertEqual(jumlah, 6)
        let aktif = await p.bilanganAktif
        XCTAssertEqual(aktif, 0)
    }
}

private actor Kaunter {
    var senarai: [String] = []
    var sedang = 0, puncak = 0, jumlah = 0
    func tambah(_ s: String) { senarai.append(s) }
    func masuk() { sedang += 1; jumlah += 1; puncak = max(puncak, sedang) }
    func keluar() { sedang -= 1 }
}
