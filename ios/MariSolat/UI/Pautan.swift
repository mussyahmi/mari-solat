import SwiftUI
import SafariServices
import UIKit

/// Pengawal paparan paling atas dalam tetingkap utama.
@MainActor
func paparanAtas() -> UIViewController? {
    let tetingkap = UIApplication.shared.connectedScenes
        .compactMap { $0 as? UIWindowScene }
        .flatMap(\.windows)
        .first(where: \.isKeyWindow)
    var v = tetingkap?.rootViewController
    while let p = v?.presentedViewController { v = p }
    return v
}

/// Buka pautan dalam Safari dalam aplikasi (seperti Custom Tab di Android); jika tiada paparan
/// untuk membentangkannya, buka dalam Safari biasa.
@MainActor
func bukaPautan(_ url: URL) {
    guard ["http", "https"].contains(url.scheme?.lowercased() ?? ""), let vc = paparanAtas() else {
        UIApplication.shared.open(url)
        return
    }
    vc.present(SFSafariViewController(url: url), animated: true)
}

/// Halaman web MariSolat (`laluan` tanpa garis condong di depan), dibuka seperti `bukaPautan`.
@MainActor
func bukaPautan(laluan: String) {
    if let url = URL(string: "https://marisolat.web.app/\(laluan)") { bukaPautan(url) }
}

/// Halaman aplikasi ini dalam Tetapan sistem (notifikasi, lokasi).
@MainActor
func bukaTetapanApl() {
    if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
}

/// Dialog Beri maklum balas (seperti KiraPoket): penerangan, kemudian butang ke papan maklum balas.
private struct DialogMaklumBalas: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(T.teks("maklum_tajuk")).paparan(24)
            Text(T.teks("maklum_isi")).font(Fon.badan).foregroundStyle(tema.onSurfaceVariant)
            ButangIkon(ikon: "arrow.up.right.square", label: T.teks("maklum_buka"), gaya: .utama, penuh: true) {
                onTutup()
                if let url = URL(string: "https://insigh.to/b/marisolat") { bukaPautan(url) }
            }
            .accessibilityHint(T.teks("lagi_buka_pelayar"))
            // Sama lebar dengan butang utama, seperti web dan Android.
            ButangIkon(ikon: "xmark", label: T.teks("jejak_batal"), gaya: .garis, penuh: true, aksi: onTutup)
        }
        .padding(24)
        .frame(maxHeight: .infinity, alignment: .top)
        .foregroundStyle(tema.onSurface)
        .presentationDetents([.height(340), .large])
        .latarHelaianKaca()
    }
}

extension View {
    /// Dialog Beri maklum balas; kedua-dua pintu masuk (lembaran akaun dan halaman Lagi) memakainya.
    func dialogMaklumBalas(_ dipaparkan: Binding<Bool>) -> some View {
        sheet(isPresented: dipaparkan) { DialogMaklumBalas(onTutup: { dipaparkan.wrappedValue = false }) }
    }
}
