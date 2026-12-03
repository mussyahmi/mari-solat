import Foundation

/// Umm al-Qura digeser [ofset] hari, sama dengan `hijri()` web dengan ofset peringkat modulnya.
public struct Hijri: Sendable {
    public let ofset: Int
    public init(ofset: Int) { self.ofset = ofset }

    /// (tahun, bulan, hari) atau nil jika tarikh tidak sah.
    public func pada(_ tarikh: String) -> (Int, Int, Int)? {
        guard let d = tarikhKeDate(tarikh) else { return nil }
        return padaDate(d, ofset: ofset)
    }

    private func padaDate(_ d: Date, ofset: Int) -> (Int, Int, Int)? {
        var k = Calendar(identifier: .islamicUmmAlQura)
        k.timeZone = MYT
        guard let g = kalendarMYT.date(byAdding: .day, value: ofset, to: d) else { return nil }
        let c = k.dateComponents([.year, .month, .day], from: g)
        guard let y = c.year, let m = c.month, let h = c.day else { return nil }
        return (y, m, h)
    }

    /// `hijriHariIni` ialah tarikh Hijri API "yyyy-MM-dd" bagi `hariIni`.
    public static func dariApi(_ hijriHariIni: String, hariIni: String) -> Hijri {
        let bahagian = hijriHariIni.split(separator: "-", omittingEmptySubsequences: false)
        guard bahagian.count > 2, let hari = Int(bahagian[2]) else { return Hijri(ofset: 0) }
        for cuba in [0, -1, 1] {
            if Hijri(ofset: 0).pada(tambahHari(hariIni, cuba))?.2 == hari { return Hijri(ofset: cuba) }
        }
        return Hijri(ofset: 0)
    }
}
