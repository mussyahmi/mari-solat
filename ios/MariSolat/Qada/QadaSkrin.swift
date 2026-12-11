import GoogleSignIn
import SwiftUI
import Teras

/*
 * Tab Qada Solat: port app/qada-solat/page.tsx web (kad log masuk, kepala dengan pil nama samaran,
 * kad baki, pil Rekod/Cabaran, rangka muat). Semua I/O dalam StorQada; logik tulen dalam Teras.
 */

// MARK: - Bantuan dikongsi (Rekod dan Cabaran)

/// Ikon cuaca setiap waktu (IKON_WAKTU web: Sunrise, Sun, SunMedium, Sunset, Moon).
func ikonQada(_ s: SolatQada) -> String {
    switch s {
    case .subuh: return "sunrise"
    case .zohor: return "sun.max"
    case .asar: return "sun.min"
    case .maghrib: return "sunset"
    case .isyak: return "moon"
    }
}

/// Indeks palet waktu (WARNA_WAKTU), sama dengan grid waktu Hari ini.
func indeksQada(_ s: SolatQada) -> Int { indeksWaktu(Waktu(rawValue: s.rawValue) ?? .subuh) }

/// Nama waktu yang dipaparkan ("Subuh").
func namaQada(_ s: SolatQada) -> String { T.teks("waktu_\(s.rawValue)") }

/// Cip ikon waktu bersaiz 36 (CipWaktu kecil web).
struct CipWaktuQada: View {
    let solat: SolatQada
    var body: some View {
        let i = indeksQada(solat)
        CipIkon(ikonQada(solat), warna: Palet.w[i], lembut: Palet.lembut[i], saiz: 36, saizIkon: 16)
    }
}

/// `formatMalayDate` web: "9 Dis 2026" / "9 Dec 2026", tarikh Gregorian dalam zon peranti.
func tarikhQada(_ d: Date) -> String {
    let c = kalendarTempatan.dateComponents([.year, .month, .day], from: d)
    return "\(c.day!) \(T.teks("nama_bulan_pendek.\(c.month! - 1)")) \(c.year!)"
}

/// `formatMalayDateTime` web: "9 Dis, 1:05 PM", waktu tempatan peranti (Gregorian); nil jika ISO tidak sah.
func masaQada(_ iso: String) -> String? {
    let f = ISO8601DateFormatter()
    f.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
    guard let d = f.date(from: iso) ?? ISO8601DateFormatter().date(from: iso) else { return nil }
    let c = kalendarTempatan.dateComponents([.month, .day, .hour, .minute], from: d)
    let h = c.hour!, jam = h % 12 == 0 ? 12 : h % 12
    return "\(c.day!) \(T.teks("nama_bulan_pendek.\(c.month! - 1)")), \(jam):\(String(format: "%02d", c.minute!)) \(h < 12 ? "AM" : "PM")"
}

/// "subuh, zohor" → "Subuh, Zohor" (`capitalize` web).
func namaDikemaskini(_ s: String) -> String {
    s.split(separator: ",").map { bhg in
        let k = bhg.trimmingCharacters(in: .whitespaces)
        return SolatQada(rawValue: k).map(namaQada) ?? k.capitalized
    }.joined(separator: ", ")
}

/// Butang bulat kecil (−/+) dengan kawasan sentuh 44pt.
struct ButangBulatQada: View {
    @Environment(\.isEnabled) private var aktif
    let simbol: String
    let label: String
    let warna: Color
    let latar: Color
    var saiz: CGFloat = 36
    let aksi: () -> Void

    var body: some View {
        Button(action: aksi) {
            Image(systemName: simbol)
                .font(.system(size: saiz * 0.4, weight: .semibold))
                .foregroundStyle(warna)
                .frame(width: saiz, height: saiz)
                .background(latar, in: Circle())
                .opacity(aktif ? 1 : 0.35)
                .frame(width: max(saiz, 44), height: max(saiz, 44))
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

enum TabQada: Hashable { case rekod, cabaran }

// MARK: - Skrin

struct QadaSkrin: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    @Environment(StorQada.self) private var qada
    @Environment(ProfilAkaun.self) private var profil
    @Environment(\.accessibilityReduceMotion) private var kurangGerak
    @Environment(\.scenePhase) private var fasaApl
    /// Bila berubah, tatal ke atas (ketik semula tab Qada).
    var keAtas = 0
    /// Buka pemilih nama samaran (dibentangkan oleh Kerangka).
    let onSamaran: () -> Void

    @State private var tab: TabQada = .rekod
    @State private var bulan = pilihanBulan(kini: Date()).first ?? "2026-04"
    @State private var ubahBaki = false
    /// uid yang muat pertamanya sudah selesai; sebelum itu rangka dipaparkan.
    @State private var dimuatUntuk: String?
    @State private var sedangMasuk = false
    @State private var ralatMasuk = false
    @State private var tost: String?
    @State private var tugasTost: Task<Void, Never>?

    var body: some View {
        let uid = akaun.pengguna?.uid
        SkrolTab(keAtas: keAtas) {
            if uid == nil {
                KadMasukQada(sedang: sedangMasuk, ralat: ralatMasuk, onMasuk: masuk)
            } else if qada.rekodDimuat {
                kandungan
            } else if dimuatUntuk != uid || qada.memuat {
                RangkaQada()
            } else if let uid {
                // Muat gagal: stor tidak menulis sehingga muat berjaya, jadi tiada kawalan (bukan baki sifar).
                GagalMuatQada { Task { await qada.muat(uid: uid) } }
            }
        }
        // Tatal menutup papan kekunci baki; hilang fokus itu menyimpan nombor yang ditaip (RekodQadaTab).
        .scrollDismissesKeyboard(.immediately)
        .overlay(alignment: .bottom) {
            if let tost {
                Text(tost)
                    .font(Fon.jakarta(14, 500))
                    .foregroundStyle(tema.onSurface)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 20).padding(.vertical, 12)
                    .permukaanKaca(RoundedRectangle(cornerRadius: 24, style: .continuous))
                    .padding(.horizontal, 16)
                    .padding(.bottom, 16)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .accessibilityAddTraits(.updatesFrequently)
            }
        }
        // Setiap kali tab muncul dan bila uid bertukar: dengar dokumen Qada secara langsung, supaya
        // perubahan di web atau telefon lain kelihatan dalam satu dua saat.
        .task(id: uid) {
            guard let uid else { return }
            await qada.muat(uid: uid)
            if akaun.pengguna?.uid == uid { dimuatUntuk = uid }
        }
        // Tab lain dipilih: berhenti mendengar (dipasang semula bila tab ini muncul).
        .onDisappear { qada.henti() }
        // Apl kembali aktif dengan tab ini terbuka: pasang semula pendengar. Kawalan dimatikan sehingga
        // pelayan menjawab, supaya rekod lapuk dari sebelum apl digantung tidak ditimpa ke atas log di
        // web atau telefon lain. Data yang dimuat kekal dipaparkan (tiada rangka).
        .onChange(of: fasaApl) { _, f in
            guard f == .active, let uid else { return }
            Task { await qada.muat(uid: uid) }
        }
        .onChange(of: uid) { _, _ in
            // Akaun bertukar atau log keluar: rangka sehingga data akaun ini dimuat (bukan sifar dahulu).
            dimuatUntuk = nil
            ubahBaki = false
            tab = .rekod
        }
        .onChange(of: qada.ralat, initial: true) { _, k in
            guard let k else { return }
            qada.ralat = nil
            tunjukTost(T.teks(k), saat: 6)
        }
        .onChange(of: qada.berjaya, initial: true) { _, s in
            guard let s else { return }
            qada.berjaya = nil
            tunjukTost(s, saat: 3)
        }
    }

    @ViewBuilder private var kandungan: some View {
        let sibuk = qada.memuat || qada.menyimpan
        KepalaQada(samaran: profil.samaran ?? qada.samaran) {
            profil.bukaSamaran()
            onSamaran()
        }
        KadBakiQada(rekod: qada.rekod, cabaranSaya: qada.cabaranSaya, sibuk: sibuk,
                    bahasa: tema.tetapan.bahasa) { d in Task { await qada.ubahKadar(d) } }
        PilSegmen(pilihan: [(TabQada.rekod, T.teks("qada_tab_rekod")), (.cabaran, T.teks("qada_tab_cabaran"))],
                  terpilih: tab) { tab = $0 }
            .fixedSize()
            .padding(.top, 24)
        switch tab {
        case .rekod:
            // Dikira semula setiap minit: selepas tengah malam kad "hari ini" dan Batal tidak lagi
            // memaparkan log semalam walaupun skrin terbuka tanpa sentuhan.
            TimelineView(.everyMinute) { masa in
                RekodQadaTab(
                    rekod: qada.rekod, hariIni: tarikhTempatan(masa.date), sibuk: sibuk, ubahBaki: $ubahBaki,
                    onSatu: { s, d in Task { await qada.qadaSatu(s, delta: d) } },
                    onBatal: { Task { await qada.batal() } },
                    onUbahKira: { s, n in Task { await qada.ubahKira(s, nilai: n) } },
                    onTambahKira: { s, d in Task { await qada.tambahKira(s, delta: d) } },
                    onMenaip: { qada.aturMenaip($0) }
                )
            }
            .padding(.top, 8)
        case .cabaran:
            CabaranQadaTab(
                cabaranSaya: qada.cabaranSaya,
                bersama: qada.bulanBersama == bulan ? qada.bersama : nil,
                memuatBersama: qada.memuatBersama, bulan: $bulan,
                muatBersama: { b in await qada.muatBersama(bulan: b) }
            )
            .padding(.top, 8)
        }
    }

    private func masuk() {
        guard !sedangMasuk else { return }
        sedangMasuk = true
        ralatMasuk = false
        Task {
            defer { sedangMasuk = false }
            do { try await akaun.masukGoogle() }
            catch let e as GIDSignInError where e.code == .canceled { }
            catch {
                print("QadaSkrin: masuk gagal: \(error)")
                ralatMasuk = true
            }
        }
    }

    private func tunjukTost(_ s: String, saat: Double) {
        tugasTost?.cancel()
        withAnimation(kurangGerak ? nil : .easeOut(duration: 0.2)) { tost = s }
        tugasTost = Task {
            try? await Task.sleep(for: .seconds(saat))
            if !Task.isCancelled { withAnimation(kurangGerak ? nil : .easeIn(duration: 0.2)) { tost = nil } }
        }
    }
}

// MARK: - Gagal muat

/// Muat pertama gagal: tajuk, sebab dan Cuba lagi, tanpa baki atau kawalan.
private struct GagalMuatQada: View {
    @Environment(Tema.self) private var tema
    let onCubaLagi: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(T.teks("qada_tajuk")).paparan(36).accessibilityAddTraits(.isHeader)
            Text(T.teks("qada_gagal_muat")).foregroundStyle(tema.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
            ButangPil(label: T.teks("data_cuba_lagi"), aksi: onCubaLagi)
        }
    }
}

// MARK: - Belum log masuk

/// Kad log masuk web: cip lima waktu, tajuk, huraian, butang Google dan nota peribadi.
private struct KadMasukQada: View {
    @Environment(Tema.self) private var tema
    let sedang: Bool
    let ralat: Bool
    let onMasuk: () -> Void

    var body: some View {
        Kad(padding: 24) {
            HStack(spacing: 8) {
                ForEach(SolatQada.allCases, id: \.self) { CipWaktuQada(solat: $0) }
            }
            .accessibilityHidden(true)
            Text(T.teks("qada_jejak_tajuk")).paparan(36)
                .accessibilityAddTraits(.isHeader)
                .padding(.top, 24)
            Text(T.teks("qada_jejak_huraian")).font(Fon.jakarta(18)).lineSpacing(6)
                .foregroundStyle(tema.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.top, 12)
            if ralat {
                Text(T.teks("tetapan_log_masuk_gagal")).font(Fon.kecil).foregroundStyle(tema.error)
                    .padding(.top, 16)
            }
            ButangPil(label: T.teks(sedang ? "jejak_masuk_sedang" : "jejak_masuk"), aksi: onMasuk)
                .disabled(sedang)
                .padding(.top, 24)
            Text(T.teks("qada_rekod_peribadi")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                .padding(.top, 16)
        }
    }
}

// MARK: - Kepala

/// Tajuk halaman dan pil nama samaran (ketik untuk menukar).
private struct KepalaQada: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    let samaran: String
    let onSamaran: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 16) {
            Text(T.teks("qada_tajuk")).paparan(36)
                .accessibilityAddTraits(.isHeader)
                .frame(maxWidth: .infinity, alignment: .leading)
            Button(action: onSamaran) {
                HStack(spacing: 8) {
                    avatar
                    Text(verbatim: samaran).font(Fon.jakarta(14, 500)).foregroundStyle(tema.onSurface)
                        .lineLimit(1)
                }
                .padding(.leading, 6).padding(.trailing, 14)
                .frame(minHeight: 44)
                .background(tema.surfaceVariant, in: Capsule())
                .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(T.teks("qada_nama_samaran")), \(samaran)")
        }
        .padding(.bottom, 8)
    }

    @ViewBuilder private var avatar: some View {
        let u = akaun.pengguna
        let huruf = (u?.displayName ?? u?.email)?.trimmingCharacters(in: .whitespaces).first.map { String($0).uppercased() }
        Group {
            if let huruf {
                Text(huruf).font(Fon.jakarta(14, 600)).foregroundStyle(tema.onPrimary)
                    .frame(width: 32, height: 32).background(tema.primary, in: Circle())
            } else {
                Image(systemName: "person").font(.system(size: 14, weight: .medium))
                    .foregroundStyle(tema.onPrimaryContainer)
                    .frame(width: 32, height: 32).background(tema.primaryContainer, in: Circle())
            }
        }
        .accessibilityHidden(true)
    }
}

// MARK: - Kad baki

/// Jawapan utama skrin: baki qada, dengan kadar harian, streak dan anggaran siap sebaris di bawahnya.
struct KadBakiQada: View {
    @Environment(Tema.self) private var tema
    let rekod: RekodQada
    let cabaranSaya: PesertaCabaran?
    let sibuk: Bool
    let bahasa: String
    let onKadar: (Int) -> Void

    var body: some View {
        let jumlah = rekod.kira.jumlah
        let anggaran = anggaranSiap(jumlah: jumlah, kadar: rekod.kadarHarian, bahasa: bahasa, kini: Date())
        let lembut = tema.onPrimaryContainer.opacity(0.8)
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .bottom, spacing: 16) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(T.teks("qada_baki_qada")).font(Fon.jakarta(14, 500)).foregroundStyle(lembut)
                    Text(verbatim: "\(jumlah)").angkaPaparan(48).foregroundStyle(tema.primary)
                }
                .accessibilityElement(children: .combine)
                Spacer(minLength: 0)
                Text(T.teks(jumlah == 0 ? "qada_tiada_baki" : "qada_solat_lagi"))
                    .font(Fon.kecil).foregroundStyle(lembut)
                    .multilineTextAlignment(.trailing)
                    .padding(.bottom, 6)
            }
            if jumlah > 0 || cabaranSaya != nil || anggaran != nil {
                HStack(spacing: 0) {
                    lajur(ikon: "calendar.badge.checkmark", i: 5, label: T.teks("qada_kadar_harian")) {
                        HStack(spacing: 2) {
                            ButangBulatQada(simbol: "minus", label: T.teks("qada_kurang_kadar"), warna: Palet.w[5],
                                            latar: tema.surfaceVariant, saiz: 26) { onKadar(-1) }
                                .disabled(sibuk || rekod.kadarHarian <= 1)
                            Text(verbatim: "\(rekod.kadarHarian)").angkaPaparan(20).foregroundStyle(Palet.w[5])
                                .frame(minWidth: 20)
                            ButangBulatQada(simbol: "plus", label: T.teks("qada_tambah_kadar"), warna: Palet.w[5],
                                            latar: tema.surfaceVariant, saiz: 26) { onKadar(1) }
                                .disabled(sibuk)
                        }
                        .frame(height: 28)
                    }
                    pemisah
                    let streak = cabaranSaya?.streak ?? rekod.streak
                    lajur(ikon: "flame", i: 4, label: T.teks("qada_streak")) {
                        HStack(alignment: .firstTextBaseline, spacing: 4) {
                            Text(verbatim: "\(streak)").angkaPaparan(20).foregroundStyle(Palet.w[4])
                            Text(T.teks(streak == 1 ? "qada_hari.one" : "qada_hari.other"))
                                .font(Fon.jakarta(12)).foregroundStyle(lembut)
                        }
                        .frame(height: 28)
                    }
                    .accessibilityElement(children: .combine)
                    pemisah
                    lajur(ikon: "calendar", i: 0, label: T.teks("qada_anggaran_selesai")) {
                        if let a = anggaran {
                            VStack(spacing: 4) {
                                HStack(alignment: .firstTextBaseline, spacing: 4) {
                                    Text(verbatim: "\(a.nilai)").angkaPaparan(20).foregroundStyle(Palet.w[0])
                                    Text(verbatim: a.unit).font(Fon.jakarta(12)).foregroundStyle(lembut)
                                }
                                .frame(height: 28)
                                Text(verbatim: tarikhQada(a.tarikh)).font(Fon.jakarta(11)).foregroundStyle(lembut)
                                    .lineLimit(1).fixedSize()
                            }
                            .accessibilityElement(children: .ignore)
                            .accessibilityLabel("\(a.label), \(tarikhQada(a.tarikh))")
                        } else {
                            Text(verbatim: "-").font(Fon.kecil).foregroundStyle(lembut).frame(height: 28)
                        }
                    }
                }
                .padding(.vertical, 12)
                .background(tema.surfaceContainer.opacity(0.6), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                .padding(.top, 16)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(tema.primaryContainer, in: BENTUK_KAD)
    }

    private var pemisah: some View {
        Rectangle().fill(tema.onPrimaryContainer.opacity(0.15)).frame(width: 1).padding(.vertical, 2)
    }

    private func lajur<Isi: View>(ikon: String, i: Int, label: String, @ViewBuilder isi: () -> Isi) -> some View {
        VStack(spacing: 6) {
            HStack(spacing: 4) {
                Image(systemName: ikon).font(.system(size: 10, weight: .semibold)).foregroundStyle(Palet.w[i])
                    .accessibilityHidden(true)
                Text(label).font(Fon.jakarta(11)).foregroundStyle(tema.onPrimaryContainer.opacity(0.8))
                    .lineLimit(1).minimumScaleFactor(0.8)
            }
            isi()
        }
        .frame(maxWidth: .infinity, alignment: .top)
        .padding(.horizontal, 4)
    }
}

// MARK: - Rangka muat

/// Rangka muat (RangkaMuat web), blok demi blok dengan susun atur log masuk: tajuk dan pil
/// samaran, kad baki (tanpa jalur statistik), pil tab, tajuk "Baki mengikut waktu" dan butang,
/// dua baris nota, dan kad lima baris.
struct RangkaQada: View {
    @Environment(Tema.self) private var tema

    var body: some View {
        let batang = tema.surfaceVariant
        let atasAksen = tema.surfaceContainer.opacity(0.6)
        VStack(alignment: .leading, spacing: 16) {
            HStack(alignment: .top, spacing: 16) {
                Text(T.teks("qada_tajuk")).paparan(36).frame(maxWidth: .infinity, alignment: .leading)
                Capsule().fill(batang).frame(width: 144, height: 44)
            }
            .padding(.bottom, 8)
            HStack(alignment: .bottom, spacing: 16) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(T.teks("qada_baki_qada")).font(Fon.jakarta(14, 500))
                        .foregroundStyle(tema.onPrimaryContainer.opacity(0.8))
                    RoundedRectangle(cornerRadius: 12, style: .continuous).fill(atasAksen).frame(width: 40, height: 52)
                }
                Spacer(minLength: 0)
                Capsule().fill(atasAksen).frame(width: 144, height: 14).padding(.bottom, 8)
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(tema.primaryContainer, in: BENTUK_KAD)
            HStack(spacing: 0) {
                ForEach(["qada_tab_rekod", "qada_tab_cabaran"], id: \.self) { k in
                    Text(T.teks(k)).font(Fon.jakarta(14, 600)).padding(.horizontal, 16).padding(.vertical, 8).hidden()
                }
            }
            .padding(4)
            .background(batang, in: Capsule())
            .padding(.top, 24)
            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 12) {
                    Text(T.teks("qada_baki_mengikut_waktu")).paparan(24).frame(maxWidth: .infinity, alignment: .leading)
                    Text(T.teks("qada_ubah_baki")).font(Fon.jakarta(14, 500)).padding(.horizontal, 20)
                        .frame(minHeight: 44).hidden().background(batang, in: Capsule())
                }
                VStack(alignment: .leading, spacing: 6) {
                    Capsule().fill(batang).frame(maxWidth: .infinity).frame(height: 14)
                    GeometryReader { g in Capsule().fill(batang).frame(width: g.size.width * 0.4, height: 14) }
                        .frame(height: 14)
                }
                .padding(.vertical, 3)
                Kad(padding: 0) {
                    ForEach(Array(SolatQada.allCases.enumerated()), id: \.offset) { i, _ in
                        if i > 0 { Rectangle().fill(tema.warnaPembahagi).frame(height: 1) }
                        HStack(spacing: 12) {
                            Circle().fill(batang).frame(width: 36, height: 36)
                            Capsule().fill(batang).frame(width: 64, height: 16)
                            Spacer(minLength: 0)
                            Capsule().fill(batang).frame(width: 48, height: 24)
                        }
                        .padding(.vertical, 12)
                    }
                    .padding(.horizontal, 16)
                }
                .padding(.top, 8)
            }
            .padding(.top, 8)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(T.teks("qada_memuat"))
    }
}

// MARK: - Pratonton

#if DEBUG
/// Tema untuk pratonton, tanpa menyentuh tetapan sebenar.
@MainActor func temaPratonton() -> Tema {
    Tema(stor: StorTetapan(defaults: UserDefaults(suiteName: "pratonton-qada")!))
}

let REKOD_CONTOH = RekodQada(
    kira: KiraQada(subuh: 120, zohor: 98, asar: 87, maghrib: 40, isyak: 66), kadarHarian: 3,
    jumlahAwal: 0, streak: 4, logTerakhir: tarikhTempatan(Date()), solatDikemaskini: "subuh, zohor",
    masaDikemaskini: "2026-12-09T05:12:00.000Z", logHariIni: KiraQada(subuh: 1, zohor: 1),
    sebelumLog: KiraQada(subuh: 121, zohor: 99, asar: 87, maghrib: 40, isyak: 66))

#Preview("Kad baki") {
    VStack {
        KadBakiQada(rekod: REKOD_CONTOH, cabaranSaya: nil, sibuk: false, bahasa: "ms") { _ in }
        KadBakiQada(rekod: .baharu, cabaranSaya: nil, sibuk: false, bahasa: "ms") { _ in }
    }
    .padding(16)
    .environment(temaPratonton())
}

#Preview("Rangka") {
    ScrollView { RangkaQada().padding(16) }.environment(temaPratonton())
}
#endif
