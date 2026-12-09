import FirebaseFirestore
import Observation
import SwiftUI
import Teras

/**
 * Keadaan akaun yang dikongsi oleh lembaran akaun (ikon profil) dan Tetapan: nama samaran dan
 * baki qada. Satu objek peringkat aplikasi, jadi samaran yang dipilih di mana-mana sahaja
 * kelihatan di mana-mana.
 */
@MainActor @Observable
final class ProfilAkaun {
    /// Nama samaran semasa (`users/{uid}.alias`), nil jika belum dipilih.
    private(set) var samaran: String?
    private(set) var calonSamaran = ""
    private(set) var menyemakSamaran = false
    private(set) var menyimpanSamaran = false
    private(set) var mesejSamaran: MesejSamaran?
    /// Mesej "dikemaskini" selepas pemilih ditutup.
    private(set) var samaranDikemaskini = false
    /// Jumlah baki qada; nil jika `users/{uid}/qada/counts` tiada.
    private(set) var bakiQada: Int?
    @ObservationIgnored private var uid: String?

    enum MesejSamaran { case diambil, gagal }

    /// Pengguna bertukar (log masuk, keluar, atau akaun lain): muat semula keadaan milik uid baharu.
    func penggunaBerubah(_ uidBaru: String?) {
        guard uidBaru != uid else { return }
        uid = uidBaru
        samaran = nil
        samaranDikemaskini = false
        bakiQada = nil
        guard let uidBaru else { return }
        Task {
            let a = await bacaSamaran(db: Firestore.firestore(), uid: uidBaru)
            if uid == uidBaru { samaran = a }
        }
        muatBaki()
    }

    /// Samaran yang dibaca atau dicipta oleh stor Qada (seperti `tukarAlias` web), supaya
    /// lembaran akaun dan Tetapan menunjukkannya tanpa baca semula.
    func samaranDiketahui(_ s: String, uid uidSamaran: String) {
        guard uid == uidSamaran else { return }
        samaran = s
    }

    /// Baca baki qada (dipanggil bila lembaran akaun dibuka).
    func muatBaki() {
        guard let uidSemasa = uid else { return }
        Task {
            let d = try? await Firestore.firestore().document("users/\(uidSemasa)/qada/counts").getDocument()
            guard uid == uidSemasa, let d else { return }
            if d.exists, let data = d.data() {
                bakiQada = ["subuh", "zohor", "asar", "maghrib", "isyak"].reduce(0) { $0 + Self.nombor(data[$1]) }
            } else {
                bakiQada = nil
            }
        }
    }

    private static func nombor(_ n: Any?) -> Int {
        if let i = n as? Int { return i }
        if let d = n as? Double { return Int(d) }
        return (n as? NSNumber)?.intValue ?? 0
    }

    /// Buka pemilih: tiada samaran = calon bebas terus; ada = tunjuk yang semasa.
    func bukaSamaran() {
        mesejSamaran = nil
        samaranDikemaskini = false
        calonSamaran = samaran ?? ""
        if samaran == nil { janaCalon() }
    }

    func janaCalon() {
        guard !menyemakSamaran, !menyimpanSamaran else { return }
        menyemakSamaran = true
        mesejSamaran = nil
        Task {
            defer { menyemakSamaran = false }
            calonSamaran = await calonSamaranBebas(db: Firestore.firestore())
        }
    }

    /// Simpan calon; `selesai(true)` bila berjaya supaya pemilih ditutup.
    func simpanCalon(_ akaun: Akaun, selesai: @escaping (Bool) -> Void) {
        guard let uidSimpan = akaun.pengguna?.uid, !menyimpanSamaran, !menyemakSamaran,
              !calonSamaran.isEmpty, calonSamaran != samaran else { return }
        menyimpanSamaran = true
        mesejSamaran = nil
        let calon = calonSamaran, lama = samaran
        Task {
            defer { menyimpanSamaran = false }
            do {
                switch try await simpanSamaran(db: Firestore.firestore(), uid: uidSimpan, baru: calon, lama: lama) {
                case .berjaya:
                    if uid == uidSimpan { samaran = calon; samaranDikemaskini = true }
                    selesai(true)
                case .diambil:
                    mesejSamaran = .diambil
                }
            } catch {
                print("ProfilAkaun: simpan samaran gagal: \(error)")
                mesejSamaran = .gagal
            }
        }
    }
}

/// Lembaran akaun (ikon profil, sudah log masuk): samaran, qada dan log keluar. Seperti ButangAkaun web.
struct LembaranAkaun: View {
    @Environment(Tema.self) private var tema
    @Environment(ProfilAkaun.self) private var profil
    let onSamaran: () -> Void
    let onQada: () -> Void
    let onKeluar: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            // Tiada tajuk atau sari kata: dua kad dan Log keluar sahaja (keputusan pemilik).
            VStack(spacing: 8) {
                baris(ikon: "person", i: 0, judul: T.teks("tetapan_samaran"), aksi: onSamaran) {
                    if let s = profil.samaran {
                        Text(verbatim: s).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant).lineLimit(1)
                    } else {
                        Text(T.teks("tetapan_samaran_pilih")).font(Fon.jakarta(14, 600)).foregroundStyle(tema.primary)
                    }
                }
                baris(ikon: "arrow.counterclockwise", i: 2, judul: T.teks("akaun_qada"), aksi: onQada) {
                    Text(profil.bakiQada.map { T.teks("akaun_qada_baki", $0) } ?? T.teks("akaun_qada_belum"))
                        .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                }
            }
            ButangIkon(ikon: "rectangle.portrait.and.arrow.right", label: T.teks("tetapan_log_keluar"),
                       gaya: .garis, penuh: true, aksi: onKeluar)
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(tema.surface)
        .presentationDetents([.height(300)])
        .presentationDragIndicator(.visible)
    }

    private func baris<N: View>(ikon: String, i: Int, judul: String, aksi: @escaping () -> Void,
                                @ViewBuilder nilai: () -> N) -> some View {
        Button(action: aksi) {
            HStack(spacing: 12) {
                CipIkon(ikon, i: i)
                VStack(alignment: .leading, spacing: 0) {
                    Text(judul).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                    nilai()
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.right").font(.system(size: 14, weight: .medium))
                    .foregroundStyle(tema.onSurfaceVariant).accessibilityHidden(true)
            }
            .padding(12)
            .frame(minHeight: 44)
            .background(tema.surfaceContainer, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

/// Pemilih nama samaran (dibuka dari Tetapan dan dari lembaran akaun).
struct LembaranSamaran: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    @Environment(ProfilAkaun.self) private var model
    let tutup: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(T.teks("tetapan_samaran")).font(Fon.jakarta(20, 600)).foregroundStyle(tema.onSurface)
            HStack(spacing: 12) {
                ZStack(alignment: .leading) {
                    Text(verbatim: model.calonSamaran).paparan(28).foregroundStyle(tema.onSurface)
                        .opacity(model.menyemakSamaran ? 0.4 : 1)
                        .lineLimit(1).minimumScaleFactor(0.6)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if model.menyemakSamaran { ProgressView().tint(tema.primary) }
                Button { model.janaCalon() } label: {
                    Image(systemName: "arrow.clockwise").font(.system(size: 16, weight: .medium))
                        .foregroundStyle(tema.onPrimaryContainer)
                        .frame(width: 44, height: 44)
                        .background(tema.primaryContainer, in: Circle())
                }
                .buttonStyle(.plain)
                .disabled(model.menyemakSamaran || model.menyimpanSamaran)
                .accessibilityLabel(T.teks("tetapan_samaran_jana"))
            }
            Text(T.teks("tetapan_samaran_nota")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
            if let m = model.mesejSamaran {
                Text(T.teks(m == .diambil ? "tetapan_samaran_diambil" : "tetapan_samaran_gagal"))
                    .font(Fon.kecil).foregroundStyle(tema.error)
            }
            VStack(spacing: 8) {
                ButangIkon(label: T.teks("tetapan_samaran_guna"), gaya: .utama, sibuk: model.menyimpanSamaran,
                           penuh: true) {
                    model.simpanCalon(akaun) { if $0 { tutup() } }
                }
                .disabled(model.menyimpanSamaran || model.menyemakSamaran
                          || model.calonSamaran.isEmpty || model.calonSamaran == model.samaran)
                ButangIkon(label: T.teks("tetapan_batal"), gaya: .garis, penuh: true) { tutup() }
            }
            .padding(.top, 4)
        }
        .padding(24)
        .frame(maxHeight: .infinity, alignment: .top)
        .background(tema.surface)
        .presentationDetents([.height(380), .large])
        .presentationDragIndicator(.visible)
    }
}
