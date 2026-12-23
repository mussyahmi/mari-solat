import SwiftUI
import Teras

/// "yyyy-MM-dd" ke tengah hari MYT (untuk DatePicker) dan sebaliknya.
func keDate(_ s: String) -> Date {
    let p = s.split(separator: "-").compactMap { Int($0) }
    guard p.count == 3 else { return Date() }
    return kalendarMYT.date(from: DateComponents(year: p[0], month: p[1], day: p[2], hour: 12)) ?? Date()
}

func keTarikh(_ d: Date) -> String {
    let c = kalendarMYT.dateComponents([.year, .month, .day], from: d)
    return String(format: "%04d-%02d-%02d", c.year ?? 1970, c.month ?? 1, c.day ?? 1)
}

/// Pil bersempadan seperti PIL web; `aktif` = isi warna utama.
private struct PilUzur: View {
    @Environment(Tema.self) private var tema
    let label: String
    var ikon: String?
    var lembut = false
    let aksi: () -> Void

    var body: some View {
        Button(action: aksi) {
            HStack(spacing: 6) {
                if let ikon { Image(systemName: ikon).font(.system(size: 13, weight: .semibold)) }
                Text(label).font(Fon.jakarta(14, 600))
            }
            .foregroundStyle(lembut ? tema.primary : tema.onSurface)
            .padding(.horizontal, 12).frame(minHeight: 34)
            .background(lembut ? tema.primary.opacity(0.1) : .clear, in: Capsule())
            .overlay { Capsule().strokeBorder(lembut ? tema.primary.opacity(0.4) : tema.outlineVariant, lineWidth: 1) }
            // Pil kekal 34 tinggi; kawasan sentuh dibesarkan ke 44.
            .kawasanSentuh(menegak: 5, mendatar: 0)
        }
        .buttonStyle(.plain)
    }
}

/// Butang Haid / Nifas di Jejak Ibadah (ButangUzur web): lembaran untuk tambah atau ubah rekod.
/// Butang mengikut hari dipilih: jika hari itu dalam satu rekod, rekod itu dibuka untuk diubah.
/// Pil Tamat awal hanya bila hari dipilih ialah hari ini.
struct ButangUzur: View {
    @Environment(StorUzur.self) private var stor
    let hariIni: String
    let dipilih: String
    /// Dipanggil selepas butang disembunyikan; Jejak Ibadah memaparkan toast dengan Buat asal.
    var onSembunyi: () -> Void = {}
    @State private var buka = false
    @State private var gagal = false

    var body: some View {
        let ada = uzurPada(stor.senarai, dipilih)
        if tunjukButangUzur(sembunyi: stor.sembunyi, hariDalamRekod: ada != nil) {
        Alir(jarak: 8, jarakBaris: 8) {
            PilUzur(label: ada.map { teksHingga($0) } ?? T.teks("uzur_butang"), ikon: "drop", lembut: ada != nil) {
                buka = true
            }
            if let aktif = ada, dipilih == hariIni {
                PilUzur(label: T.teks("uzur_tamat_awal")) {
                    // Satu tulisan pada satu masa; StorUzur mengabaikan ketikan berganda.
                    Task { if await stor.tamatkan(aktif, hariIni: hariIni) == false { gagal = true } }
                }
                .disabled(stor.sibuk)
            }
        }
        .sheet(isPresented: $buka) { LembaranUzur(hariIni: hariIni, ada: ada, onSembunyi: onSembunyi) }
        .alert(T.teks("uzur_gagal"), isPresented: $gagal) { Button("OK", role: .cancel) {} }
        }
    }

    private func teksHingga(_ u: Uzur) -> String {
        let p = u.tamat.split(separator: "-").compactMap { Int($0) }
        let tarikh = p.count == 3 ? "\(p[2]) \(T.teks("nama_bulan_pendek.\(p[1] - 1)"))" : u.tamat
        return T.teks(u.jenis == "haid" ? "uzur_haid_hingga" : "uzur_nifas_hingga", tarikh)
    }
}

private struct LembaranUzur: View {
    @Environment(Tema.self) private var tema
    @Environment(StorUzur.self) private var stor
    @Environment(\.dismiss) private var tutup
    let hariIni: String
    let ada: Uzur?
    let onSembunyi: () -> Void

    @State private var jenis: String
    @State private var mula: String
    @State private var tamat: String
    /// Tamat yang disunting sendiri tidak lagi mengikut panjang lalai.
    @State private var tamatDiubah: Bool
    @State private var gagal = false
    @State private var sahPadam = false

    @State private var tinggi: CGFloat = 400

    init(hariIni: String, ada: Uzur?, onSembunyi: @escaping () -> Void) {
        self.hariIni = hariIni
        self.ada = ada
        self.onSembunyi = onSembunyi
        _jenis = State(initialValue: ada?.jenis ?? "haid")
        _mula = State(initialValue: ada?.mula ?? hariIni)
        _tamat = State(initialValue: ada?.tamat ?? tamatLalai("haid", hariIni))
        _tamatDiubah = State(initialValue: ada != nil)
    }

    var body: some View {
        let sah = sahUzur(Uzur(id: ada?.id ?? "", jenis: jenis, mula: mula, tamat: tamat), hariIni: hariIni)
        VStack(alignment: .leading, spacing: 20) {
            Text(T.teks("uzur_tajuk")).paparan(24).accessibilityAddTraits(.isHeader)
            PilSegmen(pilihan: [("haid", T.teks("uzur_haid")), ("nifas", T.teks("uzur_nifas"))],
                      terpilih: jenis, penuh: true, padatMenegak: 6) { j in
                jenis = j
                if !tamatDiubah { tamat = tamatLalai(j, mula) }
            }
            HStack(alignment: .top, spacing: 16) {
                medan(T.teks("uzur_mula"), mula: nil, nilai: $mula, hingga: hariIni) { s in
                    mula = s
                    if !tamatDiubah { tamat = tamatLalai(jenis, s) }
                }
                medan(T.teks("uzur_tamat"), mula: mula, nilai: $tamat, hingga: nil) { s in
                    tamat = s
                    tamatDiubah = true
                }
            }
            HStack(spacing: 8) {
                if let ada {
                    Button(T.teks("uzur_padam")) { sahPadam = true }
                        .font(Fon.jakarta(14, 600)).foregroundStyle(tema.error)
                        .frame(minHeight: 44).buttonStyle(.plain)
                }
                Spacer()
                ButangPil(label: T.teks("uzur_batal"), utama: false) { tutup() }
                ButangPil(label: T.teks("uzur_simpan")) {
                    selesai { await stor.simpan(id: ada?.id, jenis: jenis, mula: mula, tamat: tamat) }
                }
                .disabled(!sah || stor.sibuk)
            }
            if ada == nil {
                // Pautan senyap di bawah: sembunyikan butang untuk yang tidak memerlukannya.
                Button(T.teks("uzur_sembunyi")) {
                    gagal = false
                    Task {
                        if await stor.setSembunyi(true) { onSembunyi(); tutup() } else { gagal = true }
                    }
                }
                .font(Fon.jakarta(14, 600)).foregroundStyle(tema.onSurfaceVariant)
                .frame(maxWidth: .infinity, minHeight: 44).buttonStyle(.plain)
                .disabled(stor.sibuk)
            }
            if gagal {
                Text(T.teks("uzur_gagal")).font(Fon.jakarta(14, 500)).foregroundStyle(tema.error)
            }
        }
        .padding(24)
        // Lembaran setinggi kandungannya (tiada ruang kosong di bawah); .large untuk teks besar.
        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { tinggi = $0 }
        .frame(maxHeight: .infinity, alignment: .top)
        .foregroundStyle(tema.onSurface)
        .presentationDetents([.height(tinggi), .large])
        .latarHelaianKaca()
        // Padam rekod mengubah kiraan Solat, jadi minta pengesahan dahulu (DESIGN §11).
        .alert(T.teks("uzur_padam_tajuk"), isPresented: $sahPadam) {
            Button(T.teks("uzur_batal"), role: .cancel) {}
            Button(T.teks("uzur_padam_sahkan"), role: .destructive) {
                if let ada { selesai { await stor.padam(id: ada.id) } }
            }
        } message: {
            Text(T.teks("uzur_padam_isi"))
        }
    }

    private func selesai(_ kerja: @escaping () async -> Bool) {
        gagal = false
        Task { if await kerja() { tutup() } else { gagal = true } }
    }

    /// Mula dihadkan hingga hari ini, tamat tidak boleh sebelum mula.
    private func medan(_ label: String, mula dari: String?, nilai: Binding<String>, hingga: String?,
                       onUbah: @escaping (String) -> Void) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label).font(Fon.jakarta(14, 500))
            MedanTarikh(label: label, nilai: nilai.wrappedValue, dari: dari, hingga: hingga, onUbah: onUbah)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// Medan tarikh selebar ruangnya (seperti MedanTarikh Android dan input tarikh web): kotak bergaris 16pt
/// yang membuka kalendar iOS dalam popover. [dari] / [hingga] inklusif, "yyyy-MM-dd".
struct MedanTarikh: View {
    @Environment(Tema.self) private var tema
    let label: String
    let nilai: String
    var dari: String? = nil
    var hingga: String? = nil
    let onUbah: (String) -> Void
    @State private var buka = false

    private var teks: String {
        let p = nilai.split(separator: "-").compactMap { Int($0) }
        guard p.count == 3 else { return nilai }
        return "\(p[2]) \(T.teks("nama_bulan_pendek.\(p[1] - 1)")) \(p[0])"
    }

    var body: some View {
        let julat: ClosedRange<Date> = {
            let a = dari.map(keDate) ?? Date.distantPast
            let b = hingga.map(keDate) ?? Date.distantFuture
            return a...max(a, b)
        }()
        Button { buka = true } label: {
            Text(teks).font(Fon.jakarta(16, 500)).monospacedDigit().foregroundStyle(tema.onSurface)
                .padding(.horizontal, 16)
                .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                .overlay { RoundedRectangle(cornerRadius: 16).strokeBorder(tema.outline, lineWidth: 1) }
                .contentShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityValue(teks)
        .popover(isPresented: $buka) {
            DatePicker(label, selection: Binding(get: { keDate(nilai) }, set: { onUbah(keTarikh($0)) }),
                       in: julat, displayedComponents: .date)
                .datePickerStyle(.graphical)
                .labelsHidden()
                .environment(\.calendar, kalendarMYT)
                .environment(\.timeZone, MYT)
                .tint(tema.primary)
                .frame(width: 320)
                .padding(12)
                .presentationCompactAdaptation(.popover)
        }
    }
}
