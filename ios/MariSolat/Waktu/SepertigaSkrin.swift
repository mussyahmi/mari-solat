import SwiftUI
import Teras

/// Warna cip nombor setiap langkah kiraan (WARNA_LANGKAH web), bergilir supaya bersebelahan berbeza.
private let WARNA_LANGKAH = [5, 0, 1, 3]

private enum Keadaan { case sebelum, berlangsung, tamat }

/// Skrin Satu Pertiga Malam (app/satu-pertiga-malam/page.tsx web): kad kiraan detik bertema malam, jubin
/// ringkasan dan penerangan kiraan. Dibuka dari Hari ini atau Lagi, di dalam tab yang sama.
struct SepertigaSkrin: View {
    let onTutup: () -> Void
    var kembali = "tab_hari_ini"
    let onTetapan: () -> Void

    // Malam dikira dengan saat skrin dibuka dan dibekukan; keadaan dan kiraan guna jam hidup.
    @State private var dibukaPada = Date()
    @State private var malamBeku: Malam?

    var body: some View {
        RangkaWaktu(tajuk: T.teks("sp_tajuk"), lede: T.teks("sp_lede"), awalan: "sp", kembali: kembali,
                    onTutup: onTutup, onTetapan: onTetapan) { d in
            isi(d)
        }
    }

    @ViewBuilder private func isi(_ d: DataWaktu) -> some View {
        let m = malamBeku ?? sepertigaMalam(d.hari, kini: dibukaPada, semalam: d.semalam, esok: d.esok)
        let keadaan: Keadaan = d.kini < m.dari ? .sebelum : d.kini < m.subuh ? .berlangsung : .tamat
        KadMalam(m: m, kini: d.kini, keadaan: keadaan)
        Butiran(m: m)
            .task { if malamBeku == nil { malamBeku = m } }
    }
}

/// Kad kiraan detik: gradien w6 ke w1 lembut, cip bulan, julat, kiraan, ayat keadaan dan jalur malam.
private struct KadMalam: View {
    @Environment(Tema.self) private var tema
    let m: Malam
    let kini: Date
    let keadaan: Keadaan

    var body: some View {
        let tajuk = keadaan == .berlangsung ? "sp_berakhir_dalam" : keadaan == .tamat ? "sp_telah_berlalu" : "sp_bermula_dalam"
        let ayat = keadaan == .berlangsung ? "sp_sedang_berjalan" : keadaan == .tamat ? "sp_telah_berakhir" : "sp_sehingga_masuk"
        let baki = keadaan == .tamat ? 0 : (keadaan == .berlangsung ? m.subuh : m.dari).timeIntervalSince(kini)
        VStack(alignment: .leading, spacing: 16) {
            Alir(jarak: 12, jarakBaris: 12) {
                HStack(spacing: 12) {
                    Image(systemName: "moon.stars")
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundStyle(tema.onPrimary)
                        .frame(width: 44, height: 44)
                        .background(Palet.w[0], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .accessibilityHidden(true)
                    Text(T.teks(tajuk)).paparan(24).accessibilityAddTraits(.isHeader)
                }
                Text("\(formatJamRingkas(m.dari)) – \(formatJamRingkas(m.subuh)) AM")
                    .font(Fon.jakarta(14, 600)).monospacedDigit().foregroundStyle(Palet.w[0])
                    .padding(.horizontal, 12).padding(.vertical, 4)
                    .background(tema.surfaceContainer.opacity(0.8), in: Capsule())
            }
            KiraTurun(saat: baki, warna: keadaan == .tamat ? Palet.w[5].opacity(0.4)
                                          : keadaan == .berlangsung ? Palet.w[0] : Palet.w[5])
            Text(T.teks(ayat)).font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurface.opacity(0.7))
            Jalur(m: m, kini: kini, keadaan: keadaan).padding(.top, 8)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(LinearGradient(colors: [Palet.lembut[5], Palet.lembut[0]], startPoint: .topLeading, endPoint: .bottomTrailing), in: BENTUK_KAD)
    }
}

/// Kiraan jam / minit / saat; jam disorok bila sifar (KiraTurun web).
private struct KiraTurun: View {
    @Environment(Tema.self) private var tema
    let saat: TimeInterval
    let warna: Color

    var body: some View {
        let s = max(Int(saat), 0)
        let unit: [(String, String)] =
            (s >= 3600 ? [(String(format: "%02d", s / 3600), T.teks("sp_jam"))] : [])
            + [(String(format: "%02d", (s % 3600) / 60), T.teks("sp_minit")),
               (String(format: "%02d", s % 60), T.teks("sp_saat"))]
        HStack(alignment: .top, spacing: 12) {
            ForEach(unit, id: \.1) { nilai, label in
                VStack(spacing: 6) {
                    Text(nilai).angkaPaparan(saizAngkaBesar()).foregroundStyle(warna).lineLimit(1)
                    Text(label).font(Fon.jakarta(12)).foregroundStyle(tema.onSurface.opacity(0.6))
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(unit.map { "\($0.0) \($0.1)" }.joined(separator: " "))
    }
}

/// Jalur malam: Maghrib ke Subuh, sepertiga terakhir diwarnakan, penanda "sekarang" selagi malam belum tamat.
private struct Jalur: View {
    @Environment(Tema.self) private var tema
    let m: Malam
    let kini: Date
    let keadaan: Keadaan

    var body: some View {
        let julat = m.subuh.timeIntervalSince(m.maghrib)
        let kadarMula = julat > 0 ? m.dari.timeIntervalSince(m.maghrib) / julat : 0
        let kadarKini = julat > 0 ? min(max(kini.timeIntervalSince(m.maghrib) / julat, 0), 1) : 0
        VStack(spacing: 8) {
            GeometryReader { g in
                ZStack(alignment: .leading) {
                    Capsule().fill(tema.surfaceContainer.opacity(0.8)).frame(height: 12)
                    Capsule().fill(Palet.w[0]).frame(height: 12)
                        .padding(.leading, g.size.width * kadarMula)
                    if keadaan != .tamat {
                        Circle().fill(tema.surfaceContainer)
                            .overlay(Circle().strokeBorder(Palet.w[5], lineWidth: 3))
                            .shadow(color: .black.opacity(0.1), radius: 1, y: 1)
                            .frame(width: 16, height: 16)
                            .offset(x: g.size.width * kadarKini - 8)
                    }
                }
                .frame(height: 16)
            }
            .frame(height: 16)
            HStack(alignment: .top, spacing: 8) {
                Text(T.teks("waktu_maghrib"))
                Spacer(minLength: 0)
                Text(T.teks("sp_terakhir_bermula", formatJamRingkas(m.dari))).fontWeight(.semibold)
                    .foregroundStyle(Palet.w[0]).multilineTextAlignment(.center)
                Spacer(minLength: 0)
                Text(T.teks("waktu_subuh"))
            }
            .font(Fon.jakarta(12)).foregroundStyle(tema.onSurface.opacity(0.7))
        }
        .accessibilityElement(children: .ignore)
    }
}

/// Empat jubin ringkasan, "Cara ia dikira", dan dua kad penerangan, ikut nilai malam ini.
private struct Butiran: View {
    @Environment(Tema.self) private var tema
    let m: Malam

    var body: some View {
        let malamMin = Int((m.subuh.timeIntervalSince(m.maghrib) / 60).rounded())
        let pertigaMin = Int((m.subuh.timeIntervalSince(m.maghrib) / 3 / 60).rounded())
        let (mJ, mM, pJ, pM) = (malamMin / 60, malamMin % 60, pertigaMin / 60, pertigaMin % 60)
        let maghrib = formatJam(m.maghrib), subuh = formatJam(m.subuh)
        let tengah = m.maghrib.addingTimeInterval(m.subuh.timeIntervalSince(m.maghrib) / 2)

        LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible())], spacing: 10) {
            jubin(T.teks("waktu_maghrib"), maghrib, warnaWaktu(.maghrib), warnaWaktuLembut(.maghrib))
            jubin(T.teks("waktu_subuh"), subuh, warnaWaktu(.subuh), warnaWaktuLembut(.subuh))
            jubin(T.teks("sp_tempoh_malam"), T.teks("sp_tempoh", mJ, mM), Palet.w[5], Palet.lembut[5])
            jubin(T.teks("sp_satu_pertiga"), T.teks("sp_tempoh", pJ, pM), Palet.w[1], Palet.lembut[1])
        }

        Kad(padding: 20) {
            Text(T.teks("sp_cara_dikira")).paparan(24).accessibilityAddTraits(.isHeader)
            teksSorot(T.teks("sp_pengenalan", T.teks("sp_kata_maghrib"), T.teks("sp_kata_subuh")),
                      [(T.teks("sp_kata_maghrib"), Palet.w[3]), (T.teks("sp_kata_subuh"), Palet.w[0])])
                .font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurfaceVariant)
                .padding(.top, 12)
            Text(T.teks("sp_langkah_tajuk")).paparan(18).padding(.top, 28).accessibilityAddTraits(.isHeader)
            let langkah: [(String, String)] = [
                (T.teks("sp_l1_tajuk"), T.teks("sp_l1_teks", maghrib, subuh)),
                (T.teks("sp_l2_tajuk"), T.teks("sp_l2_teks", subuh, maghrib, mJ, mM)),
                (T.teks("sp_l3_tajuk"), T.teks("sp_l3_teks", pJ, pM)),
                (T.teks("sp_l4_tajuk"), T.teks("sp_l4_teks", subuh, pJ, pM, formatJamRingkas(m.dari))),
            ]
            VStack(spacing: 0) {
                ForEach(Array(langkah.enumerated()), id: \.offset) { i, l in
                    if i > 0 { Rectangle().fill(tema.warnaPembahagi).frame(height: 1) }
                    let w = WARNA_LANGKAH[i % WARNA_LANGKAH.count]
                    HStack(alignment: .top, spacing: 16) {
                        Text(verbatim: "\(i + 1)").angkaPaparan(18).foregroundStyle(Palet.w[w])
                            .frame(width: 40, height: 40)
                            .background(Palet.lembut[w], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                            .accessibilityHidden(true)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(l.0).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                            Text(l.1).font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurfaceVariant)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .padding(.top, i == 0 ? 4 : 16).padding(.bottom, i == langkah.count - 1 ? 0 : 16)
                    .accessibilityElement(children: .combine)
                }
            }
            .padding(.top, 12)
        }

        kadInfo(ikon: "clock", i: 5, tajuk: T.teks("sp_bukan_tengah_malam")) {
            teksSorot(T.teks("sp_tengah_malam", formatJamRingkas(tengah)), [(formatJamRingkas(tengah), Palet.w[5])], tebal: .semibold, terakhir: true)
        }
        kadInfo(ikon: "sparkles", i: 0, tajuk: T.teks("sp_kenapa_disebut")) {
            Text(T.teks("sp_sebab"))
        }

        Text(T.teks("sp_sumber")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant).padding(.horizontal, 4)
    }

    private func jubin(_ label: String, _ nilai: String, _ warna: Color, _ lembut: Color) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(nilai).angkaPaparan(24).foregroundStyle(warna).lineLimit(1).minimumScaleFactor(0.7)
            Text(label).font(Fon.jakarta(12)).foregroundStyle(tema.onSurface.opacity(0.7))
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(lembut, in: BENTUK_KAD)
        .accessibilityElement(children: .combine)
    }

    private func kadInfo<Isi: View>(ikon: String, i: Int, tajuk: String, @ViewBuilder isi: @escaping () -> Isi) -> some View {
        Kad(padding: 20) {
            CipIkon(ikon, i: i)
            Text(tajuk).paparan(18).padding(.top, 16).accessibilityAddTraits(.isHeader)
            isi().font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurfaceVariant).padding(.top, 8)
        }
    }
}
