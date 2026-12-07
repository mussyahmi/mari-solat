import Foundation

/**
 * Kemas kini zon tanpa membuka aplikasi: widget mendapat lokasi kasar (izin "Semasa Guna Apl atau
 * Widget"), kemudian langkah di sini memutuskan sama ada perlu bertanya API, menyimpan waktu zon
 * baharu, dan barulah menukar zon. Zon pilihan sendiri (`zonManual`) tidak pernah disentuh, dan
 * sebarang kegagalan tidak mengubah apa-apa.
 */

/// Semakan zon terakhir oleh widget: di mana, zon apa yang dijawab API, dan bila.
public struct SemakanZon: Codable, Equatable, Sendable {
    public var lat: Double
    public var lng: Double
    public var zon: String
    public var masa: Date

    public init(lat: Double, lng: Double, zon: String, masa: Date) {
        self.lat = lat; self.lng = lng; self.zon = zon; self.masa = masa
    }
}

/// Lokasi tidak diminta lebih kerap daripada ini (muat semula widget oleh aplikasi pun dikira).
public let SELANG_SEMAK_ZON: TimeInterval = 15 * 60
/// Dalam jarak ini dari semakan terakhir yang masih sepadan dengan zon semasa, API tidak ditanya.
public let JARAK_SEMAK_ZON_KM = 2.0
/// Selang muat semula widget bila zon automatik boleh dikesan oleh widget.
public let SELANG_MUAT_WIDGET_AUTO: TimeInterval = 30 * 60

/// Jarak bulatan besar (haversine) dalam km.
public func jarakKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double) -> Double {
    let r = 6371.0
    let rad = Double.pi / 180
    let dLat = (lat2 - lat1) * rad
    let dLng = (lng2 - lng1) * rad
    let a = sin(dLat / 2) * sin(dLat / 2) + cos(lat1 * rad) * cos(lat2 * rad) * sin(dLng / 2) * sin(dLng / 2)
    return 2 * r * asin(min(1, sqrt(a)))
}

/// Perlukah widget meminta lokasi sekarang? Tidak jika zon dipilih sendiri, tiada izin widget,
/// atau semakan terakhir masih baharu dan sepadan dengan zon semasa.
public func perluLokasiWidget(_ t: Tetapan, izin: Bool, akhir: SemakanZon?, kini: Date) -> Bool {
    guard !t.zonManual, izin else { return false }
    guard let akhir, akhir.zon == t.zon else { return true }
    return kini.timeIntervalSince(akhir.masa) >= SELANG_SEMAK_ZON || kini < akhir.masa
}

/// Perlukah API zon ditanya untuk lokasi ini? Tidak jika masih dekat dengan semakan terakhir
/// dan zon semasa ialah zon yang dijawab ketika itu.
public func perluTanyaZon(akhir: SemakanZon?, lat: Double, lng: Double, zonSemasa: String?) -> Bool {
    guard let akhir, let zonSemasa, akhir.zon == zonSemasa else { return true }
    return jarakKm(lat1: akhir.lat, lng1: akhir.lng, lat2: lat, lng2: lng) >= JARAK_SEMAK_ZON_KM
}

/// Bila widget patut meminta timeline baharu. nil = selepas entri terakhir (`.atEnd`).
/// Tiada data = cuba lagi sejam; zon automatik = paling lewat setiap 30 minit supaya perjalanan dikesan.
public func masaMuatWidget(kini: Date, adaEntri: Bool, auto: Bool) -> Date? {
    if auto { return kini.addingTimeInterval(SELANG_MUAT_WIDGET_AUTO) }
    return adaEntri ? nil : kini.addingTimeInterval(3600)
}

/// Hasil `kerja`, atau nil jika ia tidak selesai dalam `saat`. Kembali tepat pada masanya walaupun
/// kerja tidak menghormati pembatalan (kerja itu dibatalkan dan dibiarkan tamat sendiri).
public func denganHad<T: Sendable>(_ saat: TimeInterval, _ kerja: @escaping @Sendable () async -> T?) async -> T? {
    let sekali = SambungSekali<T?>()
    return await withCheckedContinuation { (c: CheckedContinuation<T?, Never>) in
        sekali.pasang(c)
        let t = Task { sekali.sambung(await kerja()) }
        Task {
            try? await Task.sleep(nanoseconds: UInt64(max(0, saat) * 1_000_000_000))
            t.cancel()
            sekali.sambung(nil)
        }
    }
}

private final class SambungSekali<T>: @unchecked Sendable {
    private let kunci = NSLock()
    private var c: CheckedContinuation<T, Never>?
    private var sudah = false

    func pasang(_ c: CheckedContinuation<T, Never>) {
        kunci.lock(); self.c = c; kunci.unlock()
    }

    func sambung(_ v: T) {
        kunci.lock()
        let c = sudah ? nil : self.c
        sudah = true
        self.c = nil
        kunci.unlock()
        c?.resume(returning: v)
    }
}

/// Semakan zon terakhir dalam UserDefaults Kumpulan Aplikasi.
public final class StorSemakanZon: @unchecked Sendable {
    static let kunci = "msolat_semakan_zon_widget"
    private let defaults: UserDefaults

    public init(defaults: UserDefaults) { self.defaults = defaults }

    public func baca() -> SemakanZon? {
        defaults.data(forKey: Self.kunci).flatMap { try? JSONDecoder().decode(SemakanZon.self, from: $0) }
    }

    public func simpan(_ s: SemakanZon) {
        if let d = try? JSONEncoder().encode(s) { defaults.set(d, forKey: Self.kunci) }
    }
}

/**
 * Selepas widget mendapat lokasi: tanya zon terdekat (jika perlu), simpan waktu zon baharu, kemudian
 * tukar zon (bendera manual kekal false). Pulangkan zon baharu jika zon bertukar, atau nil.
 * Zon hanya ditukar selepas waktu hari ini untuk zon baharu ada di cakera, jadi widget dan azan
 * tidak pernah tertinggal tanpa waktu.
 */
public func kemasZonLatar(
    tetapan: StorTetapan, waktu: StorWaktu, semakan: StorSemakanZon,
    lat: Double, lng: Double, kini: Date, hadSegar: TimeInterval = 10,
    zonTerdekat: @escaping @Sendable (Double, Double) async -> Zon?
) async -> Zon? {
    let t = tetapan.baca()
    guard !t.zonManual else { return nil }
    let akhir = semakan.baca()
    guard perluTanyaZon(akhir: akhir, lat: lat, lng: lng, zonSemasa: t.zon) else {
        // Masih di tempat yang sama: tandakan masa sahaja (titik asal kekal supaya hanyutan dikira).
        if var a = akhir { a.masa = kini; semakan.simpan(a) }
        return nil
    }
    guard let z = await zonTerdekat(lat, lng) else { return nil }
    semakan.simpan(SemakanZon(lat: lat, lng: lng, zon: z.jakimCode, masa: kini))
    guard putuskanZon(t, dikesan: z) != t else { return nil }

    let kod = z.jakimCode
    _ = await denganHad(hadSegar) { try? await waktu.segarkan(zon: kod, kini: kini) }
    guard await waktu.hari(zon: kod, tarikh: tarikhMyt(kini)) != nil else { return nil }

    // Baca semula di bawah kunci: pengguna mungkin memilih zon sendiri sementara kita menunggu.
    var bertukar = false
    tetapan.ubah { s in
        let baru = putuskanZon(s, dikesan: z)
        bertukar = baru != s
        s = baru
    }
    return bertukar ? z : nil
}
