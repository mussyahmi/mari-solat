import Foundation

/// Tarikh dasar privasi berkuat kuasa. JAGA SELARI dengan lib/privasi.ts di web
/// (PRIVASI_BERKUAT), Android tetapan/Privasi.kt, dan ringkasan `privasi_ringkasan`
/// dalam Localizable.strings. Naikkan tarikh ini setiap kali dasar berubah dengan cara
/// yang pengguna patut tahu, dan tulis ringkasan baharu dalam kedua-dua bahasa.
public let PRIVASI_BERKUAT = "2026-12-03"

public enum KeputusanPrivasi: Equatable, Sendable { case tunjuk, sembunyi, tandaDiam }

/// Sama dengan nilai semasa: sembunyi. Belum pernah disimpan pada pemasangan baharu:
/// pengguna bermula pada dasar semasa, tandakan senyap. Selain itu dasar sudah berubah: tunjuk.
public func keputusanPrivasi(dilihat: String?, pertamaKali: Bool) -> KeputusanPrivasi {
    if dilihat == PRIVASI_BERKUAT { return .sembunyi }
    if dilihat == nil && pertamaKali { return .tandaDiam }
    return .tunjuk
}
