import SwiftUI
import Teras

/// Skrin Peringatan (app/peringatan/page.tsx web): cip topik, enam kad sehalaman dan penomboran.
/// Dibuka dari Hari ini atau Lagi, di dalam tab yang sama; kembali dengan butang atau leret dari tepi kiri.
struct PeringatanSkrin: View {
    @Environment(Tema.self) private var tema
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    let onTutup: () -> Void
    /// Kunci label butang kembali: skrin yang membukanya (Hari ini atau Lagi).
    var kembali = "tab_hari_ini"
    @State private var tapis: TapisPeringatan = .semua
    @State private var halaman = 1
    private let model = ModelPeringatan.kongsi

    var body: some View {
        let senarai = senaraiPeringatan(tapis, simpanan: model.simpanan)
        let h = halamanPeringatan(senarai, halaman: halaman)
        SkrolTab {
            ScrollViewReader { proksi in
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
                    .id("atas")

                    TajukHalaman(tajuk: T.teks("peringatan_tajuk"), lede: T.teks("peringatan_lede"))
                        .padding(.bottom, -16)

                    Alir(jarak: 8, jarakBaris: 8) {
                        cip(.semua, T.teks("peringatan_semua"))
                        ForEach(TOPIK_PERINGATAN, id: \.id) { t in
                            cip(.topik(t.id), namaTopik(t.id), warna: t.warna, titik: true)
                        }
                        cip(.disimpan, T.teks("peringatan_disimpan"), warna: 3, ikon: "heart")
                    }

                    VStack(spacing: 16) {
                        if tapis == .disimpan && senarai.isEmpty {
                            Kad {
                                Text(T.teks("peringatan_tiada_simpan")).font(Fon.kecil)
                                    .foregroundStyle(tema.onSurfaceVariant)
                            }
                        }
                        ForEach(Array(h.item.enumerated()), id: \.element.id) { i, p in
                            KadPeringatan(p: p, kedudukan: i)
                        }
                    }
                    .padding(.top, 8)

                    if h.jumlah > 1 {
                        penomboran(h) { n in
                            halaman = n
                            withAnimation(kurangGerak ? nil : .easeOut(duration: 0.3)) { proksi.scrollTo("atas", anchor: .top) }
                        }
                        .padding(.top, 16)
                    }
                }
            }
        }
        // Leret dari tepi kiri untuk kembali, seperti tolakan navigasi iOS.
        .simultaneousGesture(
            DragGesture(minimumDistance: 20).onEnded { g in
                if g.startLocation.x < 32 && g.translation.width > 80 && abs(g.translation.height) < 60 { onTutup() }
            }
        )
    }

    private func cip(_ id: TapisPeringatan, _ label: String, warna: Int? = nil, titik: Bool = false, ikon: String? = nil) -> some View {
        CipPeringatan(label: label, warna: warna, aktif: tapis == id, titik: titik, ikon: ikon) {
            tapis = id
            halaman = 1
        }
    }

    private func penomboran(_ h: HalamanPeringatan, pergi: @escaping (Int) -> Void) -> some View {
        VStack(spacing: 12) {
            HStack(spacing: 6) {
                butangAnak("chevron.left", label: T.teks("peringatan_sebelum"), boleh: h.semasa > 1) { pergi(h.semasa - 1) }
                ForEach(Array(nomborHalaman(semasa: h.semasa, jumlah: h.jumlah).enumerated()), id: \.offset) { _, n in
                    if let n {
                        let kini = n == h.semasa
                        Button { pergi(n) } label: {
                            Text(verbatim: "\(n)").font(Fon.jakarta(14, 600)).monospacedDigit()
                                .foregroundStyle(kini ? tema.onPrimary : tema.onBackground.opacity(0.7))
                                .frame(width: 40, height: 40)
                                .background(kini ? tema.primary : tema.surfaceContainer, in: Circle())
                                .shadow(color: .black.opacity(0.06), radius: 1, y: 1)
                                .kawasanSentuh(menegak: 2, mendatar: 2)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(T.teks("peringatan_halaman", n))
                        .accessibilityAddTraits(kini ? .isSelected : [])
                    } else {
                        Text(verbatim: "…").font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                            .frame(width: 24).accessibilityHidden(true)
                    }
                }
                butangAnak("chevron.right", label: T.teks("peringatan_selepas"), boleh: h.semasa < h.jumlah) { pergi(h.semasa + 1) }
            }
            Text(T.teks("peringatan_julat", h.dari, h.hingga, h.bilangan))
                .font(Fon.jakarta(12)).monospacedDigit().foregroundStyle(tema.onSurfaceVariant)
        }
        .frame(maxWidth: .infinity)
    }

    private func butangAnak(_ ikon: String, label: String, boleh: Bool, aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            Image(systemName: ikon).font(.system(size: 14, weight: .semibold))
                .foregroundStyle(tema.onBackground)
                .frame(width: 40, height: 40)
                .background(tema.surfaceContainer, in: Circle())
                .shadow(color: .black.opacity(0.06), radius: 1, y: 1)
                .kawasanSentuh(menegak: 2, mendatar: 2)
        }
        .buttonStyle(.plain)
        .disabled(!boleh)
        .opacity(boleh ? 1 : 0.3)
        .accessibilityLabel(label)
    }
}

/// Peringatan hari ini (components/PeringatanHariIni.tsx): satu ayat dan satu hadis setiap hari,
/// mengikut topik pilihan yang disimpan di peranti.
struct PeringatanHariIni: View {
    @Environment(Tema.self) private var tema
    /// "yyyy-MM-dd" hari ini (MYT): pasangan dikira semula apabila hari bertukar.
    let tarikh: String
    let onSemua: () -> Void
    @State private var anjakan = 0
    @State private var pilih = false
    private let model = ModelPeringatan.kongsi

    var body: some View {
        let topik = model.topik
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 16) {
                TajukBahagian(ikon: "sparkles", tajuk: T.teks("peringatan_hari_ini"), i: 0)
                Spacer(minLength: 0)
                Button { anjakan += 1 } label: {
                    Text(T.teks("peringatan_lain")).font(Fon.jakarta(14, 600)).foregroundStyle(tema.primary)
                        .kawasanSentuh()
                }
                .buttonStyle(.plain)
            }

            HStack(spacing: 0) {
                Text(T.teks("peringatan_fokus") + ": ").foregroundStyle(tema.onSurfaceVariant)
                Text(namaTopik(topik)).foregroundStyle(tema.onBackground)
                Text(verbatim: " · ").foregroundStyle(tema.onSurfaceVariant)
                Button { pilih.toggle() } label: {
                    Text(T.teks(pilih ? "peringatan_siap" : "peringatan_tukar"))
                        .fontWeight(.semibold).foregroundStyle(tema.primary)
                        .kawasanSentuh()
                }
                .buttonStyle(.plain)
            }
            .font(Fon.kecil)
            .padding(.top, 8)

            if pilih {
                Alir(jarak: 8, jarakBaris: 8) {
                    ForEach(TOPIK_PERINGATAN, id: \.id) { t in
                        CipPeringatan(label: namaTopik(t.id), warna: t.warna, aktif: t.id == topik) {
                            model.tetapkanTopik(t.id)
                            anjakan = 0
                            pilih = false
                        }
                    }
                }
                .padding(.top, 12)
            }

            VStack(spacing: 16) {
                let pasangan = pasanganHari(topik, anjakan: anjakan, kini: tarikhTengahHari)
                ForEach(Array(pasangan.enumerated()), id: \.element.id) { i, p in
                    KadPeringatan(p: p, kedudukan: i + anjakan * 2)
                }
            }
            .padding(.top, 16)

            Button(action: onSemua) {
                HStack(spacing: 6) {
                    Text(T.teks("peringatan_lihat_semua"))
                    Image(systemName: "arrow.right").font(.system(size: 13, weight: .semibold))
                }
                .font(Fon.jakarta(14, 600)).foregroundStyle(tema.primary)
                .kawasanSentuh()
            }
            .buttonStyle(.plain)
            .padding(.top, 16)
        }
        .padding(.top, 24)
    }

    /// Tengah hari `tarikh` dalam MYT, supaya pasangan mengikut tarikh yang dipaparkan.
    private var tarikhTengahHari: Date {
        let p = tarikh.split(separator: "-").compactMap { Int($0) }
        guard p.count == 3 else { return Date() }
        return kalendarMYT.date(from: DateComponents(year: p[0], month: p[1], day: p[2], hour: 12)) ?? Date()
    }
}
