import SwiftUI
import Teras

/// (tahun, bulan, hari) bagi "yyyy-MM-dd".
func bahagian(_ s: String) -> (Int, Int, Int) {
    let p = s.split(separator: "-").compactMap { Int($0) }
    return p.count == 3 ? (p[0], p[1], p[2]) : (1970, 1, 1)
}

/// Hari dalam minggu: 0 = Ahad.
func hariMinggu(_ s: String) -> Int {
    let (y, m, d) = bahagian(s)
    guard let t = kalendarMYT.date(from: DateComponents(year: y, month: m, day: d, hour: 12)) else { return 0 }
    return kalendarMYT.component(.weekday, from: t) - 1
}

/// Huruf hari (TextStyle.NARROW Android) mengikut bahasa aplikasi.
func hurufHari(_ s: String, bahasa: String) -> String {
    let f = DateFormatter()
    f.locale = Locale(identifier: bahasa)
    let simbol = f.veryShortStandaloneWeekdaySymbols ?? []
    let i = hariMinggu(s)
    return simbol.indices.contains(i) ? simbol[i] : ""
}

/// Senarai tarikh dari `dari` hingga `hingga` (inklusif).
func senaraiHari(_ dari: String, _ hingga: String) -> [String] {
    var hasil: [String] = []
    var s = dari
    while s <= hingga { hasil.append(s); s = tambahHari(s, 1) }
    return hasil
}

private struct KunciPantau: Hashable {
    let uid: String?
    let tahun: Substring
    let cubaan: Int
}

/**
 * Jejak Ibadah (port JejakSkrin Android, sepadan dengan /amalan web): log masuk Google, jalur 30
 * hari, kad ringkasan, solat, zikir, Quran dengan baki dan penanda, serta amalan sendiri.
 */
struct JejakSkrin: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    @Environment(StorUzur.self) private var uzur
    @Environment(\.scenePhase) private var fasaApl
    let onBukaQada: () -> Void
    @State private var model = JejakModel()
    @State private var tunjukGagal = false
    @State private var tugasGagal: Task<Void, Never>?
    @State private var tab = "hariIni"
    @State private var borang: TargetBorang?
    @State private var sahPadam: Amalan?
    /// Bertambah apabila hari dipilih dari Ringkasan, supaya Hari ini dibuka tatal ke atas.
    @State private var keAtas = 0

    var body: some View {
        let t = tema.tetapan
        SkrolTab(keAtas: keAtas) {
            if akaun.pengguna == nil {
                KadMasuk(sedang: model.sedangMasuk, ralat: model.ralatMasuk) { model.masukGoogle(akaun) }
            } else {
                TajukHalaman(tajuk: T.teks("jejak_tajuk"), lede: T.teks("jejak_subtajuk")) { butangTambah }
                if let d = model.data, !d.memuat {
                    if d.gagal {
                        VStack(alignment: .leading, spacing: 16) {
                            Text(T.teks("jejak_gagal_muat")).foregroundStyle(tema.error)
                            ButangPil(label: T.teks("data_cuba_lagi")) { model.cubaLagi() }
                        }
                    } else {
                        Kandungan(model: model, d: d, bahasa: t.bahasa, uzur: uzur.senarai, tab: $tab,
                                  onUbah: { borang = TargetBorang(asal: $0) }, onPadam: { sahPadam = $0 },
                                  onBukaQada: onBukaQada, onKeAtas: { keAtas += 1 })
                    }
                } else {
                    ProgressView().tint(tema.primary).frame(maxWidth: .infinity).padding(32)
                }
            }
        }
        .overlay(alignment: .bottom) {
            if tunjukGagal {
                Text(model.argToast.map { T.teks(model.kunciGagal, $0) } ?? T.teks(model.kunciGagal))
                    .font(Fon.jakarta(14, 500))
                    .foregroundStyle(tema.onSurface)
                    .padding(.horizontal, 20).padding(.vertical, 12)
                    .permukaanKaca(Capsule())
                    .padding(.bottom, model.tostBuatAsal == nil ? 16 : 84)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .task(id: KunciPantau(uid: akaun.pengguna?.uid, tahun: model.hariIni.prefix(4), cubaan: model.cubaan)) {
            await model.pantau(uid: akaun.pengguna?.uid, bahasa: t.bahasa)
        }
        // Qada automatik: sekali setiap kali Jejak dibuka (log masuk).
        .task(id: akaun.pengguna?.uid) { await model.selaraskanQada() }
        .task(id: "\(t.zon ?? "")|\(model.hariIni)") { await model.muatHijri(zon: t.zon) }
        .task(id: "\(t.zon ?? "")|\(model.dipilih)") { await model.muatMasa(zon: t.zon) }
        .sheet(item: $borang) { b in
            BorangAmalan(
                asal: b.asal, hariIni: model.hariIni,
                onSimpan: { await model.simpanAmalan($0, asal: b.asal) },
                onPadam: b.asal.flatMap { bolehPadam($0) ? $0 : nil }.map { a in { await model.padamAmalan(a) } }
            )
        }
        // Padam amalan dengan rekodnya tidak boleh dibuat asal, jadi minta pengesahan (DESIGN section 11).
        .alert(sahPadam.map { T.teks("jejak_pasti_padam_tajuk", namaPapar($0, bahasa: T.bahasa)) } ?? "",
               isPresented: Binding(get: { sahPadam != nil }, set: { if !$0 { sahPadam = nil } }),
               presenting: sahPadam) { a in
            Button(T.teks("borang_batal"), role: .cancel) {}
            Button(T.teks("jejak_padam"), role: .destructive) { Task { _ = await model.padamAmalan(a) } }
        } message: { _ in
            Text(T.teks("jejak_pasti_padam_teks") + "\n" + T.teks("jejak_pasti_padam_kekal"))
        }
        .tost(Binding(get: { model.tostBuatAsal }, set: { model.tostBuatAsal = $0 }), saat: 5)
        .onAppear { model.segarkanHari() }
        .onChange(of: fasaApl) { _, f in if f == .active { model.segarkanHari() } }
        .onChange(of: model.gagalSimpan) { _, _ in
            tugasGagal?.cancel()
            withAnimation { tunjukGagal = true }
            tugasGagal = Task {
                try? await Task.sleep(for: .seconds(3))
                if !Task.isCancelled { withAnimation { tunjukGagal = false } }
            }
        }
    }

    /// "+ Amalan": satu-satunya butang untuk menambah amalan (seperti web).
    private var butangTambah: some View {
        Button { borang = TargetBorang(asal: nil) } label: {
            HStack(spacing: 6) {
                Image(systemName: "plus").font(.system(size: 13, weight: .bold))
                Text(T.teks("jejak_amalan")).font(Fon.jakarta(14, 600))
            }
            .foregroundStyle(tema.onPrimary)
            .padding(.horizontal, 16).frame(minHeight: 44)
            .background(tema.primary, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .disabled(model.data.map { $0.memuat || $0.gagal } ?? true)
        .fixedSize()
    }
}

/// Belum log masuk: sama dengan halaman /amalan web (tajuk, pengenalan, butang Google, nota peribadi).
private struct KadMasuk: View {
    @Environment(Tema.self) private var tema
    let sedang: Bool
    let ralat: Bool
    let onMasuk: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            TajukHalaman(tajuk: T.teks("jejak_tajuk"), lede: T.teks("jejak_intro"))
            if ralat {
                Text(T.teks("tetapan_log_masuk_gagal")).font(Fon.kecil).foregroundStyle(tema.error)
            }
            ButangPil(label: T.teks(sedang ? "jejak_masuk_sedang" : "jejak_masuk"), aksi: onMasuk)
                .disabled(sedang)
            Text(T.teks("jejak_peribadi")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
        }
    }
}

private struct Kandungan: View {
    @Environment(Tema.self) private var tema
    @Environment(StorUzur.self) private var storUzur
    let model: JejakModel
    let d: DataJejak
    let bahasa: String
    let uzur: [Uzur]
    @Binding var tab: String
    let onUbah: (Amalan) -> Void
    let onPadam: (Amalan) -> Void
    let onBukaQada: () -> Void
    let onKeAtas: () -> Void
    /// Toast selepas butang Haid / Nifas disembunyikan, dengan Buat asal.
    private func sembunyiToast() {
        model.tostBuatAsal = Tost(T.teks("uzur_disembunyi"), tindakan: (T.teks("jejak_buat_asal"), { [storUzur] in
            Task { _ = await storUzur.setSembunyi(false) }
        }))
    }
    // Paparan dan anjakan Pencapaian kekal apabila bertukar tab (seperti web).
    @State private var paparan: Paparan = .bulan
    @State private var anjakan = 0

    var body: some View {
        let hariIni = model.hariIni
        let dipilih = model.dipilih
        let hijri = model.hijri
        let dari = model.awal
        let susun = susunAmalan(model.amalanEfektif(d.amalan))
        // Log efektif: data Firestore ditindih tulisan optimis.
        let log = Dictionary(uniqueKeysWithValues: susun.map { ($0.id, model.logEfektifAmalan($0.id)) })
        let nilaian = Dictionary(uniqueKeysWithValues: susun.map { a in
            (a.id, nilai(a, log[a.id] ?? [:], dari: dari, hingga: hariIni, hariIni: hariIni, hijri: hijri, uzur: uzur))
        })
        let hari = senaraiHari(dari, hariIni)
        let ringkas = Dictionary(uniqueKeysWithValues: hari.map { s in
            (s, ringkasHari(nilaian.values.compactMap { $0.petak[s] }))
        })

        // Hari uzur tetap memaparkan bahagian Solat (kelabu) walaupun belum ada amalan Solat.
        if susun.isEmpty && uzurPada(uzur, dipilih) == nil {
            Text(T.teks("jejak_kosong")).foregroundStyle(tema.onSurfaceVariant)
        } else {
            PilSegmen(pilihan: [("hariIni", T.teks("tab_hari_ini")), ("ringkasan", T.teks("jejak_tab_ringkasan"))],
                      terpilih: tab) { tab = $0 }
            if tab == "hariIni" { NotisQadaAutoBaris() }
            if tab == "ringkasan" {
                Pencapaian(susun: susun, log: log, uzur: uzur, hijri: hijri, hariIni: hariIni, dipilih: dipilih,
                           bahasa: bahasa, paparan: $paparan, anjakan: $anjakan,
                           onPilih: { s in
                               // Hanya hari hingga hari ini; buka tab Hari ini pada tarikh itu, tatal ke atas.
                               guard s <= hariIni else { return }
                               model.pilih(s)
                               tab = "hariIni"
                               onKeAtas()
                           },
                           onUbah: onUbah, onPadam: onPadam)
                    .padding(.top, 8)
                AmalanSaya(susun: susun, bahasa: bahasa, onAlih: model.alihAmalan, onUbah: onUbah, onPadam: onPadam)
                    .padding(.top, 40)
            } else {
                TajukHari(dipilih: dipilih, hariIni: hariIni, awal: model.awalNav, onPilih: model.pilih)
                JalurHari(hari: hari, ringkas: ringkas, hariIni: hariIni, dipilih: dipilih, bahasa: bahasa, onPilih: model.pilih)
                if dipilih != hariIni {
                    Button { model.pilih(hariIni) } label: {
                        Text(T.teks("jejak_kembali")).font(Fon.kecil).foregroundStyle(tema.primary)
                            .frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                kad(susun: susun, log: log, nilaian: nilaian, dipilih: dipilih, hariIni: hariIni, dari: dari, hijri: hijri)
            }
        }
    }

    @ViewBuilder
    private func kad(susun: [Amalan], log: [String: LogTahun], nilaian: [String: Nilaian],
                     dipilih: String, hariIni: String, dari: String, hijri: Hijri) -> some View {
        let nampak = susun.filter { dijadualkan($0, dipilih, hijri, uzur: uzur) }
        let uzurHari = uzurPada(uzur, dipilih)
        // Pada hari uzur Solat tidak dijadualkan, tetapi kadnya tetap dipaparkan (kelabu).
        // Tanpa amalan Solat (akaun baharu), kad sementara dipaparkan; tiada jalan mencipta Solat pada hari uzur.
        let solatAda = susun.first { $0.jenis == "solat" }
        let solatUzur: Amalan? = uzurHari == nil ? nil
            : (solatAda ?? Amalan(id: "solat-uzur", nama: T.teks("status_solat"), jenis: "solat", mula: hariIni, susunan: -1))
        // Amalan yang tidak dijadualkan hari ini tetap dipaparkan, dipudarkan (seperti web).
        let papar: [Amalan] = (solatUzur.flatMap { solatAda == nil ? [$0] : nil } ?? []) + susun
        let ada = papar.contains { $0.jenis == "solat" }
        VStack(alignment: .leading, spacing: 12) {
            if nampak.isEmpty && uzurHari == nil {
                Text(T.teks("jejak_tiada_jadual")).foregroundStyle(tema.onSurfaceVariant)
            }
            if !nampak.isEmpty {
                let siap = nampak.filter { a in
                    switch nilai(a, log[a.id] ?? [:], dari: dipilih, hingga: dipilih, hariIni: hariIni, hijri: hijri, uzur: uzur).petak[dipilih] {
                    case .penuh, .qada: return true
                    default: return false
                    }
                }.count
                KadRingkasHari(siap: siap, jumlah: nampak.count)
            }
            if !ada {
                ButangUzur(hariIni: hariIni, dipilih: dipilih, onSembunyi: sembunyiToast)
                // Nota tetap dipaparkan walaupun tiada kad Solat (seperti web).
                if hariSelepasUzur(uzur, dipilih) != nil { NotaUzur(onBukaQada: onBukaQada) }
            }
            ForEach(papar, id: \.id) { a in
                let l = log[a.id]?[dipilih]
                let ubah = { (r: (LogHari?) throws -> LogHari) in model.ubah(a.id, dipilih, r) }
                if pudarPada(a, dipilih, hijri, uzur: uzur) {
                    KadPudar(a: a)
                } else if a.jenis == "solat" {
                    KadSolat(a: a, log: l, uzur: uzurHari?.jenis, masa: model.masaDipilih,
                             sekarang: dipilih == hariIni ? waktuSemasa(model.masaDipilih, kini: Date()) : nil,
                             belumMasuk: { solatBelumMasuk($0, masa: model.masaDipilih, kini: Date(), dipilih: dipilih, hariIni: hariIni) },
                             bolehTanda: !(uzurHari == nil && dipilih < a.mula),
                             kanan: AnyView(ButangUzur(hariIni: hariIni, dipilih: dipilih, onSembunyi: sembunyiToast)),
                             onTogol: { w in
                        if uzurHari == nil, solatBelumMasuk(w, masa: model.masaDipilih, kini: Date(), dipilih: dipilih, hariIni: hariIni) {
                            model.tolakBelumMasuk(T.teks("waktu_\(w.rawValue)"))
                            return
                        }
                        ubah { try togolSolat($0, w) }
                    })
                    if hariSelepasUzur(uzur, dipilih) != nil { NotaUzur(onBukaQada: onBukaQada) }
                } else if a.jenis == "zikir" {
                    let ids = (a.item ?? []).map(\.id)
                    KadZikir(a: a, log: dipilih == hariIni ? logHariIniMengikut(l, ids.count) : l, sekarang: dipilih == hariIni ? slotSekarang(model.masaHariIni, kini: Date()) : nil,
                             onTogol: { w, id in ubah { try togolZikir($0, w, id, ids) } },
                             onTandaWaktu: { w, penuh in ubah { tulisSlotZikir($0, w.rawValue, penuh ? ids : [], ids) } },
                             onSimpanSenarai: { model.simpanSenarai(a, $0, hariDipilih: dipilih) },
                             onBuang: { model.buangZikir(a, $0, hariDipilih: dipilih) })
                } else if adalahQuran(a) {
                    let baki = dipilih <= hariIni ? bakiSebelum(a, log[a.id] ?? [:], dipilih, hariIni: hariIni, hijri: hijri) : 0
                    let dilunas: Int = { if case .qada(let n) = nilaian[a.id]?.petak[dipilih] { return n }; return 0 }()
                    KadQuran(a: a, log: l, bahasa: bahasa, baki: baki, dilunas: dilunas, hariIniDipilih: dipilih == hariIni,
                             onUbah: { dlt in ubah { ubahJumlah($0, dlt) } },
                             onSimpanPenanda: { s, y in model.simpanPenanda(a.id, surah: s, ayat: y) })
                } else if a.jenis == "jadual" {
                    KadJadual(a: a, log: l, syawal: barisSyawal(a, log[a.id] ?? [:], dipilih, hijri)) { ubah { togolSelesai($0) } }
                } else {
                    KadSasaran(a: a, log: l, bahasa: bahasa) { dlt in ubah { ubahJumlah($0, dlt) } }
                }
            }
        }
        .environment(\.ubahAmalan, onUbah)
        .contentShape(Rectangle())
        // Seret ke kanan = hari sebelum; ke kiri = hari selepas.
        .simultaneousGesture(
            DragGesture(minimumDistance: 24).onEnded { g in
                let dx = g.translation.width, dy = g.translation.height
                guard abs(dx) > 50, abs(dx) > abs(dy) * 1.5 else { return }
                withAnimation(.easeOut(duration: 0.2)) {
                    if dx > 0, dipilih > model.awalNav { model.pilih(tambahHari(dipilih, -1)) }
                    else if dx < 0, dipilih < hariIni { model.pilih(tambahHari(dipilih, 1)) }
                }
            }
        )
    }
}

/// Label kecil (Hari ini / Semalam / nama hari) dan tarikh paparan, dengan anak panah hari sebelum dan selepas.
private struct TajukHari: View {
    @Environment(Tema.self) private var tema
    let dipilih: String
    let hariIni: String
    let awal: String
    let onPilih: (String) -> Void

    var body: some View {
        let (y, m, d) = bahagian(dipilih)
        let label = dipilih == hariIni ? T.teks("hari_ini")
            : dipilih == tambahHari(hariIni, -1) ? T.teks("hari_semalam")
            : T.teks("nama_hari.\(hariMinggu(dipilih))")
        HStack(alignment: .bottom, spacing: 0) {
            VStack(alignment: .leading, spacing: 8) {
                Text(label.uppercased()).font(Fon.jakarta(12, 500)).tracking(1.2)
                    .foregroundStyle(tema.onSurfaceVariant.opacity(0.6))
                Text(verbatim: "\(d) \(T.teks("nama_bulan.\(m - 1)")) \(y)").paparan(24)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            anak("chevron.left", T.teks("jejak_hari_sebelum"), aktif: dipilih > awal) { onPilih(tambahHari(dipilih, -1)) }
            anak("chevron.right", T.teks("jejak_hari_selepas"), aktif: dipilih < hariIni) { onPilih(tambahHari(dipilih, 1)) }
        }
    }

    private func anak(_ ikon: String, _ label: String, aktif: Bool, _ aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            Image(systemName: ikon).font(.system(size: 15, weight: .semibold))
                .foregroundStyle(tema.onSurface.opacity(aktif ? 1 : 0.3))
                .frame(width: 44, height: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!aktif)
        .accessibilityLabel(label)
    }
}

/// Jalur ringkasan hari: kecerunan pelangi pastel (GRADIEN_PELANGI web) dan bar kemajuan.
private struct KadRingkasHari: View {
    @Environment(Tema.self) private var tema
    let siap: Int
    let jumlah: Int

    var body: some View {
        let bentuk = RoundedRectangle(cornerRadius: 28, style: .continuous)
        VStack(alignment: .leading, spacing: 0) {
            Text(T.teks(siap == jumlah ? "jejak_semua_selesai" : "jejak_teruskan"))
                .font(Fon.jakarta(14, 500)).foregroundStyle(tema.onSurface)
            Text(T.teks("jejak_selesai_daripada", siap, jumlah))
                .font(Fon.jakarta(30, 800)).monospacedDigit()
                .padding(.top, 4)
            GeometryReader { g in
                ZStack(alignment: .leading) {
                    Capsule().fill(Color.white.opacity(0.6))
                    Capsule()
                        .fill(LinearGradient(colors: [Palet.w[3], Palet.w[0], Palet.w[5]], startPoint: .leading, endPoint: .trailing))
                        .frame(width: g.size.width * CGFloat(siap) / CGFloat(max(jumlah, 1)))
                }
            }
            .frame(height: 10)
            .padding(.top, 12)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(LinearGradient(colors: [Palet.lembut[3], Palet.lembut[0], Palet.lembut[5]],
                                   startPoint: .topLeading, endPoint: .bottomTrailing), in: bentuk)
        .bayangKad()
        .accessibilityElement(children: .combine)
    }
}

/// 30 hari terakhir, hari ini paling kanan; titik kecil seperti `JaluranHari` web.
private struct JalurHari: View {
    @Environment(Tema.self) private var tema
    let hari: [String]
    let ringkas: [String: Double?]
    let hariIni: String
    let dipilih: String
    let bahasa: String
    let onPilih: (String) -> Void

    var body: some View {
        ScrollViewReader { proksi in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(hari, id: \.self) { s in pil(s).id(s) }
                }
            }
            // Hari dipilih dalam jalur: tatal ke situ (tengah, atau hujung kanan bagi hari ini); jika
            // lebih lama daripada jalur, kekal di hari ini.
            .onAppear {
                if hari.contains(dipilih), dipilih != hariIni { proksi.scrollTo(dipilih, anchor: .center) }
                else { proksi.scrollTo(hariIni, anchor: .trailing) }
            }
            .onChange(of: dipilih) { _, s in withAnimation { proksi.scrollTo(s, anchor: .center) } }
        }
    }

    private func pil(_ s: String) -> some View {
        let (_, m, d) = bahagian(s)
        let k = ringkas[s] ?? nil
        let pilih = s == dipilih
        let teks = pilih ? tema.onPrimary : tema.onSurface
        // Bentuk membawa status, bukan warna sahaja: tanda semak (penuh), cincin (separuh), titik (tiada).
        let penuh = k.map { $0 == 1 } ?? false
        let separuh = k.map { $0 > 0 && $0 < 1 } ?? false
        let warnaTanda: Color = pilih ? teks : (penuh || separuh) ? tema.primary : tema.onSurfaceVariant.opacity(0.5)
        let keadaan = k == nil ? nil : T.teks(penuh ? "jejak_hari_penuh" : separuh ? "jejak_hari_separuh" : "jejak_hari_tiada")
        return Button { onPilih(s) } label: {
            VStack(spacing: 2) {
                Text(hurufHari(s, bahasa: bahasa)).font(Fon.jakarta(11, 500))
                    .foregroundStyle(pilih ? teks : tema.onSurfaceVariant)
                Text(verbatim: "\(d)").font(Fon.jakarta(14, s == hariIni ? 700 : 500)).monospacedDigit()
                    .foregroundStyle(teks)
                Group {
                    if k == nil {
                        Color.clear
                    } else if penuh {
                        Image(systemName: "checkmark").font(.system(size: 8, weight: .heavy))
                    } else if separuh {
                        Circle().strokeBorder(warnaTanda, lineWidth: 1.5).frame(width: 7, height: 7)
                    } else {
                        Circle().fill(warnaTanda).frame(width: 4, height: 4)
                    }
                }
                .foregroundStyle(warnaTanda)
                .frame(width: 10, height: 10)
            }
            // Lebar sama supaya "1" dan "26" sama besar.
            .frame(width: 48)
            .padding(.vertical, 8)
            .background(pilih ? tema.primary : tema.surfaceContainer, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(T.teks("jejak_hari", "\(d)/\(m)") + (keadaan.map { ", " + $0 } ?? ""))
        .accessibilityAddTraits(pilih ? .isSelected : [])
    }
}

/// Nota pada hari pertama bersih selepas uzur: solat yang waktunya baru bermula masih wajib, dengan pautan ke Qada.
private struct NotaUzur: View {
    @Environment(Tema.self) private var tema
    let onBukaQada: () -> Void

    var body: some View {
        (Text(T.teks("uzur_nota") + " ").foregroundStyle(tema.onSurfaceVariant)
            + Text(T.teks("uzur_qada_solat")).fontWeight(.semibold).underline().foregroundStyle(tema.primary))
            .font(Fon.kecil)
            .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
            .contentShape(Rectangle())
            .onTapGesture(perform: onBukaQada)
            .accessibilityAddTraits(.isLink)
    }
}
