import Foundation
import Observation

/// Bahasa paparan semasa, mengikut `Tetapan.bahasa` sahaja (bukan bahasa telefon).
/// Boleh diperhati: setiap `body` yang memanggil `T.teks` dibaca semula apabila bahasa bertukar.
/// Ditulis hanya di utas utama (oleh `Tema`).
@Observable
final class BahasaSemasa: @unchecked Sendable {
    static let kongsi = BahasaSemasa()

    private(set) var kod = "ms"
    @ObservationIgnored private var himpunan: [String: Bundle] = [:]
    @ObservationIgnored private let kunci = NSLock()

    func tetapkan(_ k: String) {
        let k = k == "en" ? "en" : "ms"
        if kod != k { kod = k }
    }

    /// `<kod>.lproj` dalam Bundle.main; tiada = Bundle.main sendiri.
    func bundle(_ k: String) -> Bundle {
        kunci.lock(); defer { kunci.unlock() }
        if let b = himpunan[k] { return b }
        let b = Bundle.main.path(forResource: k, ofType: "lproj").flatMap(Bundle.init(path:)) ?? .main
        himpunan[k] = b
        return b
    }
}

/// Satu-satunya jalan ke teks yang dilihat pengguna. Kunci = nama Android (strings.xml);
/// tatasusunan Android = `nama.indeks`, plural = `nama.one` / `nama.other`.
enum T {
    static func teks(_ kunci: String, _ args: CVarArg...) -> String {
        let kod = BahasaSemasa.kongsi.kod
        let format = BahasaSemasa.kongsi.bundle(kod).localizedString(forKey: kunci, value: nil, table: nil)
        return args.isEmpty ? format : String(format: format, locale: Locale(identifier: kod), arguments: args)
    }

    /// Kod bahasa semasa ("ms" atau "en").
    static var bahasa: String { BahasaSemasa.kongsi.kod }
}
