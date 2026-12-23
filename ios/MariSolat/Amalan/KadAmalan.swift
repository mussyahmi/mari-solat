import SwiftUI
import Teras

/// Indeks palet bagi amalan ini, sama dengan `warnaAmalan` web.
func indeksWarna(_ a: Amalan) -> Int {
    let n = a.warna ?? a.susunan
    return ((n % 6) + 6) % 6
}

private func labelFardu(_ w: Waktu) -> String { T.teks("waktu_\(w.rawValue)") }

func ikonAmalan(_ a: Amalan) -> String {
    if a.jenis == "solat" { return "sun.horizon.fill" }
    if a.jenis == "zikir" { return "leaf.fill" }
    if adalahQuran(a) { return "book.fill" }
    if a.jenis == "jadual" { return "calendar.badge.checkmark" }
    return "scope"
}

/// Kad putih dengan cip ikon berwarna dan tajuk; setiap amalan ada warnanya sendiri.
private struct KadDasar<Isi: View>: View {
    @Environment(Tema.self) private var tema
    let a: Amalan
    let subtajuk: String?
    var kanan: AnyView? = nil
    @ViewBuilder var isi: () -> Isi

    @ViewBuilder private var cip: some View {
        let i = indeksWarna(a)
        // Amalan lalai memakai warna tema (PALET_UTAMA web); yang lain warna paletnya sendiri.
        if adalahLalai(a) {
            CipIkon(ikonAmalan(a), warna: tema.primary, lembut: tema.primaryContainer, saiz: 44)
        } else {
            CipIkon(ikonAmalan(a), warna: Palet.w[i], lembut: Palet.lembut[i], saiz: 44)
        }
    }

    private var tajuk: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(a.nama).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
            if let subtajuk {
                Text(subtajuk).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    var body: some View {
        Kad(jarak: 16) {
            // Tajuk dan kanan sebaris; jika tidak muat (tajuk panjang, dua pil), kanan turun di bawah tajuk.
            if let kanan {
                ViewThatFits(in: .horizontal) {
                    HStack(spacing: 12) { cip; tajuk; kanan }
                    VStack(alignment: .leading, spacing: 8) {
                        HStack(spacing: 12) { cip; tajuk }
                        kanan
                    }
                }
            } else {
                HStack(spacing: 12) { cip; tajuk }
            }
            isi()
        }
    }
}

/// Cip penapis berbentuk pil (FilterChip Material): tanda semak apabila aktif.
private struct CipTogol: View {
    @Environment(Tema.self) private var tema
    let label: String
    let aktif: Bool
    let latarAktif: Color
    let teksAktif: Color
    let ikonAktif: Color
    let sempadan: Color
    let sempadanAktif: Color
    var labelAksesibiliti: String?
    let aksi: () -> Void

    var body: some View {
        Button(action: aksi) {
            HStack(spacing: 6) {
                if aktif {
                    Image(systemName: "checkmark").font(.system(size: 12, weight: .bold)).foregroundStyle(ikonAktif)
                }
                Text(label).font(Fon.jakarta(14, 500)).foregroundStyle(aktif ? teksAktif : tema.onSurfaceVariant)
            }
            .padding(.leading, aktif ? 10 : 14)
            .padding(.trailing, 14)
            .frame(minHeight: 34)
            .background(aktif ? latarAktif : .clear, in: Capsule())
            .overlay { Capsule().strokeBorder(aktif ? sempadanAktif : sempadan, lineWidth: 1) }
            // Pil kekal 34 tinggi; kawasan sentuh dibesarkan ke 44.
            .kawasanSentuh(menegak: 5, mendatar: 0)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(labelAksesibiliti ?? label)
        .accessibilityAddTraits(aktif ? .isSelected : [])
    }
}

struct KadSolat: View {
    @Environment(Tema.self) private var tema
    let a: Amalan
    let log: LogHari?
    /// Jenis uzur hari ini ("haid" / "nifas"): kad dipudarkan dan tidak boleh ditanda.
    var uzur: String?
    /// Waktu hari dipilih; kosong = kad tanpa masa.
    var masa: [Waktu: Date] = [:]
    /// Waktu fardu yang sedang berjalan (hari ini sahaja).
    var sekarang: Waktu?
    /// Waktu yang belum masuk hari ini (belum boleh ditanda).
    var belumMasuk: (Waktu) -> Bool = { _ in false }
    /// Sebelum `mula` amalan Solat: waktu dipaparkan tetapi tanpa butang tanda (seperti web).
    var bolehTanda = true
    /// Butang Haid / Nifas di sebelah kanan kepala kad.
    var kanan: AnyView? = nil
    let onTogol: (Waktu) -> Void

    var body: some View {
        let dibuat = log?.solat ?? []
        // Hari uzur: tiada kiraan "n daripada 5", label uzur sudah cukup.
        KadDasar(a: a, subtajuk: uzur != nil ? nil : T.teks("jejak_solat_siap", dibuat.filter { SLOT.contains($0) }.count), kanan: kanan) {
            if let uzur {
                Text(T.teks("uzur_label.\(uzur)")).font(Fon.jakarta(12, 600))
                    .foregroundStyle(tema.onSurfaceVariant)
                    .padding(.horizontal, 12).padding(.vertical, 4)
                    .background(tema.surfaceVariant, in: Capsule())
            }
            VStack(spacing: 8) {
                ForEach(Waktu.fardu, id: \.self) { w in baris(w, sudah: dibuat.contains(w.rawValue)) }
            }
            if let nota = notaWaktu {
                Text(nota).font(Fon.kecil).monospacedDigit().foregroundStyle(tema.onSurfaceVariant)
            }
        }
        // Gaya "tidak dijadualkan hari ini" yang sama (opacity-55 web).
        .opacity(uzur != nil ? 0.55 : 1)
    }

    /// "Imsak 5:44 AM · Syuruk 7:04 AM · Dhuha 7:27 AM"; kosong tanpa ketiga-tiganya.
    private var notaWaktu: String? {
        guard let im = masa[.imsak], let sy = masa[.syuruk], let dh = masa[.dhuha] else { return nil }
        return "\(T.teks("waktu_imsak")) \(formatJam(im)) · \(T.teks("waktu_syuruk")) \(formatJam(sy)) · \(T.teks("waktu_dhuha")) \(formatJam(dh))"
    }

    private func baris(_ w: Waktu, sudah: Bool) -> some View {
        let nama = labelFardu(w)
        let kini = sekarang == w
        let belum = belumMasuk(w) && !sudah
        let warna = warnaWaktu(w)
        var masaTeks = masa[w].map(formatJam)
        if w == .subuh, let sy = masa[.syuruk], masaTeks != nil { masaTeks! += " · \(T.teks("waktu_syuruk")) \(formatJam(sy))" }
        return HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 8) {
                    Text(nama).font(Fon.jakarta(16, 700)).foregroundStyle(tema.onSurface)
                    if kini {
                        Text(T.teks("jejak_sekarang")).font(Fon.jakarta(11, 600)).foregroundStyle(warna)
                            .padding(.horizontal, 6).padding(.vertical, 1)
                            .background(tema.surface.opacity(0.7), in: Capsule())
                    }
                }
                if let masaTeks {
                    Text(masaTeks).font(Fon.jakarta(12)).monospacedDigit()
                        .foregroundStyle(kini ? warna : tema.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if bolehTanda { Button { onTogol(w) } label: {
                ZStack {
                    if sudah {
                        Circle().fill(warna)
                        Image(systemName: "checkmark").font(.system(size: 14, weight: .heavy)).foregroundStyle(.white)
                    } else {
                        Circle().strokeBorder(warna.opacity(0.55), lineWidth: 2.5)
                    }
                }
                .frame(width: 36, height: 36)
                .opacity(belum ? 0.5 : 1)
                .frame(width: 44, height: 44).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(uzur != nil)
            .accessibilityLabel(T.teks("jejak_tanda_solat", nama))
            .accessibilityAddTraits(sudah ? .isSelected : [])
            }
        }
        .padding(.leading, 14).padding(.trailing, 4).padding(.vertical, 4)
        .background(kini ? warnaWaktuLembut(w) : tema.surfaceVariant.opacity(0.5),
                    in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay {
            if kini { RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(warna.opacity(0.45), lineWidth: 1) }
        }
    }
}

struct KadZikir: View {
    @Environment(Tema.self) private var tema
    let a: Amalan
    let log: LogHari?
    /// Waktu fardu semasa (label "sekarang"); nil pada hari lepas atau tanpa data waktu.
    let sekarang: String?
    let onTogol: (Waktu, String) -> Void
    /// Tanda semua (benar) atau kosongkan (palsu) satu waktu.
    let onTandaWaktu: (Waktu, Bool) -> Void
    let onSimpanSenarai: ([ItemZikir]) -> Void
    let onBuang: (ItemZikir) -> Void
    @State private var ubah = false
    @State private var baru = ""
    /// Satu waktu terbuka pada satu masa; hari ini bermula pada waktu semasa, hari lepas tertutup (sama seperti web).
    @State private var buka: String?
    @State private var sudahBuka = false
    @FocusState private var fokusBaru: Bool

    private var warna: Color { adalahLalai(a) ? tema.primary : Palet.w[indeksWarna(a)] }

    var body: some View {
        let item = a.item ?? []
        let n = log?.n ?? item.count
        let siap = bilWaktuSiap(log, item.count)
        KadDasar(a: a, subtajuk: T.teks("jejak_selepas_setiap"), kanan: AnyView(butangUbah)) {
            if ubah {
                suntingan(item)
            } else {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(spacing: 10) {
                        HStack(spacing: 6) {
                            ForEach(Waktu.fardu, id: \.self) { w in
                                Capsule().fill(segmen(w, item.count)).frame(height: 8)
                            }
                        }
                        Text(T.teks("jejak_zikir_bil_waktu", siap)).font(Fon.jakarta(12, 600)).monospacedDigit()
                            .foregroundStyle(tema.onSurfaceVariant).fixedSize()
                    }
                    .accessibilityElement(children: .combine)
                    VStack(spacing: 0) {
                        ForEach(Array(Waktu.fardu.enumerated()), id: \.element) { i, w in
                            if i > 0 { Divider().opacity(0.4) }
                            barisSlot(w, item, n)
                        }
                    }
                    butangTambah
                }
            }
        }
        .onAppear {
            if !sudahBuka { sudahBuka = true; buka = sekarang }
        }
        // Hari bertukar (sekarang hanya ada pada hari ini): buka waktu semasa, atau tutup semua.
        .onChange(of: sekarang == nil) { _, _ in buka = sekarang }
    }

    /// Satu baris waktu: bulatan menanda semua, selebihnya baris membuka senarai zikirnya.
    private func barisSlot(_ w: Waktu, _ item: [ItemZikir], _ n: Int) -> some View {
        let slot = log?.slot?[w.rawValue] ?? []
        let lengkap = slotLengkap(log, w.rawValue, item.count)
        let terbuka = buka == w.rawValue
        return VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 0) {
                Button { onTandaWaktu(w, !lengkap) } label: {
                    ZStack {
                        if lengkap {
                            Circle().fill(warna)
                            Image(systemName: "checkmark").font(.system(size: 12, weight: .heavy)).foregroundStyle(.white)
                        } else {
                            Circle().strokeBorder(slot.isEmpty ? tema.outlineVariant : warna.opacity(0.6), lineWidth: 2)
                        }
                    }
                    .frame(width: 24, height: 24)
                    .frame(width: 44, height: 44).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(T.teks("jejak_tanda_waktu", labelFardu(w)))
                .accessibilityAddTraits(lengkap ? .isSelected : [])
                Button { withAnimation(.easeOut(duration: 0.2)) { buka = terbuka ? nil : w.rawValue } } label: {
                    HStack(spacing: 8) {
                        Text(labelFardu(w)).font(Fon.jakarta(14, 500)).foregroundStyle(tema.onSurface)
                        if sekarang == w.rawValue {
                            Text(T.teks("jejak_sekarang")).font(Fon.jakarta(12, 500)).foregroundStyle(tema.primary)
                        }
                        Spacer(minLength: 0)
                        Text(T.teks("jejak_waktu_kira", min(slot.count, n), n))
                            .font(Fon.jakarta(14)).monospacedDigit().foregroundStyle(tema.onSurfaceVariant)
                        Image(systemName: "chevron.down").font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(tema.onSurfaceVariant)
                            .rotationEffect(.degrees(terbuka ? 180 : 0))
                    }
                    .padding(.leading, 8).frame(minHeight: 44).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(.isButton)
                .accessibilityValue(T.teks(terbuka ? "jejak_zikir_terbuka" : "jejak_zikir_tertutup"))
            }
            if terbuka {
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(item, id: \.id) { z in
                        let ada = slot.contains(z.id)
                        HStack(spacing: 0) {
                            Button { onTogol(w, z.id) } label: {
                                HStack(spacing: 12) {
                                    ZStack {
                                        if ada {
                                            RoundedRectangle(cornerRadius: 6, style: .continuous).fill(warna)
                                            Image(systemName: "checkmark").font(.system(size: 10, weight: .heavy)).foregroundStyle(.white)
                                        } else {
                                            RoundedRectangle(cornerRadius: 6, style: .continuous).strokeBorder(tema.outlineVariant, lineWidth: 2)
                                        }
                                    }
                                    .frame(width: 20, height: 20)
                                    Text(z.nama).font(Fon.jakarta(14))
                                        .foregroundStyle(ada ? tema.onSurfaceVariant : tema.onSurface)
                                        .strikethrough(ada, color: tema.onSurfaceVariant.opacity(0.4))
                                        .multilineTextAlignment(.leading)
                                    Spacer(minLength: 0)
                                }
                                .frame(minHeight: 44).contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(ada ? .isSelected : [])
                            if item.count > 1 {
                                Button { onBuang(z) } label: {
                                    Text(T.teks("jejak_zikir_buang")).font(Fon.jakarta(12, 600)).foregroundStyle(tema.error)
                                        .padding(.horizontal, 10).frame(minHeight: 44).contentShape(Rectangle())
                                }
                                .buttonStyle(.plain)
                                .accessibilityLabel(T.teks("jejak_zikir_buang_n", z.nama))
                            }
                        }
                    }
                    Button { onTandaWaktu(w, !lengkap) } label: {
                        Text(T.teks(lengkap ? "jejak_kosongkan" : "jejak_tanda_semua"))
                            .font(Fon.jakarta(14, 500)).foregroundStyle(warna)
                            .frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                .padding(.leading, 36).padding(.bottom, 8)
            }
        }
    }

    /// Lima segmen, satu bagi setiap waktu: penuh, separa (40%) atau kosong.
    private func segmen(_ w: Waktu, _ n: Int) -> Color {
        if slotLengkap(log, w.rawValue, n) { return warna }
        if (log?.slot?[w.rawValue]?.count ?? 0) > 0 { return warna.opacity(0.4) }
        return tema.outlineVariant
    }

    private var butangUbah: some View {
        Button { withAnimation(.easeOut(duration: 0.2)) { ubah.toggle() } } label: {
            HStack(spacing: 6) {
                Image(systemName: ubah ? "checkmark" : "pencil").font(.system(size: 13, weight: .semibold))
                if ubah { Text(T.teks("jejak_zikir_siap")).font(Fon.jakarta(14, 600)) }
            }
            .foregroundStyle(ubah ? tema.onPrimary : tema.primary)
            .padding(.horizontal, 14).frame(minHeight: 44)
            .background(ubah ? tema.primary : tema.surfaceVariant, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(T.teks(ubah ? "jejak_zikir_siap" : "jejak_zikir_ubah_senarai"))
        .accessibilityAddTraits(ubah ? .isSelected : [])
    }

    private var butangTambah: some View {
        Button { withAnimation(.easeOut(duration: 0.2)) { ubah = true }; fokusBaru = true } label: {
            HStack(spacing: 6) {
                Image(systemName: "plus").font(.system(size: 13, weight: .bold))
                Text(T.teks("jejak_zikir_tambah")).font(Fon.jakarta(14, 600))
            }
            .foregroundStyle(warna)
            .frame(maxWidth: .infinity, minHeight: 44)
            .overlay { Capsule().strokeBorder(warna.opacity(0.4), style: StrokeStyle(lineWidth: 1, dash: [4, 3])) }
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    /// Senarai diubah terus di sini; setiap perubahan disimpan serta-merta.
    private func suntingan(_ item: [ItemZikir]) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(spacing: 0) {
                ForEach(Array(item.enumerated()), id: \.element.id) { i, z in
                    BarisSunting(nama: z.nama,
                                 bolehNaik: i > 0, bolehTurun: i < item.count - 1, bolehBuang: item.count > 1,
                                 onNama: { onSimpanSenarai(namaSemulaItemZikir(item, z.id, $0)) },
                                 onNaik: { onSimpanSenarai(alihItemZikir(item, i, -1)) },
                                 onTurun: { onSimpanSenarai(alihItemZikir(item, i, 1)) },
                                 onBuang: { onBuang(z) })
                    if i < item.count - 1 { Divider().opacity(0.4) }
                }
            }
            .padding(.horizontal, 12)
            .background(tema.surfaceVariant.opacity(0.6), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            HStack(spacing: 8) {
                TextField(T.teks("jejak_zikir_baru"), text: $baru)
                    .font(Fon.jakarta(16))
                    .focused($fokusBaru)
                    .submitLabel(.done)
                    .onSubmit(tambah)
                    .padding(.horizontal, 16).frame(minHeight: 44)
                    .background(tema.surfaceVariant, in: Capsule())
                    .onChange(of: baru) { _, v in if v.count > 60 { baru = String(v.prefix(60)) } }
                Button(action: tambah) {
                    Image(systemName: "plus").font(.system(size: 16, weight: .bold)).foregroundStyle(tema.onPrimary)
                        .frame(width: 44, height: 44).background(tema.primary, in: Circle())
                        .opacity(baru.trimmingCharacters(in: .whitespaces).isEmpty ? 0.4 : 1)
                }
                .buttonStyle(.plain)
                .disabled(baru.trimmingCharacters(in: .whitespaces).isEmpty)
                .accessibilityLabel(T.teks("jejak_zikir_tambah"))
            }
        }
    }

    private func tambah() {
        let senarai = tambahItemZikir(a.item ?? [], nama: baru)
        guard senarai.count != (a.item ?? []).count else { return }
        onSimpanSenarai(senarai)
        baru = ""
    }
}

/// Satu baris senarai zikir: nama boleh diubah (disimpan apabila selesai), naik, turun, buang.
private struct BarisSunting: View {
    @Environment(Tema.self) private var tema
    let nama: String
    let bolehNaik: Bool
    let bolehTurun: Bool
    let bolehBuang: Bool
    let onNama: (String) -> Void
    let onNaik: () -> Void
    let onTurun: () -> Void
    let onBuang: () -> Void
    @State private var teks: String
    @FocusState private var fokus: Bool

    init(nama: String, bolehNaik: Bool, bolehTurun: Bool, bolehBuang: Bool,
         onNama: @escaping (String) -> Void, onNaik: @escaping () -> Void,
         onTurun: @escaping () -> Void, onBuang: @escaping () -> Void) {
        self.nama = nama; self.bolehNaik = bolehNaik; self.bolehTurun = bolehTurun; self.bolehBuang = bolehBuang
        self.onNama = onNama; self.onNaik = onNaik; self.onTurun = onTurun; self.onBuang = onBuang
        _teks = State(initialValue: nama)
    }

    var body: some View {
        HStack(spacing: 0) {
            TextField(String(), text: $teks)
                .font(Fon.jakarta(14))
                .focused($fokus)
                .submitLabel(.done)
                .onSubmit { selesai() }
                .onChange(of: fokus) { _, f in if !f { selesai() } }
                .onChange(of: nama) { _, n in if !fokus { teks = n } }
                .onChange(of: teks) { _, v in if v.count > 60 { teks = String(v.prefix(60)) } }
                .accessibilityLabel(nama)
                .frame(minHeight: 44)
            ikon("arrow.up", "jejak_naik", bolehNaik, onNaik)
            ikon("arrow.down", "jejak_turun", bolehTurun, onTurun)
            Button(action: onBuang) {
                Text(T.teks("jejak_zikir_buang")).font(Fon.jakarta(14, 600)).foregroundStyle(tema.error)
                    .padding(.horizontal, 8).frame(minHeight: 44).contentShape(Rectangle())
                    .opacity(bolehBuang ? 1 : 0.25)
            }
            .buttonStyle(.plain)
            .disabled(!bolehBuang)
            .accessibilityLabel(T.teks("jejak_zikir_buang_n", nama))
        }
    }

    /// Nama kosong atau tidak berubah dipulihkan, seperti web.
    private func selesai() {
        let n = teks.trimmingCharacters(in: .whitespacesAndNewlines)
        if !n.isEmpty, n != nama { onNama(n) } else { teks = nama }
    }

    private func ikon(_ nama: String, _ kunci: String, _ aktif: Bool, _ aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            Image(systemName: nama).font(.system(size: 14, weight: .semibold)).foregroundStyle(tema.onSurfaceVariant)
                .frame(width: 40, height: 44).contentShape(Rectangle()).opacity(aktif ? 1 : 0.25)
        }
        .buttonStyle(.plain)
        .disabled(!aktif)
        .accessibilityLabel(T.teks(kunci))
    }
}

private struct Pengira: View {
    @Environment(Tema.self) private var tema
    let a: Amalan
    let jumlah: Int
    let sasaran: Int
    let unit: String
    let onUbah: (Int) -> Void

    var body: some View {
        let warna = Palet.w[indeksWarna(a)]
        HStack {
            Button { onUbah(-1) } label: {
                Image(systemName: "minus").font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(tema.onSecondary)
                    .frame(width: 44, height: 44)
                    .background(tema.secondary, in: Circle())
                    .opacity(jumlah > 0 ? 1 : 0.4)
            }
            .buttonStyle(.plain)
            .disabled(jumlah <= 0)
            .accessibilityLabel(T.teks("jejak_kurang"))
            Spacer(minLength: 8)
            Text(T.teks("jejak_kira", jumlah, sasaran, unit))
                .font(Fon.jakarta(24, 600)).monospacedDigit()
                .foregroundStyle(jumlah >= sasaran ? warna : tema.onSurface)
                .multilineTextAlignment(.center)
            Spacer(minLength: 8)
            Button { onUbah(1) } label: {
                Image(systemName: "plus").font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(.white)
                    .frame(width: 44, height: 44)
                    .background(warna, in: Circle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(T.teks("jejak_tambah"))
        }
    }
}

/// Bar kemajuan ke arah jumlah perlu hari ini (termasuk baki); amaran apabila baki belum langsai.
private struct BarKemajuan: View {
    @Environment(Tema.self) private var tema
    let k: KemajuanSasaran
    let warna: Color

    var body: some View {
        GeometryReader { g in
            ZStack(alignment: .leading) {
                Capsule().fill(tema.surfaceVariant)
                Capsule().fill(k.amaran ? WarnaAmaran.teks : warna).frame(width: g.size.width * CGFloat(k.kadar))
            }
        }
        .frame(height: 8)
        .accessibilityHidden(true)
    }
}

/**
 * Pengira muka surat, sasaran hari ini beserta baki (Quran sahaja) dan penanda bacaan terakhir.
 * `baki` ialah baki terkumpul sebelum hari dipilih; `dilunas` > 0 jika hari itu melunaskan baki.
 */
struct KadQuran: View {
    @Environment(Tema.self) private var tema
    let a: Amalan
    let log: LogHari?
    let bahasa: String
    let baki: Int
    let dilunas: Int
    let onUbah: (Int) -> Void
    let onSimpanPenanda: (Int, Int) -> Void
    @State private var dialog = false

    var body: some View {
        let sasaran = max(a.sasaran ?? 1, 1)
        let unit = unitPapar(a.unit, bahasa: bahasa, n: sasaran)
        let k = kemajuanSasaran(sasaran: sasaran, baki: baki, dibuat: log?.jumlah ?? 0)
        let sub = k.tunjukPerlu ? T.teks("jejak_perlu", k.perlu, unitPapar(a.unit, bahasa: bahasa, n: k.perlu), sasaran, baki) : T.teks("jejak_sasaran", sasaran, unit)
        KadDasar(a: a, subtajuk: sub) {
            // + dan - turut menggerakkan penanda satu muka surat jika ada (seperti web), lalu disimpan
            // melalui jalan yang sama dengan Kemas kini.
            Pengira(a: a, jumlah: log?.jumlah ?? 0, sasaran: sasaran, unit: unit, onUbah: { d in
                onUbah(d)
                if let p = a.penanda {
                    let baru = d > 0 ? tambahMuka(p) : tolakMuka(p)
                    onSimpanPenanda(baru.surah, baru.ayat)
                }
            })
            BarKemajuan(k: k, warna: Palet.w[indeksWarna(a)])
            if dilunas > 0 {
                Text(T.teks("jejak_dilunas", dilunas)).font(Fon.jakarta(14, 600)).foregroundStyle(WarnaAmaran.teks)
            }
            HStack(spacing: 4) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(T.teks("jejak_terakhir")).font(Fon.jakarta(12)).foregroundStyle(tema.onSurfaceVariant)
                    if let p = a.penanda {
                        Text(verbatim: "\(NAMA_SURAH[safe: p.surah - 1] ?? String(p.surah)) \(p.surah):\(p.ayat)")
                            .font(Fon.jakarta(14, 500))
                    } else {
                        Text(T.teks("jejak_tiada_penanda")).font(Fon.jakarta(14, 500))
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if let p = a.penanda {
                    butangTeks(T.teks("jejak_buka")) {
                        if let url = URL(string: "https://quran.com/\(p.surah)?startingVerse=\(p.ayat)") { bukaPautan(url) }
                    }
                }
                butangTeks(T.teks("jejak_kemas")) { dialog = true }
            }
            .padding(.leading, 14).padding(.trailing, 6).padding(.vertical, 6)
            .background(tema.surfaceVariant, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .sheet(isPresented: $dialog) {
            DialogPenanda(asal: a.penanda, onSimpan: { s, y in dialog = false; onSimpanPenanda(s, y) },
                          onTutup: { dialog = false })
        }
    }

    private func butangTeks(_ s: String, _ aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            Text(s).font(Fon.jakarta(14, 600)).foregroundStyle(tema.primary)
                .padding(.horizontal, 10).frame(minHeight: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private extension Array {
    subscript(safe i: Int) -> Element? { indices.contains(i) ? self[i] : nil }
}

private struct DialogPenanda: View {
    @Environment(Tema.self) private var tema
    let asal: Penanda?
    let onSimpan: (Int, Int) -> Void
    let onTutup: () -> Void
    @State private var surah: Int
    @State private var teksAyat: String

    init(asal: Penanda?, onSimpan: @escaping (Int, Int) -> Void, onTutup: @escaping () -> Void) {
        self.asal = asal; self.onSimpan = onSimpan; self.onTutup = onTutup
        _surah = State(initialValue: min(max(asal?.surah ?? 1, 1), 114))
        _teksAyat = State(initialValue: String(asal?.ayat ?? 1))
    }

    var body: some View {
        let maks = AYAT_SURAH[surah - 1]
        let ayat = Int(teksAyat)
        let sah = ayat.map { (1...maks).contains($0) } ?? false
        VStack(alignment: .leading, spacing: 16) {
            Text(T.teks("jejak_terakhir")).paparan(24)
            Text(T.teks("jejak_penanda_huraian")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
            Menu {
                Picker(selection: $surah) {
                    ForEach(1...114, id: \.self) { i in
                        Text(verbatim: "\(i). \(NAMA_SURAH[i - 1])").tag(i)
                    }
                } label: { EmptyView() }
            } label: {
                HStack {
                    Text(verbatim: "\(T.teks("jejak_surah")): \(surah). \(NAMA_SURAH[surah - 1])")
                        .font(Fon.jakarta(16, 500)).foregroundStyle(tema.onSurface)
                    Spacer()
                    Image(systemName: "chevron.up.chevron.down").foregroundStyle(tema.onSurfaceVariant)
                }
                .padding(.horizontal, 16).frame(minHeight: 48)
                .overlay { RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(tema.outline, lineWidth: 1) }
            }
            VStack(alignment: .leading, spacing: 6) {
                Text(T.teks("jejak_ayat", maks)).font(Fon.jakarta(12, 500))
                    .foregroundStyle(sah ? tema.onSurfaceVariant : tema.error)
                TextField(String(), text: $teksAyat)
                    .keyboardType(.numberPad)
                    .font(Fon.jakarta(16))
                    .padding(.horizontal, 16).frame(minHeight: 48)
                    .overlay {
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .strokeBorder(sah ? tema.outline : tema.error, lineWidth: 1)
                    }
                    .onChange(of: teksAyat) { _, v in
                        let bersih = String(v.filter(\.isNumber).prefix(3))
                        if bersih != v { teksAyat = bersih }
                    }
                // Nombor di luar julat: beritahu had sebenar, bukan warna merah sahaja.
                if ayat != nil && !sah {
                    Text(T.teks("jejak_ayat_ralat", maks)).font(Fon.jakarta(12, 500)).foregroundStyle(tema.error)
                }
            }
            HStack(spacing: 8) {
                Spacer()
                ButangPil(label: T.teks("jejak_batal"), utama: false, aksi: onTutup)
                ButangPil(label: T.teks("jejak_simpan")) { if let ayat, sah { onSimpan(surah, ayat) } }
                    .disabled(!sah)
            }
        }
        .padding(24)
        .frame(maxHeight: .infinity, alignment: .top)
        .foregroundStyle(tema.onSurface)
        .presentationDetents([.medium])
        .latarHelaianKaca()
    }
}

/// Amalan `sasaran` biasa: pengira tanpa baki.
struct KadSasaran: View {
    let a: Amalan
    let log: LogHari?
    let bahasa: String
    let onUbah: (Int) -> Void

    var body: some View {
        let sasaran = max(a.sasaran ?? 1, 1)
        let unit = unitPapar(a.unit, bahasa: bahasa, n: sasaran)
        let k = kemajuanSasaran(sasaran: sasaran, baki: 0, dibuat: log?.jumlah ?? 0)
        KadDasar(a: a, subtajuk: T.teks("jejak_sasaran", sasaran, unit)) {
            Pengira(a: a, jumlah: log?.jumlah ?? 0, sasaran: sasaran, unit: unit, onUbah: onUbah)
            BarKemajuan(k: k, warna: Palet.w[indeksWarna(a)])
        }
    }
}

/// Amalan berjadual (puasa sunat dsb.): satu togol selesai, dipaparkan pada hari yang dijadualkan sahaja.
struct KadJadual: View {
    let a: Amalan
    let log: LogHari?
    /// Hari Syawal yang sudah berpuasa tahun ini (amalan Syawal sahaja).
    var syawal: Int?
    let onTogol: () -> Void

    var body: some View {
        let siap = log?.selesai == true
        let warna = Palet.w[indeksWarna(a)]
        KadDasar(a: a, subtajuk: syawal.map { T.teks("jejak_syawal_ini", $0, SASARAN_SYAWAL) } ?? teksJadualAmalan(a.jadual)) {
            CipTogol(label: T.teks(siap ? "jejak_selesai" : "jejak_belum_selesai"), aktif: siap,
                     latarAktif: warna, teksAktif: .white, ikonAktif: .white,
                     sempadan: warna.opacity(0.5), sempadanAktif: .clear, aksi: onTogol)
        }
    }
}

/// Amalan yang tidak dijadualkan pada hari dipilih: kad dipudarkan, seperti web (opacity-55).
struct KadPudar: View {
    @Environment(Tema.self) private var tema
    let a: Amalan

    var body: some View {
        KadDasar(a: a, subtajuk: T.teks("jejak_tiada_jadual_hari")) {
            Text(a.jenis == "jadual" ? teksJadualAmalan(a.jadual) : T.teks("jejak_belum_bermula"))
                .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
        }
        .opacity(0.55)
        .accessibilityElement(children: .combine)
    }
}
