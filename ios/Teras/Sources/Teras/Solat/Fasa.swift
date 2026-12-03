import Foundation

/// Fasa hari untuk basuhan latar (`--fasa-*` dalam globals.css), sama dengan Android `Fasa`.
public enum Fasa: Sendable, CaseIterable {
    case malam, fajar, subuh, syuruk, siang, petang, maghrib
}

public func fasaPada(_ hari: WaktuHari, kini: Date) -> Fasa {
    if kini < hari.pada(.imsak) { return .malam }
    if kini < hari.pada(.subuh) { return .fajar }
    if kini < hari.pada(.syuruk) { return .subuh }
    if kini < hari.pada(.dhuha) { return .syuruk }
    if kini < hari.pada(.asar) { return .siang }
    if kini < hari.pada(.maghrib) { return .petang }
    if kini < hari.pada(.isyak) { return .maghrib }
    return .malam
}
