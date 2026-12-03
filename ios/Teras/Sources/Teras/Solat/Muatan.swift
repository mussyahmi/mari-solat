import Foundation

/// Waktu untuk satu hari dipaparkan, ditambah hari berikutnya (untuk "seterusnya" selepas Isyak).
public struct Muatan: Equatable, Sendable {
    public let hari: WaktuHari?
    public let esok: WaktuHari?
    public let semalam: WaktuHari?
    public init(hari: WaktuHari?, esok: WaktuHari?, semalam: WaktuHari? = nil) {
        self.hari = hari; self.esok = esok; self.semalam = semalam
    }
}

func anjakTarikh(_ tarikh: String, _ hari: Int) -> String? {
    let f = DateFormatter()
    f.calendar = kalendarMYT; f.timeZone = MYT
    f.locale = Locale(identifier: "en_US_POSIX"); f.dateFormat = "yyyy-MM-dd"
    guard let d = f.date(from: tarikh), let n = kalendarMYT.date(byAdding: .day, value: hari, to: d) else { return nil }
    return f.string(from: n)
}

/// Paparkan apa yang ada di cakera dahulu. Hanya hari yang DIPILIH menunggu rangkaian jika
/// bulannya tiada (cth. Semalam pada 1hb); hari berikutnya (bulan depan pada hari terakhir
/// bulan) diambil di belakang dan dipancarkan semula bila tiba, tanpa menahan kad Hari ini.
public func aliranMuatan(stor: StorWaktu, zon: String, tarikh: String) -> AsyncStream<Muatan> {
    AsyncStream { c in
        let kerja = Task {
            let esokT = anjakTarikh(tarikh, 1) ?? tarikh
            let semalamT = anjakTarikh(tarikh, -1) ?? tarikh
            var hari = await stor.hari(zon: zon, tarikh: tarikh)
            let esok = await stor.hari(zon: zon, tarikh: esokT)
            // Semalam hanya dari cakera: ia memperhalusi sempadan Isyak, tidak perlu ditunggu.
            let semalam = await stor.hari(zon: zon, tarikh: semalamT)
            if hari == nil, await stor.pastikan(zon: zon, tarikh: tarikh) {
                hari = await stor.hari(zon: zon, tarikh: tarikh)
            }
            if Task.isCancelled { c.finish(); return }
            c.yield(Muatan(hari: hari, esok: esok, semalam: semalam))
            if let hari, esok == nil, await stor.pastikan(zon: zon, tarikh: esokT),
               let e = await stor.hari(zon: zon, tarikh: esokT), !Task.isCancelled {
                c.yield(Muatan(hari: hari, esok: e, semalam: semalam))
            }
            c.finish()
        }
        c.onTermination = { _ in kerja.cancel() }
    }
}
