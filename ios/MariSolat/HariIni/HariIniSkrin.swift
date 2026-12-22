import SwiftUI
import Teras

/*
 * Skrin Hari ini: port android/.../hariini/HariIniSkrin.kt (yang sepadan dengan app/page.tsx web).
 * Semua pengiraan "hari ini" dan setiap jam yang dipaparkan dalam MYT, bukan zon masa peranti.
 */

private let FORMAT_JAM: DateFormatter = {
    let f = DateFormatter()
    f.locale = Locale(identifier: "en_US_POSIX")
    f.timeZone = MYT
    f.dateFormat = "h:mm a"
    return f
}()

/// "5:53 AM", dalam MYT.
func formatJam(_ d: Date) -> String { FORMAT_JAM.string(from: d) }

/// "1j 5m" / "12m", dibundar ke atas ke minit (formatJamMinit Android).
func formatJamMinit(_ saat: TimeInterval, jam: String) -> String {
    let ms = max(Int(saat * 1000), 0)
    let j = ms / 3_600_000
    let m = (ms % 3_600_000 + 59_999) / 60_000
    return m == 60 ? "\(j + 1)\(jam)" : (j > 0 ? "\(j)\(jam) " : "") + "\(m)m"
}

/// Tarikh Masihi dan Hijri sebagai teks: "3 Disember 2026", "12 Jamadilakhir 1448".
private func teksTarikh(_ h: WaktuHari) -> (masihi: String, masihiPendek: String, hijri: String) {
    let d = h.tarikh.split(separator: "-").compactMap { Int($0) }
    let masihi = d.count == 3 ? "\(d[2]) \(T.teks("nama_bulan.\(d[1] - 1)")) \(d[0])" : h.tarikh
    let masihiPendek = d.count == 3 ? "\(d[2]) \(T.teks("nama_bulan_pendek.\(d[1] - 1)")) \(d[0])" : h.tarikh
    let p = h.hijri.split(separator: "-").map(String.init)
    var hijri = h.hijri
    if p.count == 3 {
        let b = Int(p[1]).map { (1...12).contains($0) ? T.teks("nama_bulan_hijri.\($0 - 1)") : "" } ?? ""
        hijri = "\(Int(p[2]).map(String.init) ?? p[2]) \(b) \(p[0])"
    }
    return (masihi, masihiPendek, hijri)
}

private func waktuSlot(_ s: String) -> Waktu { Waktu(rawValue: s) ?? .subuh }

private func labelWaktu(_ w: Waktu) -> String { T.teks("waktu_\(w.rawValue)") }

/// Skrin asli yang dibuka di atas Hari ini.
/// `istighfar` membawa panjang awal sesi dalam saat (30 atau 60).
private enum HalamanHariIni: Equatable { case peringatan, kategori, sepertiga, istighfar(Double), privasi }

struct HariIniSkrin: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    @Environment(\.scenePhase) private var fasaApl
    @State private var model = HariIniModel()
    /// -1 semalam, 0 hari ini, 1 esok.
    @State private var offset = 0
    @State private var kini = Date()
    @State private var muatan: Muatan?
    @State private var kunciMuatan: String?
    @State private var dialogZon = false
    /// Skrin asli (Peringatan, Kategori Waktu, Satu Pertiga Malam) terbuka di atas Hari ini (dalam tab yang sama).
    @State private var halaman: HalamanHariIni?
    /// Dinaikkan oleh kerangka apabila Hari ini dipilih semula; menutup Peringatan.
    var semula = 0
    /// Isyarat tatal ke atas (beranimasi) untuk SkrolTab Hari ini.
    @State private var keAtas = 0
    /// Dinaikkan untuk membina semula kandungan Hari ini dari atas (selepas Peringatan ditutup oleh tab).
    @State private var segar = 0
    /// Jarak tatal Hari ini sebelum Peringatan dibuka, dipulihkan untuk basuhan latar bila kembali.
    @State private var tatalHariIni: CGFloat = 0
    @Environment(TatalBasuh.self) private var tatalBasuh: TatalBasuh?
    @Environment(StorUzur.self) private var uzurStor
    let onBukaJejak: () -> Void
    let onBukaTetapan: () -> Void

    var body: some View {
        let t = tema.tetapan
        // Paling banyak satu kad yang meminta sesuatu (DESIGN.md §11): prompt zon, kemudian notis
        // privasi, kemudian log masuk. Yang pertama berkenaan sahaja dipaparkan.
        let privasi = t.zon != nil && model.tunjukPrivasi(t)
        ZStack {
            kandunganHariIni(t: t, privasi: privasi)
                .id(segar)
                // Hari ini kekal hidup (kedudukan tatal dan data) semasa Peringatan terbuka.
                .opacity(halaman == nil ? 1 : 0)
                .allowsHitTesting(halaman == nil)
                .accessibilityHidden(halaman != nil)
                .transformPreference(KepalaDitatal.self) { if halaman != nil { $0 = false } }
            switch halaman {
            case .peringatan: PeringatanSkrin(onTutup: tutupPeringatan)
            case .kategori: KategoriSkrin(onTutup: tutupPeringatan, kembali: "tab_hari_ini", onTetapan: bukaTetapanDariHalaman)
            case .sepertiga: SepertigaSkrin(onTutup: tutupPeringatan, kembali: "tab_hari_ini", onTetapan: bukaTetapanDariHalaman)
            case .istighfar(let tempoh): IstighfarSkrin(onTutup: tutupPeringatan, kembali: "tab_hari_ini", tempoh: tempoh)
            case .privasi: PrivasiSkrin(onTutup: tutupPeringatan, kembali: "tab_hari_ini")
            case nil: EmptyView()
            }
        }
        .task(id: akaun.pengguna?.uid) {
            await model.muatPrivasi(uid: akaun.pengguna?.uid, dicipta: akaun.pengguna?.metadata.creationDate)
        }
        .onChange(of: t.zon) { _, z in if z == nil, halaman == .peringatan { tutupPeringatan() } }
        // Ketik semula tab Hari ini: tutup Peringatan dan mula semula dari atas (bukan kedudukan lama).
        .onChange(of: semula) {
            let tersorok = halaman != nil
            halaman = nil
            tatalBasuh?.y = 0
            if tersorok {
                // Hari ini tersorok di belakang Peringatan: bina semula dari atas. Menatal ScrollView
                // lama yang tersorok menyebabkan lukisannya tidak sejajar dengan kawasan sentuh pada
                // iPhone sebenar (pepijat 8 Dis 2026: Lihat semua tidak boleh diketik pada langkah 4).
                segar += 1
            } else {
                keAtas += 1
            }
        }
    }

    private func bukaHalaman(_ h: HalamanHariIni) {
        tatalHariIni = tatalBasuh?.y ?? 0
        halaman = h
    }

    /// Butang "Pergi ke Tetapan" pada kad panduan: tutup halaman ini dan buka Tetapan.
    private func bukaTetapanDariHalaman() {
        halaman = nil
        onBukaTetapan()
    }

    private func tutupPeringatan() {
        guard halaman != nil else { return }
        halaman = nil
        tatalBasuh?.y = tatalHariIni
    }

    @ViewBuilder private func kandunganHariIni(t: Tetapan, privasi: Bool) -> some View {
        SkrolTab(keAtas: keAtas) {
            if privasi {
                NotisPrivasi(
                    onBaca: { model.tandaPrivasiDilihat(); bukaHalaman(.privasi) },
                    onTutup: { model.tandaPrivasiDilihat() })
            }
            if let zon = t.zon {
                isiZon(zon: zon, t: t, bolehMinta: !privasi)
            } else {
                PromptZon(mengesan: model.mengesan, ralat: model.ralatLokasi,
                          onKesan: { model.kesanLokasi() }, onPilih: { dialogZon = true })
            }
        }
        .task {
            // Detik pada sempadan saat supaya kiraan detik tidak melangkau.
            while !Task.isCancelled {
                kini = Date()
                let baki = 1 - kini.timeIntervalSince1970.truncatingRemainder(dividingBy: 1)
                try? await Task.sleep(for: .seconds(baki))
            }
        }
        .onAppear { model.disambung() }
        .onChange(of: fasaApl) { _, f in if f == .active { model.disambung() } }
        .sheet(isPresented: $dialogZon) {
            PilihZonSkrin(api: model.api, onPilih: { z in dialogZon = false; model.pilihZon(z) },
                          onTutup: { dialogZon = false })
        }
    }

    @ViewBuilder private func isiZon(zon: String, t: Tetapan, bolehMinta: Bool) -> some View {
        let hariIni = tarikhMyt(kini)
        let tarikh = tambahHari(hariIni, offset)
        let kunci = "\(zon)|\(tarikh)"
        let m = kunciMuatan == kunci ? muatan : nil
        let uid = akaun.pengguna?.uid
        // Hari uzur: tiada cincin dan tiada solat ditanda siap di langit.
        let uzurHariIni = uid != nil && uzurPada(uzurStor.senarai, hariIni) != nil
        PilSegmen(pilihan: [(-1, T.teks("hari_semalam")), (0, T.teks("hari_ini")), (1, T.teks("hari_esok"))],
                  terpilih: offset, padatMenegak: 6) { offset = $0 }
            .task(id: "\(kunci)|\(model.versi)") {
                for await baru in model.muatan(zon: zon, tarikh: tarikh) {
                    muatan = baru
                    kunciMuatan = kunci
                }
            }
            .task(id: "\(uid ?? "-")|\(hariIni)") { await model.pantauStatus(uid: uid, tarikh: hariIni) }
        if let hari = m?.hari, let m {
            let sterus = offset == 0 ? seterusnyaKad(hariIni: hari, esok: m.esok, kini: kini) : nil
            VStack(spacing: 12) {
                KadLangit(hari: hari, offset: offset, sterus: sterus, kini: kini, namaZon: t.namaZon,
                          semalam: m.semalam, esok: m.esok,
                          ditunai: offset == 0 && !uzurHariIni ? model.status?.solat ?? [] : [],
                          cincin: offset == 0 && uid != nil && !uzurHariIni ? model.status?.solat.count : nil,
                          onTukar: onBukaTetapan, onCincin: onBukaJejak,
                          onKategori: { bukaHalaman(.kategori) }, onSepertiga: { bukaHalaman(.sepertiga) })
                BarisTarikh(hari: hari)
            }
            // Waktu seterusnya disorot pada hari ia berlaku: hari ini, atau Subuh pada tab Esok
            // selepas Isyak (seperti web).
            let subuhEsok = offset == 1 && (m.semalam.map { seterusnyaKad(hariIni: $0, esok: hari, kini: kini).esok } ?? false)
            RelWaktu(hari: hari, seterusnya: offset == 0 && sterus?.esok == false ? sterus?.waktu : (subuhEsok ? .subuh : nil),
                     kini: offset == 0 ? kini : nil)
            if offset == 0 {
                if uid == nil {
                    if bolehMinta { StatusMasuk(onBuka: onBukaJejak) }
                } else if let s = model.status {
                    StatusHariIni(s: s, hari: hari, kini: kini, bahasa: t.bahasa,
                                  uzur: uzurPada(uzurStor.senarai, hariIni), onBuka: onBukaJejak)
                }
            }
        } else if m != nil {
            GagalMuat { model.disambung() }
        } else {
            // Status hari ini dalam rangka juga (seperti web): kad tiga baris bila log masuk,
            // kad log masuk bila tidak (hanya jika kad itu memang akan dipaparkan).
            RangkaMuat(status: offset != 0 ? nil : (uid != nil ? .masuk : (bolehMinta ? .logMasuk : nil)))
        }
        // Seperti web: hanya untuk hari ini, semasa memuat atau selepas data tiba (bukan bila gagal).
        if offset == 0 && !(m != nil && m?.hari == nil) {
            BahagianIstighfar(aktif: halaman == nil) { bukaHalaman(.istighfar($0)) }
            PeringatanHariIni(tarikh: hariIni, onSemua: { bukaHalaman(.peringatan) })
        }
    }
}

// MARK: - Notis privasi, prompt zon, memuat, gagal

/// Dasar privasi berubah (NotisPrivasi web): bukan pintu, hanya memberitahu dan menawarkan bacaan.
private struct NotisPrivasi: View {
    @Environment(Tema.self) private var tema
    let onBaca: () -> Void
    let onTutup: () -> Void

    var body: some View {
        Kad {
            HStack(alignment: .top, spacing: 12) {
                CipIkon("checkmark.shield", i: 0)
                VStack(alignment: .leading, spacing: 12) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(T.teks("privasi_tajuk")).font(Fon.jakarta(16, 600))
                        Text(T.teks("privasi_ringkasan")).font(Fon.kecil).lineSpacing(5)
                            .foregroundStyle(tema.onSurfaceVariant)
                    }
                    ButangPil(label: T.teks("privasi_baca"), utama: false, aksi: onBaca)
                }
            }
            .padding(.trailing, 32)
        }
        // Kad dalam halaman, bukan timbul: tiada kaca (DESIGN.md §7).
        .overlay(alignment: .topTrailing) {
            Button(action: onTutup) {
                Image(systemName: "xmark").font(.system(size: 14, weight: .medium))
                    .foregroundStyle(tema.onSurfaceVariant)
                    .frame(width: 44, height: 44).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .padding(4)
            .accessibilityLabel(T.teks("privasi_tutup"))
        }
    }
}

/// Tiada zon (TiadaZon web): tajuk paparan di tengah, butang utama dan butang hantu.
private struct PromptZon: View {
    @Environment(Tema.self) private var tema
    let mengesan: Bool
    let ralat: RalatLokasi?
    let onKesan: () -> Void
    let onPilih: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            Text(T.teks("zon_tiada_tajuk")).paparan(36).multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
            Text(T.teks("zon_tiada_isi")).font(Fon.badan).lineSpacing(6)
                .foregroundStyle(tema.onSurfaceVariant).multilineTextAlignment(.center)
                .frame(maxWidth: 384)
            if let ralat {
                Text(T.teks(ralat == .ditolak ? "zon_ditolak" : ralat == .tiadaZon ? "zon_tiada_dijumpai" : "zon_gagal_kesan"))
                    .foregroundStyle(tema.error).multilineTextAlignment(.center)
            }
            HStack(spacing: 12) {
                ButangPil(label: T.teks(mengesan ? "zon_kesan_sedang" : "zon_kesan"), aksi: onKesan)
                    .disabled(mengesan)
                ButangPil(label: T.teks("zon_pilih"), utama: false, aksi: onPilih)
            }
            .padding(.top, 8)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 48)
    }
}

/// Rangka semasa memuat: mencerminkan susun atur sebenar (RangkaMuat web).
private struct RangkaMuat: View {
    @Environment(Tema.self) private var tema
    /// Bentuk blok Status hari ini; nil = tiada (bukan hari ini, atau kad log masuk disorok).
    var status: RangkaStatus.Jenis?

    var body: some View {
        VStack(spacing: 16) {
            // Kad langit (tinggi sebenar ~265-297pt bergantung pada cip), kemudian cip tarikh.
            RoundedRectangle(cornerRadius: 28, style: .continuous).fill(tema.surfaceVariant.opacity(0.6))
                .frame(height: 280)
            // Dua pil separuh lebar, seperti BarisTarikh: cip bulat dan bar selebar "22 Dis 2026".
            HStack(spacing: 12) {
                ForEach(0..<2, id: \.self) { _ in
                    Capsule().fill(tema.surfaceVariant.opacity(0.6)).frame(height: 36)
                        .overlay {
                            HStack(spacing: 6) {
                                Circle().fill(tema.surfaceVariant).frame(width: 24, height: 24)
                                Capsule().fill(tema.surfaceVariant).frame(width: 84, height: 14)
                            }
                        }
                }
            }
            Kad(padding: 8) {
                ForEach(0..<2, id: \.self) { _ in
                    HStack(spacing: 0) {
                        ForEach(0..<4, id: \.self) { _ in
                            VStack(spacing: 8) {
                                Capsule().fill(tema.surfaceVariant).frame(width: 48, height: 14)
                                Capsule().fill(tema.surfaceVariant).frame(width: 64, height: 16)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 14)
                        }
                    }
                }
            }
            if let status { RangkaStatus(jenis: status) }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(T.teks("hari_memuat"))
    }
}

/// Rangka Status hari ini: tajuk bahagian, kemudian kad tiga baris (solat, zikir, Al-Quran) dan
/// pautan, atau kad log masuk. Ukuran sama dengan StatusHariIni / StatusMasuk.
private struct RangkaStatus: View {
    enum Jenis { case masuk, logMasuk }
    @Environment(Tema.self) private var tema
    let jenis: Jenis

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack(spacing: 12) {
                Circle().fill(tema.surfaceVariant).frame(width: 40, height: 40)
                bar(128, 20)
            }
            switch jenis {
            case .masuk:
                VStack(alignment: .leading, spacing: 12) {
                    Kad {
                        baris(48, 28) {
                            HStack(spacing: 4) {
                                ForEach(0..<5, id: \.self) { _ in
                                    Capsule().fill(tema.surfaceVariant).frame(maxWidth: .infinity).frame(height: 22)
                                }
                            }
                        }
                        pembahagi
                        baris(128, 28) {
                            HStack(spacing: 6) {
                                ForEach(0..<5, id: \.self) { _ in Capsule().fill(tema.surfaceVariant).frame(height: 8) }
                            }
                        }
                        pembahagi
                        baris(64, 80) { EmptyView() }
                    }
                    bar(176, 14).padding(.vertical, 2)
                }
            case .logMasuk:
                Kad(jarak: 12) {
                    Capsule().fill(tema.surfaceVariant).frame(maxWidth: 288).frame(height: 14)
                    bar(96, 14)
                }
            }
        }
        .padding(.top, 24)
    }

    private var pembahagi: some View {
        Rectangle().fill(tema.warnaPembahagi).frame(height: 1).padding(.vertical, 16)
    }

    private func bar(_ lebar: CGFloat, _ tinggi: CGFloat) -> some View {
        Capsule().fill(tema.surfaceVariant).frame(width: lebar, height: tinggi)
    }

    private func baris<Isi: View>(_ kiri: CGFloat, _ kanan: CGFloat, @ViewBuilder isi: () -> Isi) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                bar(kiri, 16)
                Spacer(minLength: 8)
                bar(kanan, 14)
            }
            isi()
        }
    }
}

private struct GagalMuat: View {
    @Environment(Tema.self) private var tema
    let onCubaLagi: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            Text(T.teks("data_gagal_tajuk")).paparan(36).multilineTextAlignment(.center)
            Text(T.teks("data_gagal_isi")).font(Fon.badan).lineSpacing(6)
                .foregroundStyle(tema.onSurfaceVariant).multilineTextAlignment(.center)
                .frame(maxWidth: 384)
            ButangPil(label: T.teks("data_cuba_lagi"), aksi: onCubaLagi)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 32)
    }
}

// MARK: - Kad langit

/// Langit mengikut fasa hari (HeroLangit web): ilustrasi, jadi warnanya tetap dan bukan token tema.
private func langit(_ f: Fasa) -> [Gradient.Stop] {
    func w(_ x: UInt32) -> Color {
        Color(.sRGB, red: Double(x >> 16 & 0xFF) / 255, green: Double(x >> 8 & 0xFF) / 255, blue: Double(x & 0xFF) / 255)
    }
    let (a, b, c, tengah): (UInt32, UInt32, UInt32, Double) = switch f {
    case .malam: (0x1E1B4B, 0x3B2A7A, 0x6D3F9A, 0.55)
    case .fajar: (0x2E2A6E, 0x6B4FA0, 0xD987A8, 0.55)
    case .subuh: (0x4F5BD5, 0xA77FD0, 0xF6A8B8, 0.50)
    case .syuruk: (0x4B8DE8, 0x9FB7E6, 0xFFD27A, 0.50)
    case .siang: (0x2F7BE0, 0x8FA9B8, 0xF2C94C, 0.55)
    case .petang: (0x3A7BD5, 0xB0A48A, 0xF5B041, 0.55)
    case .maghrib: (0x5B3FA8, 0xE0607E, 0xFFAD66, 0.55)
    }
    return [.init(color: w(a), location: 0), .init(color: w(b), location: tengah), .init(color: w(c), location: 1)]
}

/// `linear-gradient(160deg, ...)` CSS, dikira pada saiz sebenar.
private struct Kecerunan160: View {
    let henti: [Gradient.Stop]

    var body: some View {
        GeometryReader { g in
            let w = max(g.size.width, 1), h = max(g.size.height, 1)
            let t = 160.0 * Double.pi / 180
            let dx = sin(t), dy = -cos(t)
            let separuh = (abs(w * dx) + abs(h * dy)) / 2
            LinearGradient(stops: henti,
                           startPoint: UnitPoint(x: 0.5 - dx * separuh / w, y: 0.5 - dy * separuh / h),
                           endPoint: UnitPoint(x: 0.5 + dx * separuh / w, y: 0.5 + dy * separuh / h))
        }
    }
}

/// Kad langit (HeroLangit web): tajuk kiraan detik, baris zon, cip kategori dan ⅓ malam, dan lengkung matahari.
private struct KadLangit: View {
    let hari: WaktuHari
    let offset: Int
    let sterus: Seterusnya?
    let kini: Date
    let namaZon: String?
    let semalam: WaktuHari?
    let esok: WaktuHari?
    let ditunai: Set<String>
    /// Bilangan solat ditunaikan hari ini (sama dengan "Solat x/5" di Status hari ini); nil = sembunyi.
    let cincin: Int?
    let onTukar: () -> Void
    let onCincin: () -> Void
    let onKategori: () -> Void
    let onSepertiga: () -> Void

    private let lembut = Color.white.opacity(0.9)
    private var tajukGaya: Font { Fon.jakarta(28, 800) }

    var body: some View {
        let fasa: Fasa = offset < 0 ? .maghrib : offset > 0 ? .syuruk : fasaPada(hari, kini: kini)
        let statik = offset != 0 || sterus == nil
        VStack(alignment: .leading, spacing: 0) {
            if offset != 0 {
                let (masihi, _, hijri) = teksTarikh(hari)
                tajuk(T.teks(offset < 0 ? "hari_semalam" : "hari_esok"))
                Text(T.teks("langit_keterangan", T.teks("nama_hari.\(hariMinggu(hari.tarikh))"), masihi, hijri))
                    .font(Fon.kecil).foregroundStyle(lembut).padding(.top, 4)
            } else if let s = sterus {
                kiraan(s)
            } else {
                barisTajuk(T.teks("langit_selesai"))
            }
            Spacer().frame(height: statik ? 28 : 4)
            Lengkung(hari: hari, kini: kini, statik: statik,
                     nampakMatahari: !statik && sterus?.esok == false, ditunai: ditunai)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background { Kecerunan160(henti: langit(fasa)) }
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .bayangKad()
    }

    private func tajuk(_ s: String) -> some View {
        Text(s).font(tajukGaya).monospacedDigit().tracking(-0.7).lineSpacing(4)
            .foregroundStyle(.white).accessibilityAddTraits(.isHeader)
    }

    /// Tajuk dengan cincin kemajuan solat di penjuru kanan atas (jika ada).
    private func barisTajuk(_ s: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            tajuk(s).frame(maxWidth: .infinity, alignment: .leading)
            if let n = cincin {
                Button(action: onCincin) { CincinSolat(n: n, jumlah: SLOT.count) }
                    .buttonStyle(.plain)
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(T.teks("langit_cincin", n, SLOT.count))
                    .accessibilityAddTraits(.isButton)
            }
        }
    }

    @ViewBuilder private func kiraan(_ s: Seterusnya) -> some View {
        let baki = formatBaki(Int(s.masa.timeIntervalSince(kini)), jam: T.teks("unit_jam"), minit: "m",
                              sekejap: T.teks("baki_sekejap"))
        barisTajuk(T.teks("langit_dalam", labelWaktu(s.waktu), baki))
        Alir(jarak: 6, jarakBaris: 2) {
            Text(T.teks("langit_pada", formatJam(s.masa))).monospacedDigit()
            if let namaZon {
                Text(verbatim: "·")
                Text(namaZon).lineLimit(1).truncationMode(.tail).frame(maxWidth: 130, alignment: .leading)
            }
            Text(verbatim: "·")
            Button(action: onTukar) {
                Text(T.teks("langit_tukar")).underline().kawasanSentuh()
            }
            .buttonStyle(.plain)
        }
        .font(Fon.kecil)
        .foregroundStyle(lembut)
        .padding(.top, 4)
        let kategori = kategoriSemasa(hari, kini: kini, semalam: semalam, esok: esok)
        let malam = sepertigaMalam(hari, kini: kini, semalam: semalam, esok: esok)
        Alir(jarak: 6, jarakBaris: 6) {
            if let (k, tamat) = kategori {
                CipLangit(aksi: onKategori) {
                    Circle().fill(.white).frame(width: 8, height: 8)
                    Text(verbatim: k.nama).fontWeight(.semibold)
                    Text(verbatim: "· " + T.teks("langit_bertukar", formatJamMinit(tamat.timeIntervalSince(kini), jam: T.teks("unit_jam"))))
                        .foregroundStyle(lembut)
                }
            }
            CipLangit(aksi: onSepertiga) {
                Image(systemName: "moon").font(.system(size: 12, weight: .semibold))
                Text(T.teks("langit_sepertiga")).fontWeight(.semibold)
                Text(formatJam(malam.dari)).monospacedDigit().foregroundStyle(lembut)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(T.teks("langit_sepertiga_label", formatJam(malam.dari), formatJam(malam.subuh)))
            .accessibilityAddTraits(.isLink)
        }
        .padding(.top, 12)
    }
}

/// Cincin kemajuan solat harian: trek putih 25%, lengkok putih dari pukul 12 ikut jam, tiada animasi.
private struct CincinSolat: View {
    let n: Int
    let jumlah: Int

    var body: some View {
        let pecahan = jumlah > 0 ? min(max(CGFloat(n) / CGFloat(jumlah), 0), 1) : 0
        ZStack {
            Circle().inset(by: 2).stroke(.white.opacity(0.25), lineWidth: 4)
            if pecahan > 0 {
                Circle().inset(by: 2).trim(from: 0, to: pecahan)
                    .stroke(.white, style: StrokeStyle(lineWidth: 4, lineCap: .round))
                    .rotationEffect(.degrees(-90))
            }
            Text(verbatim: "\(n)/\(jumlah)")
                .font(Fon.jakarta(14, 700)).monospacedDigit()
                .foregroundStyle(.white)
                .lineLimit(1).fixedSize()
        }
        .frame(width: 44, height: 44)
        .contentShape(Rectangle())
        .transaction { $0.animation = nil }
    }
}

private struct CipLangit<Isi: View>: View {
    let aksi: () -> Void
    @ViewBuilder var isi: () -> Isi

    var body: some View {
        Button(action: aksi) {
            HStack(spacing: 6) { isi() }
                .font(Fon.jakarta(12))
                .foregroundStyle(.white)
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(.white.opacity(0.25), in: Capsule())
                .kawasanSentuh(menegak: 8, mendatar: 0)
        }
        .buttonStyle(.plain)
    }
}

private let LW: CGFloat = 340
private let LH: CGFloat = 128
private let UFUK: CGFloat = 78
private let AMP: CGFloat = 52
private let PAD: CGFloat = 18

/**
 * Perjalanan matahari hari ini (lengkung web): ketinggian dimodelkan sebagai sinus yang naik
 * pada Syuruk dan terbenam pada Maghrib, dengan lima waktu fardu ditanda di atasnya.
 * Geometri sama dengan web dan Android (kotak 340 x 128).
 */
private struct Lengkung: View {
    let hari: WaktuHari
    let kini: Date
    let statik: Bool
    let nampakMatahari: Bool
    let ditunai: Set<String>

    var body: some View {
        let label = Dictionary(uniqueKeysWithValues: SLOT.map { ($0, labelWaktu(waktuSlot($0))) })
        Canvas { ctx, size in
            let s = size.width / LW
            func t(_ w: Waktu) -> Double { hari.pada(w).timeIntervalSince1970 }
            let syuruk = t(.syuruk), maghrib = t(.maghrib)
            let mula = t(.subuh) - 90 * 60, tamat = t(.isyak) + 90 * 60
            func x(_ m: Double) -> CGFloat { (PAD + CGFloat((m - mula) / (tamat - mula)) * (LW - PAD * 2)) * s }
            func y(_ m: Double) -> CGFloat { (UFUK - AMP * CGFloat(sin(Double.pi * (m - syuruk) / (maghrib - syuruk)))) * s }

            var laluan = Path()
            for i in 0...90 {
                let m = mula + (tamat - mula) * Double(i) / 90
                let p = CGPoint(x: x(m), y: y(m))
                if i == 0 { laluan.move(to: p) } else { laluan.addLine(to: p) }
            }
            let ufuk = UFUK * s
            var garis = Path()
            garis.move(to: CGPoint(x: (PAD - 6) * s, y: ufuk))
            garis.addLine(to: CGPoint(x: (LW - PAD + 6) * s, y: ufuk))
            ctx.stroke(garis, with: .color(.white.opacity(0.45)), lineWidth: s)
            ctx.drawLayer { l in
                l.clip(to: Path(CGRect(x: 0, y: -size.height, width: size.width, height: size.height + ufuk)))
                l.stroke(laluan, with: .color(.white), style: StrokeStyle(lineWidth: 3 * s, lineCap: .round))
            }
            ctx.drawLayer { l in
                l.clip(to: Path(CGRect(x: 0, y: ufuk, width: size.width, height: size.height * 2)))
                l.stroke(laluan, with: .color(.white.opacity(0.6)),
                         style: StrokeStyle(lineWidth: 2 * s, lineCap: .round, dash: [3 * s, 5 * s]))
            }

            let k = kini.timeIntervalSince1970
            if nampakMatahari && k >= mula && k <= tamat {
                let p = CGPoint(x: x(k), y: y(k))
                func bulatan(_ c: CGPoint, _ r: CGFloat) -> Path {
                    Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: 2 * r, height: 2 * r))
                }
                if k > syuruk && k < maghrib {
                    let kuning = Color(.sRGB, red: 1, green: 0xE2 / 255, blue: 0x7A / 255)
                    ctx.fill(bulatan(p, 18 * s), with: .radialGradient(
                        Gradient(colors: [kuning.opacity(0.7), kuning.opacity(0)]),
                        center: p, startRadius: 0, endRadius: 18 * s))
                    ctx.fill(bulatan(p, 7.5 * s), with: .color(kuning))
                } else {
                    let sabit = bulatan(p, 8 * s).subtracting(bulatan(CGPoint(x: p.x + 3.4 * s, y: p.y - 2.6 * s), 6.2 * s))
                    ctx.fill(sabit, with: .color(.white))
                }
            }

            for sl in SLOT {
                let w = waktuSlot(sl)
                let m = t(w)
                let c = CGPoint(x: x(m), y: y(m))
                let atas = w == .maghrib || (w != .isyak && c.y <= ufuk)
                let sudah = ditunai.contains(sl)
                let isi: Color = sudah ? warnaWaktu(w)
                    : statik ? .white.opacity(0.18)
                    : m <= k ? .white.opacity(0.25) : .white.opacity(0.08)
                let titik = Path(ellipseIn: CGRect(x: c.x - 8 * s, y: c.y - 8 * s, width: 16 * s, height: 16 * s))
                ctx.fill(titik, with: .color(isi))
                ctx.stroke(titik, with: .color(.white), lineWidth: 2 * s)
                if sudah {
                    var tanda = Path()
                    tanda.move(to: CGPoint(x: c.x - 3.4 * s, y: c.y))
                    tanda.addLine(to: CGPoint(x: c.x - 1 * s, y: c.y + 2.4 * s))
                    tanda.addLine(to: CGPoint(x: c.x + 3.4 * s, y: c.y - 2.4 * s))
                    ctx.stroke(tanda, with: .color(.white),
                               style: StrokeStyle(lineWidth: 2.2 * s, lineCap: .round, lineJoin: .round))
                }
                // SVG: garis dasar pada cy-13 (atas) atau cy+21 (bawah).
                let dasar = atas ? c.y - 13 * s : c.y + 21 * s
                let teks = ctx.resolve(Text(label[sl] ?? sl).font(Fon.jakarta(11 * s, 700)).foregroundColor(.white))
                ctx.drawLayer { l in
                    l.addFilter(.shadow(color: .black.opacity(0.2), radius: 1))
                    l.draw(teks, at: CGPoint(x: c.x, y: dasar), anchor: UnitPoint(x: 0.5, y: 0.8))
                }
            }
        }
        .aspectRatio(LW / LH, contentMode: .fit)
        .frame(maxWidth: .infinity)
        .accessibilityHidden(true)
    }
}

// MARK: - Tarikh dan grid waktu

/// Satu pil tarikh: ikon palet, teks penuh dan teks pendek (bulan pendek), label untuk pembaca skrin.
private struct ItemTarikh: Identifiable {
    let ikon: String
    let i: Int
    let label: String
    let penuh: String
    let pendek: String
    var id: String { label }
}

private struct LebarTeks: PreferenceKey {
    static var defaultValue: [String: CGFloat] = [:]
    static func reduce(value: inout [String: CGFloat], nextValue: () -> [String: CGFloat]) {
        value.merge(nextValue()) { $1 }
    }
}

/**
 * Tarikh Masihi dan Hijri: dua pil separuh lebar (jarak 12). Baris memilih bentuk pertama yang muat
 * untuk KEDUA-DUA pil supaya sentiasa sama: 0 penuh + ikon, 1 bulan pendek + ikon, 2 tanpa ikon,
 * 3 tanpa ikon 13pt; "..." hanya jika semua itu pun tidak muat. Lebar teks diukur, bukan diteka.
 * Pembaca skrin sentiasa mendengar tarikh penuh.
 */
private struct BarisTarikh: View {
    let hari: WaktuHari
    @State private var lebarBaris: CGFloat = 0
    @State private var lebarTeks: [String: CGFloat] = [:]

    private static let jarak: CGFloat = 12

    var body: some View {
        let (masihi, masihiPendek, hijri) = teksTarikh(hari)
        let item = [
            ItemTarikh(ikon: "calendar", i: 5, label: T.teks("label_masihi"), penuh: masihi, pendek: masihiPendek),
            ItemTarikh(ikon: "moon.stars", i: 0, label: T.teks("label_hijri"), penuh: hijri, pendek: hijri),
        ]
        let lajur = max(0, (lebarBaris - Self.jarak) / 2)
        let tahap = item.map { langkah($0, lajur: lajur) }.max() ?? 0
        HStack(spacing: Self.jarak) {
            ForEach(item) { PilTarikh(item: $0, tahap: tahap) }
        }
        .frame(maxWidth: .infinity)
        .background(GeometryReader { g in
            Color.clear.onAppear { lebarBaris = g.size.width }
                .onChange(of: g.size.width) { _, w in lebarBaris = w }
        })
        // Pengukur tersembunyi: lebar semula jadi setiap teks pada fon pil.
        .background {
            VStack(alignment: .leading) {
                ForEach(item) { it in
                    ukur(it.penuh, kunci: it.label + "|penuh")
                    ukur(it.pendek, kunci: it.label + "|pendek")
                }
            }
            .hidden().accessibilityHidden(true)
        }
        .onPreferenceChange(LebarTeks.self) { lebarTeks = $0 }
    }

    private func ukur(_ teks: String, kunci: String) -> some View {
        Text(teks).font(Fon.jakarta(14, 500)).fixedSize()
            .background(GeometryReader { g in Color.clear.preference(key: LebarTeks.self, value: [kunci: g.size.width]) })
    }

    /// Langkah (0 hingga 3) yang diperlukan satu pil. Sebelum diukur: 0.
    private func langkah(_ it: ItemTarikh, lajur: CGFloat) -> Int {
        guard lajur > 0, let wPenuh = lebarTeks[it.label + "|penuh"], let wPendek = lebarTeks[it.label + "|pendek"] else { return 0 }
        // Dengan ikon: pad 6 + 12, ikon 24, jarak 6 (48). Tanpa ikon: pad 12 + 12 (24).
        if wPenuh <= lajur - 48 { return 0 }
        if wPendek <= lajur - 48 { return 1 }
        return wPendek <= lajur - 24 ? 2 : 3
    }
}

private struct PilTarikh: View {
    @Environment(Tema.self) private var tema
    let item: ItemTarikh
    let tahap: Int

    var body: some View {
        let ikon = tahap < 2
        HStack(spacing: 6) {
            if ikon {
                CipIkon(item.ikon, warna: Palet.w[item.i], lembut: Palet.lembut[item.i], saiz: 24, saizIkon: 14)
            }
            Text(tahap == 0 ? item.penuh : item.pendek)
                .font(Fon.jakarta(tahap == 3 ? 13 : 14, 500))
                .lineLimit(1).truncationMode(.tail)
        }
        .padding(.leading, ikon ? 6 : 12)
        .padding(.trailing, 12)
        .padding(.vertical, 6)
        .frame(maxWidth: .infinity)
        .background(tema.surfaceContainer, in: Capsule())
        .bayangKad()
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(item.label): \(item.penuh)")
    }
}

/**
 * Grid lapan waktu (RelWaktu web): satu kad, empat lajur. Setiap waktu ada titik warnanya,
 * waktu seterusnya diisi rona lembut yang sama dan waktu yang berlalu dimalapkan.
 */
private struct RelWaktu: View {
    @Environment(Tema.self) private var tema
    let hari: WaktuHari
    let seterusnya: Waktu?
    let kini: Date?
    @State private var dhuha = false

    var body: some View {
        let semua = Waktu.allCases
        Kad(padding: 8, jarak: 4) {
            ForEach([0, 4], id: \.self) { mula in
                HStack(spacing: 4) {
                    ForEach(semua[mula..<mula + 4], id: \.self) { w in petak(w) }
                }
            }
        }
        .sheet(isPresented: $dhuha) { KiraanDhuha(hari: hari) { dhuha = false } }
    }

    @ViewBuilder private func petak(_ w: Waktu) -> some View {
        let warna = warnaWaktu(w)
        let akanDatang = w == seterusnya
        // Dibanding pada minit penuh, seperti web.
        let berlalu = kini.map { k in !akanDatang && hari.pada(w) < Date(timeIntervalSince1970: (k.timeIntervalSince1970 / 60).rounded(.down) * 60) } ?? false
        let isi = VStack(spacing: 6) {
            HStack(spacing: 6) {
                Circle().fill(warna.opacity(berlalu ? 0.4 : 1)).frame(width: 8, height: 8)
                Text(labelWaktu(w))
                    .font(Fon.jakarta(12, akanDatang ? 600 : 400))
                    .foregroundStyle(akanDatang ? warna : tema.onSurfaceVariant)
                    .lineLimit(1)
                if w == .dhuha {
                    // Di atas rona waktu (akan datang), ikon memakai warna waktu itu, bukan kelabu.
                    Image(systemName: "info.circle").font(.system(size: 10))
                        .foregroundStyle(akanDatang ? warna : tema.onSurfaceVariant.opacity(0.5))
                }
            }
            Text(formatJam(hari.pada(w)))
                .font(Fon.jakarta(14, 600)).monospacedDigit()
                .foregroundStyle(akanDatang ? warna : berlalu ? tema.onSurfaceVariant : tema.onSurface)
                .lineLimit(1).fixedSize()
        }
        .frame(maxWidth: .infinity)
        .padding(.horizontal, 4)
        .padding(.vertical, 14)
        .background(akanDatang ? warnaWaktuLembut(w) : .clear, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
        .accessibilityElement(children: .combine)
        if w == .dhuha {
            Button { dhuha = true } label: { isi.contentShape(Rectangle()) }
                .buttonStyle(.plain)
                .accessibilityHint(T.teks("dhuha_tajuk"))
        } else {
            isi
        }
    }
}

/// Cara dhuha dikira (KiraanDhuha web).
private struct KiraanDhuha: View {
    @Environment(Tema.self) private var tema
    let hari: WaktuHari
    let onTutup: () -> Void

    var body: some View {
        let subuh = formatJam(hari.pada(.subuh))
        let syuruk = formatJam(hari.pada(.syuruk))
        let minit = { (d: Date) in Int((d.timeIntervalSince1970 / 60).rounded(.down)) }
        let beza = minit(hari.pada(.syuruk)) - minit(hari.pada(.subuh))
        let pertiga = Int((Double(beza) / 3).rounded())
        let n1 = T.teks(beza == 1 ? "dhuha_minit.one" : "dhuha_minit.other", beza)
        let n2 = T.teks(pertiga == 1 ? "dhuha_minit.one" : "dhuha_minit.other", pertiga)
        let mono = Fon.jakarta(12)
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                HStack(alignment: .top) {
                    Text(T.teks("dhuha_tajuk")).paparan(24).accessibilityAddTraits(.isHeader)
                    Spacer()
                    Button(action: onTutup) {
                        Image(systemName: "xmark").font(.system(size: 14, weight: .medium))
                            .foregroundStyle(tema.onSurfaceVariant)
                            .frame(width: 44, height: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(T.teks("privasi_tutup"))
                }
                VStack(alignment: .leading, spacing: 8) {
                    Text(T.teks("dhuha_kenapa")).font(Fon.jakarta(14, 600))
                    Text(T.teks("dhuha_kenapa_isi")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(T.teks("dhuha_kiraan")).font(Fon.jakarta(14, 600))
                    Text(verbatim: "Dhuha = Syuruk + ⅓ × (Syuruk − Subuh)")
                        .font(Fon.kecil)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.horizontal, 16).padding(.vertical, 12)
                        .background(tema.surfaceVariant, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .padding(.top, 4)
                    ForEach(["= \(syuruk) + ⅓ × (\(syuruk) − \(subuh))", "= \(syuruk) + ⅓ × \(n1)", "= \(syuruk) + \(n2)"], id: \.self) {
                        Text(verbatim: $0).font(mono).monospacedDigit().foregroundStyle(tema.onSurfaceVariant)
                    }
                    Text(verbatim: "= \(formatJam(hari.pada(.dhuha)))").font(Fon.jakarta(12, 600)).monospacedDigit().padding(.top, 4)
                }
                Text(T.teks("dhuha_kaedah_lain")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
            }
            .padding(24)
        }
        .foregroundStyle(tema.onSurface)
        .presentationDetents([.medium, .large])
        .latarHelaianKaca()
    }
}

// MARK: - Status hari ini

/// Belum log masuk: kad pendek dengan pautan ke Jejak Ibadah (StatusHariIni web).
private struct StatusMasuk: View {
    @Environment(Tema.self) private var tema
    let onBuka: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            TajukBahagian(ikon: "checklist", tajuk: T.teks("status_tajuk"))
            Kad(jarak: 12) {
                Text(T.teks("status_log_masuk")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                PautanAnak(teks: T.teks("status_mula"), onKlik: onBuka)
            }
        }
        .padding(.top, 24)
    }
}

private struct PautanAnak: View {
    @Environment(Tema.self) private var tema
    let teks: String
    let onKlik: () -> Void

    var body: some View {
        Button(action: onKlik) {
            HStack(spacing: 6) {
                Text(teks).font(Fon.jakarta(14, 600))
                Image(systemName: "arrow.right").font(.system(size: 13, weight: .semibold))
            }
            .foregroundStyle(tema.primary)
            .kawasanSentuh()
        }
        .buttonStyle(.plain)
    }
}

/// Waktu fardu yang sedang berjalan, untuk ditonjolkan.
private func slotSemasa(_ h: WaktuHari, _ kini: Date) -> String? {
    if kini >= h.pada(.isyak) { return "isyak" }
    if kini >= h.pada(.maghrib) { return "maghrib" }
    if kini >= h.pada(.asar) { return "asar" }
    if kini >= h.pada(.zohor) { return "zohor" }
    if kini >= h.pada(.subuh) && kini < h.pada(.syuruk) { return "subuh" }
    return nil
}

/// Ringkasan baca sahaja (StatusHariIni web): lencana solat, segmen zikir dan bacaan Al-Quran.
private struct StatusHariIni: View {
    @Environment(Tema.self) private var tema
    let s: StatusIbadah
    let hari: WaktuHari
    let kini: Date
    let bahasa: String
    /// Uzur hari ini: lencana solat kelabu, tiada tanda semak atau sorotan waktu semasa.
    let uzur: Uzur?
    let onBuka: () -> Void

    var body: some View {
        let semasa = uzur == nil ? slotSemasa(hari, kini) : nil
        VStack(alignment: .leading, spacing: 16) {
            TajukBahagian(ikon: "checklist", tajuk: T.teks("status_tajuk"))
            VStack(alignment: .leading, spacing: 12) {
                Kad {
                    BarisStatus(label: T.teks("status_solat"), ikon: nil, kanan: uzur.map { T.teks("uzur_label.\($0.jenis)") } ?? "\(s.solat.count)/\(SLOT.count)", pertama: true) {
                        HStack(spacing: 4) {
                            ForEach(SLOT, id: \.self) { sl in lencana(sl, semasa: semasa) }
                        }
                    }
                    if s.zikirAda {
                        BarisStatus(label: T.teks("status_zikir"), ikon: "sparkles", kanan: "\(s.zikirSiap.count)/\(SLOT.count)") {
                            HStack(spacing: 6) {
                                ForEach(SLOT, id: \.self) { sl in
                                    Capsule().fill(s.zikirSiap.contains(sl) ? tema.primary : tema.onSurface.opacity(0.1)).frame(height: 8)
                                }
                            }
                        }
                    }
                    if s.quranAda { quran }
                }
                PautanAnak(teks: T.teks("status_kemas_kini"), onKlik: onBuka)
            }
        }
        .padding(.top, 24)
    }

    private func lencana(_ sl: String, semasa: String?) -> some View {
        let w = waktuSlot(sl)
        let sudah = uzur == nil && s.solat.contains(sl)
        let warna = warnaWaktu(w)
        let kini = semasa == sl && !sudah
        // Tanda semak bersama warna supaya status tidak bergantung pada warna sahaja.
        return HStack(spacing: 2) {
            if sudah {
                Image(systemName: "checkmark").font(.system(size: 8, weight: .bold))
                    .accessibilityHidden(true)
            }
            Text(labelWaktu(w)).lineLimit(1).truncationMode(.tail)
        }
            .font(Fon.jakarta(11, 500))
            .foregroundStyle(sudah ? warna : tema.onSurfaceVariant)
            .padding(4)
            .frame(maxWidth: .infinity)
            .background(sudah ? warnaWaktuLembut(w) : .clear, in: Capsule())
            .overlay {
                if !sudah {
                    Capsule().strokeBorder(kini ? warna : tema.outlineVariant,
                                           style: StrokeStyle(lineWidth: 1, dash: kini ? [] : [4, 3]))
                }
            }
            .opacity(uzur != nil ? 0.55 : 1)
            .accessibilityElement(children: .combine)
            .accessibilityValue(sudah ? T.teks("jejak_selesai") : "")
    }

    @ViewBuilder private var quran: some View {
        let unit = unitPapar(s.quranUnit, bahasa: bahasa, n: s.quranHalaman)
        let siap = s.quranHalaman >= s.quranSasaran
        BarisStatus(label: T.teks("status_quran"), ikon: "book",
                    kanan: s.quranHalaman > 0 ? "\(s.quranHalaman) \(unit)" : T.teks("status_belum_dibaca"),
                    kananSiap: siap) {
            if let p = s.quranPenanda {
                let nama = (1...NAMA_SURAH.count).contains(p.surah) ? NAMA_SURAH[p.surah - 1] : String(p.surah)
                HStack(spacing: 0) {
                    Text(T.teks("status_terakhir") + ": ").foregroundStyle(tema.onSurfaceVariant)
                    Text(verbatim: "\(nama) \(p.surah):\(p.ayat)").fontWeight(.medium).lineLimit(1)
                    Text(verbatim: " · ").foregroundStyle(tema.onSurfaceVariant)
                    Button {
                        if let url = URL(string: "https://quran.com/\(p.surah)?startingVerse=\(p.ayat)") { bukaPautan(url) }
                    } label: {
                        Text(T.teks("status_buka")).fontWeight(.medium).underline().foregroundStyle(tema.primary)
                            .kawasanSentuh()
                    }
                    .buttonStyle(.plain)
                }
                .font(Fon.kecil)
            }
        }
    }
}

private struct BarisStatus<Isi: View>: View {
    @Environment(Tema.self) private var tema
    let label: String
    let ikon: String?
    let kanan: String
    var pertama = false
    var kananSiap = false
    @ViewBuilder var isi: () -> Isi

    var body: some View {
        if !pertama {
            Rectangle().fill(tema.warnaPembahagi).frame(height: 1).padding(.vertical, 16)
        }
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 0) {
                if let ikon {
                    Image(systemName: ikon).font(.system(size: 14)).foregroundStyle(tema.onSurfaceVariant)
                        .frame(width: 16).padding(.trailing, 8)
                }
                Text(label).font(Fon.jakarta(16, 600))
                Spacer(minLength: 8)
                if kananSiap {
                    Image(systemName: "checkmark").font(.system(size: 12, weight: .bold))
                        .foregroundStyle(tema.primary).padding(.trailing, 4)
                }
                Text(kanan).font(Fon.jakarta(14, kananSiap ? 600 : 400)).monospacedDigit()
                    .foregroundStyle(kananSiap ? tema.primary : tema.onSurfaceVariant)
            }
            isi()
        }
    }
}
