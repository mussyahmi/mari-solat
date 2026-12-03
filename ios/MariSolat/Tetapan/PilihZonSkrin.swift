import SwiftUI
import Teras

/**
 * Pemilih zon (PilihZonDialog Android, dialog zon di /tetapan web): tajuk paparan, pilih negeri
 * dahulu kemudian zon (daerah dengan pil kod), "← Semua negeri" untuk kembali. Medan carian
 * ialah tambahan aplikasi: bila diisi, ia menapis semua zon terus tanpa memilih negeri.
 * Dibentangkan sebagai helaian; Hari ini dan Tetapan berkongsi skrin ini.
 */
struct PilihZonSkrin: View {
    @Environment(Tema.self) private var tema
    let api: ApiSolat
    let onPilih: (Zon) -> Void
    let onTutup: () -> Void

    @State private var cari = ""
    @State private var negeri: String?
    @State private var cubaan = 0
    /// nil = memuat, .failure = gagal.
    @State private var senarai: Result<[Zon], Error>?

    var body: some View {
        let mencari = !cari.trimmingCharacters(in: .whitespaces).isEmpty
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 6) {
                    // Semasa mencari, hasil merentas semua negeri: tajuk umum, tiada pautan kembali.
                    Text(negeri.flatMap { mencari ? nil : $0 } ?? T.teks("zon_dialog_tajuk"))
                        .paparan(24).accessibilityAddTraits(.isHeader)
                    if negeri != nil && !mencari {
                        Button { negeri = nil } label: {
                            Text(T.teks("zon_semua_negeri")).font(Fon.kecil).foregroundStyle(tema.primary)
                        }
                        .buttonStyle(.plain)
                    } else {
                        Text(T.teks("zon_pilih_negeri")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                    }
                }
                Spacer(minLength: 8)
                Button(action: onTutup) {
                    Image(systemName: "xmark").font(.system(size: 14, weight: .medium))
                        .foregroundStyle(tema.onSurfaceVariant)
                        .frame(width: 44, height: 44).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(T.teks("zon_tutup"))
                .padding(.top, -10)
                .padding(.trailing, -10)
            }
            HStack(spacing: 8) {
                Image(systemName: "magnifyingglass").font(.system(size: 15)).foregroundStyle(tema.onSurfaceVariant)
                TextField(T.teks("zon_cari"), text: $cari)
                    .font(Fon.badan)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .submitLabel(.search)
            }
            .padding(.horizontal, 16)
            .frame(minHeight: 48)
            .background(tema.surfaceVariant, in: Capsule())
            .padding(.top, 16)
            .padding(.bottom, 8)
            senaraiPaparan(mencari: mencari)
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .foregroundStyle(tema.onSurface)
        .background(tema.surfaceContainer)
        .presentationBackground(tema.surfaceContainer)
        .presentationDragIndicator(.visible)
        .task(id: cubaan) {
            senarai = nil
            do { senarai = .success(try await api.senaraiZon()) } catch is CancellationError {
            } catch { senarai = .failure(error) }
        }
    }

    @ViewBuilder private func senaraiPaparan(mencari: Bool) -> some View {
        switch senarai {
        case nil:
            Text(T.teks("zon_memuat")).foregroundStyle(tema.onSurfaceVariant).padding(.vertical, 24)
        case .failure:
            VStack(alignment: .leading, spacing: 16) {
                Text(T.teks("zon_senarai_gagal")).foregroundStyle(tema.onSurfaceVariant)
                ButangPil(label: T.teks("data_cuba_lagi")) { cubaan += 1 }
            }
            .padding(.vertical, 24)
        case .success(let semua):
            let q = cari.trimmingCharacters(in: .whitespaces).lowercased()
            let dipapar: [Zon]? = !q.isEmpty
                ? semua.filter { $0.daerah.lowercased().contains(q) || $0.negeri.lowercased().contains(q) || $0.jakimCode.lowercased().contains(q) }
                : negeri.map { n in semua.filter { $0.negeri == n } }
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 2) {
                    if let dipapar {
                        if dipapar.isEmpty {
                            Text(T.teks("zon_tiada_padanan")).foregroundStyle(tema.onSurfaceVariant).padding(.vertical, 24)
                        } else {
                            ForEach(dipapar, id: \.jakimCode) { z in
                                BarisZon(z: z, tunjukNegeri: !q.isEmpty) { onPilih(z) }
                            }
                        }
                    } else {
                        ForEach(senaraiNegeri(semua), id: \.self) { n in
                            Button { negeri = n } label: {
                                Text(n).font(Fon.badan)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .padding(12)
                                    .contentShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
            .scrollDismissesKeyboard(.immediately)
        }
    }

    private func senaraiNegeri(_ semua: [Zon]) -> [String] {
        var dilihat = Set<String>()
        return semua.map(\.negeri).filter { dilihat.insert($0).inserted }
    }
}

/// Satu zon: daerah dibiar membalut (satu zon boleh meliputi tujuh daerah) dan pil kod JAKIM.
private struct BarisZon: View {
    @Environment(Tema.self) private var tema
    let z: Zon
    let tunjukNegeri: Bool
    let onKlik: () -> Void

    var body: some View {
        Button(action: onKlik) {
            HStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 0) {
                    Text(z.daerah).font(Fon.badan).lineSpacing(4).fixedSize(horizontal: false, vertical: true)
                    if tunjukNegeri {
                        Text(z.negeri).font(Fon.jakarta(12)).foregroundStyle(tema.onSurfaceVariant)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Text(verbatim: z.jakimCode)
                    .font(Fon.jakarta(12, 600))
                    .foregroundStyle(tema.onSurfaceVariant)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 2)
                    .background(tema.surfaceVariant, in: Capsule())
            }
            .padding(12)
            .contentShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}
