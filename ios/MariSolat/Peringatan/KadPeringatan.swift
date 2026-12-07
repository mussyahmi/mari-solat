import Observation
import SwiftUI
import Teras

/*
 * Peringatan (ayat Al-Quran dan hadis mengikut topik): port components/KadPeringatan.tsx web.
 * Rujukan, topik dan pilihan harian dalam Teras (Peringatan/); teks diambil dari sumber yang sama
 * dengan web dan disimpan di peranti supaya kad yang pernah dibaca dipapar luar talian.
 */

/// Teks yang sudah diambil, dibaca serta-merta semasa kad dibina (tiada rangka bila sudah ada).
let CACHE_PERINGATAN = CacheTeksPeringatan(defaults: .standard)

/// Topik pilihan dan senarai disimpan (localStorage web): UserDefaults peranti sahaja, tiada segerak.
@MainActor @Observable
final class ModelPeringatan {
    static let kongsi = ModelPeringatan()

    @ObservationIgnored private let stor = StorPeringatan(defaults: .standard)
    @ObservationIgnored let pengambil = PengambilTeksPeringatan(cache: CACHE_PERINGATAN)
    private(set) var simpanan: [String]
    private(set) var topik: IdTopik

    private init() {
        simpanan = stor.simpanan()
        topik = stor.topik()
    }

    func togol(_ id: String) { simpanan = stor.togol(id) }

    func tetapkanTopik(_ t: IdTopik) {
        topik = t
        stor.tetapkanTopik(t)
    }
}

func namaTopik(_ t: IdTopik) -> String { T.teks("peringatan_topik_\(t.rawValue)") }

/// Nilai OKLCH palet (Teras PaletRGB), untuk kecerunan cip ikon `oklch(from var(--wN) ...)` web.
private let LCH_CERAH: [(l: Double, c: Double, h: Double)] = [
    (0.58, 0.19, 295), (0.62, 0.11, 195), (0.62, 0.15, 150),
    (0.62, 0.19, 350), (0.70, 0.15, 65), (0.58, 0.16, 255),
]
private let LCH_GELAP: [(l: Double, c: Double, h: Double)] = [
    (0.76, 0.14, 295), (0.80, 0.10, 195), (0.80, 0.14, 150),
    (0.78, 0.14, 350), (0.83, 0.13, 70), (0.76, 0.12, 255),
]

/// Cip ikon kad: kecerunan dari `l + 0.16, h - 30` ke `l + 0.04` warna palet (135deg).
private func kecerunanCip(_ i: Int) -> [Color] {
    let c = LCH_CERAH[i], g = LCH_GELAP[i]
    return [
        dinamik(oklch(c.l + 0.16, c.c, c.h - 30), oklch(g.l + 0.16, g.c, g.h - 30)),
        dinamik(oklch(c.l + 0.04, c.c, c.h), oklch(g.l + 0.04, g.c, g.h)),
    ]
}

private let ANGKA_ARAB = ["٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩"]
private func angkaArab(_ n: Int) -> String { String(n).compactMap { $0.wholeNumberValue.map { ANGKA_ARAB[$0] } }.joined() }

/// Bintang lapan (rub el hizb) untuk corak latar di sudut kad, dalam kotak 100 x 100.
private struct Bintang: Shape {
    private static let titik: [CGPoint] = [
        (50, 0), (61, 26), (85, 15), (74, 39), (100, 50), (74, 61), (85, 85), (61, 74),
        (50, 100), (39, 74), (15, 85), (26, 61), (0, 50), (26, 39), (15, 15), (39, 26),
    ].map { CGPoint(x: $0.0, y: $0.1) }

    func path(in rect: CGRect) -> Path {
        Path { p in
            let s = CGSize(width: rect.width / 100, height: rect.height / 100)
            p.addLines(Self.titik.map { CGPoint(x: rect.minX + $0.x * s.width, y: rect.minY + $0.y * s.height) })
            p.closeSubpath()
        }
    }
}

private enum ModTeks: Hashable { case en, bm, dua }

/// Satu ayat atau hadis, dengan teks diambil dari sumber asalnya.
struct KadPeringatan: View {
    @Environment(Tema.self) private var tema
    let p: Peringatan
    /// Kedudukan dalam senarai: warna berputar supaya kad bersebelahan berbeza warna.
    let kedudukan: Int?
    @State private var teks: TeksPeringatan?
    @State private var gagal = false
    @State private var mod: ModTeks = .dua
    @State private var penuh = false
    @State private var cubaan = 0
    private let model = ModelPeringatan.kongsi

    init(p: Peringatan, kedudukan: Int? = nil) {
        self.p = p
        self.kedudukan = kedudukan
        _teks = State(initialValue: CACHE_PERINGATAN.baca(p.id))
    }

    var body: some View {
        let i = warnaKadPeringatan(p, kedudukan: kedudukan)
        let w = Palet.w[i]
        VStack(alignment: .leading, spacing: 0) {
            kepala(i: i, w: w)
            isi(w: w).padding(.top, 20)
            kaki(i: i, w: w).padding(.top, 20)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background {
            // Basuhan warna di bahagian atas kad, pudar ke warna kad (170deg, hingga 62%).
            ZStack(alignment: .topTrailing) {
                LinearGradient(stops: [.init(color: Palet.lembut[i], location: 0), .init(color: tema.surfaceContainer, location: 0.62)],
                               startPoint: UnitPoint(x: 0.41, y: 0), endPoint: UnitPoint(x: 0.59, y: 1))
                // Corak bintang lapan yang pudar di sudut: hiasan, bukan kandungan.
                ZStack {
                    Bintang().fill(w)
                    Bintang().stroke(w, lineWidth: 5.3).scaleEffect(0.55)
                }
                .frame(width: 176, height: 176)
                .rotationEffect(.degrees(12))
                .opacity(0.16)
                .offset(x: 40, y: -40)
            }
            .clipShape(BENTUK_KAD)
            .accessibilityHidden(true)
        }
        .overlay { BENTUK_KAD.strokeBorder(w.opacity(0.3), lineWidth: 1) }
        .bayangKad()
        .task(id: "\(p.id)|\(cubaan)") { await muat() }
    }

    private func muat() async {
        guard teks == nil else { return }
        gagal = false
        do {
            let t = try await model.pengambil.teks(p)
            teks = t
        } catch {
            if !Task.isCancelled { gagal = true }
        }
    }

    private var rujukan: String { p.rujukan(surah: teks?.surah) }

    /// Bahasa antara muka didahulukan; yang satu lagi menjadi petikan di bawah.
    private var utama: ModTeks { mod == .dua ? (T.bahasa == "en" ? .en : .bm) : mod }
    private var kedua: ModTeks? { mod == .dua ? (utama == .en ? .bm : .en) : nil }

    // MARK: Kepala

    private func kepala(i: Int, w: Color) -> some View {
        let disimpan = model.simpanan.contains(p.id)
        return HStack(spacing: 12) {
            Image(systemName: p.quran ? "book" : "scroll")
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(.white)
                .frame(width: 40, height: 40)
                .background(LinearGradient(colors: kecerunanCip(i), startPoint: .topLeading, endPoint: .bottomTrailing),
                            in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                .shadow(color: .black.opacity(0.08), radius: 1, y: 0.5)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(T.teks(p.quran ? "peringatan_quran" : "peringatan_hadis").uppercased())
                    .font(Fon.jakarta(12, 700)).tracking(1.2 * Fon.pekali)
                    .foregroundStyle(w)
                Text(rujukan).font(Fon.jakarta(14, 500)).lineLimit(1)
                    .foregroundStyle(tema.onBackground.opacity(0.8))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityElement(children: .combine)
            Button { model.togol(p.id) } label: {
                Image(systemName: disimpan ? "heart.fill" : "heart")
                    .font(.system(size: 19))
                    .foregroundStyle(disimpan ? Palet.w[3] : tema.onSurfaceVariant)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .padding(-6)
            .accessibilityLabel(T.teks(disimpan ? "peringatan_buang" : "peringatan_simpan"))
            .accessibilityAddTraits(disimpan ? .isSelected : [])
        }
    }

    // MARK: Isi

    @ViewBuilder private func isi(w: Color) -> some View {
        if let teks {
            VStack(alignment: .leading, spacing: 0) {
                if let arab = teks.arab, case let .quran(_, ayat) = p.jenis {
                    // Ayat sebagai pusat kad, ditutup penanda nombor ayat tradisional.
                    (Text(arab).font(Fon.arab(30)).foregroundStyle(tema.onBackground)
                        + Text(verbatim: " ﴿\(angkaArab(ayat))﴾").font(Fon.arab(24)).foregroundStyle(w))
                        .multilineTextAlignment(.center)
                        .lineSpacing(10)
                        .environment(\.layoutDirection, .rightToLeft)
                        .frame(maxWidth: .infinity)
                    HStack(spacing: 12) {
                        Rectangle().fill(w.opacity(0.2)).frame(height: 1)
                        Text(verbatim: "✦").font(Fon.jakarta(12)).foregroundStyle(w)
                        Rectangle().fill(w.opacity(0.2)).frame(height: 1)
                    }
                    .padding(.vertical, 16)
                    .accessibilityHidden(true)
                }
                if p.quran {
                    blok(teks, utama, petikan: false, w: w)
                } else {
                    blok(teks, utama, petikan: false, w: w)
                        .padding(.leading, 28)
                        .overlay(alignment: .topLeading) {
                            Text(verbatim: "\u{201C}").font(Fon.paparan(48)).foregroundStyle(w.opacity(0.3))
                                .offset(x: -4, y: -12)
                                .accessibilityHidden(true)
                        }
                }
                if let kedua { blok(teks, kedua, petikan: true, w: w) }
                if !p.quran {
                    Button { penuh.toggle() } label: {
                        Text(T.teks(penuh ? "peringatan_ringkas" : "peringatan_baca_penuh"))
                            .font(Fon.jakarta(14, 600)).foregroundStyle(w)
                            .kawasanSentuh()
                    }
                    .buttonStyle(.plain)
                    .padding(.top, 12)
                }
            }
        } else if gagal {
            VStack(alignment: .leading, spacing: 12) {
                Text(T.teks("peringatan_gagal")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                ButangPil(label: T.teks("peringatan_cuba_lagi"), utama: false) { cubaan += 1 }
            }
        } else {
            VStack(spacing: 8) {
                RoundedRectangle(cornerRadius: 6).fill(tema.surfaceVariant).frame(height: 32)
                    .padding(.horizontal, 30)
                RoundedRectangle(cornerRadius: 6).fill(tema.surfaceVariant).frame(height: 20)
                RoundedRectangle(cornerRadius: 6).fill(tema.surfaceVariant).frame(height: 20)
                    .padding(.trailing, 90)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(T.teks("hari_memuat"))
        }
    }

    /// Satu terjemahan; `petikan` = bahasa kedua, sebagai petikan bergaris di sebelah kiri.
    private func blok(_ t: TeksPeringatan, _ k: ModTeks, petikan: Bool, w: Color) -> some View {
        // Hadis membawa sanad penuh, jadi ia dipendekkan sehingga diminta.
        let had: Int? = !p.quran && !penuh ? (petikan ? 4 : 6) : nil
        return VStack(alignment: .leading, spacing: 6) {
            Text(k == .en ? t.en : t.bm)
                .font(Fon.jakarta(petikan ? 14 : 16))
                .lineSpacing(petikan ? 6 : 7)
                .foregroundStyle(tema.onBackground.opacity(petikan ? 0.75 : 0.9))
                .lineLimit(had)
                .fixedSize(horizontal: false, vertical: true)
            if k == .bm && !p.quran {
                Text(T.teks("peringatan_indonesia")).font(Fon.jakarta(11)).foregroundStyle(tema.onSurfaceVariant)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.leading, petikan ? 16 : 0)
        .overlay(alignment: .leading) {
            if petikan { Rectangle().fill(w).frame(width: 3) }
        }
        .padding(.top, petikan ? 16 : 0)
    }

    // MARK: Kaki

    private func kaki(i: Int, w: Color) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Rectangle().fill(w.opacity(0.2)).frame(height: 1).padding(.bottom, 16)
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 12) { segmen(i: i, w: w); Spacer(minLength: 0); aksi(w: w) }
                VStack(alignment: .leading, spacing: 12) { segmen(i: i, w: w); aksi(w: w) }
            }
        }
    }

    private func segmen(i: Int, w: Color) -> some View {
        HStack(spacing: 4) {
            ForEach([(ModTeks.en, "EN"), (.bm, "BM"), (.dua, T.teks("peringatan_kedua"))], id: \.0) { k, label in
                let aktif = mod == k
                Button { mod = k } label: {
                    Text(label).font(Fon.jakarta(12, 600)).lineLimit(1)
                        .foregroundStyle(aktif ? .white : w)
                        .padding(.horizontal, 12).padding(.vertical, 4)
                        .background { if aktif { Capsule().fill(w).shadow(color: .black.opacity(0.08), radius: 1, y: 0.5) } }
                        .kawasanSentuh(menegak: 10, mendatar: 2)
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(aktif ? .isSelected : [])
            }
        }
        .padding(4)
        .background(Palet.lembut[i], in: Capsule())
        .fixedSize()
    }

    private func aksi(w: Color) -> some View {
        HStack(spacing: 12) {
            ShareLink(item: teksKongsi) {
                Label(T.teks("peringatan_kongsi"), systemImage: "square.and.arrow.up")
                    .labelStyle(.titleAndIcon)
                    .font(Fon.jakarta(14, 600)).foregroundStyle(w)
                    .kawasanSentuh(mendatar: 4)
            }
            .disabled(teks == nil)
            .opacity(teks == nil ? 0.4 : 1)
            Button { bukaPautan(p.pautan) } label: {
                Text(verbatim: p.quran ? "Quran.com" : "Sunnah.com")
                    .font(Fon.jakarta(14, 500)).underline()
                    .foregroundStyle(tema.onSurfaceVariant)
                    .kawasanSentuh(mendatar: 4)
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(.isLink)
        }
        .fixedSize()
    }

    private var teksKongsi: String {
        guard let teks else { return p.pautan.absoluteString }
        let arab = teks.arab.map { "\($0)\n\n" } ?? ""
        return "\(arab)\(utama == .en ? teks.en : teks.bm)\n\n(\(rujukan))\n\(p.pautan.absoluteString)"
    }
}

/// Cip pil topik (Semua, Disimpan, setiap topik dalam warnanya), seperti cip di web.
struct CipPeringatan: View {
    @Environment(Tema.self) private var tema
    let label: String
    /// Indeks palet; nil = cip "Semua" (aktif: latar foreground).
    var warna: Int?
    var aktif: Bool
    var titik = false
    var ikon: String?
    let onPilih: () -> Void

    var body: some View {
        Button(action: onPilih) {
            HStack(spacing: 6) {
                if let ikon { Image(systemName: ikon).font(.system(size: 12, weight: .semibold)) }
                if titik, let warna {
                    Circle().fill(Palet.w[warna]).frame(width: 8, height: 8)
                        .accessibilityHidden(true)
                }
                Text(label).font(Fon.jakarta(14, aktif ? 600 : 400)).lineLimit(1)
            }
            .foregroundStyle(warnaTeks)
            .padding(.horizontal, 16).padding(.vertical, 8)
            .background {
                if aktif {
                    Capsule().fill(warna.map { Palet.lembut[$0] } ?? tema.onBackground)
                } else {
                    Capsule().fill(tema.surfaceContainer).shadow(color: .black.opacity(0.06), radius: 1, y: 1)
                }
            }
            .kawasanSentuh(menegak: 4, mendatar: 0)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(aktif ? .isSelected : [])
    }

    private var warnaTeks: Color {
        guard aktif else { return tema.onBackground.opacity(0.8) }
        return warna.map { Palet.w[$0] } ?? tema.background
    }
}
