import SwiftUI
import Teras
import UIKit

/// Empat tab; ikon sepadan dengan bar bawah web (Clock3, Sprout, Compass) dan gear untuk Tetapan.
enum TabUtama: Int, CaseIterable {
    case hariIni, jejak, kiblat, tetapan

    var kunciLabel: String {
        switch self {
        case .hariIni: return "tab_hari_ini"
        case .jejak: return "tab_jejak"
        case .kiblat: return "tab_kiblat"
        case .tetapan: return "tab_tetapan"
        }
    }

    var ikon: String {
        switch self {
        case .hariIni: return "clock"
        case .jejak: return "leaf"
        case .kiblat: return "safari"
        case .tetapan: return "gearshape"
        }
    }
}

/**
 * Kerangka aplikasi: basuhan latar, kepala dan `TabView` sistem (Liquid Glass pada iOS 26, dan
 * mengecil apabila ditatal ke bawah; bar tab biasa pada iOS 17 hingga 25). Ruling J: tiada bar
 * kaca buatan sendiri.
 */
struct Kerangka: View {
    @Environment(Tema.self) private var tema
    @Environment(\.colorScheme) private var skema
    @State private var tab: TabUtama = .hariIni
    @State private var fasa: Fasa = .siang
    private let bekas = Bekas.kongsi

    var body: some View {
        let t = tema.tetapan
        tabView
            .foregroundStyle(tema.onBackground)
            .font(Fon.badan)
            .tint(tema.primary)
            .overlay(alignment: .top) {
                SepandukAzan(pemain: bekas.pemain, bahasa: t.bahasa)
                    .animation(.default, value: bekas.pemain.sedangMain)
            }
            .task(id: t.zon) { await jejakFasa(zon: t.zon) }
            .preferredColorScheme(t.gelap.map { $0 ? .dark : .light })
            .onChange(of: t.gelap, initial: true) { _, g in modTetingkap(g) }
    }

    @ViewBuilder private var tabView: some View {
        let v = TabView(selection: $tab) {
            ForEach(TabUtama.allCases, id: \.self) { k in
                // Kepala dan latar dalam setiap tab: hos kandungan TabView legap, jadi basuhan
                // dilukis di belakang setiap halaman (kepala + kandungan) supaya ia bersambung.
                VStack(spacing: 0) {
                    kepala
                    kandungan(k)
                }
                .background { latar }
                .tabItem { Label(T.teks(k.kunciLabel), systemImage: k.ikon) }
                .tag(k)
            }
        }
        if #available(iOS 26.0, *) {
            v.tabBarMinimizeBehavior(.onScrollDown)
        } else {
            v
        }
    }

    private var kepala: some View {
        let t = tema.tetapan
        return Kepala(
            bahasa: t.bahasa,
            gelap: skema == .dark,
            onBahasa: { bekas.tetapan.ubah { $0.bahasa = $0.bahasa == "ms" ? "en" : "ms" } },
            onTema: { let g = skema == .dark; bekas.tetapan.ubah { $0.gelap = !g } },
            onAkaun: { tab = .tetapan },
            onLogo: { tab = .hariIni }
        )
    }

    @ViewBuilder private func kandungan(_ k: TabUtama) -> some View {
        switch k {
        case .hariIni: SementaraHariIni()
        case .jejak: SementaraJejak()
        case .kiblat: SementaraTab(tab: .kiblat, ikon: "safari", i: 3)
        case .tetapan: SementaraTetapan()
        }
    }

    /// Latar dan basuhan radial-gradient(ellipse 130% 95% at 50% -10%, warna 0%, transparent 78%).
    private var latar: some View {
        let basuh = warnaBasuh(fasa, rona: tema.rona, gelap: skema == .dark)
        return Canvas { ctx, size in
            let ry = size.height * 0.95, rx = size.width * 1.3
            let pusat = CGPoint(x: size.width / 2, y: -0.1 * size.height)
            ctx.translateBy(x: pusat.x, y: pusat.y)
            ctx.scaleBy(x: rx / ry, y: 1)
            ctx.fill(Path(CGRect(x: -ry, y: -pusat.y, width: 2 * ry, height: size.height)),
                     with: .radialGradient(Gradient(stops: [.init(color: basuh, location: 0), .init(color: basuh.opacity(0), location: 0.78)]),
                                           center: .zero, startRadius: 0, endRadius: ry))
        }
        .background(tema.background)
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }

    /// Fasa hari untuk basuhan, daripada data di cakera; tiada data = siang. Disemak setiap minit.
    private func jejakFasa(zon: String?) async {
        while !Task.isCancelled {
            var f = Fasa.siang
            if let zon, let h = await bekas.waktu.hari(zon: zon, tarikh: tarikhMyt()) { f = fasaPada(h, kini: Date()) }
            if f != fasa { fasa = f }
            try? await Task.sleep(for: .seconds(60))
        }
    }

    /// `preferredColorScheme(nil)` tidak selalu kembali ke mod sistem; tetapkan tetingkap juga.
    private func modTetingkap(_ gelap: Bool?) {
        let gaya: UIUserInterfaceStyle = gelap.map { $0 ? .dark : .light } ?? .unspecified
        for w in UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene }).flatMap(\.windows) {
            w.overrideUserInterfaceStyle = gaya
        }
    }
}

/**
 * Kepala web (components/Header.tsx): logo dan "Mari:Solat", kemudian togol bahasa (label ialah
 * bahasa sasaran), togol tema dan butang akaun di sudut.
 */
private struct Kepala: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    let bahasa: String
    let gelap: Bool
    let onBahasa: () -> Void
    let onTema: () -> Void
    let onAkaun: () -> Void
    let onLogo: () -> Void

    var body: some View {
        HStack(spacing: 0) {
            Button(action: onLogo) {
                HStack(spacing: 10) {
                    Logo(saiz: 40)
                    // Tanda nama, bukan teks terjemahan (pembaca skrin membaca label logo).
                    (Text(verbatim: "Mari") + Text(verbatim: ":").foregroundStyle(tema.primary) + Text(verbatim: "Solat"))
                        .paparan(22)
                        .accessibilityHidden(true)
                }
            }
            .buttonStyle(.plain)
            Spacer(minLength: 8)
            Button(action: onBahasa) {
                Text(verbatim: bahasa == "ms" ? "EN" : "BM")
                    .font(Fon.jakarta(12, 600))
                    .tracking(0.5)
                    .foregroundStyle(tema.onSurface)
                    .frame(minWidth: 44, minHeight: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(T.teks("kepala_tukar_bahasa"))
            Button(action: onTema) {
                Image(systemName: gelap ? "sun.max" : "moon")
                    .font(.system(size: 19, weight: .regular))
                    .foregroundStyle(tema.onSurface)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(T.teks(gelap ? "kepala_ke_cerah" : "kepala_ke_gelap"))
            Button(action: onAkaun) { avatar.frame(width: 44, height: 44).contentShape(Rectangle()) }
                .buttonStyle(.plain)
                .accessibilityLabel(T.teks("kepala_akaun"))
        }
        .padding(.leading, 20)
        .padding(.trailing, 12)
        .padding(.vertical, 12)
    }

    @ViewBuilder private var avatar: some View {
        let u = akaun.pengguna
        let huruf = (u?.displayName ?? u?.email)?.trimmingCharacters(in: .whitespaces).first.map { String($0).uppercased() }
        if let huruf {
            Text(huruf)
                .font(Fon.jakarta(16, 600))
                .foregroundStyle(tema.onPrimary)
                .frame(width: 32, height: 32)
                .background(tema.primary, in: Circle())
        } else {
            Image(systemName: "person")
                .font(.system(size: 19))
                .foregroundStyle(tema.onSurface)
        }
    }
}

// MARK: - Tab sementara (diganti oleh Tugas 9 hingga 12)

/// SEMENTARA: tajuk tab sahaja sehingga skrin sebenar siap.
private struct SementaraTab: View {
    let tab: TabUtama
    let ikon: String
    let i: Int

    var body: some View {
        SkrolTab {
            Kad { KepalaKad(ikon: ikon, i: i, tajuk: T.teks(tab.kunciLabel)) }
        }
    }
}

/// SEMENTARA (Tugas 9): tajuk dan lapan waktu dengan warna WARNA_WAKTU.
private struct SementaraHariIni: View {
    @Environment(Tema.self) private var tema

    var body: some View {
        SkrolTab {
            Kad(jarak: 16) {
                KepalaKad(ikon: "clock", i: 0, tajuk: T.teks("tab_hari_ini"))
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                    ForEach(Waktu.allCases, id: \.self) { w in
                        HStack(spacing: 10) {
                            Circle().fill(warnaWaktu(w)).frame(width: 10, height: 10)
                            Text(T.teks("waktu_\(w.rawValue)")).font(Fon.jakarta(15, 600))
                            Spacer(minLength: 0)
                        }
                        .padding(12)
                        .background(warnaWaktuLembut(w), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                }
            }
            #if DEBUG
            ForEach(0..<12, id: \.self) { n in
                Kad { KepalaKad(ikon: "sparkles", i: n % 6, tajuk: T.teks(n % 2 == 0 ? "hari_ini" : "hari_esok")) }
            }
            #endif
        }
    }
}

/// SEMENTARA (Tugas 10): pemegang tempat Jejak Ibadah.
private struct SementaraJejak: View {
    var body: some View {
        SkrolTab {
            Kad { KepalaKad(ikon: "leaf", i: 2, tajuk: T.teks("tab_jejak")) }
            #if DEBUG
            JejakSementara()
            #endif
        }
    }
}

/// SEMENTARA (Tugas 12): bahasa, mod dan warna tema, serta butang uji azan (DEBUG).
private struct SementaraTetapan: View {
    @Environment(Tema.self) private var tema
    private let stor = Bekas.kongsi.tetapan

    var body: some View {
        let t = tema.tetapan
        SkrolTab {
            Kad(jarak: 12) {
                KepalaKad(ikon: "globe", i: 5, tajuk: T.teks("tetapan_bahasa"))
                PilSegmen(pilihan: [("ms", T.teks("bahasa_ms")), ("en", T.teks("bahasa_en"))],
                          terpilih: t.bahasa, penuh: true, teksAksenGelap: true) { b in stor.ubah { $0.bahasa = b } }
            }
            Kad(jarak: 12) {
                KepalaKad(ikon: "paintpalette", i: 0, tajuk: T.teks("tetapan_rupa"))
                PilSegmen(pilihan: [(0, T.teks("tetapan_sistem")), (1, T.teks("tetapan_cerah")), (2, T.teks("tetapan_gelap"))],
                          terpilih: t.gelap.map { $0 ? 2 : 1 } ?? 0, penuh: true, teksAksenGelap: true) { m in
                    stor.ubah { $0.gelap = m == 0 ? nil : m == 2 }
                }
                HStack(spacing: 10) {
                    ForEach(SUSUNAN_AKSEN, id: \.self) { a in
                        let warna = dinamik(oklch(0.50, 0.150, ronaAksen(a)), oklch(0.80, 0.140, ronaAksen(a)))
                        Button { stor.ubah { $0.aksen = a } } label: {
                            Circle().fill(warna).frame(width: 36, height: 36)
                                .overlay { if a == t.aksen { Image(systemName: "checkmark").font(.system(size: 14, weight: .bold)).foregroundStyle(tema.onPrimary) } }
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(T.teks("aksen_\(a)"))
                        .accessibilityAddTraits(a == t.aksen ? .isSelected : [])
                    }
                }
            }
            #if DEBUG
            UjiAzanSementara()
            #endif
        }
    }
}
