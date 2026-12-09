import SwiftUI
import Teras

/**
 * Tab Cabaran (web: `tab === 'cabaran'`): jubin "Bulan ini" atau nota belum sertai, "Bersama"
 * dengan pemilih bulan dan tiga jumlah tanpa nama atau kedudukan, dan tiga kad maklumat.
 */
struct CabaranQadaTab: View {
    @Environment(Tema.self) private var tema
    let cabaranSaya: PesertaCabaran?
    /// Jumlah bersama bagi `bulan`; nil jika belum dimuat (atau gagal).
    let bersama: (peserta: Int, qada: Int, hari: Int)?
    let memuatBersama: Bool
    @Binding var bulan: String
    let muatBersama: (String) async -> Void
    /// Bulan yang permintaan jumlahnya sudah selesai (berjaya atau gagal); sebelum itu rangka.
    @State private var selesaiBulan: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(T.teks("qada_bulan_ini")).paparan(24).accessibilityAddTraits(.isHeader)
            if let c = cabaranSaya {
                LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
                    jubin(c.streak, "qada_streak_semasa", i: 4)
                    jubin(c.longestStreak, "qada_streak_terpanjang", i: 0)
                    jubin(c.totalQada, "qada_selesai", i: 2)
                    jubin(c.activeDays, "qada_hari_aktif", i: 5)
                }
                .padding(.top, 20)
            } else {
                Text(T.teks("qada_belum_sertai")).foregroundStyle(tema.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, 12)
            }

            bahagianBersama.padding(.top, 48)

            VStack(alignment: .leading, spacing: 16) {
                kadKenapa
                kadKiraan
                kadSamaran
            }
            .padding(.top, 48)
        }
        .padding(.top, 16)
        .task(id: bulan) { await muat(bulan) }
    }

    // MARK: Bersama

    @ViewBuilder private var bahagianBersama: some View {
        HStack(spacing: 12) {
            Text(T.teks("qada_bersama_tajuk")).paparan(24).accessibilityAddTraits(.isHeader)
                .frame(maxWidth: .infinity, alignment: .leading)
            pemilihBulan
        }
        Text(T.teks("qada_bersama_nota")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.top, 8)
        Group {
            if memuatBersama || selesaiBulan != bulan {
                HStack(spacing: 12) {
                    ForEach(["qada_jumlah_peserta", "qada_jumlah_qada_bersama", "qada_jumlah_hari_bersama"], id: \.self) { k in
                        // Jubin sama dengan di bawah; isi tidak kelihatan menetapkan tinggi yang sama.
                        isiJubin(0, k, i: 0).hidden()
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(tema.surfaceVariant, in: BENTUK_KAD)
                    }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(T.teks("qada_memuat"))
            } else if let b = bersama {
                if b.peserta == 0 {
                    Kad(padding: 16) {
                        HStack(alignment: .top, spacing: 12) {
                            CipIkon("person.2", i: 2)
                            Text(T.teks("qada_belum_ada_peserta")).foregroundStyle(tema.onSurfaceVariant)
                                .fixedSize(horizontal: false, vertical: true)
                                .padding(.top, 8)
                        }
                    }
                } else {
                    HStack(alignment: .top, spacing: 12) {
                        jubin(b.peserta, "qada_jumlah_peserta", i: 0)
                        jubin(b.qada, "qada_jumlah_qada_bersama", i: 2)
                        jubin(b.hari, "qada_jumlah_hari_bersama", i: 5)
                    }
                    .fixedSize(horizontal: false, vertical: true)
                }
            } else {
                // Gagal dimuat (toast sudah dipaparkan): beri jalan untuk cuba lagi.
                ButangPil(label: T.teks("data_cuba_lagi"), utama: false) { Task { await muat(bulan) } }
            }
        }
        .padding(.top, 20)
    }

    private func muat(_ b: String) async {
        await muatBersama(b)
        if !Task.isCancelled { selesaiBulan = b }
    }

    private var pemilihBulan: some View {
        let pilihan = pilihanBulan(kini: Date())
        return Menu {
            Picker(T.teks("qada_pilih_bulan"), selection: $bulan) {
                ForEach(pilihan, id: \.self) { k in Text(verbatim: labelBulan(k)).tag(k) }
            }
        } label: {
            HStack(spacing: 6) {
                Text(verbatim: labelBulan(bulan)).font(Fon.jakarta(14, 500))
                Image(systemName: "chevron.up.chevron.down").font(.system(size: 11, weight: .semibold))
            }
            .foregroundStyle(tema.onSurface)
            .padding(.horizontal, 14)
            .frame(minHeight: 44)
            .background(tema.surfaceVariant, in: Capsule())
            .contentShape(Capsule())
        }
        .accessibilityLabel(T.teks("qada_pilih_bulan"))
        .accessibilityValue(labelBulan(bulan))
    }

    /// "Disember 2026" daripada "2026-12".
    private func labelBulan(_ k: String) -> String {
        let p = k.split(separator: "-").compactMap { Int($0) }
        guard p.count == 2, (1...12).contains(p[1]) else { return k }
        return "\(T.teks("nama_bulan.\(p[1] - 1)")) \(p[0])"
    }

    // MARK: Jubin

    private func isiJubin(_ n: Int, _ kunci: String, i: Int) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(verbatim: "\(n)").angkaPaparan(30).foregroundStyle(Palet.w[i])
            Text(T.teks(kunci)).font(Fon.jakarta(12)).foregroundStyle(Palet.w[i])
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(16)
    }

    private func jubin(_ n: Int, _ kunci: String, i: Int) -> some View {
        isiJubin(n, kunci, i: i)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .background(Palet.lembut[i], in: BENTUK_KAD)
            .accessibilityElement(children: .combine)
    }

    // MARK: Kad maklumat

    private var kadKenapa: some View {
        Kad {
            KepalaKad(ikon: "heart", i: 3, tajuk: T.teks("qada_kenapa_tajuk"))
            Text(T.teks("qada_kenapa_1")).foregroundStyle(tema.onSurfaceVariant).lineSpacing(5)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.top, 16)
            Text(T.teks("qada_kenapa_2")).foregroundStyle(tema.onSurfaceVariant).lineSpacing(5)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.top, 12)
        }
    }

    private var kadKiraan: some View {
        Kad {
            kepalaKecil(ikon: "plus.forwardslash.minus", i: 5, tajuk: T.teks("qada_cara_dikira"))
            VStack(alignment: .leading, spacing: 12) {
                ForEach(0..<4, id: \.self) { n in
                    HStack(alignment: .firstTextBaseline, spacing: 12) {
                        Circle().fill(Palet.w[5]).frame(width: 6, height: 6)
                            .alignmentGuide(.firstTextBaseline) { d in d[VerticalAlignment.center] + 4 }
                            .accessibilityHidden(true)
                        Text(T.teks("qada_nota_kiraan.\(n)")).foregroundStyle(tema.onSurfaceVariant).lineSpacing(5)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }
            .padding(.top, 16)
        }
    }

    private var kadSamaran: some View {
        Kad {
            kepalaKecil(ikon: "person", i: 0, tajuk: T.teks("qada_nama_samaran"))
            Text(T.teks("qada_nama_samaran_huraian")).foregroundStyle(tema.onSurfaceVariant).lineSpacing(5)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.top, 16)
        }
    }

    /// Tajuk kad text-lg (web: h3 `paparan text-lg`).
    private func kepalaKecil(ikon: String, i: Int, tajuk: String) -> some View {
        HStack(spacing: 12) {
            CipIkon(ikon, i: i)
            Text(tajuk).paparan(18).accessibilityAddTraits(.isHeader)
        }
    }
}

#if DEBUG
private struct PratontonCabaran: View {
    @State var bulan = "2026-12"
    let saya: PesertaCabaran?
    let bersama: (peserta: Int, qada: Int, hari: Int)?
    var memuat = false
    var body: some View {
        ScrollView {
            CabaranQadaTab(cabaranSaya: saya, bersama: bersama, memuatBersama: memuat, bulan: $bulan,
                           muatBersama: { _ in })
                .padding(16)
        }
        .environment(temaPratonton())
    }
}

#Preview("Cabaran") {
    PratontonCabaran(saya: PesertaCabaran(uid: "u", alias: "Helang Sabar", streak: 3, longestStreak: 5,
                                          activeDays: 6, totalQada: 18, lastLogDate: "2026-12-09", qadaDone: false),
                     bersama: (peserta: 42, qada: 1380, hari: 310))
}
#Preview("Cabaran, belum sertai") { PratontonCabaran(saya: nil, bersama: (0, 0, 0)) }
#Preview("Cabaran, memuat") { PratontonCabaran(saya: nil, bersama: nil, memuat: true) }
#endif
