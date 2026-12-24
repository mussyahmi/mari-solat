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

/// Lembaran akaun (ikon profil): baris log masuk bila belum log masuk, pintasan (Tetapan, Apa yang baru,
/// maklum balas), log keluar dan versi. Togol terang / gelap ada di bar atas; Qada di bar tab.
struct LembaranAkaun: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    @State private var maklumBalas = false
    let onTetapan: () -> Void
    let onApaBaru: () -> Void
    let onMasuk: () -> Void
    let onKeluar: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                // Tiada tajuk atau sari kata (keputusan pemilik): log masuk (jika perlu), pintasan, Log keluar, versi.
                if akaun.pengguna == nil {
                    baris(ikon: "person.crop.circle", i: nil, judul: T.teks("akaun_masuk_google"), aksi: onMasuk) {
                        Text(T.teks("akaun_masuk_huraian")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                    }
                }
                if let u = akaun.pengguna {
                    // Akaun yang sedang log masuk: label sahaja (bukan butang), di tempat baris log masuk.
                    HStack(spacing: 12) {
                        let huruf = (u.displayName ?? u.email)?.trimmingCharacters(in: .whitespaces).first.map { String($0).uppercased() }
                        Group {
                            if let huruf { Text(huruf).font(Fon.jakarta(16, 600)) } else { Image(systemName: "person").font(.system(size: 18)) }
                        }
                        .foregroundStyle(tema.onPrimary)
                        .frame(width: 40, height: 40)
                        .background(tema.primary, in: Circle())
                        .accessibilityHidden(true)
                        VStack(alignment: .leading, spacing: 0) {
                            if let n = u.displayName, !n.isEmpty {
                                Text(n).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface).lineLimit(1)
                            }
                            if let e = u.email {
                                Text(verbatim: e).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant).lineLimit(1).truncationMode(.middle)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .padding(12)
                    .background(tema.surfaceContainer, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .accessibilityElement(children: .combine)
                }
                VStack(spacing: 0) {
                    BarisLagi(ikon: "gearshape", i: 5, tajuk: T.teks("lagi_tetapan"), web: false, aksi: onTetapan)
                    BarisLagi(ikon: "gift", i: 3, tajuk: T.teks("lagi_apa_baru"), web: false, aksi: onApaBaru)
                    BarisLagi(ikon: "message", i: 1, tajuk: T.teks("lagi_maklum_balas"), web: false) {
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
        .presentationDetents([.height(akaun.pengguna == nil ? 380 : 440), .large])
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
