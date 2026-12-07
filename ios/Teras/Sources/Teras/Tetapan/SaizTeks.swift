import Foundation

/// Saiz teks pilihan pengguna (lib/saiz-teks.ts web): pekali yang didarab dengan semua saiz fon.
public enum SaizTeks {
    public static let kunci = "msolat_saiz_teks"
    public static let lalai = "normal"
    /// Susunan paparan dalam Tetapan: kecil ke besar.
    public static let semua: [(id: String, skala: Double)] = [
        ("kecil", 0.875), ("sederhana", 0.9375), ("normal", 1.0),
    ]

    /// Pekali bagi id; id tidak dikenali jatuh ke Normal (1.0).
    public static func skala(_ id: String?) -> Double {
        semua.first { $0.id == id }?.skala ?? 1.0
    }

    /// Id sah, atau Normal.
    public static func sah(_ id: String?) -> String {
        semua.contains { $0.id == id } ? id! : lalai
    }

    /// Faktor Dynamic Type dihadkan supaya susun atur tidak pecah pada saiz kebolehcapaian.
    public static let hadDinamik = 1.35
    public static func faktorDinamik(_ mentah: Double) -> Double { min(max(mentah, 1.0), hadDinamik) }
}
