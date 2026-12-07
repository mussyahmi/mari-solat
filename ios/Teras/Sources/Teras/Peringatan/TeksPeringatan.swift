import Foundation

/// Teks satu peringatan, seperti `Teks` web.
public struct TeksPeringatan: Codable, Equatable, Sendable {
    /// Teks Arab: Al-Quran sahaja (hadis dalam API membawa sanad penuh).
    public let arab: String?
    public let en: String
    /// Melayu (Basmeih) bagi Al-Quran, Indonesia bagi hadis.
    public let bm: String
    /// Nama surah, cth. "Al-Furqaan".
    public let surah: String?

    public init(arab: String?, en: String, bm: String, surah: String?) {
        self.arab = arab; self.en = en; self.bm = bm; self.surah = surah
    }
}

public let EDISI_QURAN = ["quran-uthmani", "ms.basmeih", "en.sahih"]
public let API_HADIS = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions"
/// jsDelivr menolak sesetengah fail repo ini (403 "Package size exceeded") bila tiada dalam cache
/// CDN; salinan GitHub mentah ialah sandaran (sama seperti laman web).
public let API_HADIS_SANDARAN = "https://raw.githubusercontent.com/fawazahmed0/hadith-api/1/editions"

public func urlQuran(surah: Int, ayat: Int) -> URL {
    URL(string: "https://api.alquran.cloud/v1/ayah/\(surah):\(ayat)/editions/\(EDISI_QURAN.joined(separator: ","))")!
}

/// `edisi` cth. "eng-bukhari", "ind-muslim".
public func urlHadis(edisi: String, no: Int, sandaran: Bool = false) -> URL {
    URL(string: "\(sandaran ? API_HADIS_SANDARAN : API_HADIS)/\(edisi)/\(no).json")!
}

private struct JawapanQuran: Decodable {
    struct Ayat: Decodable {
        struct Edisi: Decodable { let identifier: String }
        struct Surah: Decodable { let englishName: String }
        let text: String
        let edition: Edisi?
        let surah: Surah?
    }
    let data: [Ayat]
}

/// Jawapan alquran.cloud: edisi dicari ikut pengecam, jika tiada ikut susunan permintaan (ar, ms, en).
public func huraiQuran(_ data: Data) throws -> TeksPeringatan {
    let d = try JSONDecoder().decode(JawapanQuran.self, from: data).data
    func edisi(_ i: Int) throws -> JawapanQuran.Ayat {
        if let a = d.first(where: { $0.edition?.identifier == EDISI_QURAN[i] }) { return a }
        guard d.indices.contains(i) else { throw ApiRalat("edisi \(EDISI_QURAN[i]) tiada") }
        return d[i]
    }
    let ar = try edisi(0), ms = try edisi(1), en = try edisi(2)
    return TeksPeringatan(arab: ar.text, en: en.text, bm: ms.text, surah: en.surah?.englishName ?? ar.surah?.englishName)
}

private struct JawapanHadis: Decodable {
    struct Hadis: Decodable { let text: String? }
    let hadiths: [Hadis]?
}

/// Teks hadis pertama dalam jawapan hadith-api, dipangkas.
public func huraiHadis(_ data: Data) throws -> String {
    let d = try JSONDecoder().decode(JawapanHadis.self, from: data)
    return (d.hadiths?.first?.text ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
}

/// Teks yang sudah diambil, satu kunci UserDefaults setiap peringatan. Teks tidak berubah, jadi
/// kad yang pernah dibaca dipapar walaupun luar talian.
public final class CacheTeksPeringatan: @unchecked Sendable {
    static let awalan = "msolat_peringatan_teks_v1."
    private let defaults: UserDefaults

    public init(defaults: UserDefaults) { self.defaults = defaults }

    public func baca(_ id: String) -> TeksPeringatan? {
        defaults.data(forKey: Self.awalan + id).flatMap { try? JSONDecoder().decode(TeksPeringatan.self, from: $0) }
    }

    public func simpan(_ id: String, _ t: TeksPeringatan) {
        if let d = try? JSONEncoder().encode(t) { defaults.set(d, forKey: Self.awalan + id) }
    }
}

/**
 * Mengambil teks dari sumber asal (sama dengan `ambilTeks` web): cache dahulu, satu permintaan
 * sahaja bagi setiap id walaupun beberapa kad memintanya serentak, dan paling banyak empat
 * ambilan serentak supaya senarai tidak menembak terlalu banyak permintaan ke API percuma.
 */
public actor PengambilTeksPeringatan {
    private let cache: CacheTeksPeringatan
    private let ambil: @Sendable (URL) async throws -> Data
    private let had: Int
    private var aktif = 0
    private var giliran: [CheckedContinuation<Void, Never>] = []
    private var dalamProses: [String: Task<TeksPeringatan, Error>] = [:]

    public init(cache: CacheTeksPeringatan, had: Int = 4,
                ambil: @escaping @Sendable (URL) async throws -> Data = ApiSolat.ambilAsal) {
        self.cache = cache
        self.had = had
        self.ambil = ambil
    }

    public func teks(_ p: Peringatan) async throws -> TeksPeringatan {
        if let ada = cache.baca(p.id) { return ada }
        if let sedang = dalamProses[p.id] { return try await sedang.value }
        let tugas = Task { () throws -> TeksPeringatan in
            await self.masuk()
            do {
                let t = try await self.ambilTeks(p)
                await self.keluar()
                self.cache.simpan(p.id, t)
                return t
            } catch {
                await self.keluar()
                throw error
            }
        }
        dalamProses[p.id] = tugas
        defer { dalamProses[p.id] = nil }
        return try await tugas.value
    }

    private func masuk() async {
        if aktif >= had { await withCheckedContinuation { giliran.append($0) } } else { aktif += 1 }
    }

    /// Beri giliran terus kepada yang menunggu (aktif kekal), atau kurangkan kiraan.
    private func keluar() {
        if giliran.isEmpty { aktif -= 1 } else { giliran.removeFirst().resume() }
    }

    private nonisolated func ambilTeks(_ p: Peringatan) async throws -> TeksPeringatan {
        switch p.jenis {
        case let .quran(s, a):
            return try huraiQuran(try await ambil(urlQuran(surah: s, ayat: a)))
        case let .hadis(k, no, _):
            async let en = ambilHadis(edisi: "eng-\(k.rawValue)", no: no)
            async let bm = ambilHadis(edisi: "ind-\(k.rawValue)", no: no)
            return TeksPeringatan(arab: nil, en: try huraiHadis(try await en), bm: try huraiHadis(try await bm), surah: nil)
        }
    }

    /// jsDelivr dahulu, kemudian GitHub mentah jika jsDelivr gagal.
    private nonisolated func ambilHadis(edisi: String, no: Int) async throws -> Data {
        do { return try await ambil(urlHadis(edisi: edisi, no: no)) }
        catch { return try await ambil(urlHadis(edisi: edisi, no: no, sandaran: true)) }
    }

    /// Untuk ujian: bilangan ambilan yang sedang berjalan.
    public var bilanganAktif: Int { aktif }
}
