import SwiftUI
import Teras

/// "Amalan saya" (tab Ringkasan, `page.tsx` ~843): setiap amalan dengan warna, nama, ringkasan,
/// alih naik/turun, ubah dan (bukan lalai) padam. Solat dan Zikir disemat di atas.
struct AmalanSaya: View {
    @Environment(Tema.self) private var tema
    let susun: [Amalan]
    let bahasa: String
    let onAlih: (Int, Int) -> Void
    let onUbah: (Amalan) -> Void
    let onPadam: (Amalan) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            Text(T.teks("jejak_amalan_saya")).paparan(24).accessibilityAddTraits(.isHeader)
            Kad(padding: 0) {
                ForEach(Array(susun.enumerated()), id: \.element.id) { i, a in
                    baris(i, a)
                    if i < susun.count - 1 { Divider().overlay(tema.outlineVariant.opacity(0.5)).padding(.horizontal, 16) }
                }
            }
        }
    }

    private func baris(_ i: Int, _ a: Amalan) -> some View {
        let lalai = adalahLalai(a)
        return VStack(alignment: .leading, spacing: 4) {
            HStack(alignment: .center, spacing: 12) {
                if lalai {
                    CipIkon(ikonAmalan(a), warna: tema.primary, lembut: tema.primaryContainer, saiz: 36)
                } else {
                    let w = indeksWarna(a)
                    CipIkon(ikonAmalan(a), warna: Palet.w[w], lembut: Palet.lembut[w], saiz: 36)
                }
                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: 8) {
                        Text(a.nama).font(Fon.jakarta(16, 500)).fixedSize(horizontal: false, vertical: true)
                        if lalai { lencana }
                    }
                    Text(ringkasan(a)).font(Fon.jakarta(14)).foregroundStyle(tema.onSurfaceVariant)
                }
                Spacer(minLength: 0)
            }
            HStack(spacing: 0) {
                Spacer()
                if amalanDisemat(a) {
                    Image(systemName: "pin").font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(tema.onSurfaceVariant.opacity(0.6))
                        .frame(width: 44, height: 44)
                        .accessibilityElement().accessibilityLabel(T.teks("jejak_disemat_nota"))
                } else {
                    ikon("arrow.up", T.teks("jejak_naik"), aktif: bolehNaik(i)) { onAlih(i, -1) }
                    ikon("arrow.down", T.teks("jejak_turun"), aktif: bolehTurun(i, jumlah: susun.count)) { onAlih(i, 1) }
                }
                ikon("pencil", T.teks("jejak_ubah", a.nama), aktif: true) { onUbah(a) }
                if bolehPadam(a) {
                    Button { onPadam(a) } label: {
                        Text(T.teks("jejak_padam")).font(Fon.jakarta(14, 600)).foregroundStyle(tema.error)
                            .padding(.horizontal, 10).frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(T.teks("jejak_padam_amalan", a.nama))
                }
            }
        }
        .padding(.horizontal, 16).padding(.top, 12).padding(.bottom, 4)
    }

    private var lencana: some View {
        Text(T.teks("jejak_lalai")).font(Fon.jakarta(11, 600))
            .foregroundStyle(tema.onSurfaceVariant)
            .padding(.horizontal, 8).padding(.vertical, 2)
            .background(tema.surfaceVariant, in: Capsule())
            .accessibilityLabel(T.teks("jejak_lalai_nota"))
    }

    private func ikon(_ nama: String, _ label: String, aktif: Bool, _ aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            Image(systemName: nama).font(.system(size: 15, weight: .semibold))
                .foregroundStyle(tema.onSurface.opacity(aktif ? 1 : 0.25))
                .frame(width: 44, height: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain).disabled(!aktif)
        .accessibilityLabel(label)
    }

    private func ringkasan(_ a: Amalan) -> String {
        switch a.jenis {
        case "sasaran":
            let n = a.sasaran ?? 0
            return T.teks("jejak_sehari", n, unitPapar(a.unit, bahasa: bahasa, n: n))
        case "zikir": return T.teks("jejak_zikir_waktu", a.item?.count ?? 0)
        case "solat": return T.teks("jejak_lima_waktu")
        default: return teksJadual(a.jadual)
        }
    }

    private func teksJadual(_ j: Jadual?) -> String { teksJadualAmalan(j) }
}

/// Ringkasan jadual satu amalan (dikongsi senarai Amalan saya dan kad Hari ini).
func teksJadualAmalan(_ j: Jadual?) -> String {
    switch j {
    case .none, .some(.harian): return T.teks("jejak_jadual_setiap_hari")
    case .some(.hari(let h)):
        return h.sorted { ($0 + 6) % 7 < ($1 + 6) % 7 }.map { T.teks("nama_hari.\($0)") }.joined(separator: ", ")
    case .some(.hijriTarikh(let t)):
        return T.teks("jejak_jadual_hijri", t.sorted().map(String.init).joined(separator: ", "))
    case .some(.syawal): return T.teks("jejak_jadual_syawal", SASARAN_SYAWAL)
    }
}
