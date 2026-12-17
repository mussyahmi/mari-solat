import GoogleSignIn
import SwiftUI
import Teras
import UIKit

/// Skema URL aplikasi; widget memakai `marisolat://hari-ini`.
let SKEMA_URL = "marisolat"

/// Lima tab, seperti bar bawah web (components/BarBawah.tsx): jam, daun, kalendar bertanda untuk
/// Qada, kompas, dan grid empat petak untuk Lagi (ikon Lagi web dilukis meniru grid SF Symbols).
enum TabUtama: Int, CaseIterable {
    case hariIni, jejak, qada, kiblat, lagi

    var kunciLabel: String {
        switch self {
        case .hariIni: return "tab_hari_ini"
        case .jejak: return "tab_jejak"
        case .qada: return "tab_qada"
        case .kiblat: return "tab_kiblat"
        case .lagi: return "tab_lagi"
        }
    }

    var ikon: String {
        switch self {
        case .hariIni: return "clock"
        case .jejak: return "leaf"
        case .qada: return "calendar.badge.checkmark"
        case .kiblat: return "safari"
        case .lagi: return "square.grid.2x2"
        }
    }
}

/**
 * Kerangka aplikasi: basuhan latar, kepala dan `TabView` sistem (Liquid Glass pada iOS 26, kekal
 * saiz penuh semasa menatal supaya semua tab sentiasa boleh diketik; bar tab biasa pada iOS 17
 * hingga 25). Ruling J: tiada bar tab kaca buatan sendiri. Kepala ialah bar selebar skrin di atas
 * kandungan (seperti KiraPoket): halaman biasa di atas sekali, kaca semasa kandungan tab ditatal.
 */
struct Kerangka: View {
    @Environment(Tema.self) private var tema
    @Environment(\.colorScheme) private var skema
    @State private var tab: TabUtama = .hariIni
    /// Bertambah setiap kali Hari ini diketik semula (tab atau logo): tutup Peringatan, tatal ke atas.
    @State private var hariIniSemula = 0
    /// Bertambah setiap kali tab Qada diketik semula: tatal ke atas.
    @State private var qadaSemula = 0
    /// Bertambah setiap kali tab Lagi diketik semula: tutup halaman dalam (Tetapan, Peringatan), tatal ke atas.
    @State private var lagiSemula = 0
    /// Halaman asli yang terbuka di dalam tab Lagi; nil = senarai.
    @State private var halamanLagi: HalamanLagi?
    /// Pengesahan zon (dari Tetapan) dipaparkan di Hari ini, seperti toast web selepas ke "/".
    @State private var tostHariIni: Tost?
    @State private var fasa: Fasa = .siang
    /// Tab yang kandungannya sudah ditatal dari bahagian paling atas (kepala menjadi kaca).
    @State private var ditatal: Set<TabUtama> = []
    /// Jarak tatal setiap tab, untuk basuhan yang menatal bersama kandungan.
    @State private var tatalTab = Dictionary(uniqueKeysWithValues: TabUtama.allCases.map { ($0, TatalBasuh()) })
    @Environment(Akaun.self) private var akaun
    @State private var profil: ProfilAkaun
    /// Stor Qada dengan ProfilAkaun yang sama, supaya baki dalam lembaran akaun dikemas kini selepas simpan.
    @State private var qada: StorQada
    /// Rekod uzur akaun semasa, dikongsi Jejak Ibadah dan Hari ini; dikosongkan bila log keluar.
    @State private var uzur = StorUzur()
    @State private var lembaranAkaun = false
    @State private var pemilihSamaran = false
    /// Tutup lembaran akaun dahulu, buka pemilih selepas ia selesai ditutup.
    @State private var terusKePemilih = false
    private let bekas = Bekas.kongsi

    init() {
        let p = ProfilAkaun()
        _profil = State(initialValue: p)
        _qada = State(initialValue: StorQada(profil: p))
    }

    var body: some View {
        let t = tema.tetapan
        tabView
            // Ketik semula tab Hari ini: tutup Peringatan dan tatal ke atas (KetikSemulaTab).
            .background {
                KetikSemulaTab(dipilih: tab.rawValue, bilangan: TabUtama.allCases.count) { i in
                    if i == TabUtama.hariIni.rawValue { hariIniSemula += 1 }
                    if i == TabUtama.qada.rawValue { qadaSemula += 1 }
                    if i == TabUtama.lagi.rawValue { lagiSemula += 1 }
                }
            }
            .foregroundStyle(tema.onBackground)
            .font(Fon.badan)
            .tint(tema.primary)
            .overlay(alignment: .top) {
                SepandukAzan(pemain: bekas.pemain, bahasa: t.bahasa)
                    .animation(.default, value: bekas.pemain.sedangMain)
            }
            .environment(profil)
            .environment(qada)
            .environment(uzur)
            .onChange(of: akaun.pengguna?.uid, initial: true) { _, uid in
                profil.penggunaBerubah(uid)
                uzur.penggunaBerubah(uid)
                // Log keluar: buang keadaan Qada akaun lama di mana-mana tab pun pengguna berada.
                // (uid baharu dimuat oleh tab Qada; StorQada.muat mengosongkan uid lain dahulu.)
                if uid == nil { qada.kosongkan() }
            }
            .sheet(isPresented: $lembaranAkaun, onDismiss: {
                if terusKePemilih { terusKePemilih = false; pemilihSamaran = true }
            }) {
                LembaranAkaun(
                    onSamaran: { profil.bukaSamaran(); terusKePemilih = true; lembaranAkaun = false },
                    onQada: { lembaranAkaun = false; tab = .qada },
                    onKeluar: { lembaranAkaun = false; akaun.keluar() }
                )
                .environment(tema).environment(akaun).environment(profil)
            }
            .sheet(isPresented: $pemilihSamaran) {
                LembaranSamaran(tutup: { pemilihSamaran = false })
                    .environment(tema).environment(akaun).environment(profil)
            }
            .task(id: t.zon) { await jejakFasa(zon: t.zon) }
            #if DEBUG
            // Tangkapan skrin simulator: `simctl launch ... -tabAwal 4` membuka tab itu terus.
            .onAppear {
                let i = UserDefaults.standard.integer(forKey: "tabAwal")
                if i > 0, let k = TabUtama(rawValue: i) { tab = k }
            }
            #endif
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
                PalangKepala(kaca: ditatal.contains(k)) { kepala } isi: {
                    kandungan(k)
                }
                .onPreferenceChange(KepalaDitatal.self) { v in
                    if v { ditatal.insert(k) } else { ditatal.remove(k) }
                }
                .environment(tatalTab[k])
                .background {
                    LatarBasuh(
                        basuh: warnaBasuh(fasa, rona: tema.rona, gelap: skema == .dark),
                        latar: tema.background, tatal: tatalTab[k]
                    )
                }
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

    private var kepala: some View {
        let t = tema.tetapan
        return Kepala(
            bahasa: t.bahasa,
            gelap: skema == .dark,
            onBahasa: { bekas.tetapan.ubah { $0.bahasa = $0.bahasa == "ms" ? "en" : "ms" } },
            onTema: { let g = skema == .dark; bekas.tetapan.ubah { $0.gelap = !g } },
            onAkaun: ketikAkaun,
            onLogo: { if tab == .hariIni { hariIniSemula += 1 }; tab = .hariIni }
        )
    }

    /// Ikon profil: log keluar = terus log masuk Google; log masuk = lembaran akaun.
    private func ketikAkaun() {
        if akaun.pengguna == nil {
            Task {
                do { try await akaun.masukGoogle() }
                catch let e as GIDSignInError where e.code == .canceled { }
                catch { print("Kerangka: log masuk gagal: \(error)") }
            }
        } else {
            profil.muatBaki()
            lembaranAkaun = true
        }
    }

    @ViewBuilder private func kandungan(_ k: TabUtama) -> some View {
        switch k {
        case .hariIni:
            HariIniSkrin(semula: hariIniSemula, onBukaJejak: { tab = .jejak },
                         onBukaTetapan: { halamanLagi = .tetapan; tab = .lagi })
                .tost($tostHariIni)
        case .jejak: JejakSkrin(onBukaQada: { tab = .qada })
        case .qada: QadaSkrin(keAtas: qadaSemula, onSamaran: { pemilihSamaran = true })
        case .kiblat: KiblatSkrin()
        case .lagi:
            LagiSkrin(halaman: $halamanLagi, semula: lagiSemula, onSamaran: { pemilihSamaran = true },
                      onZon: { teks in
                          // Seperti web (router.push('/') dan toast): ke Hari ini dari atas, senarai Lagi menanti.
                          halamanLagi = nil
                          hariIniSemula += 1
                          tab = .hariIni
                          tostHariIni = Tost(teks)
                      })
        }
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
                        .paparan(24)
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

/**
 * Kepala sebagai bar selebar skrin di atas kandungan tab (seperti kepala KiraPoket): kandungan
 * bermula di bawahnya dan menatal di belakangnya. Di bahagian paling atas ia hanyalah halaman
 * (basuhan kelihatan, tiada garis); sebaik sahaja kandungan ditatal di bawahnya ia menjadi kaca
 * (bahan nipis sistem, termasuk kawasan bar status) dengan garis halus di bawah. Pudar 300ms,
 * serta-merta dengan Kurangkan Gerakan. Sisipan biasa, bukan `safeAreaBar`, supaya kesan tepi
 * tatal sistem iOS 26 tidak ditindih di atas kaca ini.
 */
private struct PalangKepala<Kepala: View, Isi: View>: View {
    @Environment(Tema.self) private var tema
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    @Environment(\.displayScale) private var skala
    let kaca: Bool
    @ViewBuilder let kepala: () -> Kepala
    @ViewBuilder let isi: () -> Isi

    var body: some View {
        isi().safeAreaInset(edge: .top, spacing: 0) {
            kepala().background {
                Rectangle()
                    .fill(.ultraThinMaterial)
                    .overlay(alignment: .bottom) {
                        Rectangle()
                            .fill(tema.outlineVariant.opacity(0.6))
                            .frame(height: 1 / skala)
                    }
                    .ignoresSafeArea(edges: .top)
                    .opacity(kaca ? 1 : 0)
                    .animation(kurangGerak ? nil : .easeInOut(duration: 0.3), value: kaca)
                    .accessibilityHidden(true)
            }
        }
    }
}

/// Latar dan basuhan radial-gradient(ellipse 130% 95% at 50% -10%, warna 0%, transparent 78%) di
/// bahagian atas halaman. Basuhan menatal pergi bersama kandungan (web: dalam kawasan tatal), jadi
/// kad tidak kelihatan berubah warna bila melintasinya. Hanya pandangan ini membaca jarak tatal.
private struct LatarBasuh: View {
    let basuh: Color
    let latar: Color
    let tatal: TatalBasuh?

    var body: some View {
        let atas = -(tatal?.y ?? 0)
        return Canvas { ctx, size in
            guard atas > -size.height else { return }
            let ry = size.height * 0.95, rx = size.width * 1.3
            let pusat = CGPoint(x: size.width / 2, y: atas - 0.1 * size.height)
            ctx.translateBy(x: pusat.x, y: pusat.y)
            ctx.scaleBy(x: rx / ry, y: 1)
            ctx.fill(Path(CGRect(x: -ry, y: atas - pusat.y, width: 2 * ry, height: size.height)),
                     with: .radialGradient(Gradient(stops: [.init(color: basuh, location: 0), .init(color: basuh.opacity(0), location: 0.78)]),
                                           center: .zero, startRadius: 0, endRadius: ry))
        }
        .background(latar)
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }
}
