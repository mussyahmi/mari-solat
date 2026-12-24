import SwiftUI
import Teras
import UIKit

/// tasbih.json dimuat sekali daripada bundle (sumber: lib/tasbih.ts web).
enum MuatTasbih {
    static let kongsi: [PresetTasbih] = {
        guard let url = Bundle.main.url(forResource: "tasbih", withExtension: "json"),
              let data = try? Data(contentsOf: url) else { return [] }
        return (try? muatPreset(data)) ?? []
    }()
}

/// Hujung bahagian yang mesti kelihatan tanpa menatal (y dalam ruang kandungan), dilaporkan oleh penanda.
private struct HujungAtas: PreferenceKey {
    static let defaultValue: CGFloat? = nil
    static func reduce(value: inout CGFloat?, nextValue: () -> CGFloat?) { value = nextValue() ?? value }
}

extension View {
    /// Tandakan hujung bawah bahagian yang mesti muat dalam paparan (selebihnya boleh ditatal).
    func penandaHujungAtas() -> some View {
        background {
            GeometryReader { g in
                Color.clear.preference(key: HujungAtas.self, value: g.frame(in: .named("kandunganTasbih")).maxY)
            }
        }
    }
}

/// Rangka bersama Tasbih dan Nafas Istighfar: butang kembali, tajuk dan lede; leret dari tepi kiri
/// untuk kembali (seperti RangkaIlmu dan RangkaWaktu).
struct RangkaTasbih<Isi: View>: View {
    @Environment(Tema.self) private var tema
    let tajuk: String
    let lede: String
    let kembali: String
    let onTutup: () -> Void
    /// Ruang menegak yang berbaki (negatif jika kandungan melebihi paparan), dilaporkan supaya
    /// skrin boleh mengecilkan bahagian yang boleh dikecilkan.
    var lebihan: Binding<CGFloat>?
    @ViewBuilder var isi: () -> Isi
    @State private var paparan: CGFloat = 0
    @State private var kandungan: CGFloat = 0
    @State private var hujung: CGFloat?

    var body: some View {
        SkrolTab {
            VStack(alignment: .leading, spacing: 16) {
                Button(action: onTutup) {
                    HStack(spacing: 4) {
                        Image(systemName: "chevron.left").font(.system(size: 14, weight: .semibold))
                        Text(T.teks(kembali)).font(Fon.jakarta(14, 600))
                    }
                    .foregroundStyle(tema.primary)
                    .kawasanSentuh()
                }
                .buttonStyle(.plain)
                TajukHalaman(tajuk: tajuk, lede: lede)
                    .padding(.bottom, -16)
                isi()
            }
            .coordinateSpace(name: "kandunganTasbih")
            .onPreferenceChange(HujungAtas.self) { hujung = $0 }
            .background {
                GeometryReader { g in
                    Color.clear
                        .onAppear { kandungan = g.size.height }
                        .onChange(of: g.size.height) { _, h in kandungan = h }
                }
            }
        }
        .background {
            GeometryReader { g in
                Color.clear
                    .onAppear { paparan = g.size.height }
                    .onChange(of: g.size.height) { _, h in paparan = h }
            }
        }
        // 24 = jarak atas (8) dan bawah (16) SkrolTab.
        .onChange(of: paparan - (hujung ?? kandungan) - 24) { _, l in lebihan?.wrappedValue = l }
        .onChange(of: hujung ?? kandungan) { _, _ in lebihan?.wrappedValue = paparan - (hujung ?? kandungan) - 24 }
        .simultaneousGesture(
            DragGesture(minimumDistance: 20).onEnded { g in
                if g.startLocation.x < 32 && g.translation.width > 80 && abs(g.translation.height) < 60 { onTutup() }
            }
        )
    }
}

private let KUNCI_SIMPAN = "msolat_tasbih_v1"
private let DIGIT_ARAB_TASBIH = ["٠", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩"]

/// Angka dalam digit Arab-Indic ("12" menjadi "١٢").
func digitArabTasbih(_ n: Int) -> String {
    String(n).map { c in c.wholeNumberValue.map { DIGIT_ARAB_TASBIH[$0] } ?? String(c) }.joined()
}

/// Skala bila ditekan (whileTap 0.955 web).
private struct GayaTekan: ButtonStyle {
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed && !kurangGerak ? 0.955 : 1)
            .animation(kurangGerak ? nil : .spring(response: 0.25, dampingFraction: 0.7), value: configuration.isPressed)
    }
}

/// Skrin Tasbih (app/tasbih/page.tsx web): pemilih zikir, gelang ketik, tolak dan kosongkan,
/// jubin sasaran dan kiraan tersimpan. Keadaan disimpan pada peranti (UserDefaults).
struct TasbihSkrin: View {
    @Environment(Tema.self) private var tema
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    let onTutup: () -> Void
    var kembali = "tab_lagi"

    private let presets = MuatTasbih.kongsi
    @State private var keadaan = KeadaanTasbih.pulih(UserDefaults.standard.data(forKey: KUNCI_SIMPAN), presets: MuatTasbih.kongsi)
    @State private var resetSedia = false
    @State private var denyut = 0
    /// Lebar tetingkap (kandungan + jarak tepi), diukur supaya gelang mengikut tetingkap, bukan skrin.
    @State private var lebarTetingkap: CGFloat = 390
    /// Garis pusat gelang: mengecil (sehingga 200) supaya Tolak dan Kosongkan muat tanpa menatal.
    @State private var garis: CGFloat = 320
    @State private var lebihan: CGFloat = 0
    @State private var lengkapKey = 0
    @State private var tost: Tost?

    var body: some View {
        RangkaTasbih(tajuk: T.teks("tasbih_tajuk"), lede: T.teks("tasbih_lede"), kembali: kembali, onTutup: onTutup, lebihan: $lebihan) {
            if let aktif = presets.first(where: { $0.id == keadaan.aktif }) ?? presets.first {
                isi(aktif)
            }
        }
        .tost($tost, saat: 2.5)
        .onChange(of: lebihan) { _, l in
            let maks = min(lebarTetingkap * 0.74, 320)
            let baru = min(max(min(garis, maks) + l, 200), maks)
            if abs(baru - garis) > 0.5 { garis = baru }
        }
        .onChange(of: keadaan) { _, k in
            if let d = try? k.kod() { UserDefaults.standard.set(d, forKey: KUNCI_SIMPAN) }
        }
        // Kosongkan perlu ketikan kedua dalam 2.5 saat.
        .task(id: resetSedia) {
            guard resetSedia else { return }
            try? await Task.sleep(for: .seconds(2.5))
            if !Task.isCancelled { resetSedia = false }
        }
    }

    private func namaPreset(_ p: PresetTasbih) -> String { p.id == "bebas" ? T.teks("tasbih_bebas") : p.name }
    /// Semua zikir memakai warna bahagian Tasbih (WARNA_SEKSYEN), bukan warna mengikut kedudukan.
    private func indeks(_ p: PresetTasbih) -> Int { indeksSeksyen("/tasbih") }

    @ViewBuilder private func isi(_ p: PresetTasbih) -> some View {
        let kiraan = keadaan.kiraan[p.id, default: 0]
        let pusingan = keadaan.pusingan[p.id, default: 0]
        let i = indeks(p)
        pemilih(p)
        VStack(spacing: 0) {
            if let arab = p.arabic {
                Text(arab).font(Fon.arab(30)).lineSpacing(12)
                    .environment(\.layoutDirection, .rightToLeft)
                    .multilineTextAlignment(.center)
                    .foregroundStyle(tema.onSurface)
                    .frame(maxWidth: 300)
            } else {
                Text(T.teks("tasbih_kiraan_bebas")).paparan(24)
            }
            gelang(p, kiraan: kiraan, i: i).padding(.top, 24)
            kawalan(kiraan: kiraan).padding(.top, 32)
                .penandaHujungAtas()
        }
        .frame(maxWidth: .infinity)
        .padding(.top, 16)
        .background {
            GeometryReader { g in
                Color.clear
                    .onAppear { lebarTetingkap = g.size.width + 32 }
                    .onChange(of: g.size.width) { _, w in lebarTetingkap = w + 32 }
            }
        }
        jubin(p, kiraan: kiraan, pusingan: pusingan, i: i)
            .padding(.top, 32)
        tersimpan(aktif: p)
    }

    // MARK: Pemilih zikir

    private func pemilih(_ aktif: PresetTasbih) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(presets, id: \.id) { p in
                    let w = indeks(p) % 6
                    let dipilih = p.id == aktif.id
                    Button { keadaan.aktif = p.id } label: {
                        HStack(spacing: 8) {
                            Circle().fill(Palet.w[w]).frame(width: 8, height: 8)
                            Text(namaPreset(p)).font(Fon.jakarta(14, dipilih ? 600 : 400)).lineLimit(1)
                        }
                        .foregroundStyle(dipilih ? Palet.w[w] : tema.onSurfaceVariant)
                        .padding(.horizontal, 16)
                        .frame(minHeight: 44)
                        .background(dipilih ? Palet.lembut[w] : tema.surfaceContainer, in: Capsule())
                        .shadow(color: dipilih ? .clear : tema.warnaBayang.opacity(0.08), radius: 1, y: 1)
                        .contentShape(Capsule())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(dipilih ? .isSelected : [])
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 4)
        }
        // Keluar dari jarak tepi skrin supaya baris tatal sehingga ke tepi (-mx-5 web).
        .padding(.horizontal, -16)
        .padding(.top, 16)
    }

    // MARK: Gelang

    private func gelang(_ p: PresetTasbih, kiraan: Int, i: Int) -> some View {
        let lebar = lebarTetingkap
        let dMaks = min(lebar * 0.74, 320)
        let d = max(min(garis, dMaks), min(200, dMaks))
        let skalaAngka = d / dMaks
        let w = Palet.w[i % 6]
        let ada = p.target > 0
        let kemajuan = ada ? min(Double(kiraan) / Double(p.target), 1) : 0
        let asasAngka = kiraan >= 1000 ? min(max(48, lebar * 0.12), 80)
            : kiraan >= 100 ? min(max(56, lebar * 0.15), 96) : min(max(64, lebar * 0.18), 112)
        let saizAngka = asasAngka * skalaAngka
        return Button(action: tambah) {
            ZStack {
                // Cahaya sebentar bila satu pusingan lengkap.
                Circle().fill(RadialGradient(colors: [w.opacity(0.35), .clear], center: .center, startRadius: 0, endRadius: d * 0.5))
                    .keyframeAnimator(initialValue: Cahaya(), trigger: lengkapKey) { v, c in
                        v.scaleEffect(c.skala).opacity(c.legap)
                    } keyframes: { _ in
                        KeyframeTrack(\.skala) { LinearKeyframe(0.85, duration: 0.001); LinearKeyframe(1.35, duration: 0.7) }
                        KeyframeTrack(\.legap) { LinearKeyframe(0, duration: 0.001); LinearKeyframe(1, duration: 0.28); LinearKeyframe(0, duration: 0.42) }
                    }
                // Cakera putih di bawah gelang.
                Circle().fill(tema.surfaceContainer).frame(width: d * 0.92, height: d * 0.92).bayangKad()
                Circle().fill(RadialGradient(colors: [w.opacity(0.1), .clear], center: UnitPoint(x: 0.5, y: 0.4),
                                             startRadius: 0, endRadius: d * 0.52))
                    .frame(width: d * 0.867, height: d * 0.867)
                Circle().stroke(w.opacity(0.18), lineWidth: d * 8 / 300).frame(width: d * 0.92, height: d * 0.92)
                if ada {
                    Circle().trim(from: 0, to: kemajuan)
                        .stroke(w, style: StrokeStyle(lineWidth: d * 8 / 300, lineCap: .round))
                        .rotationEffect(.degrees(-90))
                        .frame(width: d * 0.92, height: d * 0.92)
                        .animation(kurangGerak ? nil : .easeInOut(duration: 0.25), value: kemajuan)
                }
                VStack(spacing: 8) {
                    Text(verbatim: "\(kiraan)").angkaPaparan(saizAngka)
                        .foregroundStyle(tema.onSurface)
                        // Denyut kecil hanya pada +1 (digitIn web), bukan tolak, kosongkan atau tukar zikir.
                        .keyframeAnimator(initialValue: 1.0, trigger: kurangGerak ? 0 : denyut) { v, s in
                            v.scaleEffect(s)
                        } keyframes: { _ in
                            LinearKeyframe(0.88, duration: 0.001)
                            SpringKeyframe(1.0, duration: 0.25, spring: .bouncy(duration: 0.25, extraBounce: 0.2))
                        }
                    // Sifar dalam angka Arab ialah satu titik, jadi ia bermula pada 1.
                    if kiraan > 0 {
                        Text(digitArabTasbih(kiraan)).font(Fon.arab(24)).foregroundStyle(w)
                            .environment(\.layoutDirection, .rightToLeft)
                    }
                }
            }
            .frame(width: d, height: d)
            .contentShape(Circle())
        }
        .buttonStyle(GayaTekan())
        .accessibilityLabel(T.teks("tasbih_tambah"))
        .accessibilityValue(Text(verbatim: "\(kiraan)"))
    }

    private struct Cahaya { var skala = 0.85; var legap = 0.0 }

    // MARK: Tolak dan kosongkan

    private func kawalan(kiraan: Int) -> some View {
        HStack(spacing: 12) {
            Button { keadaan.tolak() } label: {
                HStack(spacing: 8) {
                    Image(systemName: "minus").font(.system(size: 14, weight: .semibold))
                    Text(T.teks("tasbih_tolak")).font(Fon.jakarta(14))
                }
                .foregroundStyle(tema.onSurface)
                .padding(.horizontal, 20).frame(minHeight: 44)
                .background(tema.surfaceContainer, in: Capsule())
                .shadow(color: tema.warnaBayang.opacity(0.08), radius: 1, y: 1)
                .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            .disabled(kiraan == 0)
            .opacity(kiraan == 0 ? 0.3 : 1)
            .accessibilityLabel(T.teks("tasbih_tolak_satu"))

            Button(action: kosongkan) {
                HStack(spacing: 8) {
                    Image(systemName: resetSedia ? "checkmark" : "arrow.counterclockwise")
                        .font(.system(size: 14, weight: .semibold))
                    Text(T.teks(resetSedia ? "tasbih_pasti" : "tasbih_kosongkan"))
                        .font(Fon.jakarta(14, resetSedia ? 600 : 400))
                }
                .foregroundStyle(resetSedia ? WarnaAmaran.teks : tema.onSurface)
                .padding(.horizontal, 20).frame(minHeight: 44)
                .background(resetSedia ? WarnaAmaran.lembut : tema.surfaceContainer, in: Capsule())
                .shadow(color: resetSedia ? .clear : tema.warnaBayang.opacity(0.08), radius: 1, y: 1)
                .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(T.teks(resetSedia ? "tasbih_sahkan" : "tasbih_kosongkan_kiraan"))
        }
    }

    // MARK: Jubin dan tersimpan

    private func jubin(_ p: PresetTasbih, kiraan: Int, pusingan: Int, i: Int) -> some View {
        let ada = p.target > 0
        let data: [(String, String)] = [
            (T.teks("tasbih_sasaran"), ada ? "\(p.target)" : "-"),
            (T.teks("tasbih_baki"), ada ? "\(p.target - kiraan)" : "-"),
            (T.teks("tasbih_pusingan"), "\(pusingan)"),
        ]
        return HStack(spacing: 10) {
            ForEach(Array(data.enumerated()), id: \.offset) { _, d in
                let k = i % 6
                VStack(alignment: .leading, spacing: 8) {
                    Text(verbatim: d.1).angkaPaparan(30).foregroundStyle(Palet.w[k]).lineLimit(1).minimumScaleFactor(0.6)
                    Text(d.0).font(Fon.jakarta(12)).foregroundStyle(Palet.w[k]).lineLimit(1)
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Palet.lembut[k], in: RoundedRectangle(cornerRadius: 24, style: .continuous))
                .accessibilityElement(children: .combine)
            }
        }
        .frame(maxWidth: 448)
        .frame(maxWidth: .infinity)
    }

    @ViewBuilder private func tersimpan(aktif: PresetTasbih) -> some View {
        let senarai = presets.filter { keadaan.kiraan[$0.id, default: 0] > 0 || keadaan.pusingan[$0.id, default: 0] > 0 }
        if !senarai.isEmpty {
            VStack(alignment: .leading, spacing: 20) {
                Text(T.teks("tasbih_tersimpan")).paparan(24).accessibilityAddTraits(.isHeader)
                Kad(padding: 0) {
                    ForEach(Array(senarai.enumerated()), id: \.element.id) { n, p in
                        if n > 0 { Rectangle().fill(tema.warnaPembahagi).frame(height: 1).padding(.horizontal, 16) }
                        let w = Palet.w[indeks(p) % 6]
                        let dipilih = p.id == aktif.id
                        let pus = keadaan.pusingan[p.id, default: 0]
                        Button { keadaan.aktif = p.id } label: {
                            HStack(spacing: 16) {
                                HStack(spacing: 12) {
                                    Circle().fill(w).frame(width: 10, height: 10)
                                    Text(namaPreset(p)).font(Fon.jakarta(16, dipilih ? 600 : 400))
                                        .foregroundStyle(dipilih ? w : tema.onSurface)
                                }
                                Spacer(minLength: 0)
                                HStack(spacing: 0) {
                                    Text(verbatim: "\(keadaan.kiraan[p.id, default: 0])").angkaPaparan(20).foregroundStyle(tema.onSurface)
                                    if p.target > 0 {
                                        Text(verbatim: " / \(p.target)").font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                                    }
                                    if pus > 0 {
                                        Text(T.teks("tasbih_bil_pusingan", pus))
                                            .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant).padding(.leading, 12)
                                    }
                                }
                                .fixedSize()
                            }
                            .padding(.horizontal, 16).padding(.vertical, 14)
                            .frame(minHeight: 44)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .frame(maxWidth: 448)
            .frame(maxWidth: .infinity)
            .padding(.top, 40)
        }
    }

    // MARK: Tindakan

    private func tambah() {
        let lengkap = keadaan.tambah(presets: presets)
        if lengkap {
            UINotificationFeedbackGenerator().notificationOccurred(.success)
            lengkapKey += 1
            let nama = presets.first { $0.id == keadaan.aktif }?.name ?? ""
            let n = keadaan.pusingan[keadaan.aktif, default: 0]
            tost = Tost(T.teks("tasbih_lengkap") + "\n" + T.teks("tasbih_lengkap_huraian", nama, n))
        } else {
            UIImpactFeedbackGenerator(style: .light).impactOccurred()
            denyut += 1
        }
    }

    private func kosongkan() {
        if !resetSedia { resetSedia = true; return }
        keadaan.kosongkan()
        resetSedia = false
        tost = Tost(T.teks("tasbih_dikosongkan"))
    }
}
