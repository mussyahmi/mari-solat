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

/// Lembaran akaun (ikon profil, sudah log masuk): qada, pintasan (tema, Apa yang baru, maklum balas),
/// log keluar dan versi. Seperti ButangAkaun web.
struct LembaranAkaun: View {
    @Environment(Tema.self) private var tema
    @Environment(ProfilAkaun.self) private var profil
    @Environment(Akaun.self) private var akaun
    @Environment(\.colorScheme) private var skema
    @State private var maklumBalas = false
    let onQada: () -> Void
    let onTetapan: () -> Void
    let onApaBaru: () -> Void
    let onMasuk: () -> Void
    let onKeluar: () -> Void

    var body: some View {
        let gelap = skema == .dark
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                // Tiada tajuk atau sari kata (keputusan pemilik): kad Qada, pintasan, Log keluar, versi.
                VStack(spacing: 8) {
                    if akaun.pengguna == nil {
                        baris(ikon: "person.crop.circle", i: nil, judul: T.teks("akaun_masuk_google"), aksi: onMasuk) {
                            Text(T.teks("akaun_masuk_huraian")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                        }
                    } else {
                        baris(ikon: "arrow.counterclockwise", i: 2, judul: T.teks("akaun_qada"), aksi: onQada) {
                            Text(profil.bakiQada.map { T.teks("akaun_qada_baki", $0) } ?? T.teks("akaun_qada_belum"))
                                .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                        }
                    }
                }
                VStack(spacing: 0) {
                    BarisLagi(ikon: "gearshape", i: 5, tajuk: T.teks("lagi_tetapan"), web: false, aksi: onTetapan)
                    // Lembaran kekal terbuka supaya perubahan tema kelihatan.
                    BarisLagi(ikon: gelap ? "sun.max" : "moon", i: 2,
                              tajuk: T.teks(gelap ? "akaun_mod_cerah" : "akaun_mod_gelap"),
                              web: false, tiadaPenanda: true) {
                        Bekas.kongsi.tetapan.ubah { $0.gelap = !gelap }
                    }
                    BarisLagi(ikon: "gift", i: 3, tajuk: T.teks("lagi_apa_baru"), web: false, aksi: onApaBaru)
                    BarisLagi(ikon: "message", i: 5, tajuk: T.teks("lagi_maklum_balas"), web: true,
                              petunjuk: T.teks("lagi_buka_pelayar")) {
                        maklumBalas = true
                    }
                }
                .padding(4)
                .background(tema.surfaceContainer, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                if akaun.pengguna != nil {
                    ButangIkon(ikon: "rectangle.portrait.and.arrow.right", label: T.teks("tetapan_log_keluar"),
                               gaya: .garis, penuh: true, aksi: onKeluar)
                }
                Text(verbatim: "v\(versiApl)").font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                    .frame(maxWidth: .infinity)
            }
            .padding(24)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(tema.surface)
        .dialogMaklumBalas($maklumBalas)
        .presentationDetents([.height(akaun.pengguna == nil ? 440 : 500), .large])
        .presentationDragIndicator(.visible)
    }

    private func baris<N: View>(ikon: String, i: Int?, judul: String, aksi: @escaping () -> Void,
                                @ViewBuilder nilai: () -> N) -> some View {
        Button(action: aksi) {
            HStack(spacing: 12) {
                if let i { CipIkon(ikon, i: i) } else { CipIkon(ikon, warna: tema.primary, lembut: tema.primaryContainer) }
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
