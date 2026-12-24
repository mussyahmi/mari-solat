import SwiftUI
import Teras

/// Warna tetap setiap kategori (WARNA_KATEGORI web): indeks ke dalam `Palet`.
private func warnaKategori(_ k: Kategori) -> Int {
    switch k {
    case .fadhilat: 2
    case .ikhtiar: 1
    case .jawaz: 5
    case .karahah: 4
    case .tahrim: 3
    }
}

/// Ikon kategori (IKON_KATEGORI web: Sparkles, Star, CircleCheck, Hourglass, Ban).
private func ikonKategori(_ k: Kategori) -> String {
    switch k {
    case .fadhilat: "sparkles"
    case .ikhtiar: "star"
    case .jawaz: "checkmark.circle"
    case .karahah: "hourglass"
    case .tahrim: "nosign"
    }
}

private func huraian(_ k: Kategori) -> String { T.teks("kat_huraian_\(k.rawValue.lowercased())") }

/// "1 jam 8 minit 53 saat" (bakiMasaTeks web): jam dan minit hanya bila bukan sifar.
private func bakiTeks(_ saat: TimeInterval) -> String {
    let s = max(Int(saat), 0)
    let j = s / 3600, m = (s % 3600) / 60, d = s % 60
    var b: [String] = []
    if j > 0 { b.append(T.teks(j == 1 ? "baki_jam.one" : "baki_jam.other", j)) }
    if m > 0 { b.append(T.teks(m == 1 ? "baki_minit.one" : "baki_minit.other", m)) }
    b.append(T.teks(d == 1 ? "baki_saat.one" : "baki_saat.other", d))
    return b.joined(separator: " ")
}

/// Skrin Kategori Waktu (app/kategori-solat/page.tsx web): kad kategori semasa, empat jubin, jalur
/// kategori dan senarai lima kategori. Dibuka dari Hari ini atau Lagi, di dalam tab yang sama.
struct KategoriSkrin: View {
    let onTutup: () -> Void
    var kembali = "tab_utama"
    let onTetapan: () -> Void

    var body: some View {
        RangkaWaktu(tajuk: T.teks("kat_tajuk"), lede: T.teks("kat_lede"), awalan: "kat", kembali: kembali,
                    onTutup: onTutup, onTetapan: onTetapan) { d in
            isi(d)
        }
    }

    @ViewBuilder private func isi(_ d: DataWaktu) -> some View {
        let semasa = julatSemasa(d.hari, kini: d.kini, semalam: d.semalam, esok: d.esok)
        let julat = semasa.map { julatKategori(mula: $0.dari, tamat: $0.ke) }
        let kini = julat?.first { d.kini >= $0.1.dari && d.kini < $0.1.ke }
        if let semasa, let julat, let kini {
            let kat = kini.0
            let idx = Kategori.allCases.firstIndex(of: kat) ?? 0
            let seterusnya = idx + 1 < Kategori.allCases.count ? Kategori.allCases[idx + 1] : nil
            let baki = kini.1.ke.timeIntervalSince(d.kini)
            KadSemasa(waktu: semasa.waktu, kat: kat, seterusnya: seterusnya, baki: baki)
            Jubin(semasa: semasa, kat: kat, julat: kini.1)
            Jalur(semasa: semasa, julat: julat, kini: d.kini)
            SenaraiKategori(aktif: kat, julat: Dictionary(uniqueKeysWithValues: julat.map { ($0.0, $0.1) }))
        } else {
            KadLuar(sterus: julatSeterusnya(d.hari, kini: d.kini, semalam: d.semalam, esok: d.esok))
            SenaraiKategori(aktif: nil, julat: nil)
        }
    }
}

/// Kad berwarna kategori semasa: titik waktu, cip ikon, nama besar dan kiraan detik.
private struct KadSemasa: View {
    @Environment(Tema.self) private var tema
    let waktu: Waktu
    let kat: Kategori
    let seterusnya: Kategori?
    let baki: TimeInterval

    var body: some View {
        let i = warnaKategori(kat)
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Circle().fill(warnaWaktu(waktu)).frame(width: 8, height: 8)
                Text(T.teks("kat_sekarang_dalam", T.teks("waktu_\(waktu.rawValue)"))).font(Fon.kecil)
                    .foregroundStyle(tema.onSurface.opacity(0.7))
            }
            HStack(spacing: 16) {
                Image(systemName: ikonKategori(kat))
                    .font(.system(size: 26, weight: .semibold))
                    .foregroundStyle(tema.onPrimary)
                    .frame(width: 56, height: 56)
                    .background(Palet.w[i], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .accessibilityHidden(true)
                Text(kat.nama).paparan(saizAngkaBesar()).foregroundStyle(Palet.w[i])
                    .lineLimit(1).minimumScaleFactor(0.6)
                    .accessibilityAddTraits(.isHeader)
            }
            (Text(seterusnya.map { T.teks("kat_bertukar_kepada", $0.nama) } ?? T.teks("kat_tamat_dalam", T.teks("waktu_\(waktu.rawValue)")))
                .foregroundStyle(tema.onSurface.opacity(0.7))
             + Text(verbatim: " ")
             + Text(bakiTeks(baki)).fontWeight(.semibold).foregroundStyle(tema.onSurface))
                .font(Fon.badan).monospacedDigit()
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Palet.lembut[i], in: BENTUK_KAD)
        .accessibilityElement(children: .combine)
    }
}

/// Kad "Sekarang / Di luar waktu solat" (Syuruk hingga Zohor), dengan waktu seterusnya.
private struct KadLuar: View {
    @Environment(Tema.self) private var tema
    let sterus: (waktu: Waktu, mula: Date)?

    var body: some View {
        Kad(padding: 20, jarak: 8) {
            Text(T.teks("kat_sekarang")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
            Text(T.teks("kat_di_luar")).paparan(36).foregroundStyle(tema.onSurfaceVariant)
            if let sterus {
                Alir(jarak: 8, jarakBaris: 4) {
                    Text(T.teks("kat_bermula_pada", T.teks("waktu_\(sterus.waktu.rawValue)")))
                        .font(Fon.badan).foregroundStyle(tema.onSurfaceVariant)
                    Text(formatJam(sterus.mula)).font(Fon.jakarta(14, 600)).monospacedDigit()
                        .foregroundStyle(warnaWaktu(sterus.waktu))
                        .padding(.horizontal, 12).padding(.vertical, 2)
                        .background(warnaWaktuLembut(sterus.waktu), in: Capsule())
                }
                .padding(.top, 4)
            }
        }
    }
}

/// Empat jubin: Waktu, Bermula, Berakhir, Kategori ini.
private struct Jubin: View {
    let semasa: JulatSolat
    let kat: Kategori
    let julat: Julat

    var body: some View {
        let s = [
            (T.teks("kat_waktu"), T.teks("waktu_\(semasa.waktu.rawValue)"), warnaWaktu(semasa.waktu), true),
            (T.teks("kat_bermula"), formatJam(semasa.dari), Palet.seksyen("/kategori-solat"), false),
            (T.teks("kat_berakhir"), formatJam(semasa.ke), Palet.seksyen("/kategori-solat"), false),
            (T.teks("kat_kategori_ini"), "\(formatJam(julat.dari)) – \(formatJam(julat.ke))", Palet.w[warnaKategori(kat)], false),
        ]
        LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible())], spacing: 10) {
            ForEach(Array(s.enumerated()), id: \.offset) { _, t in
                JubinKad(label: t.0, nilai: t.1, warna: t.2, paparan: t.3)
            }
        }
    }
}

private struct JubinKad: View {
    @Environment(Tema.self) private var tema
    let label: String
    let nilai: String
    let warna: Color
    let paparan: Bool

    var body: some View {
        Kad(padding: 16, jarak: 6) {
            Text(label).font(Fon.jakarta(12)).foregroundStyle(tema.onSurfaceVariant)
            Group {
                if paparan { Text(nilai).paparan(20) } else { Text(nilai).angkaPaparan(20) }
            }
            .foregroundStyle(warna)
            .lineSpacing(0)
            .fixedSize(horizontal: false, vertical: true)
        }
        .accessibilityElement(children: .combine)
    }
}

/// Jalur lima kategori selebar tempoh sebenar masing-masing, dengan penanda "sekarang".
private struct Jalur: View {
    @Environment(Tema.self) private var tema
    let semasa: JulatSolat
    let julat: [(Kategori, Julat)]
    let kini: Date

    var body: some View {
        let jumlah = semasa.ke.timeIntervalSince(semasa.dari)
        let kadar = jumlah > 0 ? min(max(kini.timeIntervalSince(semasa.dari) / jumlah, 0), 1) : 0
        Kad(padding: 20) {
            GeometryReader { g in
                let ruang = g.size.width - 4 * 4
                ZStack(alignment: .leading) {
                    HStack(spacing: 4) {
                        ForEach(julat, id: \.0) { k, w in
                            let lebar = jumlah > 0 ? w.ke.timeIntervalSince(w.dari) / jumlah : 0.2
                            let aktif = kini >= w.dari && kini < w.ke
                            Capsule()
                                .fill(Palet.w[warnaKategori(k)].opacity(aktif ? 1 : 0.35))
                                .frame(width: max(6, ruang * lebar))
                        }
                    }
                    Circle().fill(tema.surfaceContainer)
                        .overlay(Circle().strokeBorder(tema.onSurface, lineWidth: 3))
                        .shadow(color: .black.opacity(0.1), radius: 1, y: 1)
                        .frame(width: 16, height: 16)
                        .offset(x: g.size.width * kadar - 8)
                }
                .frame(height: 16)
            }
            .frame(height: 16)
            HStack {
                Text(formatJam(semasa.dari))
                Spacer()
                Text(formatJam(semasa.ke))
            }
            .font(Fon.jakarta(12)).monospacedDigit().foregroundStyle(tema.onSurfaceVariant)
            .padding(.top, 12)
        }
        .accessibilityElement(children: .ignore)
    }
}

/// Lima kategori dengan huraian; yang aktif berwarna dan bertanda "Sekarang".
private struct SenaraiKategori: View {
    @Environment(Tema.self) private var tema
    let aktif: Kategori?
    let julat: [Kategori: Julat]?

    var body: some View {
        Kad(padding: 0) {
            ForEach(Array(Kategori.allCases.enumerated()), id: \.element) { n, k in
                if n > 0 { Rectangle().fill(tema.warnaPembahagi).frame(height: 1).padding(.horizontal, 16) }
                baris(k).padding(.horizontal, 16).padding(.vertical, 20)
            }
        }
    }

    private func baris(_ k: Kategori) -> some View {
        let i = warnaKategori(k)
        let nyala = k == aktif
        return HStack(alignment: .top, spacing: 16) {
            Image(systemName: ikonKategori(k))
                .font(.system(size: 18, weight: .semibold))
                .foregroundStyle(Palet.w[i])
                .frame(width: 44, height: 44)
                .background(Palet.lembut[i], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 4) {
                Alir(jarak: 12, jarakBaris: 4) {
                    Text(k.nama).paparan(18).foregroundStyle(nyala ? Palet.w[i] : tema.onSurface)
                    if nyala {
                        Text(T.teks("kat_sekarang")).font(Fon.jakarta(12, 600)).foregroundStyle(tema.onPrimary)
                            .padding(.horizontal, 10).padding(.vertical, 2)
                            .background(Palet.w[i], in: Capsule())
                    }
                    if let w = julat?[k] {
                        Text("\(formatJam(w.dari)) – \(formatJam(w.ke))").angkaPaparan(14)
                            .foregroundStyle(tema.onSurfaceVariant)
                    }
                }
                Text(huraian(k)).font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurfaceVariant)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .combine)
    }
}
