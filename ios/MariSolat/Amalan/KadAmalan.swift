import SwiftUI
import Teras

/// Indeks palet bagi amalan ini, sama dengan `warnaAmalan` web.
func indeksWarna(_ a: Amalan) -> Int {
    let n = a.warna ?? a.susunan
    return ((n % 6) + 6) % 6
}

/// `--amaran` web (baki Quran).
private let WARNA_AMARAN = dinamik(oklch(0.62, 0.15, 70), oklch(0.84, 0.12, 80))

private func labelFardu(_ w: Waktu) -> String { T.teks("waktu_\(w.rawValue)") }

private func ikonAmalan(_ a: Amalan) -> String {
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
    @ViewBuilder var isi: () -> Isi

    var body: some View {
        let i = indeksWarna(a)
        Kad(jarak: 16) {
            HStack(spacing: 12) {
                // Amalan lalai memakai warna tema (PALET_UTAMA web); yang lain warna paletnya sendiri.
                if adalahLalai(a) {
                    CipIkon(ikonAmalan(a), warna: tema.primary, lembut: tema.primaryContainer, saiz: 44)
                } else {
                    CipIkon(ikonAmalan(a), warna: Palet.w[i], lembut: Palet.lembut[i], saiz: 44)
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text(a.nama).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                    if let subtajuk {
                        Text(subtajuk).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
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
    let onTogol: (Waktu) -> Void

    var body: some View {
        let dibuat = log?.solat ?? []
        // Hari uzur: tiada kiraan "n daripada 5", label uzur sudah cukup.
        KadDasar(a: a, subtajuk: uzur != nil ? nil : T.teks("jejak_solat_siap", dibuat.filter { SLOT.contains($0) }.count)) {
            if let uzur {
                Text(T.teks("uzur_label.\(uzur)")).font(Fon.jakarta(12, 600))
                    .foregroundStyle(tema.onSurfaceVariant)
                    .padding(.horizontal, 12).padding(.vertical, 4)
                    .background(tema.surfaceVariant, in: Capsule())
            }
            Alir(jarak: 8, jarakBaris: 8) {
                ForEach(Waktu.fardu, id: \.self) { w in
                    let nama = labelFardu(w)
                    CipTogol(label: nama, aktif: dibuat.contains(w.rawValue),
                             latarAktif: warnaWaktu(w), teksAktif: .white, ikonAktif: .white,
                             sempadan: warnaWaktu(w).opacity(0.5), sempadanAktif: .clear,
                             labelAksesibiliti: T.teks("jejak_tanda_solat", nama)) { onTogol(w) }
                }
            }
            .disabled(uzur != nil)
        }
        // Gaya "tidak dijadualkan hari ini" yang sama (opacity-55 web).
        .opacity(uzur != nil ? 0.55 : 1)
    }
}

struct KadZikir: View {
    @Environment(Tema.self) private var tema
    let a: Amalan
    let log: LogHari?
    let onTogol: (Waktu, String) -> Void

    var body: some View {
        let item = a.item ?? []
        let n = log?.n ?? item.count
        KadDasar(a: a, subtajuk: T.teks("jejak_selepas_setiap")) {
            if !item.isEmpty {
                VStack(alignment: .leading, spacing: 12) {
                    ForEach(Waktu.fardu, id: \.self) { w in
                        let slot = log?.slot?[w.rawValue] ?? []
                        let lengkap = slotLengkap(log, w.rawValue, item.count)
                        VStack(alignment: .leading, spacing: 6) {
                            HStack(spacing: 8) {
                                Circle().fill(warnaWaktu(w)).frame(width: 10, height: 10)
                                Text(labelFardu(w)).font(Fon.jakarta(14, 600))
                                Text(T.teks("jejak_waktu_kira", min(slot.count, n), n))
                                    .font(Fon.jakarta(12, 500)).monospacedDigit()
                                    .foregroundStyle(lengkap ? warnaWaktu(w) : tema.onSurfaceVariant)
                            }
                            Alir(jarak: 8, jarakBaris: 6) {
                                ForEach(item, id: \.id) { z in
                                    CipTogol(label: z.nama, aktif: slot.contains(z.id),
                                             latarAktif: warnaWaktuLembut(w), teksAktif: tema.onSurface,
                                             ikonAktif: warnaWaktu(w), sempadan: tema.outlineVariant,
                                             sempadanAktif: warnaWaktu(w)) { onTogol(w, z.id) }
                                }
                            }
                        }
                    }
                }
            }
        }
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
        let sub = baki > 0 ? T.teks("jejak_perlu", sasaran + baki, unit, sasaran, baki) : T.teks("jejak_sasaran", sasaran, unit)
        KadDasar(a: a, subtajuk: sub) {
            Pengira(a: a, jumlah: log?.jumlah ?? 0, sasaran: sasaran, unit: unit, onUbah: onUbah)
            if dilunas > 0 {
                Text(T.teks("jejak_dilunas", dilunas)).font(Fon.jakarta(14, 600)).foregroundStyle(WARNA_AMARAN)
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
        KadDasar(a: a, subtajuk: T.teks("jejak_sasaran", sasaran, unit)) {
            Pengira(a: a, jumlah: log?.jumlah ?? 0, sasaran: sasaran, unit: unit, onUbah: onUbah)
        }
    }
}

/// Amalan berjadual (puasa sunat dsb.): satu togol selesai, dipaparkan pada hari yang dijadualkan sahaja.
struct KadJadual: View {
    let a: Amalan
    let log: LogHari?
    let onTogol: () -> Void

    var body: some View {
        let siap = log?.selesai == true
        let warna = Palet.w[indeksWarna(a)]
        KadDasar(a: a, subtajuk: nil) {
            CipTogol(label: T.teks(siap ? "jejak_selesai" : "jejak_belum_selesai"), aktif: siap,
                     latarAktif: warna, teksAktif: .white, ikonAktif: .white,
                     sempadan: warna.opacity(0.5), sempadanAktif: .clear, aksi: onTogol)
        }
    }
}
