import Foundation

/// Fixtur pariti yang dikongsi dengan web dan Android.
enum Fixtur {
    static func data(_ nama: String) -> Data {
        let akar = Bundle.module.url(forResource: "Resources", withExtension: nil)!
        return try! Data(contentsOf: akar.appendingPathComponent("fixtur/\(nama)"))
    }
}
