import SwiftUI
import Teras

/// `--color-batu-300` dan `--color-batu-600` globals.css: petak "terlepas" (cerah / gelap).
private let warnaTerlepas = dinamik(oklch(0.878, 0.013, 153), oklch(0.505, 0.019, 157))

/// `kelasPetak` dan `gayaPetak` web: warna keadaan seragam untuk semua amalan (sentiasa primary),
/// sepadan dengan legenda. Penuh = primary; separa = tiga tona primary; qada = amaran;
/// terlepas = batu; kosong = muted dengan garis dalam; tiada = garis putus.
struct GayaPetak: ViewModifier {
    @Environment(Tema.self) private var tema
    let petak: Petak?
    let sudut: CGFloat

    func body(content: Content) -> some View {
        let bentuk = RoundedRectangle(cornerRadius: sudut, style: .continuous)
        switch petak {
        case .penuh?:
            content.background(tema.primary, in: bentuk)
        case .separa(let kadar)?:
            // Tiga tona, seperti grid GitHub: sedikit, separuh, hampir.
            let alfa = kadar < 0.34 ? 0.3 : kadar < 0.67 ? 0.52 : 0.75
            content.background(tema.primary.opacity(alfa), in: bentuk)
        case .qada?:
            content.background(WarnaAmaran.teks, in: bentuk)
        case .terlepas?:
            content.background(warnaTerlepas, in: bentuk)
        case .kosong?:
            content.background(tema.surfaceVariant, in: bentuk)
                .overlay(bentuk.strokeBorder(tema.outlineVariant.opacity(0.6), lineWidth: 1))
        default:
            content.overlay(bentuk.strokeBorder(tema.outlineVariant, style: StrokeStyle(lineWidth: 1, dash: [3, 2])))
        }
    }
}

extension View {
    func gayaPetak(_ p: Petak?, sudut: CGFloat) -> some View { modifier(GayaPetak(petak: p, sudut: sudut)) }
}

/// Teks tarikh penuh bagi label capaian, cth. "21 Disember 2026".
func teksTarikhPenuh(_ s: String) -> String {
    let (y, m, d) = bahagian(s)
    return "\(d) \(T.teks("nama_bulan.\(m - 1)")) \(y)"
}

/// Grid tahun gaya GitHub (cabang `tahun` GridAmalan web): lajur = minggu Isnin-Ahad penuh, baris =
/// hari, petak 12 dengan jarak 3, label Isn/Rab/Jum/Ahd sahaja, tiada label bulan, tatal mendatar.
/// Petak di luar `dari...hingga` kosong dan tidak boleh ditekan; hari selepas hari ini tidak boleh ditekan.
struct GridTahun: View {
    @Environment(Tema.self) private var tema
    let dari: String
    let hingga: String
    let petak: [String: Petak]
    let hariIni: String
    let awalRekod: String
    let dipilih: String
    let bahasa: String
    let onPilih: (String) -> Void

    var body: some View {
        let awal = tambahHari(dari, -((hariMinggu(dari) + 6) % 7))
        var minggu: [[String]] = []
        var s = awal
        while s <= hingga {
            minggu.append((0..<7).map { tambahHari(s, $0) })
            s = tambahHari(s, 7)
        }
        return ScrollView(.horizontal, showsIndicators: false) {
            HStack(alignment: .top, spacing: 3) {
                VStack(alignment: .trailing, spacing: 3) {
                    ForEach(Array([1, 2, 3, 4, 5, 6, 0].enumerated()), id: \.offset) { i, h in
                        Text(i % 2 == 0 ? namaPendek(h) : "").font(Fon.jakarta(11)).foregroundStyle(tema.onSurfaceVariant)
                            .frame(height: 12)
                    }
                }
                .padding(.trailing, 4)
                ForEach(minggu, id: \.first) { m in
                    VStack(spacing: 3) { ForEach(m, id: \.self) { petakHari($0) } }
                        .zIndex(m.contains(dipilih) ? 1 : 0)
                }
            }
            .padding(4)
        }
    }

    @ViewBuilder
    private func petakHari(_ s: String) -> some View {
        if s < dari || s > hingga {
            Color.clear.frame(width: 12, height: 12)
        } else {
            let boleh = s <= hariIni && s >= awalRekod
            let pilih = s == dipilih
            Button { onPilih(s) } label: {
                Color.clear.frame(width: 12, height: 12)
                    .gayaPetak(petak[s], sudut: 3)
                    // Garisan 2 dengan jarak 2 (outline-2 outline-offset-2) dalam warna foreground.
                    .overlay { if pilih { RoundedRectangle(cornerRadius: 6, style: .continuous).stroke(tema.onSurface, lineWidth: 2).padding(-3) } }
            }
            .buttonStyle(.plain)
            .disabled(!boleh)
            .accessibilityLabel(teksTarikhPenuh(s))
            .accessibilityAddTraits(pilih ? .isSelected : [])
            .zIndex(pilih ? 1 : 0)
        }
    }

    private func namaPendek(_ h: Int) -> String {
        let f = DateFormatter()
        f.locale = Locale(identifier: bahasa)
        let simbol = f.shortStandaloneWeekdaySymbols ?? []
        return simbol.indices.contains(h) ? simbol[h] : ""
    }
}
