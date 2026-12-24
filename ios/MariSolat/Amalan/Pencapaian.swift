import SwiftUI
import Teras

/// Bahagian "Pencapaian" tab Ringkasan (`page.tsx` ~727-850): suis Minggu/Bulan/Tahun, anak panah
/// julat, jubin statistik, matriks (Minggu/Bulan) atau satu grid tahun bagi setiap baris, dan legenda.
/// Baca sahaja: menekan hari memilih tarikh itu dan membuka tab Hari ini.
struct Pencapaian: View {
    @Environment(Tema.self) private var tema
    let susun: [Amalan]
    let log: [String: LogTahun]
    let uzur: [Uzur]
    let hijri: Hijri
    let hariIni: String
    let dipilih: String
    let bahasa: String
    @Binding var paparan: Paparan
    @Binding var anjakan: Int
    let onPilih: (String) -> Void
    let onUbah: (Amalan) -> Void
    let onPadam: (Amalan) -> Void

    var body: some View {
        let (dari, hingga) = julat(paparan, anjakan: anjakan, hariIni: hariIni)
        let awalRekod = susun.reduce(hariIni) { $1.mula < $0 ? $1.mula : $0 }
        let nilaian = susun.map { a in
            (a: a, petak: nilai(a, log[a.id] ?? [:], dari: dari, hingga: hingga, hariIni: hariIni, hijri: hijri, uzur: uzur).petak)
        }
        let semua = keseluruhan(nilaian.map(\.petak), dari: dari, hingga: hingga, hariIni: hariIni)
        VStack(alignment: .leading, spacing: 0) {
            kepala
            navigasi(dari: dari, hingga: hingga, awalRekod: awalRekod).padding(.top, 20)
            jubin(semua: semua, nilaian: nilaian.map(\.petak)).padding(.top, 20)
            let barisSemua = barisData(semua: semua, nilaian: nilaian)
            if paparan == .tahun {
                tahun(barisSemua, dari: dari, hingga: hingga, awalRekod: awalRekod).padding(.top, 20)
            } else {
                Kad {
                    MatriksAmalan(baris: barisSemua, dari: dari, hingga: hingga, hariIni: hariIni, awalRekod: awalRekod,
                                  dipilih: dipilih, bahasa: bahasa, onPilih: onPilih)
                    Legenda().padding(.top, 20)
                }
                .padding(.top, 20)
            }
        }
    }

    // MARK: Kepala dan suis

    private var kepala: some View {
        let suis = PilSegmen(pilihan: [(Paparan.minggu, T.teks("jejak_paparan_minggu")),
                                       (Paparan.bulan, T.teks("jejak_paparan_bulan")),
                                       (Paparan.tahun, T.teks("jejak_paparan_tahun"))],
                             terpilih: paparan, teksAksenGelap: true) { p in paparan = p; anjakan = 0 }
        let tajuk = Text(T.teks("jejak_pencapaian")).paparan(24).accessibilityAddTraits(.isHeader)
        return ViewThatFits(in: .horizontal) {
            HStack { tajuk; Spacer(minLength: 16); suis }
            VStack(alignment: .leading, spacing: 16) { tajuk; suis }
        }
    }

    private func navigasi(dari: String, hingga: String, awalRekod: String) -> some View {
        HStack(spacing: 4) {
            anak("chevron.left", T.teks("jejak_sebelum"), aktif: dari > awalRekod) { anjakan += 1 }
            Text(tajukJulat(paparan, dari: dari, hingga: hingga, bahasa: bahasa))
                .font(Fon.kecil).monospacedDigit().frame(minWidth: 144)
            anak("chevron.right", T.teks("jejak_selepas"), aktif: anjakan > 0) { anjakan -= 1 }
            Spacer(minLength: 0)
        }
    }

    private func anak(_ ikon: String, _ label: String, aktif: Bool, _ aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            Image(systemName: ikon).font(.system(size: 15, weight: .semibold))
                .foregroundStyle(tema.onSurfaceVariant.opacity(aktif ? 1 : 0.25))
                .frame(width: 44, height: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain).disabled(!aktif)
        .accessibilityLabel(label)
    }

    // MARK: Jubin statistik

    private func jubin(semua: [String: Petak], nilaian: [[String: Petak]]) -> some View {
        let jumlah = kira(semua, hariIni: hariIni)
        let kadar = kadarSimpan(nilaian.map { kira($0, hariIni: hariIni) })
        let quran = susun.first(where: adalahQuran)
        let baki = quran.map { bakiSebelum($0, log[$0.id] ?? [:], tambahHari(hariIni, 1), hariIni: hariIni, hijri: hijri) }
        return HStack(spacing: 10) {
            jubin(label: T.teks("jejak_stat_hari_lengkap")) {
                (Text(verbatim: "\(jumlah.siap)") + Text(verbatim: " / \(jumlah.perlu)").foregroundColor(tema.primary.opacity(0.5)))
            }
            jubin(label: T.teks("jejak_stat_kadar")) { Text(verbatim: "\(kadar)%") }
            if let quran, let baki {
                jubin(label: T.teks("jejak_stat_baki", unitPapar(quran.unit, bahasa: bahasa, n: baki))) { Text(verbatim: "\(baki)") }
            }
        }
        // Tinggi sama untuk semua jubin, seperti grid web: HStack mengambil tinggi jubin tertinggi.
        .fixedSize(horizontal: false, vertical: true)
    }

    /// Semua jubin memakai warna tema (PALET_UTAMA web), bukan pelangi.
    private func jubin(label: String, @ViewBuilder nilai: () -> some View) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            nilai().angkaPaparan(30).foregroundStyle(tema.primary).lineLimit(1).minimumScaleFactor(0.6)
            Text(label).font(Fon.jakarta(12)).foregroundStyle(tema.primary).fixedSize(horizontal: false, vertical: true)
        }
        .padding(16)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(tema.primaryContainer, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
        .accessibilityElement(children: .combine)
    }

    // MARK: Baris

    private func barisData(semua: [String: Petak], nilaian: [(a: Amalan, petak: [String: Petak])]) -> [BarisMatriks] {
        let utama = BarisMatriks(id: "semua", nama: T.teks("jejak_keseluruhan"), petak: semua,
                                 ringkasan: ringkasanBaris(semua, nil), warna: nil, utama: true)
        let lain = nilaian.map { n in
            BarisMatriks(id: n.a.id, nama: namaPapar(n.a, bahasa: T.bahasa), petak: n.petak, ringkasan: ringkasanBaris(n.petak, n.a),
                         warna: indeksWarna(n.a), utama: false,
                         onUbah: { onUbah(n.a) },
                         onPadam: bolehPadam(n.a) ? { onPadam(n.a) } : nil,
                         labelPadam: T.teks("jejak_padam_amalan", namaPapar(n.a, bahasa: T.bahasa)))
        }
        return [utama] + lain
    }

    /// "siap / perlu hari" atau "Belum ada rekod", ditambah " · N berturut" (primary) bagi baris amalan.
    private func ringkasanBaris(_ petak: [String: Petak], _ a: Amalan?) -> Text {
        let (perlu, siap) = kira(petak, hariIni: hariIni)
        var t = Text(perlu > 0 ? T.teks("jejak_ringkas", siap, perlu) : T.teks("jejak_belum_rekod"))
        if let a {
            let n = berturut(a, log[a.id] ?? [:], hariIni: hariIni, hijri: hijri, uzur: uzur)
            if n > 1 { t = t + Text(" · " + T.teks("jejak_ringkas_streak", n)).foregroundColor(tema.primary) }
        }
        return t
    }

    // MARK: Tahun

    private func tahun(_ baris: [BarisMatriks], dari: String, hingga: String, awalRekod: String) -> some View {
        Kad(padding: 0) {
            ForEach(Array(baris.enumerated()), id: \.element.id) { i, b in
                VStack(alignment: .leading, spacing: 12) {
                    tajukBaris(b)
                    GridTahun(dari: dari, hingga: hingga, petak: b.petak, hariIni: hariIni, awalRekod: awalRekod, dipilih: dipilih,
                              bahasa: bahasa, onPilih: onPilih)
                }
                .padding(.horizontal, 20).padding(.vertical, 20)
                if i < baris.count - 1 { Divider().overlay(tema.outlineVariant.opacity(0.5)).padding(.horizontal, 20) }
            }
        }
    }

    private func tajukBaris(_ b: BarisMatriks) -> some View {
        let nama = HStack(spacing: 4) {
            Button { b.onUbah?() } label: {
                HStack(spacing: 6) {
                    Text(b.nama).font(Fon.jakarta(b.utama ? 18 : 16, 500)).foregroundStyle(tema.onSurface)
                        .multilineTextAlignment(.leading)
                }
                .frame(minHeight: 44).contentShape(Rectangle())
            }
            .buttonStyle(.plain).disabled(b.onUbah == nil)
            if let padam = b.onPadam {
                Button(action: padam) {
                    Text(T.teks("jejak_padam")).font(Fon.jakarta(14, 600)).foregroundStyle(tema.error)
                        .padding(.horizontal, 10).frame(minHeight: 44).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(b.labelPadam)
            }
        }
        let ringkas = b.ringkasan.map { $0.font(Fon.kecil).monospacedDigit().foregroundStyle(tema.onSurfaceVariant) }
        return ViewThatFits(in: .horizontal) {
            HStack(alignment: .firstTextBaseline, spacing: 24) { nama; Spacer(minLength: 0); ringkas }
            VStack(alignment: .leading, spacing: 0) { nama; ringkas }
        }
    }
}

/// Legenda enam keadaan di bawah matriks (`Legenda` web), memakai gaya petak yang sama.
private struct Legenda: View {
    @Environment(Tema.self) private var tema

    var body: some View {
        let item: [(Petak, String)] = [
            (.penuh, "jejak_legenda_lengkap"), (.separa(0.5), "jejak_legenda_sebahagian"), (.qada(1), "jejak_legenda_qada"),
            (.terlepas, "jejak_legenda_terlepas"), (.kosong, "jejak_legenda_belum"), (.tiada, "jejak_legenda_tiada"),
        ]
        VStack(alignment: .leading, spacing: 0) {
            Divider().overlay(tema.outlineVariant.opacity(0.5))
            FlowKiri(jarakX: 20, jarakY: 8) {
                ForEach(item, id: \.1) { p, kunci in
                    HStack(spacing: 6) {
                        Color.clear.frame(width: 12, height: 12).gayaPetak(p, sudut: 3)
                        Text(T.teks(kunci)).font(Fon.jakarta(12)).foregroundStyle(tema.onSurfaceVariant)
                    }
                    .accessibilityElement(children: .combine)
                }
            }
            .padding(.top, 16)
        }
    }
}

/// Susun atur mengalir: item diletak berderet dan dibalut ke baris baharu (flex-wrap).
private struct FlowKiri: Layout {
    let jarakX: CGFloat
    let jarakY: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        susun(subviews, lebar: proposal.width ?? .infinity).saiz
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let hasil = susun(subviews, lebar: bounds.width)
        for (i, titik) in hasil.titik.enumerated() {
            subviews[i].place(at: CGPoint(x: bounds.minX + titik.x, y: bounds.minY + titik.y), proposal: .unspecified)
        }
    }

    private func susun(_ subviews: Subviews, lebar: CGFloat) -> (saiz: CGSize, titik: [CGPoint]) {
        var x: CGFloat = 0, y: CGFloat = 0, tinggiBaris: CGFloat = 0, maks: CGFloat = 0
        var titik: [CGPoint] = []
        for s in subviews {
            let u = s.sizeThatFits(.unspecified)
            if x > 0, x + u.width > lebar { x = 0; y += tinggiBaris + jarakY; tinggiBaris = 0 }
            titik.append(CGPoint(x: x, y: y))
            x += u.width + jarakX
            tinggiBaris = max(tinggiBaris, u.height)
            maks = max(maks, x - jarakX)
        }
        return (CGSize(width: maks, height: y + tinggiBaris), titik)
    }
}
