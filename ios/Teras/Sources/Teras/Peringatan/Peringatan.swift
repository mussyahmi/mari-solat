import Foundation

/*
 * Peringatan harian: ayat Al-Quran dan hadis mengikut topik. Salinan lib/peringatan.ts web.
 *
 * Fail ini hanya menyimpan RUJUKAN, tidak sekali-kali teks. Teks diambil daripada sumber terbuka
 * yang sama dengan web supaya tiada satu perkataan pun ditulis atau diterjemah sendiri:
 *   Al-Quran: api.alquran.cloud (Uthmani, Melayu Basmeih, Inggeris Sahih International).
 *   Hadis: fawazahmed0/hadith-api, Sahih al-Bukhari dan Sahih Muslim sahaja, terjemahan Inggeris
 *          dan Indonesia. Tiada terjemahan Melayu rasmi, jadi BM memaparkan terjemahan Indonesia
 *          yang dilabel dengan jelas.
 *
 * Penomboran Muslim dalam API berbeza daripada penomboran Abdul Baqi yang biasa dirujuk, jadi
 * kedua-duanya disimpan: `no` untuk mengambil, `rasmi` untuk dipaparkan dan dipautkan.
 */

public enum IdTopik: String, CaseIterable, Codable, Sendable {
    case keibubapaan, sabar, solat, zikir, quran, rahmat
}

/// Topik dan indeks paletnya (0 = w1 ... 5 = w6), sama susunan dengan TOPIK web.
/// Nama dalam Localizable.strings: `peringatan_topik_<id>`.
public struct TopikPeringatan: Equatable, Sendable {
    public let id: IdTopik
    public let warna: Int
}

public let TOPIK_PERINGATAN: [TopikPeringatan] = [
    .init(id: .keibubapaan, warna: 3),
    .init(id: .sabar, warna: 4),
    .init(id: .solat, warna: 1),
    .init(id: .zikir, warna: 0),
    .init(id: .quran, warna: 2),
    .init(id: .rahmat, warna: 5),
]

public enum Kitab: String, Sendable {
    case bukhari, muslim

    public var nama: String { self == .bukhari ? "Sahih al-Bukhari" : "Sahih Muslim" }
}

public enum JenisPeringatan: Equatable, Sendable {
    case quran(surah: Int, ayat: Int)
    case hadis(kitab: Kitab, no: Int, rasmi: String)
}

public struct Peringatan: Equatable, Identifiable, Sendable {
    public let id: String
    public let jenis: JenisPeringatan
    public let topik: [IdTopik]

    public var quran: Bool { if case .quran = jenis { return true } else { return false } }

    /// Pautan ke quran.com atau sunnah.com.
    public var pautan: URL {
        switch jenis {
        case let .quran(s, a): return URL(string: "https://quran.com/\(s)/\(a)")!
        case let .hadis(k, _, r): return URL(string: "https://sunnah.com/\(k.rawValue):\(r)")!
        }
    }

    /// "Al-Furqaan 25:74" (nama surah dari teks yang diambil) atau "Sahih Muslim 1631".
    public func rujukan(surah: String?) -> String {
        switch jenis {
        case let .quran(s, a): return "\(surah ?? "") \(s):\(a)".trimmingCharacters(in: .whitespaces)
        case let .hadis(k, _, r): return "\(k.nama) \(r)"
        }
    }
}

private func q(_ surah: Int, _ ayat: Int, _ topik: IdTopik...) -> Peringatan {
    Peringatan(id: "q\(surah):\(ayat)", jenis: .quran(surah: surah, ayat: ayat), topik: topik)
}
private func b(_ no: Int, _ topik: IdTopik...) -> Peringatan {
    Peringatan(id: "b\(no)", jenis: .hadis(kitab: .bukhari, no: no, rasmi: String(no)), topik: topik)
}
private func m(_ no: Int, _ rasmi: String, _ topik: IdTopik...) -> Peringatan {
    Peringatan(id: "m\(no)", jenis: .hadis(kitab: .muslim, no: no, rasmi: rasmi), topik: topik)
}

/// Semua rujukan, susunan sama dengan SEMUA web.
public let SEMUA_PERINGATAN: [Peringatan] = [
    // Keibubapaan
    q(66, 6, .keibubapaan),
    q(25, 74, .keibubapaan),
    q(3, 38, .keibubapaan),
    q(31, 13, .keibubapaan),
    q(14, 40, .keibubapaan, .solat),
    q(20, 132, .keibubapaan, .solat),
    q(17, 24, .keibubapaan),
    b(2554, .keibubapaan),
    b(5997, .keibubapaan, .rahmat),
    b(5971, .keibubapaan),
    m(4223, "1631", .keibubapaan),

    // Sabar & marah
    q(2, 153, .sabar, .solat),
    q(3, 134, .sabar),
    q(94, 5, .sabar, .rahmat),
    q(39, 10, .sabar),
    q(42, 37, .sabar),
    q(2, 155, .sabar),
    b(6116, .sabar),
    b(6114, .sabar),
    b(1302, .sabar),
    b(6927, .sabar),
    m(6601, "2593", .sabar, .rahmat),

    // Solat
    q(2, 45, .solat, .sabar),
    q(29, 45, .solat, .quran),
    q(20, 14, .solat),
    q(4, 103, .solat),
    q(2, 238, .solat),
    q(23, 2, .solat),
    b(528, .solat),
    b(527, .solat, .keibubapaan),
    m(550, "233", .solat),

    // Zikir & syukur
    q(13, 28, .zikir),
    q(2, 152, .zikir),
    q(14, 7, .zikir),
    q(33, 41, .zikir),
    q(16, 18, .zikir, .rahmat),
    q(3, 191, .zikir),
    b(6406, .zikir),
    b(6407, .zikir),
    b(6490, .zikir),
    m(7500, "2999", .zikir, .sabar),

    // Al-Quran
    q(17, 9, .quran),
    q(54, 17, .quran),
    q(73, 4, .quran),
    q(38, 29, .quran),
    q(10, 57, .quran, .rahmat),
    b(5027, .quran),
    m(1874, "804", .quran),

    // Harapan & rahmat
    q(39, 53, .rahmat),
    q(7, 156, .rahmat),
    q(12, 87, .rahmat),
    q(2, 186, .rahmat),
    q(65, 3, .rahmat),
    q(6, 54, .rahmat),
    b(6307, .rahmat, .zikir),
    b(7405, .rahmat, .zikir),
    b(6469, .rahmat),
    m(6859, "2702", .rahmat, .zikir),
]

/// Urutan warna kad berturutan (PUTARAN web): kad bersebelahan sentiasa berbeza warna.
public let PUTARAN_WARNA_PERINGATAN = [3, 0, 1, 4, 5, 2]

/// Indeks palet kad: berputar ikut kedudukan dalam senarai; tanpa kedudukan, warna topik pertama.
public func warnaKadPeringatan(_ p: Peringatan, kedudukan: Int?) -> Int {
    if let k = kedudukan { return PUTARAN_WARNA_PERINGATAN[((k % 6) + 6) % 6] }
    return TOPIK_PERINGATAN.first { $0.id == p.topik.first }?.warna ?? 0
}

// MARK: - Pilihan harian

/// Nombor hari seperti `hariKe` web: tengah malam tempatan (dalam `zon`) dibahagi 86 400 000 ms, dilantai.
public func hariKe(_ d: Date, zon: TimeZone = MYT) -> Int {
    var k = Calendar(identifier: .gregorian)
    k.timeZone = zon
    let mula = k.startOfDay(for: d)
    return Int((mula.timeIntervalSince1970 / 86_400).rounded(.down))
}

/// Sepasang peringatan (satu ayat, satu hadis) bagi topik itu. Sama sepanjang hari; `anjakan` ialah butang "Lain".
public func pasanganHari(_ topik: IdTopik, anjakan: Int = 0, kini: Date = Date(), zon: TimeZone = MYT) -> [Peringatan] {
    let dalam = SEMUA_PERINGATAN.filter { $0.topik.contains(topik) }
    let ayat = dalam.filter(\.quran)
    let hadis = dalam.filter { !$0.quran }
    let n = hariKe(kini, zon: zon) + anjakan
    func pilih(_ s: [Peringatan]) -> Peringatan? { s.isEmpty ? nil : s[((n % s.count) + s.count) % s.count] }
    return [pilih(ayat), pilih(hadis)].compactMap { $0 }
}

// MARK: - Senarai dan halaman

public enum TapisPeringatan: Hashable, Sendable {
    case semua, disimpan
    case topik(IdTopik)
}

/// Senarai bagi tapisan; simpanan mengikut susunan disimpan (terbaharu dahulu), id tidak dikenali diabaikan.
public func senaraiPeringatan(_ tapis: TapisPeringatan, simpanan: [String]) -> [Peringatan] {
    switch tapis {
    case .semua: return SEMUA_PERINGATAN
    case .disimpan: return simpanan.compactMap { id in SEMUA_PERINGATAN.first { $0.id == id } }
    case let .topik(t): return SEMUA_PERINGATAN.filter { $0.topik.contains(t) }
    }
}

/// Enam sehalaman: cukup untuk dibaca sekali duduk, dan hanya enam kad mengambil teks serentak.
public let PERINGATAN_SEHALAMAN = 6

public struct HalamanPeringatan: Equatable, Sendable {
    /// Halaman semasa selepas dikepit (membuang simpanan boleh mengecilkan senarai).
    public let semasa: Int
    public let jumlah: Int
    public let item: [Peringatan]
    /// Julat "a–b daripada n" (a = 0 jika senarai kosong).
    public let dari: Int
    public let hingga: Int
    public let bilangan: Int
}

public func halamanPeringatan(_ senarai: [Peringatan], halaman: Int, sehalaman: Int = PERINGATAN_SEHALAMAN) -> HalamanPeringatan {
    let jumlah = max(1, (senarai.count + sehalaman - 1) / sehalaman)
    let semasa = min(max(halaman, 1), jumlah)
    let mula = (semasa - 1) * sehalaman
    let tamat = min(semasa * sehalaman, senarai.count)
    return HalamanPeringatan(
        semasa: semasa, jumlah: jumlah,
        item: mula < tamat ? Array(senarai[mula..<tamat]) : [],
        dari: senarai.isEmpty ? 0 : mula + 1, hingga: tamat, bilangan: senarai.count)
}

/// Halaman pertama, terakhir dan jiran halaman semasa; selebihnya nil ("…") supaya muat pada telefon.
public func nomborHalaman(semasa: Int, jumlah: Int) -> [Int?] {
    if jumlah <= 5 { return Array(1...max(jumlah, 1)).map { Optional($0) } }
    let susun = Set([1, jumlah, semasa - 1, semasa, semasa + 1].filter { $0 >= 1 && $0 <= jumlah }).sorted()
    var hasil: [Int?] = []
    for (i, n) in susun.enumerated() {
        if i > 0 && n - susun[i - 1] > 1 { hasil.append(nil) }
        hasil.append(n)
    }
    return hasil
}

// MARK: - Pilihan tersimpan

/// Topik pilihan dan senarai disimpan, dalam UserDefaults peranti sahaja (localStorage web). Tiada segerak.
public final class StorPeringatan: @unchecked Sendable {
    public static let kunciTopik = "msolat_peringatan_topik"
    public static let kunciSimpan = "msolat_peringatan_simpan"
    private let defaults: UserDefaults

    public init(defaults: UserDefaults) { self.defaults = defaults }

    public func topik() -> IdTopik {
        defaults.string(forKey: Self.kunciTopik).flatMap(IdTopik.init(rawValue:)) ?? .keibubapaan
    }

    public func tetapkanTopik(_ t: IdTopik) { defaults.set(t.rawValue, forKey: Self.kunciTopik) }

    public func simpanan() -> [String] { defaults.stringArray(forKey: Self.kunciSimpan) ?? [] }

    /// Togol satu id; yang baru disimpan diletak di depan. Pulangkan senarai baharu.
    @discardableResult
    public func togol(_ id: String) -> [String] {
        let ada = simpanan()
        let baru = ada.contains(id) ? ada.filter { $0 != id } : [id] + ada
        defaults.set(baru, forKey: Self.kunciSimpan)
        return baru
    }
}
