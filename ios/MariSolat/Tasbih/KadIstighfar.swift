import SwiftUI
import Teras

/// Bahagian Nafas Istighfar di Hari ini (app/page.tsx web): tajuk bahagian dan kad. `aktif` false
/// menghentikan animasi bola semasa skrin lain dibuka di atas Hari ini.
struct BahagianIstighfar: View {
    let aktif: Bool
    let onBuka: (Double) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            TajukBahagian(ikon: "wind", tajuk: T.teks("istighfar_seksyen"), i: indeksSeksyen("/istighfar"))
            KadIstighfar(aktif: aktif, onBuka: onBuka)
        }
        .padding(.top, 24)
    }
}

/// Kad pintu masuk ke skrin Istighfar (components/KadIstighfar.tsx web): bola yang bernafas pada
/// irama sebenar (4 saat tarik, 6 saat hembus), lafaz, dan dua butang mula pantas.
struct KadIstighfar: View {
    @Environment(Tema.self) private var tema
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    let aktif: Bool
    let onBuka: (Double) -> Void

    var body: some View {
        VStack(spacing: 20) {
            HStack(spacing: 20) {
                bola
                VStack(alignment: .leading, spacing: 0) {
                    Text(LAFAZ_ISTIGHFAR).font(Fon.arab(30)).lineSpacing(8)
                        .environment(\.layoutDirection, .rightToLeft)
                        .foregroundStyle(Palet.w[5])
                        .frame(maxWidth: .infinity, alignment: .trailing)
                    Text(T.teks("istighfar_makna")).font(Fon.kecil).foregroundStyle(tema.onSurface)
                    Text(T.teks("istighfar_irama")).font(Fon.jakarta(12, 600)).foregroundStyle(Palet.w[5])
                        .padding(.top, 4)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            HStack(spacing: 8) {
                mula("istighfar_s30", latar: tema.surfaceContainer, teks: Palet.w[5]) { onBuka(30) }
                mula("istighfar_m1", latar: Palet.w[5], teks: Palet.teksPadaW2) { onBuka(60) }
            }
        }
        .padding(20)
        .background(LinearGradient(colors: [Palet.lembut[5], Palet.lembut[5], Palet.lembut[5]],
                                   startPoint: .topLeading, endPoint: .bottomTrailing), in: BENTUK_KAD)
        .bayangKad()
    }

    /// Skala bola ikut `nafas` web: 0.72 pada 0 dan 10 saat, 1 pada 4 saat, pelonggaran ease-in-out.
    private var bola: some View {
        TimelineView(.animation(paused: !aktif || kurangGerak)) { tl in
            let t = tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: Nafas.satu)
            let k = t < Nafas.masuk ? t / Nafas.masuk : 1 - (t - Nafas.masuk) / Nafas.keluar
            let skala = kurangGerak ? 0.86 : 0.72 + 0.28 * (1 - cos(Double.pi * k)) / 2
            let w = Palet.w[5]
            ZStack {
                Circle().fill(w.opacity(0.25)).frame(width: 80, height: 80).scaleEffect(skala)
                Circle().fill(w)
                    .overlay {
                        Circle().fill(RadialGradient(colors: [.white.opacity(0.3), .clear],
                                                     center: UnitPoint(x: 0.35, y: 0.3), startRadius: 0, endRadius: 31))
                    }
                    .shadow(color: w.opacity(0.55), radius: 8)
                    .frame(width: 56, height: 56).scaleEffect(skala)
            }
        }
        .frame(width: 80, height: 80)
    }

    private func mula(_ kunci: String, latar: Color, teks: Color, aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            HStack(spacing: 6) {
                Image(systemName: "play.fill").font(.system(size: 12, weight: .semibold))
                Text(T.teks(kunci)).font(Fon.jakarta(14, 600))
            }
            .foregroundStyle(teks)
            .frame(maxWidth: .infinity, minHeight: 44)
            .background(latar, in: Capsule())
            .shadow(color: tema.warnaBayang.opacity(0.08), radius: 1, y: 1)
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
    }
}
