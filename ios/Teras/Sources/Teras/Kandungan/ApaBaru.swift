import Foundation

/*
 * Senarai "Apa yang baru" (lib/changelog.ts web, dikongsi). Sumber: changelog.json yang
 * dibungkus dalam aplikasi (npx tsx scripts/fixtur-natif.ts) dan salinan terkini daripada
 * https://marisolat.web.app/changelog.json. Bentuk: { entri: [ { versi, tarikh, tajuk?, perubahan,
 * baiki? } ] }. Medan yang hilang tidak menjatuhkan entri; entri tanpa versi atau tarikh digugurkan.
 */

public struct TeksDwi: Codable, Equatable, Sendable {
    public let ms: String
    public let en: String
    public func untuk(_ kod: String) -> String { kod == "en" ? en : ms }
}

public struct SenaraiDwi: Codable, Equatable, Sendable {
    public let ms: [String]
    public let en: [String]
    public func untuk(_ kod: String) -> [String] { kod == "en" ? en : ms }

    public init(ms: [String], en: [String]) { self.ms = ms; self.en = en }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: Kunci.self)
        ms = (try? c.decode([String].self, forKey: .ms)) ?? []
        en = (try? c.decode([String].self, forKey: .en)) ?? []
    }

    private enum Kunci: String, CodingKey { case ms, en }
}

public struct EntriApaBaru: Codable, Equatable, Sendable {
    public let versi: String
    /// YYYY-MM-DD.
    public let tarikh: String
    public let tajuk: TeksDwi?
    public let perubahan: SenaraiDwi
    public let baiki: SenaraiDwi

    public init(versi: String, tarikh: String, tajuk: TeksDwi? = nil,
                perubahan: SenaraiDwi = SenaraiDwi(ms: [], en: []), baiki: SenaraiDwi = SenaraiDwi(ms: [], en: [])) {
        self.versi = versi; self.tarikh = tarikh; self.tajuk = tajuk; self.perubahan = perubahan; self.baiki = baiki
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: Kunci.self)
        versi = try c.decode(String.self, forKey: .versi)
        tarikh = try c.decode(String.self, forKey: .tarikh)
        tajuk = try? c.decode(TeksDwi.self, forKey: .tajuk)
        perubahan = (try? c.decode(SenaraiDwi.self, forKey: .perubahan)) ?? SenaraiDwi(ms: [], en: [])
        baiki = (try? c.decode(SenaraiDwi.self, forKey: .baiki)) ?? SenaraiDwi(ms: [], en: [])
    }

    private enum Kunci: String, CodingKey { case versi, tarikh, tajuk, perubahan, baiki }
}

/// Satu kumpulan dalam kad entri: Baharu atau Pembaikan, dengan baris bagi bahasa itu.
public struct KumpulanApaBaru: Equatable, Sendable {
    public enum Jenis: Sendable { case baharu, baiki }
    public let jenis: Jenis
    public let baris: [String]
}

public extension EntriApaBaru {
    /// Hanya kumpulan yang tidak kosong, Baharu dahulu kemudian Pembaikan.
    func kumpulan(_ kod: String) -> [KumpulanApaBaru] {
        [KumpulanApaBaru(jenis: .baharu, baris: perubahan.untuk(kod)),
         KumpulanApaBaru(jenis: .baiki, baris: baiki.untuk(kod))]
            .filter { !$0.baris.isEmpty }
    }
}

public struct SenaraiApaBaru: Decodable, Equatable, Sendable {
    public let entri: [EntriApaBaru]

    public init(entri: [EntriApaBaru]) { self.entri = entri }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: Kunci.self)
        var tatasusunan = try c.nestedUnkeyedContainer(forKey: .entri)
        var hasil: [EntriApaBaru] = []
        while !tatasusunan.isAtEnd {
            if let e = try? tatasusunan.decode(EntriApaBaru.self) {
                hasil.append(e)
            } else {
                // Entri rosak: langkau (decode gagal tidak memajukan penunjuk, jadi telan satu nilai).
                _ = try? tatasusunan.decode(PenelanNilai.self)
            }
        }
        entri = hasil
    }

    private enum Kunci: String, CodingKey { case entri }
    private struct PenelanNilai: Decodable { init(from decoder: Decoder) throws {} }
}

/// Nyahkod senarai; gagal (JSON rosak atau tiada `entri`) melontar, supaya pemanggil jatuh ke
/// salinan simpanan atau salinan terbina dalam.
public func muatApaBaru(_ data: Data) throws -> [EntriApaBaru] {
    try JSONDecoder().decode(SenaraiApaBaru.self, from: data).entri
}

public let ENTRI_SEHALAMAN = 5

public func jumlahHalamanApaBaru(_ bilangan: Int, saiz: Int = ENTRI_SEHALAMAN) -> Int {
    max(1, (bilangan + saiz - 1) / saiz)
}

/// Hirisan halaman `ke` (bermula 1), dipagar ke julat sah.
public func halaman(_ entri: [EntriApaBaru], ke: Int, saiz: Int = ENTRI_SEHALAMAN) -> [EntriApaBaru] {
    let jumlah = jumlahHalamanApaBaru(entri.count, saiz: saiz)
    let h = min(max(ke, 1), jumlah)
    let mula = (h - 1) * saiz
    guard mula < entri.count else { return [] }
    return Array(entri[mula..<min(mula + saiz, entri.count)])
}

private let BULAN_PENUH: [String: [String]] = [
    "ms": ["Januari", "Februari", "Mac", "April", "Mei", "Jun", "Julai", "Ogos", "September", "Oktober", "November", "Disember"],
    "en": ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"],
]

/// "2026-12-21" menjadi "21 Disember 2026" / "21 December 2026" (seperti halaman web). Tarikh
/// yang tidak dapat dibaca dipulangkan apa adanya.
public func tarikhPaparan(_ iso: String, bahasa: String) -> String {
    let bahagian = iso.split(separator: "-").compactMap { Int($0) }
    guard bahagian.count == 3, (1...12).contains(bahagian[1]),
          let nama = BULAN_PENUH[bahasa == "en" ? "en" : "ms"] else { return iso }
    return "\(bahagian[2]) \(nama[bahagian[1] - 1]) \(bahagian[0])"
}
