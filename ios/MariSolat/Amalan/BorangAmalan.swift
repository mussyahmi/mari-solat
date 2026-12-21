import SwiftUI
import Teras

/// Sasaran lembaran borang: amalan baru (`asal` nil) atau diubah.
struct TargetBorang: Identifiable {
    let id = UUID()
    let asal: Amalan?
}

/// Bentuk medan teks borang: garis tepi, tinggi 48, fon 16 (tiada zum automatik iOS).
private struct GayaMedan: ViewModifier {
    @Environment(Tema.self) private var tema
    func body(content: Content) -> some View {
        content
            .font(Fon.jakarta(16))
            .foregroundStyle(tema.onSurface)
            .padding(.horizontal, 16).frame(minHeight: 48)
            .overlay { RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(tema.outline, lineWidth: 1) }
    }
}

/// Pil pilihan (cip web): aktif = isi warna utama, selainnya bersempadan.
private struct CipPilih: View {
    @Environment(Tema.self) private var tema
    let label: String
    let aktif: Bool
    let aksi: () -> Void

    var body: some View {
        Button(action: aksi) {
            Text(label).font(Fon.jakarta(14, 500)).monospacedDigit()
                .foregroundStyle(aktif ? tema.onPrimary : tema.onSurface)
                .padding(.horizontal, 14)
                .frame(minWidth: 36, minHeight: 36)
                .background(aktif ? tema.primary : .clear, in: Capsule())
                .overlay { Capsule().strokeBorder(aktif ? .clear : tema.outlineVariant, lineWidth: 1) }
                .kawasanSentuh(menegak: 4, mendatar: 0)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(aktif ? .isSelected : [])
    }
}

/// Borang amalan (BorangAmalan web) sebagai lembaran bawah.
struct BorangAmalan: View {
    @Environment(Tema.self) private var tema
    @Environment(\.dismiss) private var tutup
    let asal: Amalan?
    let hariIni: String
    let onSimpan: (DrafAmalan) async -> Bool
    let onPadam: (() async -> Bool)?

    @State private var d: DrafAmalan
    @State private var teksSasaran: String
    @State private var itemBaru = ""
    @State private var menyimpan = false
    @State private var padamSedia = false
    @State private var gagal = false
    @State private var gagalPadam = false

    init(asal: Amalan?, hariIni: String, onSimpan: @escaping (DrafAmalan) async -> Bool, onPadam: (() async -> Bool)?) {
        self.asal = asal
        self.hariIni = hariIni
        self.onSimpan = onSimpan
        self.onPadam = onPadam
        let unit = T.teks("borang_unit_lalai")
        let awal = asal.map { DrafAmalan.dari($0, unitLalai: unit) } ?? .baru(hariIni: hariIni, unitLalai: unit)
        _d = State(initialValue: awal)
        _teksSasaran = State(initialValue: awal.sasaran.map(String.init) ?? "")
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 28) {
                Text(T.teks(asal == nil ? "borang_baru" : "borang_ubah")).paparan(24).accessibilityAddTraits(.isHeader)
                bahagianNama
                bahagianWarna
                if asal == nil { bahagianJenis }
                if d.jenis == "sasaran" { bahagianSasaran }
                if d.jenis == "zikir" { bahagianZikir }
                if d.jenis == "jadual" { bahagianJadual }
                bahagianMula
                if gagal {
                    Text(T.teks(gagalPadam ? "jejak_gagal_padam" : "jejak_gagal_simpan_amalan")).font(Fon.jakarta(14, 500)).foregroundStyle(tema.error)
                }
                kaki
            }
            .padding(24)
        }
        .scrollDismissesKeyboard(.interactively)
        .foregroundStyle(tema.onSurface)
        .presentationDetents([.large])
        .latarHelaianKaca()
    }

    private func label(_ k: String) -> some View {
        Text(T.teks(k).uppercased()).font(Fon.jakarta(12, 500)).tracking(1.2)
            .foregroundStyle(tema.onSurfaceVariant.opacity(0.6))
    }

    private var bahagianNama: some View {
        VStack(alignment: .leading, spacing: 8) {
            label("borang_nama")
            TextField(T.teks("borang_contoh_nama"), text: $d.nama)
                .modifier(GayaMedan())
                .onChange(of: d.nama) { _, v in if v.count > 60 { d.nama = String(v.prefix(60)) } }
        }
    }

    private var bahagianWarna: some View {
        VStack(alignment: .leading, spacing: 10) {
            label("borang_warna")
            HStack(spacing: 10) {
                ForEach(0..<6, id: \.self) { i in
                    let pilih = d.warna == i
                    Button { d.warna = i } label: {
                        Circle().fill(Palet.w[i]).frame(width: 36, height: 36)
                            .overlay { if pilih { Image(systemName: "checkmark").font(.system(size: 14, weight: .heavy)).foregroundStyle(.white) } }
                            .padding(3)
                            .overlay { Circle().strokeBorder(pilih ? tema.onSurface : .clear, lineWidth: 2) }
                            .kawasanSentuh(menegak: 3, mendatar: 0)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(T.teks("borang_warna_n", i + 1))
                    .accessibilityAddTraits(pilih ? .isSelected : [])
                }
            }
        }
    }

    /// Jenis tidak boleh ditukar selepas amalan dicipta (menentukan cara rekod lama dinilai).
    private var bahagianJenis: some View {
        VStack(alignment: .leading, spacing: 8) {
            label("borang_jenis")
            VStack(spacing: 0) {
                ForEach(["sasaran", "solat", "zikir", "jadual"], id: \.self) { j in
                    let pilih = d.jenis == j
                    Button { d.jenis = j } label: {
                        HStack(alignment: .top, spacing: 12) {
                            Image(systemName: pilih ? "checkmark.circle.fill" : "circle")
                                .font(.system(size: 20))
                                .foregroundStyle(pilih ? tema.primary : tema.outline)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(T.teks("borang_jenis_\(j)")).font(Fon.jakarta(14, 600))
                                Text(T.teks("borang_jenis_\(j)_huraian")).font(Fon.jakarta(14))
                                    .foregroundStyle(tema.onSurfaceVariant)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            Spacer(minLength: 0)
                        }
                        .padding(.vertical, 12).frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(pilih ? .isSelected : [])
                    if j != "jadual" { Divider().overlay(tema.outlineVariant.opacity(0.5)) }
                }
            }
        }
    }

    private var bahagianSasaran: some View {
        HStack(alignment: .top, spacing: 12) {
            VStack(alignment: .leading, spacing: 8) {
                label("borang_sehari")
                TextField("", text: $teksSasaran).keyboardType(.numberPad)
                    .modifier(GayaMedan())
                    .onChange(of: teksSasaran) { _, v in
                        let bersih = String(v.filter(\.isNumber).prefix(6))
                        if bersih != v { teksSasaran = bersih }
                        let n = Int(bersih) ?? 0
                        d.sasaran = n >= 1 ? n : nil
                    }
            }
            .frame(width: 112)
            VStack(alignment: .leading, spacing: 8) {
                label("borang_unit")
                TextField(T.teks("borang_unit_lalai"), text: $d.unit).modifier(GayaMedan())
                    .onChange(of: d.unit) { _, v in if v.count > 20 { d.unit = String(v.prefix(20)) } }
            }
        }
    }

    private var bahagianZikir: some View {
        VStack(alignment: .leading, spacing: 8) {
            label("borang_selepas_solat")
            VStack(spacing: 0) {
                ForEach(Array(d.item.enumerated()), id: \.element.id) { i, it in
                    VStack(alignment: .leading, spacing: 0) {
                        TextField("", text: Binding(
                            get: { d.item.first { $0.id == it.id }?.nama ?? "" },
                            set: { v in if let k = d.item.firstIndex(where: { $0.id == it.id }) { d.item[k].nama = String(v.prefix(60)) } }
                        ))
                        .font(Fon.jakarta(15)).frame(minHeight: 44)
                        HStack(spacing: 0) {
                            Spacer()
                            ikon("arrow.up", "jejak_naik", aktif: i > 0) { d.item = alihItemZikir(d.item, i, -1) }
                            ikon("arrow.down", "jejak_turun", aktif: i < d.item.count - 1) { d.item = alihItemZikir(d.item, i, 1) }
                            Button(T.teks("borang_buang")) { d.item.removeAll { $0.id == it.id } }
                                .font(Fon.jakarta(14, 500)).foregroundStyle(tema.onSurfaceVariant)
                                .frame(minHeight: 44).padding(.horizontal, 10).buttonStyle(.plain)
                        }
                    }
                    Divider().overlay(tema.outlineVariant.opacity(0.5))
                }
            }
            HStack(spacing: 8) {
                TextField(T.teks("borang_contoh_zikir"), text: $itemBaru)
                    .modifier(GayaMedan())
                    .submitLabel(.done)
                    .onSubmit(tambahItem)
                    .onChange(of: itemBaru) { _, v in if v.count > 60 { itemBaru = String(v.prefix(60)) } }
                ButangPil(label: T.teks("borang_tambah"), utama: false, aksi: tambahItem)
                    .disabled(itemBaru.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }
            .padding(.top, 4)
        }
    }

    private func ikon(_ nama: String, _ kunci: String, aktif: Bool, _ aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            Image(systemName: nama).font(.system(size: 15, weight: .semibold))
                .foregroundStyle(tema.onSurface.opacity(aktif ? 1 : 0.25))
                .frame(width: 44, height: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain).disabled(!aktif)
        .accessibilityLabel(T.teks(kunci))
    }

    private func tambahItem() {
        d.item = tambahItemZikir(d.item, nama: itemBaru)
        itemBaru = ""
    }

    private var jenisJadual: String {
        switch d.jadual {
        case .hari: return "hari"
        case .hijriTarikh: return "hijri"
        case .syawal: return "syawal"
        case .harian: return "harian"
        }
    }

    private var bahagianJadual: some View {
        VStack(alignment: .leading, spacing: 12) {
            label("borang_bila")
            Alir(jarak: 8, jarakBaris: 4) {
                ForEach(["hari", "hijri", "syawal", "harian"], id: \.self) { k in
                    CipPilih(label: T.teks("borang_jadual_\(k)"), aktif: jenisJadual == k) { d.jadual = jadualBaru(k) }
                }
            }
            switch d.jadual {
            case .hari(let hari):
                Alir(jarak: 8, jarakBaris: 4) {
                    ForEach([1, 2, 3, 4, 5, 6, 0], id: \.self) { h in
                        CipPilih(label: T.teks("nama_hari.\(h)"), aktif: hari.contains(h)) { d.jadual = .hari(togolNilai(hari, h)) }
                    }
                }
            case .hijriTarikh(let tarikh):
                Alir(jarak: 6, jarakBaris: 2) {
                    ForEach(1...30, id: \.self) { n in
                        CipPilih(label: "\(n)", aktif: tarikh.contains(n)) { d.jadual = .hijriTarikh(togolNilai(tarikh, n)) }
                    }
                }
            case .syawal:
                Text(T.teks("borang_syawal", SASARAN_SYAWAL)).font(Fon.jakarta(14)).foregroundStyle(tema.onSurfaceVariant)
            case .harian:
                EmptyView()
            }
        }
    }

    private var bahagianMula: some View {
        VStack(alignment: .leading, spacing: 8) {
            label("borang_mula")
            DatePicker(T.teks("borang_mula"),
                       selection: Binding(get: { keDate(d.mula) }, set: { d.mula = keTarikh($0) }),
                       in: ...keDate(hariIni), displayedComponents: .date)
                .labelsHidden()
                .environment(\.calendar, kalendarMYT)
                .environment(\.timeZone, MYT)
                .tint(tema.primary)
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(T.teks("borang_mula_huraian")).font(Fon.jakarta(14)).foregroundStyle(tema.onSurfaceVariant)
        }
    }

    /// Pengesahan padam menggantikan baris butang (tiada merah pekat di sebelah Simpan).
    @ViewBuilder private var kaki: some View {
        if padamSedia, let onPadam {
            VStack(alignment: .leading, spacing: 4) {
                Text(T.teks("borang_padam_sedia")).font(Fon.jakarta(14, 600))
                Text(T.teks("borang_padam_kekal")).font(Fon.jakarta(12)).foregroundStyle(tema.onSurfaceVariant)
                HStack(spacing: 8) {
                    Spacer()
                    ButangPil(label: T.teks("borang_batal"), utama: false) { padamSedia = false }
                    Button {
                        Task {
                            menyimpan = true
                            gagal = false; gagalPadam = true
                            if await onPadam() { tutup() } else { gagal = true }
                            menyimpan = false
                        }
                    } label: {
                        Text(T.teks("borang_padam")).font(Fon.jakarta(14, 600)).foregroundStyle(.white)
                            .padding(.horizontal, 20).frame(minHeight: 44)
                            .background(tema.error, in: Capsule()).contentShape(Capsule())
                    }
                    .buttonStyle(.plain).disabled(menyimpan)
                }
                .padding(.top, 12)
            }
        } else {
            HStack(spacing: 8) {
                if onPadam != nil {
                    Button { padamSedia = true } label: {
                        HStack(spacing: 6) {
                            Image(systemName: "trash").font(.system(size: 14, weight: .semibold))
                            Text(T.teks("borang_padam")).font(Fon.jakarta(14, 600))
                        }
                        .foregroundStyle(tema.error).frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                Spacer()
                ButangPil(label: T.teks("borang_batal"), utama: false) { tutup() }
                ButangPil(label: T.teks("borang_simpan")) {
                    Task {
                        menyimpan = true; gagal = false; gagalPadam = false
                        if await onSimpan(d) { tutup() } else { gagal = true }
                        menyimpan = false
                    }
                }
                .disabled(!sahDraf(d) || menyimpan)
            }
        }
    }
}
