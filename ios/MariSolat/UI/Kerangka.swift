import GoogleSignIn
import SwiftUI
import Teras
import UIKit

/// Skema URL aplikasi; widget memakai `marisolat://hari-ini`.
let SKEMA_URL = "marisolat"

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
 * Kerangka aplikasi: basuhan latar, kepala dan `TabView` sistem (Liquid Glass pada iOS 26, kekal
 * saiz penuh semasa menatal supaya semua tab sentiasa boleh diketik; bar tab biasa pada iOS 17
 * hingga 25). Ruling J: tiada bar tab kaca buatan sendiri. Kepala terapung di atas kandungan dan
 * menjadi kaca cair semasa kandungan tab ditatal.
 */
struct Kerangka: View {
    @Environment(Tema.self) private var tema
    @Environment(\.colorScheme) private var skema
    @State private var tab: TabUtama = .hariIni
    @State private var fasa: Fasa = .siang
    /// Tab yang kandungannya sudah ditatal dari bahagian paling atas (kepala menjadi kaca).
    @State private var ditatal: Set<TabUtama> = []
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
            .onOpenURL { url in
                // Widget (marisolat://hari-ini) membuka Hari ini; selebihnya pautan log masuk Google.
                if url.scheme == SKEMA_URL { tab = .hariIni } else { GIDSignIn.sharedInstance.handle(url) }
            }
    }

    @ViewBuilder private var tabView: some View {
        let v = TabView(selection: $tab) {
            ForEach(TabUtama.allCases, id: \.self) { k in
                // Kepala dan latar dalam setiap tab: hos kandungan TabView legap, jadi basuhan
                // dilukis di belakang setiap halaman (kepala + kandungan) supaya ia bersambung.
                // Kepala ialah sisipan kawasan selamat, jadi kandungan menatal di bawahnya.
                PalangKepala(kaca: ditatal.contains(k)) { kepala(kaca: ditatal.contains(k)) } isi: {
                    kandungan(k)
                }
                .onPreferenceChange(KepalaDitatal.self) { v in
                    if v { ditatal.insert(k) } else { ditatal.remove(k) }
                }
                .background { latar }
                .tabItem { Label(T.teks(k.kunciLabel), systemImage: k.ikon) }
                .tag(k)
            }
        }
        if #available(iOS 26.0, *) {
            v.tabBarMinimizeBehavior(.never)
        } else {
            v
        }
    }

    private func kepala(kaca: Bool) -> some View {
        let t = tema.tetapan
        return Kepala(
            bahasa: t.bahasa,
            gelap: skema == .dark,
            kaca: kaca,
            onBahasa: { bekas.tetapan.ubah { $0.bahasa = $0.bahasa == "ms" ? "en" : "ms" } },
            onTema: { let g = skema == .dark; bekas.tetapan.ubah { $0.gelap = !g } },
            onAkaun: { tab = .tetapan },
            onLogo: { tab = .hariIni }
        )
    }

    @ViewBuilder private func kandungan(_ k: TabUtama) -> some View {
        switch k {
        case .hariIni: HariIniSkrin(onBukaJejak: { tab = .jejak }, onBukaTetapan: { tab = .tetapan })
        case .jejak: JejakSkrin()
        case .kiblat: KiblatSkrin()
        case .tetapan: TetapanSkrin()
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
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    let bahasa: String
    let gelap: Bool
    let kaca: Bool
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
        .background {
            // Kapsul kaca di belakang kandungan kepala: muncul bila ditatal, hilang di atas.
            if kaca {
                kapsul
                    .padding(.horizontal, 8)
                    .padding(.vertical, 6)
                    .transition(.opacity)
                    .accessibilityHidden(true)
            }
        }
        .animation(kurangGerak ? nil : .easeOut(duration: 0.22), value: kaca)
    }

    @ViewBuilder private var kapsul: some View {
        if #available(iOS 26.0, *) {
            Color.clear.glassEffect(.regular, in: .capsule)
        } else {
            Capsule()
                .fill(.ultraThinMaterial)
                .overlay(Capsule().strokeBorder(.white.opacity(gelap ? 0.12 : 0.5), lineWidth: 0.5))
                .shadow(color: .black.opacity(gelap ? 0.4 : 0.12), radius: 14, y: 6)
        }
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

/**
 * Kepala sebagai bar di atas kandungan tab: kandungan bermula di bawahnya dan menatal di
 * belakangnya. Pada iOS 26 `safeAreaBar` memberi kesan tepi tatal sistem; pada iOS 17 hingga 25
 * basuhan latar dipudar di belakang kepala (dan bar status) semasa ditatal.
 */
private struct PalangKepala<Kepala: View, Isi: View>: View {
    @Environment(Tema.self) private var tema
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    let kaca: Bool
    @ViewBuilder let kepala: () -> Kepala
    @ViewBuilder let isi: () -> Isi

    var body: some View {
        if #available(iOS 26.0, *) {
            isi().safeAreaBar(edge: .top, spacing: 0) { kepala() }
        } else {
            isi().safeAreaInset(edge: .top, spacing: 0) {
                kepala().background {
                    LinearGradient(
                        stops: [
                            .init(color: tema.background.opacity(0.92), location: 0),
                            .init(color: tema.background.opacity(0.5), location: 0.6),
                            .init(color: tema.background.opacity(0), location: 1),
                        ],
                        startPoint: .top, endPoint: .bottom
                    )
                    .ignoresSafeArea(edges: .top)
                    .opacity(kaca ? 1 : 0)
                    .animation(kurangGerak ? nil : .easeOut(duration: 0.22), value: kaca)
                    .accessibilityHidden(true)
                }
            }
        }
    }
}
