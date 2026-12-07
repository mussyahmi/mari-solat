import CoreLocation
import os
import Teras
import UserNotifications

private let logZon = Logger(subsystem: "my.marisolat.widget", category: "zon")

/**
 * Zon automatik tanpa membuka aplikasi. Bila zon bukan pilihan sendiri dan pengguna membenarkan
 * lokasi "Semasa Guna Apl atau Widget" (`NSWidgetWantsLocation`), widget mendapat lokasi kasar,
 * memetakannya ke zon JAKIM melalui API yang sama dengan aplikasi, menyimpan waktu zon baharu,
 * menukar zon, dan menjadual semula azan. Setiap langkah ada had masa; sebarang kegagalan
 * meninggalkan zon dan waktu tersimpan seperti sedia ada.
 */
enum ZonWidget {
    /// Satu semakan pada satu masa dalam proses ini (beberapa saiz widget boleh meminta serentak).
    private static let giliran = GiliranZon()

    /// Bolehkah widget mengesan zon sendiri sekarang? (Untuk dasar muat semula timeline.)
    static func auto(_ t: Tetapan) async -> Bool {
        guard !t.zonManual else { return false }
        return await MainActor.run { CLLocationManager().isAuthorizedForWidgetUpdates }
    }

    /// Semak zon jika perlu. True jika zon bertukar (waktu dan azan sudah dikemas kini).
    static func semak(kumpulan: String, kini: Date) async -> Bool {
        await giliran.jalankan { await semakSekali(kumpulan: kumpulan, kini: kini) }
    }

    private static func semakSekali(kumpulan: String, kini: Date) async -> Bool {
        guard let defaults = UserDefaults(suiteName: kumpulan),
              let akar = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: kumpulan)
        else { return false }
        let tetapan = StorTetapan(defaults: defaults)
        let semakan = StorSemakanZon(defaults: defaults)
        let lokasi = await MainActor.run { LokasiWidget() }
        let izin = await lokasi.izin
        guard perluLokasiWidget(tetapan.baca(), izin: izin, akhir: semakan.baca(), kini: kini) else { return false }
        guard let l = await lokasi.lokasi(had: 6) else {
            logZon.notice("tiada lokasi, zon kekal")
            return false
        }

        let api = ApiSolat()
        let waktu = StorWaktu(akar: akar, ambilBulan: { try await api.bulan(zon: $0, tahun: $1, bulan: $2) })
        let baru = await kemasZonLatar(
            tetapan: tetapan, waktu: waktu, semakan: semakan,
            lat: l.coordinate.latitude, lng: l.coordinate.longitude, kini: kini, hadSegar: 8
        ) { lat, lng in
            await denganHad(6) { try? await api.zonTerdekat(lat: lat, lng: lng) }
        }
        guard let baru else { return false }
        logZon.notice("zon bertukar ke \(baru.jakimCode, privacy: .public)")
        // Azan ikut zon baharu serta-merta. Jika iOS tidak membenarkannya dari sambungan, tugas latar
        // aplikasi (TugasLatar) dan pembukaan aplikasi seterusnya tetap menjadual semula.
        let (dibuang, dijadual) = await JadualAzan.laksana(
            tetapan: tetapan, waktu: waktu, pusat: .current(), log: logZon)
        logZon.notice("azan dijadual dari widget: \(dibuang) dibuang, \(dijadual) dijadual")
        return true
    }
}

private actor GiliranZon {
    private var akhir: Task<Bool, Never>?

    func jalankan(_ kerja: @escaping @Sendable () async -> Bool) async -> Bool {
        let sebelum = akhir
        let t = Task { _ = await sebelum?.value; return await kerja() }
        akhir = t
        return await t.value
    }
}

/// Lokasi kasar untuk widget: satu `requestLocation` dengan had masa, lokasi terakhir sistem
/// (sejam ke belakang) sebagai sandaran.
@MainActor
private final class LokasiWidget: NSObject, CLLocationManagerDelegate {
    private let pengurus = CLLocationManager()
    private var menunggu: CheckedContinuation<CLLocation?, Never>?

    override init() {
        super.init()
        pengurus.delegate = self
        pengurus.desiredAccuracy = kCLLocationAccuracyReduced
    }

    var izin: Bool { pengurus.isAuthorizedForWidgetUpdates }

    func lokasi(had: TimeInterval) async -> CLLocation? {
        guard izin, menunggu == nil else { return nil }
        let l: CLLocation? = await withCheckedContinuation { c in
            menunggu = c
            pengurus.requestLocation()
            Task { @MainActor [weak self] in
                try? await Task.sleep(nanoseconds: UInt64(had * 1_000_000_000))
                self?.selesai(nil)
            }
        }
        if let l { return l }
        if let akhir = pengurus.location, -akhir.timestamp.timeIntervalSinceNow < 3600 { return akhir }
        return nil
    }

    private func selesai(_ l: CLLocation?) {
        let c = menunggu
        menunggu = nil
        c?.resume(returning: l)
    }

    nonisolated func locationManager(_ m: CLLocationManager, didUpdateLocations l: [CLLocation]) {
        let akhir = l.last
        Task { @MainActor in self.selesai(akhir) }
    }

    nonisolated func locationManager(_ m: CLLocationManager, didFailWithError e: Error) {
        Task { @MainActor in self.selesai(nil) }
    }
}
