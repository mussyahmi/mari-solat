import Observation
import SwiftUI
import Teras
import UIKit

/*
 * Token warna dan fon, disalin daripada android/.../ui/tema/Tema.kt dan Taip.kt (yang sepadan
 * dengan app/globals.css web). Setiap token ialah warna dinamik (cerah/gelap), jadi ia mengikut
 * mod paparan tetingkap tanpa perlu dibina semula; hanya rona tema mencipta skema baharu.
 */

// RONA_AKSEN, AKSEN_LALAI, ronaAksen dan indeksWaktu kini dalam Teras (Warna/Palet.swift), dikongsi dengan widget.
/// Susunan pilihan dalam Tetapan.
let SUSUNAN_AKSEN = ["ungu", "biru", "teal", "hijau", "merah", "jingga"]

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

/// `--amaran` dan `--amaran-lembut` globals.css (cerah dan gelap), satu-satunya salinan.
enum WarnaAmaran {
    static let teks = dinamik(oklch(0.62, 0.15, 70), oklch(0.84, 0.12, 80))
    static let lembut = dinamik(oklch(0.93, 0.06, 80), oklch(0.32, 0.06, 75))
}

/// Palet enam rona. Tetap, tidak mengikut rona tema. Nilai dalam Teras `PaletRGB`.
enum Palet {
    static let w: [Color] = zip(PaletRGB.wCerah, PaletRGB.wGelap).map { dinamik($0, $1) }
    static let lembut: [Color] = zip(PaletRGB.lembutCerah, PaletRGB.lembutGelap).map { dinamik($0, $1) }
    /// Teks di atas w2 pekat (bola Nafas Istighfar, pil "1 minit"): putih dalam mod cerah, gelap
    /// dalam mod gelap kerana w2 gelap terlalu cerah untuk teks putih (sama seperti web dan Android).
    static let teksPadaW2 = dinamik(UIColor.white, UIColor(oklch(0.22, 0.03, 195)))
}

/// Warna palet satu bahagian (WARNA_SEKSYEN), seperti `paletSeksyen` web.
extension Palet {
    static func seksyen(_ href: String) -> Color { w[indeksSeksyen(href)] }
    static func seksyenLembut(_ href: String) -> Color { lembut[indeksSeksyen(href)] }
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
        surfaceContainer = d(oklch(1.0, 0.0, 0.0), oklch(0.245, 0.028, h))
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
    /// Pekali saiz teks: pilihan pengguna * Dynamic Type (dihadkan). Dibaca oleh setiap token supaya
    /// setiap paparan yang memakai tema dilukis semula apabila ia berubah (Fon membacanya terus).
    private(set) var faktor: Double = 1
    @ObservationIgnored private var tugas: Task<Void, Never>?

    init(stor: StorTetapan) {
        let t = stor.baca()
        tetapan = t
        skema = Skema(rona: ronaAksen(t.aksen))
        BahasaSemasa.kongsi.tetapkan(t.bahasa)
        kemasFaktor()
        NotificationCenter.default.addObserver(
            forName: UIContentSizeCategory.didChangeNotification, object: nil, queue: .main
        ) { [weak self] _ in
            MainActor.assumeIsolated { self?.kemasFaktor() }
        }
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
        kemasFaktor()
    }

    /// Fon.pekali ditetapkan dahulu, kemudian `faktor` yang diperhati, supaya lukisan semula nampak nilai baharu.
    private func kemasFaktor() {
        let dinamik = SaizTeks.faktorDinamik(Double(UIFontMetrics.default.scaledValue(for: 100)) / 100)
        let f = SaizTeks.skala(tetapan.saizTeks) * dinamik
        Fon.pekali = CGFloat(f)
        if f != faktor { faktor = f }
    }

    var rona: Double { ronaAksen(tetapan.aksen) }

    subscript<V>(dynamicMember kp: KeyPath<Skema, V>) -> V {
        _ = faktor   // jadikan setiap pembaca token bergantung pada saiz teks
        return skema[keyPath: kp]
    }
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
    return Color(.sRGB, red: c.r, green: c.g, blue: c.b, opacity: gelap ? 0.30 : 0.32)
}

// MARK: - Fon

/**
 * Fon yang sama dengan web (app/layout.tsx): Plus Jakarta Sans untuk teks antara muka, Fraunces
 * untuk tajuk dan angka paparan. Kedua-duanya fon boleh ubah (OFL) yang dibawa bersama aplikasi
 * dan didaftar semasa pelancaran; paksi boleh ubah ditetapkan terus (wght, opsz, SOFT, WONK).
 */
enum Fon {
    private static let deskriptor: (fraunces: CTFontDescriptor?, jakarta: CTFontDescriptor?, amiri: CTFontDescriptor?) = {
        func daftar(_ nama: String) -> CTFontDescriptor? {
            guard let url = Bundle.main.url(forResource: nama, withExtension: "ttf") else { return nil }
            CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
            return (CTFontManagerCreateFontDescriptorsFromURL(url as CFURL) as? [CTFontDescriptor])?.first
        }
        return (daftar("fraunces"), daftar("jakarta"), daftar("amiri"))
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

    /// Pekali semasa: saiz teks pilihan * Dynamic Type (had 1.35), ditetapkan oleh `Tema`.
    /// Hanya ditulis di utas utama; fon dibina semasa `body` (utas utama) juga.
    nonisolated(unsafe) static var pekali: CGFloat = 1

    /// Saiz ikut saiz teks pilihan dan tetapan saiz teks sistem (seperti `sp` di Android).
    private static func skala(_ saiz: CGFloat) -> CGFloat { saiz * pekali }

    /// Plus Jakarta Sans pada berat `berat` (300...800).
    static func jakarta(_ saiz: CGFloat, _ berat: CGFloat = 400) -> Font {
        Font(fon(deskriptor.jakarta, saiz: skala(saiz), paksi: ["wght": berat]))
    }

    /// Jakarta condong. Fon ini tiada muka italik, jadi pelayar mencondongkannya sendiri;
    /// `.italic()` SwiftUI tidak berbuat begitu untuk fon tersuai, maka kita condongkan di sini.
    static func jakartaCondong(_ saiz: CGFloat, _ berat: CGFloat = 400) -> Font {
        let asal = fon(deskriptor.jakarta, saiz: skala(saiz), paksi: ["wght": berat]) as CTFont
        var condong = CGAffineTransform(a: 1, b: 0, c: 0.2, d: 1, tx: 0, ty: 0)
        return Font(CTFontCreateCopyWithAttributes(asal, skala(saiz), &condong, nil) as UIFont)
    }

    /// `.paparan` di globals.css: wght 600, opsz 144, SOFT 60, WONK 1.
    static func paparan(_ saiz: CGFloat) -> Font {
        Font(fon(deskriptor.fraunces, saiz: skala(saiz), paksi: ["wght": 600, "opsz": 144, "SOFT": 60, "WONK": 1]))
    }

    /// `.angka-paparan`: wght 500, opsz 144, SOFT 40, WONK 0 (digit selari ditambah oleh pemanggil).
    static func angkaPaparan(_ saiz: CGFloat) -> Font {
        Font(fon(deskriptor.fraunces, saiz: skala(saiz), paksi: ["wght": 500, "opsz": 144, "SOFT": 40, "WONK": 0]))
    }

    /// Amiri (`--font-arab` web, OFL): teks Arab Al-Quran, doa dan zikir sahaja (DESIGN.md §4).
    static func arab(_ saiz: CGFloat) -> Font {
        Font(fon(deskriptor.amiri, saiz: skala(saiz), paksi: [:]))
    }

    /// Teks badan web: text-base 16 dan text-sm 14.
    static var badan: Font { jakarta(16) }
    static var kecil: Font { jakarta(14) }
}

extension View {
    /// Tajuk paparan Fraunces (letter-spacing -0.02em).
    func paparan(_ saiz: CGFloat) -> some View {
        font(Fon.paparan(saiz)).tracking(-0.02 * saiz * Fon.pekali)
    }

    /// Angka paparan Fraunces dengan digit selari (letter-spacing -0.03em).
    func angkaPaparan(_ saiz: CGFloat) -> some View {
        font(Fon.angkaPaparan(saiz)).monospacedDigit().tracking(-0.03 * saiz * Fon.pekali)
    }
}
