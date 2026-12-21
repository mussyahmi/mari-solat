import Foundation

/*
 * Teks Dasar privasi (lib/privasi.ts web, dikongsi). Dihasilkan ke Resources/privasi.json
 * (npx tsx scripts/fixtur-natif.ts); jangan ubah JSON dengan tangan. Tarikh berkuat ialah
 * `berkuat`; PRIVASI_BERKUAT (Tetapan/Privasi.swift) mesti sama, dijaga oleh DasarPrivasiTest.
 */

public struct BahagianPrivasi: Codable, Equatable, Sendable {
    public let tajuk: String
    public let titik: [String]
}

public struct TeksPrivasi: Codable, Equatable, Sendable {
    public let tajuk: String
    public let lede: String
    public let pengenalan: String
    public let bahagian: [BahagianPrivasi]
    public let hubungi: String
    public let hubungiIsi: String
}

public struct DasarPrivasi: Codable, Equatable, Sendable {
    /// YYYY-MM-DD.
    public let berkuat: String
    public let emel: String
    public let ms: TeksPrivasi
    public let en: TeksPrivasi

    public func untuk(_ kod: String) -> TeksPrivasi { kod == "en" ? en : ms }

    public static func nyahkod(_ data: Data) throws -> DasarPrivasi {
        try JSONDecoder().decode(DasarPrivasi.self, from: data)
    }
}
