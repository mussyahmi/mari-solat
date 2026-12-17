import Foundation

/*
 * Kandungan Ilmu Solat (Rukun, Syarat Wajib, Syarat Sah, Pembatal). Dihasilkan daripada
 * lib/ilmu.ts web ke Resources/ilmu.json (npx tsx scripts/fixtur-natif.ts); jangan ubah JSON
 * dengan tangan. Bentuk: { halaman: { ms: Halaman, en: Halaman } }.
 */

public struct ItemRukun: Codable, Equatable, Sendable {
    public let name: String
    /// "fi'li", "qauli" atau "qalbi".
    public let type: String
    /// Ada (bernilai "tama'ninah") jika item bertanda * dan nota kaki terpakai.
    public let note: String?
}

public struct ItemSyaratWajib: Codable, Equatable, Sendable {
    public let name: String
    public let note: String?
}

public struct PetikanDalil: Codable, Equatable, Sendable {
    public let text: String
    public let source: String
}

public struct ItemSyaratSah: Codable, Equatable, Sendable {
    public let name: String
    public let desc: String
    public let quote: PetikanDalil?
}

public struct HalamanRukun: Codable, Equatable, Sendable {
    public let tajuk: String
    public let lede: String
    public let semua: String
    public let notaTamaninah: String
    public let senarai: [ItemRukun]
}

public struct HalamanSyaratWajib: Codable, Equatable, Sendable {
    public let tajuk: String
    public let lede: String
    public let tonton: String
    public let tajukVideo: String
    public let senarai: [ItemSyaratWajib]
}

public struct HalamanSyaratSah: Codable, Equatable, Sendable {
    public let tajuk: String
    public let lede: String
    public let selepasTajuk: String
    public let selepasIsi: String
    public let senarai: [ItemSyaratSah]
}

public struct HalamanPembatal: Codable, Equatable, Sendable {
    public let tajuk: String
    public let lede: String
    public let senarai: [String]
}

public struct DwiBahasa<H: Codable & Equatable & Sendable>: Codable, Equatable, Sendable {
    public let ms: H
    public let en: H

    /// Halaman bagi kod bahasa ("en" = Inggeris, selain itu Melayu).
    public func untuk(_ kod: String) -> H { kod == "en" ? en : ms }
}

public struct Ilmu: Codable, Equatable, Sendable {
    public let rukun: DwiBahasa<HalamanRukun>
    public let syaratWajib: DwiBahasa<HalamanSyaratWajib>
    public let syaratSah: DwiBahasa<HalamanSyaratSah>
    public let pembatal: DwiBahasa<HalamanPembatal>

    public static func nyahkod(_ data: Data) throws -> Ilmu {
        try JSONDecoder().decode(Ilmu.self, from: data)
    }
}

/// Alamat video Syarat Wajib (web: youtube-nocookie embed; di sini dibuka di luar aplikasi).
public let URL_VIDEO_SYARAT_WAJIB = "https://www.youtube.com/watch?v=UJqkAkh37pE"
