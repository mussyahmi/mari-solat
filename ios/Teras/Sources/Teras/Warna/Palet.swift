import Foundation

/*
 * Token warna yang dikongsi aplikasi dan widget (widget tidak boleh memakai Tema aplikasi).
 * Nilai daripada android/.../ui/tema/Tema.kt, yang sepadan dengan app/globals.css dan lib/aksen.ts.
 */

/// Rona tema pilihan pengguna, sepadan dengan AKSEN dalam lib/aksen.ts.
public let RONA_AKSEN: [String: Double] = [
    "ungu": 295, "biru": 255, "teal": 200,
    "hijau": 162, "merah": 355, "jingga": 55,
]
public let AKSEN_LALAI = "ungu"

public func ronaAksen(_ aksen: String) -> Double { RONA_AKSEN[aksen] ?? RONA_AKSEN[AKSEN_LALAI]! }

/// Palet enam rona (w1...w6), tetap: tidak mengikut rona tema.
public enum PaletRGB {
    public static let wCerah: [RGB] = [
        oklch(0.58, 0.19, 295), oklch(0.62, 0.11, 195), oklch(0.62, 0.15, 150),
        oklch(0.62, 0.19, 350), oklch(0.70, 0.15, 65), oklch(0.58, 0.16, 255),
    ]
    public static let wGelap: [RGB] = [
        oklch(0.76, 0.14, 295), oklch(0.80, 0.10, 195), oklch(0.80, 0.14, 150),
        oklch(0.78, 0.14, 350), oklch(0.83, 0.13, 70), oklch(0.76, 0.12, 255),
    ]
    public static let lembutCerah: [RGB] = [
        oklch(0.94, 0.04, 295), oklch(0.94, 0.035, 195), oklch(0.94, 0.045, 150),
        oklch(0.945, 0.035, 350), oklch(0.95, 0.045, 75), oklch(0.94, 0.035, 255),
    ]
    public static let lembutGelap: [RGB] = [
        oklch(0.30, 0.07, 295), oklch(0.29, 0.05, 195), oklch(0.29, 0.06, 150),
        oklch(0.30, 0.07, 350), oklch(0.31, 0.06, 70), oklch(0.29, 0.06, 255),
    ]
}

/// Indeks ke palet, sama dengan WARNA_WAKTU dalam lib/aksen.ts.
public func indeksWaktu(_ w: Waktu) -> Int {
    switch w {
    case .imsak: return 5
    case .subuh: return 0
    case .syuruk, .dhuha: return 4
    case .zohor: return 1
    case .asar: return 2
    case .maghrib: return 3
    case .isyak: return 5
    }
}

/// Warna tetap setiap bahagian (indeks ke palet, 0 = w1 ... 5 = w6), sama dengan WARNA_SEKSYEN dalam
/// lib/aksen.ts dan Android. Menu, kepala halaman dan tajuk di Hari ini membaca dari sini.
/// Bahagian bersebelahan dalam menu tidak berkongsi warna. Lihat DESIGN.md, "Section colours".
public let WARNA_SEKSYEN: [String: Int] = [
    "/": 0, "/kategori-solat": 4, "/satu-pertiga-malam": 5, "/arah-kiblat": 2, "/qada-solat": 3,
    "/jejak-ibadah": 1, "/peringatan": 0, "/tasbih": 4, "/istighfar": 5,
    "/rukun-solat": 0, "/syarat-wajib-solat": 1, "/syarat-sah-solat": 2, "/pembatal-solat": 3,
]

/// Indeks palet bagi satu bahagian, seperti `paletSeksyen` web.
public func indeksSeksyen(_ href: String) -> Int { WARNA_SEKSYEN[href] ?? 0 }
