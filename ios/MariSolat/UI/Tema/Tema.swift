import Observation
import SwiftUI
import Teras
import UIKit

/*
 * Token warna dan fon, disalin daripada android/.../ui/tema/Tema.kt dan Taip.kt (yang sepadan
 * dengan app/globals.css web). Setiap token ialah warna dinamik (cerah/gelap), jadi ia mengikut
 * mod paparan tetingkap tanpa perlu dibina semula; hanya rona tema mencipta skema baharu.
 */

/// Rona tema pilihan pengguna, sepadan dengan AKSEN dalam lib/aksen.ts.
let RONA_AKSEN: [String: Double] = [
    "ungu": 295, "biru": 255, "teal": 200,
    "hijau": 162, "merah": 355, "jingga": 55,
]
let AKSEN_LALAI = "ungu"
/// Susunan pilihan dalam Tetapan.
let SUSUNAN_AKSEN = ["ungu", "biru", "teal", "hijau", "merah", "jingga"]

func ronaAksen(_ aksen: String) -> Double { RONA_AKSEN[aksen] ?? RONA_AKSEN[AKSEN_LALAI]! }

extension UIColor {
    convenience init(_ c: RGB, alfa: Double = 1) {
        self.init(red: c.r, green: c.g, blue: c.b, alpha: alfa)
    }
}

/// Warna dinamik: `cerah` dalam mod cerah, `gelap` dalam mod gelap.
func dinamik(_ cerah: UIColor, _ gelap: UIColor) -> Color {
    Color(UIColor { $0.userInterfaceStyle == .dark ? gelap : cerah })
}

func dinamik(_ cerah: RGB, _ gelap: RGB) -> Color { dinamik(UIColor(cerah), UIColor(gelap)) }

/// Palet enam rona. Tetap, tidak mengikut rona tema.
enum Palet {
    static let w: [Color] = [
        dinamik(oklch(0.58, 0.19, 295), oklch(0.76, 0.14, 295)),
        dinamik(oklch(0.62, 0.11, 195), oklch(0.80, 0.10, 195)),
        dinamik(oklch(0.62, 0.15, 150), oklch(0.80, 0.14, 150)),
        dinamik(oklch(0.62, 0.19, 350), oklch(0.78, 0.14, 350)),
        dinamik(oklch(0.70, 0.15, 65), oklch(0.83, 0.13, 70)),
        dinamik(oklch(0.58, 0.16, 255), oklch(0.76, 0.12, 255)),
    ]
    static let lembut: [Color] = [
        dinamik(oklch(0.94, 0.04, 295), oklch(0.30, 0.07, 295)),
        dinamik(oklch(0.94, 0.035, 195), oklch(0.29, 0.05, 195)),
        dinamik(oklch(0.94, 0.045, 150), oklch(0.29, 0.06, 150)),
        dinamik(oklch(0.945, 0.035, 350), oklch(0.30, 0.07, 350)),
        dinamik(oklch(0.95, 0.045, 75), oklch(0.31, 0.06, 70)),
        dinamik(oklch(0.94, 0.035, 255), oklch(0.29, 0.06, 255)),
    ]
}

/// Indeks ke palet, sama dengan WARNA_WAKTU dalam lib/aksen.ts.
func indeksWaktu(_ w: Waktu) -> Int {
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

func warnaWaktu(_ w: Waktu) -> Color { Palet.w[indeksWaktu(w)] }
func warnaWaktuLembut(_ w: Waktu) -> Color { Palet.lembut[indeksWaktu(w)] }

/// Skema warna bagi satu rona; nama medan sama dengan ColorScheme Material di Android.
struct Skema {
    let background, onBackground, surface, onSurface: Color
    let surfaceVariant, onSurfaceVariant: Color
    let surfaceContainer, surfaceContainerLow, surfaceContainerHigh: Color
    let primary, onPrimary, secondary, onSecondary: Color
    let primaryContainer, onPrimaryContainer, secondaryContainer, onSecondaryContainer: Color
    let error, outline, outlineVariant: Color
    /// `--bayang-kad`: rona tema (cerah), hitam (gelap).
    let warnaBayang: Color

    init(rona h: Double) {
        func d(_ c: RGB, _ g: RGB) -> Color { dinamik(c, g) }
        background = d(oklch(0.972, 0.014, h), oklch(0.165, 0.022, h))
        onBackground = d(oklch(0.205, 0.030, h), oklch(0.965, 0.010, h))
        surface = background
        onSurface = onBackground
        surfaceVariant = d(oklch(0.945, 0.016, h), oklch(0.255, 0.024, h))
        onSurfaceVariant = d(oklch(0.50, 0.030, h), oklch(0.74, 0.025, h))
        surfaceContainer = d(oklch(1.0, 0.0, 0.0), oklch(0.215, 0.026, h))
        surfaceContainerLow = surfaceContainer
        surfaceContainerHigh = d(oklch(0.955, 0.018, h), oklch(0.19, 0.024, h))
        primary = d(oklch(0.50, 0.150, h), oklch(0.80, 0.140, h))
        onPrimary = d(oklch(0.985, 0.008, h), oklch(0.17, 0.030, h))
        secondary = d(oklch(0.945, 0.025, h), oklch(0.26, 0.030, h))
        onSecondary = d(oklch(0.40, 0.120, h), oklch(0.965, 0.010, h))
        primaryContainer = d(oklch(0.925, 0.050, h), oklch(0.30, 0.055, h))
        onPrimaryContainer = d(oklch(0.36, 0.120, h), oklch(0.88, 0.110, h))
        secondaryContainer = primaryContainer
        onSecondaryContainer = onPrimaryContainer
        error = d(oklch(0.55, 0.20, 27), oklch(0.72, 0.19, 22))
        outline = d(oklch(0.62, 0.140, h), oklch(0.70, 0.130, h))
        outlineVariant = dinamik(UIColor(oklch(0.905, 0.020, h)), UIColor.white.withAlphaComponent(0.10))
        warnaBayang = dinamik(UIColor(oklch(0.3, 0.04, h)), .black)
    }
}

/**
 * Tema aplikasi: tetapan semasa (diperhati daripada StorTetapan.aliran(), tanpa pelancaran
 * semula) dan skema bagi rona pilihan. Disuntik dengan `.environment(tema)`; token dibaca
 * terus, cth. `tema.primary`.
 */
@MainActor @Observable @dynamicMemberLookup
final class Tema {
    private(set) var tetapan: Tetapan
    private(set) var skema: Skema
    @ObservationIgnored private var tugas: Task<Void, Never>?

    init(stor: StorTetapan) {
        let t = stor.baca()
        tetapan = t
        skema = Skema(rona: ronaAksen(t.aksen))
        BahasaSemasa.kongsi.tetapkan(t.bahasa)
        tugas = Task { [weak self] in
            for await baru in stor.aliran() {
                guard let self else { return }
                self.terima(baru)
            }
        }
    }

    private func terima(_ t: Tetapan) {
        if t.aksen != tetapan.aksen { skema = Skema(rona: ronaAksen(t.aksen)) }
        if t != tetapan { tetapan = t }
        BahasaSemasa.kongsi.tetapkan(t.bahasa)
    }

    var rona: Double { ronaAksen(tetapan.aksen) }

    subscript<V>(dynamicMember kp: KeyPath<Skema, V>) -> V { skema[keyPath: kp] }
}

/// `--fasa-*` dalam globals.css.
private func labFasa(_ f: Fasa) -> Lab {
    switch f {
    case .malam: return labDariOklch(0.45, 0.09, 265)
    case .fajar: return labDariOklch(0.52, 0.08, 258)
    case .subuh: return labDariOklch(0.60, 0.10, 285)
    case .syuruk: return labDariOklch(0.75, 0.13, 62)
    case .siang: return labDariOklch(0.72, 0.10, 215)
    case .petang: return labDariOklch(0.74, 0.12, 75)
    case .maghrib: return labDariOklch(0.62, 0.14, 30)
    }
}

/// Basuhan latar di bahagian atas (AppShell web): warna fasa dicampur 45% dengan --primary
/// dalam OKLab, pada kekuatan --kuat-basuh (32% cerah, 55% gelap).
func warnaBasuh(_ f: Fasa, rona: Double, gelap: Bool) -> Color {
    let utama = gelap ? labDariOklch(0.80, 0.140, rona) : labDariOklch(0.50, 0.150, rona)
    let c = labFasa(f).campur(utama, 0.45).rgb
    return Color(.sRGB, red: c.r, green: c.g, blue: c.b, opacity: gelap ? 0.55 : 0.32)
}

// MARK: - Fon

/**
 * Fon yang sama dengan web (app/layout.tsx): Plus Jakarta Sans untuk teks antara muka, Fraunces
 * untuk tajuk dan angka paparan. Kedua-duanya fon boleh ubah (OFL) yang dibawa bersama aplikasi
 * dan didaftar semasa pelancaran; paksi boleh ubah ditetapkan terus (wght, opsz, SOFT, WONK).
 */
enum Fon {
    private static let deskriptor: (fraunces: CTFontDescriptor?, jakarta: CTFontDescriptor?) = {
        func daftar(_ nama: String) -> CTFontDescriptor? {
            guard let url = Bundle.main.url(forResource: nama, withExtension: "ttf") else { return nil }
            CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
            return (CTFontManagerCreateFontDescriptorsFromURL(url as CFURL) as? [CTFontDescriptor])?.first
        }
        return (daftar("fraunces"), daftar("jakarta"))
    }()

    private static func tag(_ s: String) -> Int {
        s.unicodeScalars.reduce(0) { $0 << 8 | Int($1.value) }
    }

    private static var cache: [String: UIFont] = [:]
    private static let kunci = NSLock()

    private static func fon(_ d: CTFontDescriptor?, saiz: CGFloat, paksi: [String: CGFloat]) -> UIFont {
        let k = "\(d.map { CTFontDescriptorCopyAttribute($0, kCTFontNameAttribute) as? String ?? "" } ?? "-")|\(saiz)|\(paksi.sorted { $0.key < $1.key })"
        kunci.lock(); defer { kunci.unlock() }
        if let f = cache[k] { return f }
        var f = UIFont.systemFont(ofSize: saiz, weight: .regular)
        if let d {
            var v = d
            for (p, nilai) in paksi { v = CTFontDescriptorCreateCopyWithVariation(v, tag(p) as CFNumber, nilai) }
            // Tanpa ini CoreText/SwiftUI kadangkala menggantikan opsz dengan saiz titik (saiz optik
            // automatik), jadi Fraunces berubah jarak antara pelancaran. Kunci saiz optik secara jelas.
            if let o = paksi["opsz"] {
                v = CTFontDescriptorCreateCopyWithAttributes(v, [kCTFontOpticalSizeAttribute: o] as CFDictionary)
            }
            f = CTFontCreateWithFontDescriptor(v, saiz, nil) as UIFont
        }
        cache[k] = f
        return f
    }

    /// Saiz ikut tetapan saiz teks sistem (seperti `sp` di Android).
    private static func skala(_ saiz: CGFloat) -> CGFloat { UIFontMetrics.default.scaledValue(for: saiz) }

    /// Plus Jakarta Sans pada berat `berat` (300...800).
    static func jakarta(_ saiz: CGFloat, _ berat: CGFloat = 400) -> Font {
        Font(fon(deskriptor.jakarta, saiz: skala(saiz), paksi: ["wght": berat]))
    }

    /// `.paparan` di globals.css: wght 600, opsz 144, SOFT 60, WONK 1.
    static func paparan(_ saiz: CGFloat) -> Font {
        Font(fon(deskriptor.fraunces, saiz: skala(saiz), paksi: ["wght": 600, "opsz": 144, "SOFT": 60, "WONK": 1]))
    }

    /// `.angka-paparan`: wght 500, opsz 144, SOFT 40, WONK 0 (digit selari ditambah oleh pemanggil).
    static func angkaPaparan(_ saiz: CGFloat) -> Font {
        Font(fon(deskriptor.fraunces, saiz: skala(saiz), paksi: ["wght": 500, "opsz": 144, "SOFT": 40, "WONK": 0]))
    }

    /// Teks badan web: text-base 16 dan text-sm 14.
    static var badan: Font { jakarta(16) }
    static var kecil: Font { jakarta(14) }
}

extension View {
    /// Tajuk paparan Fraunces (letter-spacing -0.02em).
    func paparan(_ saiz: CGFloat) -> some View {
        font(Fon.paparan(saiz)).tracking(-0.02 * saiz)
    }

    /// Angka paparan Fraunces dengan digit selari (letter-spacing -0.03em).
    func angkaPaparan(_ saiz: CGFloat) -> some View {
        font(Fon.angkaPaparan(saiz)).monospacedDigit().tracking(-0.03 * saiz)
    }
}
