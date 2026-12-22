import CoreLocation
import Teras

/// Lokasi kasar semasa (sama dengan Android `lokasiKasar`): izin `whenInUse` sahaja, ketepatan
/// dikurangkan, had 15 saat, lokasi terakhir sebagai sandaran. Tiada lokasi latar.
@MainActor
final class LokasiKasar: NSObject, CLLocationManagerDelegate {
    private let pengurus = CLLocationManager()
    /// Semua pemanggil yang menunggu satu permintaan izin; panggilan kedua menyertai yang pertama.
    private var izinMenunggu: [CheckedContinuation<Bool, Never>] = []
    private var lokasiMenunggu: CheckedContinuation<CLLocation?, Never>?
    /// Pemasa 15 s permintaan semasa; dibatalkan dalam `selesai` supaya pemasa lama tidak
    /// menamatkan permintaan yang lebih baharu terlalu awal.
    private var pemasa: Task<Void, Never>?

    /// `tepat`: ketepatan ~100 m (Cari masjid, seperti `enableHighAccuracy` web); lalai kasar.
    init(tepat: Bool = false) {
        super.init()
        pengurus.delegate = self
        pengurus.desiredAccuracy = tepat ? kCLLocationAccuracyHundredMeters : kCLLocationAccuracyReduced
    }

    var status: CLAuthorizationStatus { pengurus.authorizationStatus }
    var adaIzin: Bool { status == .authorizedWhenInUse || status == .authorizedAlways }
    var ditolak: Bool { status == .denied || status == .restricted }

    /// Minta izin jika belum ditentukan. True jika dibenarkan.
    func mintaIzin() async -> Bool {
        if status != .notDetermined { return adaIzin }
        return await withCheckedContinuation { c in
            let pertama = izinMenunggu.isEmpty
            izinMenunggu.append(c)
            if pertama { pengurus.requestWhenInUseAuthorization() }
        }
    }

    /// Lokasi semasa, atau nil (tiada izin / tamat masa 15 s tanpa lokasi terakhir).
    func lokasi() async -> CLLocation? {
        guard adaIzin, lokasiMenunggu == nil else { return nil }
        let hasil: CLLocation? = await withCheckedContinuation { c in
            lokasiMenunggu = c
            pengurus.requestLocation()
            pemasa = Task { @MainActor [weak self] in
                try? await Task.sleep(nanoseconds: 15_000_000_000)
                guard !Task.isCancelled else { return }
                self?.selesai(nil)
            }
        }
        return hasil ?? pengurus.location
    }

    /// Zon terdekat dengan lokasi kasar, atau nil.
    func zonDikesan(api: ApiSolat) async -> Zon? {
        await hasilKesan(api: api).zon
    }

    /// Seperti `zonDikesan`, tetapi membezakan lokasi tidak dapat dibaca daripada lokasi dibaca
    /// tanpa zon sepadan (mesej `tiadaZon` web).
    func hasilKesan(api: ApiSolat) async -> (zon: Zon?, lokasiDibaca: Bool) {
        guard let l = await lokasi() else { return (nil, false) }
        let z = try? await api.zonTerdekat(lat: l.coordinate.latitude, lng: l.coordinate.longitude)
        return (z, true)
    }

    private func selesai(_ l: CLLocation?) {
        pemasa?.cancel()
        pemasa = nil
        let c = lokasiMenunggu
        lokasiMenunggu = nil
        c?.resume(returning: l)
    }

    nonisolated func locationManager(_ m: CLLocationManager, didUpdateLocations l: [CLLocation]) {
        let akhir = l.last
        Task { @MainActor in self.selesai(akhir) }
    }

    nonisolated func locationManager(_ m: CLLocationManager, didFailWithError e: Error) {
        Task { @MainActor in self.selesai(nil) }
    }

    nonisolated func locationManagerDidChangeAuthorization(_ m: CLLocationManager) {
        Task { @MainActor in
            guard self.status != .notDetermined, !self.izinMenunggu.isEmpty else { return }
            let semua = self.izinMenunggu
            self.izinMenunggu = []
            for c in semua { c.resume(returning: self.adaIzin) }
        }
    }
}
