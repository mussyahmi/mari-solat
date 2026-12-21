import SwiftUI
import Teras

/// Satu baris matriks: nama, ringkasan kecil, dan petak setiap hari.
struct BarisMatriks: Identifiable {
    let id: String
    let nama: String
    let petak: [String: Petak]
    let ringkasan: Text?
    /// Indeks palet bagi titik warna di sebelah nama; nil bagi baris Keseluruhan.
    let warna: Int?
    let utama: Bool
    var onUbah: (() -> Void)?
    var onPadam: (() -> Void)?
    var labelPadam = ""
}

/// Matriks Minggu/Bulan (`MatriksAmalan` web): lajur nama 128 di luar kawasan tatal, lajur hari
/// ditatal mendatar. Baris 40, petak 28 jarak 4, tambahan 8 sebelum setiap Isnin, kepala dengan
/// huruf hari dan tarikh, tepi kiri dipudarkan 20. Dibuka dengan hari ini hampir di tepi kanan.
struct MatriksAmalan: View {
    @Environment(Tema.self) private var tema
    let baris: [BarisMatriks]
    let dari: String
    let hingga: String
    let hariIni: String
    let awalRekod: String
    let dipilih: String
    let bahasa: String
    let onPilih: (String) -> Void

    private static let tinggiBaris: CGFloat = 40
    /// Kepala lajur: huruf hari + bulatan tarikh 20 + jarak; 40 memotong bahagian atas huruf.
    private static let tinggiKepala: CGFloat = 46

    var body: some View {
        let hari = senaraiHari(dari, hingga)
        HStack(alignment: .top, spacing: 0) {
            VStack(alignment: .leading, spacing: 0) {
                Color.clear.frame(height: Self.tinggiKepala)
                ForEach(baris) { lajurNama($0) }
            }
            .frame(width: 116, alignment: .leading)
            .padding(.trailing, 12)
            tatal(hari)
        }
    }

    // MARK: Lajur nama

    private func lajurNama(_ b: BarisMatriks) -> some View {
        HStack(spacing: 4) {
            Button { b.onUbah?() } label: {
                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: 6) {
                        if let w = b.warna { Circle().fill(Palet.w[w]).frame(width: 8, height: 8) }
                        Text(b.nama).font(Fon.jakarta(14, b.utama ? 600 : 400)).lineLimit(1)
                            .foregroundStyle(b.utama ? tema.onSurface : tema.onSurface.opacity(0.8))
                        Spacer(minLength: 0)
                    }
                    if let r = b.ringkasan {
                        r.font(Fon.jakarta(11)).monospacedDigit().foregroundStyle(tema.onSurfaceVariant.opacity(0.8)).lineLimit(1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                // Kawasan sentuh 44 menegak meliputi nama dan ringkasan, tanpa mengubah susun atur 40.
                .background { Color.clear.frame(height: 44).contentShape(Rectangle()) }
            }
            .buttonStyle(.plain)
            .disabled(b.onUbah == nil)
            .accessibilityLabel(b.nama)
            if let padam = b.onPadam {
                Button(action: padam) {
                    Text(T.teks("jejak_padam")).font(Fon.jakarta(12, 600)).foregroundStyle(tema.error)
                        .padding(.horizontal, 4)
                        .background { Color.clear.frame(width: 44, height: 44).contentShape(Rectangle()) }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(b.labelPadam)
            }
        }
        .frame(height: Self.tinggiBaris, alignment: .center)
    }

    // MARK: Kawasan tatal

    private func tatal(_ hari: [String]) -> some View {
        // Hari ini jika dalam julat, jika tidak permulaan julat (web: scrollLeft = 0).
        let sasaran = hari.contains(hariIni) ? hariIni : hari.first ?? dari
        let anchor = hari.contains(hariIni) ? UnitPoint(x: 0.9, y: 0.5) : .leading
        return ScrollViewReader { proksi in
            ScrollView(.horizontal, showsIndicators: false) {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .bottom, spacing: 4) {
                        ForEach(Array(hari.enumerated()), id: \.element) { i, s in
                            kepala(s).padding(.leading, jarakIsnin(s, i)).id(s)
                        }
                    }
                    .frame(height: Self.tinggiKepala, alignment: .bottom)
                    ForEach(baris) { b in
                        HStack(spacing: 4) {
                            ForEach(Array(hari.enumerated()), id: \.element) { i, s in
                                petak(b, s).padding(.leading, jarakIsnin(s, i))
                            }
                        }
                        .frame(height: Self.tinggiBaris)
                    }
                }
            }
            // Tepi kiri dipudarkan 20 supaya petak yang terpotong kelihatan bersambung.
            .mask {
                HStack(spacing: 0) {
                    LinearGradient(colors: [.clear, .black], startPoint: .leading, endPoint: .trailing).frame(width: 20)
                    Color.black
                }
            }
            // Setiap kali julat bertukar (tukar paparan atau tekan anak panah), tatal semula
            // supaya hari ini atau permulaan julat kelihatan, bukan kekal pada ofset lama.
            .task(id: "\(dari)|\(hingga)") {
                await Task.yield()
                proksi.scrollTo(sasaran, anchor: anchor)
            }
        }
    }

    /// Jarak tambahan 8 sebelum setiap Isnin (kecuali lajur pertama).
    private func jarakIsnin(_ s: String, _ i: Int) -> CGFloat { i > 0 && hariMinggu(s) == 1 ? 8 : 0 }

    private func kepala(_ s: String) -> some View {
        let kini = s == hariIni, pilih = s == dipilih
        let (_, _, d) = bahagian(s)
        return VStack(spacing: 4) {
            Text(hurufHari(s, bahasa: bahasa)).font(Fon.jakarta(11)).foregroundStyle(tema.onSurfaceVariant.opacity(0.7))
            Text(verbatim: "\(d)").font(Fon.jakarta(11, kini || pilih ? 600 : 400)).monospacedDigit()
                .foregroundStyle(pilih ? tema.background : kini ? tema.primary : tema.onSurfaceVariant.opacity(0.7))
                .frame(width: 20, height: 20)
                .background { if pilih { Circle().fill(tema.onSurface) } }
        }
        .frame(width: 28)
        .padding(.bottom, 6)
        .accessibilityHidden(true)
    }

    private func petak(_ b: BarisMatriks, _ s: String) -> some View {
        let pilih = s == dipilih
        return Button { onPilih(s) } label: {
            Color.clear.frame(width: 28, height: 28).gayaPetak(b.petak[s], sudut: 6)
        }
        .buttonStyle(.plain)
        .disabled(s > hariIni || s < awalRekod)
        .accessibilityLabel("\(b.nama) · \(teksTarikhPenuh(s))")
        .accessibilityAddTraits(pilih ? .isSelected : [])
    }
}
