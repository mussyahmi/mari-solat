import FirebaseFirestore
import Observation
import SwiftUI
import Teras

/**
 * Keadaan akaun yang dikongsi oleh lembaran akaun (ikon profil): baki qada.
 * Satu objek peringkat aplikasi.
 */
@MainActor @Observable
final class ProfilAkaun {
    /// Jumlah baki qada; nil jika `users/{uid}/qada/counts` tiada.
    private(set) var bakiQada: Int?
    @ObservationIgnored private var uid: String?

    /// Pengguna bertukar (log masuk, keluar, atau akaun lain): muat semula keadaan milik uid baharu.
    func penggunaBerubah(_ uidBaru: String?) {
        guard uidBaru != uid else { return }
        uid = uidBaru
        bakiQada = nil
        guard let uidBaru else { return }
        muatBaki()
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
}

/// Lembaran akaun (ikon profil, sudah log masuk): qada dan log keluar. Seperti ButangAkaun web.
struct LembaranAkaun: View {
    @Environment(Tema.self) private var tema
    @Environment(ProfilAkaun.self) private var profil
    let onQada: () -> Void
    let onKeluar: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            // Tiada tajuk atau sari kata: satu kad dan Log keluar sahaja (keputusan pemilik).
            VStack(spacing: 8) {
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
        .presentationDetents([.height(230)])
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
