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
