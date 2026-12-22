import Foundation

/// Tarikh dasar privasi berkuat kuasa. JAGA SELARI dengan lib/privasi.ts di web
/// (PRIVASI_BERKUAT), Android tetapan/Privasi.kt, dan ringkasan `privasi_ringkasan`
/// dalam Localizable.strings. Naikkan tarikh ini setiap kali dasar berubah dengan cara
/// yang pengguna patut tahu, dan tulis ringkasan baharu dalam kedua-dua bahasa.
public let PRIVASI_BERKUAT = "2026-12-03"

/// tunjuk: papar notis. sembunyi: tiada apa-apa. tandaDiam: tulis nilai ke akaun tanpa paparan.
public enum KeputusanPrivasi: Equatable, Sendable { case tunjuk, sembunyi, tandaDiam }

/// Notis hanya untuk pengguna yang log masuk; nilai "sudah lihat" disimpan pada akaun
/// (`users/{uid}.privasiDilihat`) supaya tidak muncul semula pada peranti lain.
/// - Belum log masuk: sembunyi.
/// - Nilai akaun sama dengan semasa: sembunyi.
/// - Nilai pada peranti ini sudah semasa (migrasi), atau akaun dicipta pada/selepas tarikh
///   berkuat (akaun baharu): tandaDiam.
/// - Selain itu dasar sudah berubah: tunjuk.
public func keputusanPrivasi(masuk: Bool, akaun: String?, peranti: String?, dicipta: Date?) -> KeputusanPrivasi {
    guard masuk else { return .sembunyi }
    if akaun == PRIVASI_BERKUAT { return .sembunyi }
    if peranti == PRIVASI_BERKUAT { return .tandaDiam }
    if let dicipta, tarikhPrivasiMyt(dicipta) >= PRIVASI_BERKUAT { return .tandaDiam }
    return .tunjuk
}

private func tarikhPrivasiMyt(_ d: Date) -> String {
    var k = Calendar(identifier: .gregorian)
    k.timeZone = TimeZone(identifier: "Asia/Kuala_Lumpur")!
    let c = k.dateComponents([.year, .month, .day], from: d)
    return String(format: "%04d-%02d-%02d", c.year!, c.month!, c.day!)
}
