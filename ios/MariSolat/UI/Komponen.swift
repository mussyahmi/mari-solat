import SwiftUI
import Teras

/// Kad putih bersudut 24, seperti utiliti `kad` di web.
let BENTUK_KAD = RoundedRectangle(cornerRadius: 24, style: .continuous)

extension Tema {
    /// Sempadan kad: `oklch(from var(--border) l c h / 0.7)`. Sintaks `from … / 0.7` MENGGANTI alfa,
    /// jadi dalam mod gelap (border putih 10%) sempadan kad ialah putih 70%, sama dengan Android.
    var warnaSempadan: Color {
        dinamik(UIColor(oklch(0.905, 0.020, rona), alfa: 0.7), UIColor.white.withAlphaComponent(0.07))
    }

    /// Pembahagi `divide-border/50`: alfa token DIDARAB (gelap: 10% x 50% = 5%).
    var warnaPembahagi: Color {
        dinamik(UIColor(oklch(0.905, 0.020, rona), alfa: 0.5), UIColor.white.withAlphaComponent(0.05))
    }
}

/// `--bayang-kad`: dua bayang lembut diwarnakan rona tema (cerah), satu bayang hitam nipis (gelap).
private struct BayangKad: ViewModifier {
    @Environment(Tema.self) private var tema
    @Environment(\.colorScheme) private var skema

    func body(content: Content) -> some View {
        if skema == .dark {
            content.shadow(color: .black.opacity(0.25), radius: 1, y: 1)
        } else {
            content
                .shadow(color: tema.warnaBayang.opacity(0.05), radius: 1, y: 1)
                .shadow(color: tema.warnaBayang.opacity(0.05), radius: 8, y: 4)
        }
    }
}

extension View {
    func bayangKad() -> some View { modifier(BayangKad()) }

    /// Besarkan kawasan sentuh tanpa mengubah susun atur: teks kecil (sekitar 18pt tinggi) jadi
    /// sekurang-kurangnya 44pt (DESIGN.md §5).
    func kawasanSentuh(menegak: CGFloat = 13, mendatar: CGFloat = 8) -> some View {
        padding(.vertical, menegak).padding(.horizontal, mendatar)
            .contentShape(Rectangle())
            .padding(.vertical, -menegak).padding(.horizontal, -mendatar)
    }
}

/// Utiliti `kad` web: permukaan putih (kad gelap dalam mod gelap) bersudut 24, sempadan nipis
/// dan bayang lembut.
struct Kad<Isi: View>: View {
    @Environment(Tema.self) private var tema
    @Environment(\.colorScheme) private var skema
    var latar: Color?
    var sempadan = true
    var padding: CGFloat = 20
    var jarak: CGFloat = 0
    var onClick: (() -> Void)?
    @ViewBuilder var isi: () -> Isi

    var body: some View {
        let asas = VStack(alignment: .leading, spacing: jarak) { isi() }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(padding)
            .background(latar ?? tema.surfaceContainer, in: BENTUK_KAD)
            .overlay { if sempadan { BENTUK_KAD.strokeBorder(tema.warnaSempadan, lineWidth: 1) } }
            // Mod gelap: kilauan nipis di tepi atas supaya kad kelihatan timbul (web: inset 0 1px 0 putih 7%).
            .overlay {
                if skema == .dark {
                    BENTUK_KAD.strokeBorder(LinearGradient(stops: [.init(color: .white.opacity(0.07), location: 0), .init(color: .clear, location: 0.3)], startPoint: .top, endPoint: .bottom), lineWidth: 1)
                }
            }
            .contentShape(BENTUK_KAD)
            .bayangKad()
        if let onClick {
            Button(action: onClick) { asas }.buttonStyle(.plain)
        } else {
            asas
        }
    }
}

/// Cip ikon berwarna (size-10, bulat). `ikon` ialah nama SF Symbol.
struct CipIkon: View {
    let ikon: String
    let warna: Color
    let lembut: Color
    var saiz: CGFloat = 40
    var saizIkon: CGFloat = 20

    /// Warna palet ke-`i` (0 = w1 ... 5 = w6), seperti `palet(i)` di web.
    init(_ ikon: String, i: Int, saiz: CGFloat = 40) {
        self.init(ikon, warna: Palet.w[i], lembut: Palet.lembut[i], saiz: saiz)
    }

    init(_ ikon: String, warna: Color, lembut: Color, saiz: CGFloat = 40, saizIkon: CGFloat = 20) {
        self.ikon = ikon; self.warna = warna; self.lembut = lembut; self.saiz = saiz; self.saizIkon = saizIkon
    }

    var body: some View {
        Image(systemName: ikon)
            .font(.system(size: saizIkon * 0.85, weight: .semibold))
            .foregroundStyle(warna)
            .frame(width: saiz, height: saiz)
            .background(lembut, in: Circle())
            .accessibilityHidden(true)
    }
}

/// `KepalaKad` web: cip ikon dan tajuk paparan text-xl.
struct KepalaKad: View {
    let ikon: String
    let i: Int
    let tajuk: String

    var body: some View {
        HStack(spacing: 12) {
            CipIkon(ikon, i: i)
            Text(tajuk).paparan(20).accessibilityAddTraits(.isHeader)
        }
    }
}

/// Tajuk bahagian halaman utama: cip w2 dan tajuk paparan text-2xl.
struct TajukBahagian: View {
    let ikon: String
    let tajuk: String
    var i = 1

    var body: some View {
        HStack(spacing: 12) {
            CipIkon(ikon, i: i)
            Text(tajuk).paparan(24).accessibilityAddTraits(.isHeader)
        }
    }
}

/// `PageShell` web: tajuk paparan text-4xl dan lede text-lg.
struct TajukHalaman<Aksi: View>: View {
    @Environment(Tema.self) private var tema
    let tajuk: String
    var lede: String?
    @ViewBuilder var aksi: () -> Aksi

    var body: some View {
        HStack(alignment: .top, spacing: 16) {
            VStack(alignment: .leading, spacing: 12) {
                Text(tajuk).paparan(36).accessibilityAddTraits(.isHeader)
                if let lede {
                    Text(lede).font(Fon.jakarta(18)).lineSpacing(11).foregroundStyle(tema.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            aksi()
        }
        .padding(.bottom, 16)
    }
}

extension TajukHalaman where Aksi == EmptyView {
    init(tajuk: String, lede: String? = nil) {
        self.init(tajuk: tajuk, lede: lede) { EmptyView() }
    }
}

/**
 * Kawalan segmen berbentuk pil (pemilih hari, Bahasa, Mod): latar muted, pilihan aktif pada kad
 * (accent dalam mod gelap) dengan teks tebal. `penuh`: setiap pil sama lebar dengan pad mendatar 8
 * supaya "Bahasa Melayu" muat bersama ikon, dan label dibalut ke baris kedua, tidak dipotong.
 */
struct PilSegmen<Nilai: Hashable>: View {
    @Environment(Tema.self) private var tema
    @Environment(\.colorScheme) private var skema
    let pilihan: [(Nilai, String)]
    let terpilih: Nilai
    var penuh = false
    var padatMenegak: CGFloat = 8
    /// Mod gelap: label aktif dalam accent-foreground (pil Tetapan) atau foreground (pemilih hari).
    var teksAksenGelap = false
    var ikon: ((Nilai, Bool) -> AnyView)?
    /// Ikon di atas label (dua baris), bukan di sebelahnya.
    var menegak = false
    let onPilih: (Nilai) -> Void

    var body: some View {
        let gelap = skema == .dark
        HStack(spacing: 0) {
            ForEach(Array(pilihan.enumerated()), id: \.offset) { _, p in
                let (kod, label) = p
                let aktif = kod == terpilih
                let warna = !aktif ? tema.onSurfaceVariant
                    : (gelap && teksAksenGelap ? tema.onPrimaryContainer : tema.onSurface)
                Button { onPilih(kod) } label: {
                    LetakLabel(menegak: menegak) {
                        ikon?(kod, aktif)
                        Text(label)
                            .font(Fon.jakarta(14, aktif ? 600 : 400))
                            .lineLimit(2)
                            .multilineTextAlignment(.center)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .foregroundStyle(warna)
                    .padding(.horizontal, penuh ? 8 : 16)
                    .padding(.vertical, padatMenegak)
                    .frame(maxWidth: penuh ? .infinity : nil, maxHeight: .infinity)
                    .background {
                        if aktif {
                            Capsule().fill(gelap ? tema.primaryContainer : tema.surfaceContainer)
                                .shadow(color: .black.opacity(0.08), radius: 1, y: 0.5)
                        }
                    }
                    .contentShape(Capsule())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(aktif ? .isSelected : [])
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .padding(4)
        .background(tema.surfaceVariant, in: Capsule())
    }
}

/// Ikon di sebelah label (HStack) atau di atasnya (VStack).
private struct LetakLabel<Isi: View>: View {
    let menegak: Bool
    @ViewBuilder let isi: Isi
    var body: some View {
        if menegak { VStack(spacing: 0) { isi } } else { HStack(spacing: 6) { isi } }
    }
}

/// Butang pil web: `utama` = latar primary dengan teks onPrimary; selain itu butang garis.
struct ButangPil: View {
    @Environment(Tema.self) private var tema
    @Environment(\.isEnabled) private var aktif
    let label: String
    var utama = true
    let aksi: () -> Void

    var body: some View {
        Button(action: aksi) {
            Text(label)
                .font(Fon.jakarta(14, 500))
                .foregroundStyle(utama ? tema.onPrimary : tema.onSurface)
                .padding(.horizontal, 20)
                .frame(minHeight: 44)
                .background(utama ? tema.primary : .clear, in: Capsule())
                // Butang kedua ialah butang garis (DESIGN.md §11).
                .overlay { if !utama { Capsule().strokeBorder(tema.outline, lineWidth: 1) } }
                .contentShape(Capsule())
                .opacity(aktif ? 1 : 0.6)
        }
        .buttonStyle(.plain)
    }
}

/// Susun atur aliran (FlowRow): item dibalut ke baris baharu, setiap baris dipusat menegak.
struct Alir: Layout {
    var jarak: CGFloat = 6
    var jarakBaris: CGFloat = 6
    /// Setiap baris dirapatkan ke kanan (tindakan di tepi hujung).
    var kanan = false

    private func baris(_ lebar: CGFloat, _ sv: Subviews) -> [(indeks: [Int], lebar: CGFloat, tinggi: CGFloat)] {
        var hasil: [(indeks: [Int], lebar: CGFloat, tinggi: CGFloat)] = []
        var semasa: [Int] = [], x: CGFloat = 0, tinggi: CGFloat = 0
        for (i, v) in sv.enumerated() {
            let s = v.sizeThatFits(.unspecified)
            let w = min(s.width, lebar)
            if !semasa.isEmpty && x + jarak + w > lebar {
                hasil.append((semasa, x, tinggi))
                semasa = []; x = 0; tinggi = 0
            }
            x += (semasa.isEmpty ? 0 : jarak) + w
            tinggi = max(tinggi, s.height)
            semasa.append(i)
        }
        if !semasa.isEmpty { hasil.append((semasa, x, tinggi)) }
        return hasil
    }

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let b = baris(proposal.width ?? .infinity, subviews)
        let h = b.map(\.tinggi).reduce(0, +) + jarakBaris * CGFloat(max(b.count - 1, 0))
        return CGSize(width: proposal.width ?? (b.map(\.lebar).max() ?? 0), height: h)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var y = bounds.minY
        for r in baris(bounds.width, subviews) {
            var x = kanan ? bounds.maxX - r.lebar : bounds.minX
            for i in r.indeks {
                let s = subviews[i].sizeThatFits(.unspecified)
                let w = min(s.width, bounds.width)
                subviews[i].place(at: CGPoint(x: x, y: y + (r.tinggi - s.height) / 2),
                                  proposal: ProposedViewSize(width: w, height: s.height))
                x += w + jarak
            }
            y += r.tinggi + jarakBaris
        }
    }
}

// MARK: - Kaca beku pop timbul

/// Permukaan kaca beku untuk pop timbul (utiliti `kaca-pop` web): Liquid Glass sistem pada iOS 26;
/// pada iOS 17 hingga 25, bahan kabur dengan garis rambut (hitam 6% cerah, putih 10% gelap) dan
/// bayang lembut. Bahan `regular` (bukan `ultraThin`) kerana pop timbul membawa teks.
private struct PermukaanKaca<Bentuk: InsettableShape>: ViewModifier {
    @Environment(\.colorScheme) private var skema
    let bentuk: Bentuk
    var bayang = true

    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content.glassEffect(.regular, in: bentuk)
        } else {
            content
                .background(.regularMaterial, in: bentuk)
                .overlay {
                    bentuk.strokeBorder(skema == .dark ? Color.white.opacity(0.1) : Color.black.opacity(0.06), lineWidth: 0.5)
                }
                .shadow(color: .black.opacity(bayang ? (skema == .dark ? 0.45 : 0.14) : 0), radius: 14, y: 8)
        }
    }
}

extension View {
    /// Kaca beku untuk sepanduk, toast dan kad timbul.
    func permukaanKaca<S: InsettableShape>(_ bentuk: S, bayang: Bool = true) -> some View {
        modifier(PermukaanKaca(bentuk: bentuk, bayang: bayang))
    }

    /// Latar helaian: pada iOS 26 kaca sistem dibiarkan (tiada presentationBackground), dengan
    /// lapisan nipis warna latar supaya teks kekal jelas di atas kandungan yang sibuk; pada iOS 17
    /// hingga 25, bahan kabur dengan bucu besar seperti helaian iOS 26.
    @ViewBuilder func latarHelaianKaca() -> some View {
        if #available(iOS 26.0, *) {
            self.background { Color(uiColor: .systemBackground).opacity(0.45).ignoresSafeArea() }
        } else {
            self.presentationBackground(.regularMaterial).presentationCornerRadius(32)
        }
    }
}

// MARK: - Toast

/// Satu toast (toast sonner web). `id` baharu setiap kali, jadi teks yang sama boleh dipapar semula.
struct Tost: Equatable {
    let id = UUID()
    let teks: String
    /// Butang tindakan pilihan (cth. Buat asal); menekannya menutup toast.
    let tindakan: (label: String, jalan: () -> Void)?
    init(_ teks: String, tindakan: (label: String, jalan: () -> Void)? = nil) {
        self.teks = teks; self.tindakan = tindakan
    }
    static func == (a: Tost, b: Tost) -> Bool { a.id == b.id }
}

/// Toast kaca di bawah kandungan, hilang sendiri selepas `saat` dan dibaca oleh VoiceOver.
private struct PengubahTost: ViewModifier {
    @Environment(Tema.self) private var tema
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    @Binding var tost: Tost?
    let saat: Double

    func body(content: Content) -> some View {
        content
            .overlay(alignment: .bottom) {
                if let tost {
                    HStack(spacing: 12) {
                        Text(tost.teks)
                            .font(Fon.jakarta(14, 500))
                            .foregroundStyle(tema.onSurface)
                            .multilineTextAlignment(.center)
                        if let t = tost.tindakan {
                            Button { t.jalan(); self.tost = nil } label: {
                                Text(t.label).font(Fon.jakarta(14, 600)).foregroundStyle(tema.primary)
                                    .frame(minHeight: 44).contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                        }
                    }
                        .padding(.horizontal, 20).padding(.vertical, tost.tindakan == nil ? 12 : 0)
                        .permukaanKaca(RoundedRectangle(cornerRadius: 24, style: .continuous))
                        .padding(.horizontal, 16)
                        .padding(.bottom, 16)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                        .onTapGesture { self.tost = nil }
                }
            }
            .animation(kurangGerak ? nil : .easeOut(duration: 0.2), value: tost)
            .task(id: tost?.id) {
                guard let t = tost else { return }
                UIAccessibility.post(notification: .announcement, argument: t.teks)
                try? await Task.sleep(for: .seconds(saat))
                if !Task.isCancelled, tost?.id == t.id { tost = nil }
            }
    }
}

extension View {
    func tost(_ tost: Binding<Tost?>, saat: Double = 3) -> some View {
        modifier(PengubahTost(tost: tost, saat: saat))
    }
}
