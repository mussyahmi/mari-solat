import SwiftUI
import Teras
import UIKit

let LAFAZ_ISTIGHFAR = "أَسْتَغْفِرُ ٱللَّٰهَ"

/// Bola nafas: halo lembut dan bola gradien w2 (radial-gradient web), pada `skala`.
struct BolaNafas: View {
    let garis: CGFloat
    let skala: Double
    var halo: Double = 0.6

    var body: some View {
        let w = Palet.w[1]
        ZStack {
            Circle().fill(Palet.lembut[1]).opacity(halo)
                .scaleEffect(min(skala + 0.12, 1))
            Circle().fill(w)
                .overlay {
                    Circle().fill(RadialGradient(colors: [.white.opacity(0.3), .clear],
                                                 center: UnitPoint(x: 0.35, y: 0.3),
                                                 startRadius: 0, endRadius: garis * 0.55))
                }
                .shadow(color: w.opacity(0.55), radius: garis * 0.1)
                .scaleEffect(skala)
        }
        .frame(width: garis, height: garis)
        .accessibilityHidden(true)
    }
}

private enum KeadaanNafas { case sedia, jalan, jeda, siap }

/// Skrin Nafas Istighfar (app/istighfar/page.tsx web). Masa diukur daripada jam sebenar (asas
/// sebelum jeda ditambah masa sejak sambung), bukan dikira setiap bingkai.
struct IstighfarSkrin: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void
    var kembali = "tab_lagi"
    @State private var tempoh: Double
    @State private var keadaan = KeadaanNafas.sedia
    @State private var berlalu = 0.0
    @State private var asas = 0.0
    /// Garis pusat bulatan: 288 jika ruang cukup, mengecil ke 200 supaya seluruh skrin muat.
    @State private var garis: CGFloat = 288
    @State private var lebihan: CGFloat = 0
    @State private var mulaPada = ContinuousClock.now

    /// `tempoh` ialah panjang awal dalam saat (30 atau 60).
    init(onTutup: @escaping () -> Void, kembali: String = "tab_lagi", tempoh: Double = 60) {
        self.onTutup = onTutup
        self.kembali = kembali
        _tempoh = State(initialValue: tempoh == 30 ? 30 : 60)
    }

    var body: some View {
        RangkaTasbih(tajuk: T.teks("istighfar_tajuk"), lede: T.teks("istighfar_lede"), kembali: kembali, onTutup: onTutup, lebihan: $lebihan) {
            isi
        }
        .onChange(of: lebihan) { _, l in
            let baru = min(max(garis + l, 200), 288)
            if abs(baru - garis) > 0.5 { garis = baru }
        }
        // Sentiasa baca jam sebenar semasa berjalan; berhenti sendiri bila keluar daripada "jalan".
        .task(id: keadaan) {
            guard keadaan == .jalan else { return }
            // Dasar dan mula ditangkap sekali: satu denyutan lapuk selepas Jeda atau Henti tidak
            // boleh mengira masa dua kali.
            let dasar = asas, mula = mulaPada
            while !Task.isCancelled {
                guard keadaan == .jalan else { return }
                let e = dasar + saat(mula.duration(to: .now))
                if e >= tempoh {
                    berlalu = tempoh
                    keadaan = .siap
                    return
                }
                berlalu = e
                try? await Task.sleep(for: .milliseconds(16))
                guard keadaan == .jalan else { return }
            }
        }
        // Skrin kekal hidup: dasar seluruh aplikasi dalam MariSolatApp (isIdleTimerDisabled) sudah meliputinya.
    }

    @ViewBuilder private var isi: some View {
        let jumlah = Nafas.jumlah(tempoh: tempoh)
        let aktif = keadaan == .jalan || keadaan == .jeda
        let fasa = Nafas.fasa(berlalu)
        let selesai = keadaan == .siap ? jumlah : Nafas.selesai(berlalu, jumlah: jumlah)
        let skala = aktif ? Nafas.skala(berlalu) : 0.72
        let baki = Int(ceil(tempoh - berlalu))
        VStack(spacing: 0) {
            // Ruang dikekalkan walaupun tersembunyi, supaya bulatan tidak melompat bila nafas bermula.
            VStack(spacing: 8) {
                Text(T.teks("istighfar_tempoh").uppercased(with: Locale(identifier: T.bahasa)))
                    .font(Fon.jakarta(12, 600)).tracking(1.5)
                    .foregroundStyle(tema.onSurfaceVariant.opacity(0.7))
                PilSegmen(pilihan: [(30.0, T.teks("istighfar_saat", 30)), (60.0, T.teks("istighfar_minit"))],
                          terpilih: tempoh, teksAksenGelap: true) { tempoh = $0 }
            }
            .opacity(keadaan == .sedia ? 1 : 0)
            .allowsHitTesting(keadaan == .sedia)
            .accessibilityHidden(keadaan != .sedia)

            ZStack {
                BolaNafas(garis: garis, skala: skala)
                VStack(spacing: 8) {
                    if aktif {
                        Text(T.teks(fasa == .masuk ? "istighfar_masuk" : "istighfar_keluar"))
                            .font(Fon.jakarta(14, 600)).opacity(0.9)
                        if fasa == .keluar {
                            lafaz
                        }
                        Text(T.teks("istighfar_saat", baki)).font(Fon.jakarta(12)).monospacedDigit().opacity(0.8)
                    } else if keadaan == .siap {
                        Text(T.teks("istighfar_siap")).paparan(24).multilineTextAlignment(.center)
                    } else {
                        lafaz
                    }
                }
                .foregroundStyle(Palet.teksPadaW2)
                .padding(.horizontal, 32)
                .frame(width: garis, height: garis)
            }
            .contentShape(Circle())
            .onTapGesture(perform: utama)
            .accessibilityElement(children: .ignore)
            .accessibilityAddTraits(.isButton)
            .accessibilityLabel(T.teks(labelUtama))
            .padding(.vertical, 24)

            // Kemajuan: satu titik bagi setiap istighfar.
            HStack(spacing: 8) {
                ForEach(0..<jumlah, id: \.self) { n in
                    Circle().fill(n < selesai ? Palet.w[1] : tema.surfaceVariant).frame(width: 10, height: 10)
                }
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(T.teks("istighfar_kiraan", selesai, jumlah))

            Text(keadaan == .siap ? T.teks("istighfar_siap_nota", jumlah)
                 : keadaan == .sedia ? T.teks("istighfar_sedia") : T.teks("istighfar_kiraan", selesai, jumlah))
                .font(Fon.kecil).monospacedDigit().foregroundStyle(tema.onSurfaceVariant)
                .multilineTextAlignment(.center)
                .padding(.top, 8)
            if keadaan != .sedia {
                Text(T.teks("istighfar_makna")).font(Fon.jakartaCondong(12)).foregroundStyle(tema.onSurfaceVariant)
                    .padding(.top, 4)
            }

            HStack(spacing: 12) {
                switch keadaan {
                case .sedia: butang("play.fill", "istighfar_mula", utama: true, besar: true, mula)
                case .jalan:
                    butang("pause.fill", "istighfar_jeda", utama: false, besar: false, jeda)
                    butang("stop.fill", "istighfar_henti", utama: false, besar: false, henti)
                case .jeda:
                    butang("play.fill", "istighfar_sambung", utama: true, besar: false, sambung)
                    butang("stop.fill", "istighfar_henti", utama: false, besar: false, henti)
                case .siap: butang("arrow.counterclockwise", "istighfar_ulang", utama: true, besar: true, mula)
                }
            }
            .padding(.top, 32)
        }
        .frame(maxWidth: 448)
        .frame(maxWidth: .infinity)
        .padding(.top, 16)
    }

    private var lafaz: some View {
        Text(LAFAZ_ISTIGHFAR).font(Fon.arab(30)).lineSpacing(10)
            .environment(\.layoutDirection, .rightToLeft)
            .multilineTextAlignment(.center)
    }

    private func butang(_ ikon: String, _ kunci: String, utama: Bool, besar: Bool, _ aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            HStack(spacing: 8) {
                Image(systemName: ikon).font(.system(size: besar ? 16 : 14, weight: .semibold))
                Text(T.teks(kunci)).font(Fon.jakarta(besar ? 16 : 14, 600))
            }
            .foregroundStyle(utama ? tema.onPrimary : tema.onSurface)
            .padding(.horizontal, besar ? 32 : 24)
            .frame(minHeight: 48)
            .background(utama ? tema.primary : tema.surfaceVariant, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    private var labelUtama: String {
        switch keadaan {
        case .sedia: "istighfar_mula"
        case .jalan: "istighfar_jeda"
        case .jeda: "istighfar_sambung"
        case .siap: "istighfar_ulang"
        }
    }

    /// Ketikan pada bulatan: tindakan utama keadaan semasa.
    private func utama() {
        switch keadaan {
        case .sedia, .siap: mula()
        case .jalan: jeda()
        case .jeda: sambung()
        }
    }

    private func saat(_ d: Duration) -> Double {
        Double(d.components.seconds) + Double(d.components.attoseconds) / 1e18
    }

    // MARK: Tindakan

    private func mula() {
        asas = 0
        berlalu = 0
        mulaPada = .now
        keadaan = .jalan
    }

    private func jeda() {
        asas = min(asas + saat(mulaPada.duration(to: .now)), tempoh)
        berlalu = asas
        keadaan = .jeda
    }

    private func sambung() {
        mulaPada = .now
        keadaan = .jalan
    }

    private func henti() {
        keadaan = .sedia
        berlalu = 0
        asas = 0
    }
}
