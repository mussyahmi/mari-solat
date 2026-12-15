import Foundation

/// Kunci tarikh tempatan "yyyy-MM-dd" (Gregorian, zon waktu peranti) untuk rekod lawatan harian.
public func kunciLawatan(_ kini: Date, zon: TimeZone = .current) -> String {
    tarikhTempatan(kini, kalendar: gregorian(dalamZon: zon))
}

/// Perlu rekod lawatan hari ini? Ya jika tarikh terakhir yang direkod bukan hari ini.
public func perluRekodLawatan(terakhir: String?, kini: Date, zon: TimeZone = .current) -> Bool {
    terakhir != kunciLawatan(kini, zon: zon)
}

/// `MariSolat ios <versi>; <model>; <OS> <versi OS>`, dipendekkan kepada 400 aksara (had peraturan).
public func uaLawatan(versi: String, model: String, namaOS: String, versiOS: String) -> String {
    String("MariSolat ios \(versi); \(model); \(namaOS) \(versiOS)".prefix(400))
}
