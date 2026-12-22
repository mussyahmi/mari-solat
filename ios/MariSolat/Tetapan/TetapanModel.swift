import CoreLocation
import FirebaseFirestore
import Foundation
import GoogleSignIn
import Observation
import Teras
import UserNotifications

/**
 * Port TetapanViewModel Android. Setiap tetapan hanya ditulis ke StorTetapan: Bekas mendengar
 * `aliran()` dan menjadual semula azan (zon, suis, waktu, bahasa) serta menyegarkan waktu bila
 * zon bertukar, jadi model ini tidak memanggil `jadualSemula` sendiri (elak kerja berganda).
 */
@MainActor @Observable
final class TetapanModel {
    private(set) var mengesan = false
    private(set) var kesanGagal = false
    /// Lokasi dibaca tetapi tiada zon sepadan (mesej `tiadaZon` web).
    private(set) var kesanTiadaZon = false
    /// nil = belum dibaca. False bila pengguna menyekat notifikasi dalam Tetapan iOS.
    private(set) var notifBoleh: Bool?
    /// Lokasi dibenarkan untuk aplikasi, dan untuk widget juga? nil = belum dibaca.
    private(set) var lokasiApl: Bool?
    private(set) var lokasiWidget: Bool?
    private(set) var padam: KeadaanPadam = .sedia
    private(set) var sedangMasuk = false
    private(set) var logMasukGagal = false

    @ObservationIgnored private let bekas = Bekas.kongsi
    @ObservationIgnored let api = ApiSolat()
    @ObservationIgnored private let lokasi = LokasiKasar()
    @ObservationIgnored private var uidPadam: String?

    private var stor: StorTetapan { bekas.tetapan }

    // MARK: Azan

    /// Baca semula kebenaran notifikasi (setiap kali skrin muncul dan aplikasi kembali aktif).
    func semakNotif() async {
        let s = await UNUserNotificationCenter.current().notificationSettings()
        notifBoleh = s.authorizationStatus != .denied
    }

    /// Suis utama. Izin diminta dahulu supaya jadual (oleh Bekas) berlaku selepas jawapan.
    /// Jika ditolak, suis tetap hidup dan nota "notifikasi disekat" dengan butang Tetapan muncul.
    func setAzan(_ hidup: Bool) {
        guard hidup else { stor.ubah { $0.azanAktif = false }; return }
        Task {
            _ = await bekas.penjadual.mintaIzin()
            stor.ubah { $0.azanAktif = true }
            await semakNotif()
        }
    }

    func setWaktu(_ w: Waktu, _ hidup: Bool) { stor.ubah { $0.azanWaktu[w] = hidup } }

    func setBahasa(_ kod: String) { stor.ubah { $0.bahasa = kod } }
    func setAksen(_ id: String) { stor.ubah { $0.aksen = id } }
    func setGelap(_ g: Bool?) { stor.ubah { $0.gelap = g } }
    func setSaizTeks(_ id: String) { stor.ubah { $0.saizTeks = SaizTeks.sah(id) } }

    // MARK: Zon

    /// Baca semula kebenaran lokasi (aplikasi dan widget), bersama `semakNotif`.
    func semakLokasi() {
        let m = CLLocationManager()
        let s = m.authorizationStatus
        lokasiApl = s == .authorizedWhenInUse || s == .authorizedAlways
        lokasiWidget = m.isAuthorizedForWidgetUpdates
    }

    func pilihZon(_ z: Zon) {
        kesanGagal = false
        kesanTiadaZon = false
        stor.ubah { pilihManual(&$0, z) }
    }

    /// "Kesan dari lokasi semasa": bendera manual dibuang hanya jika zon berjaya dikesan.
    /// `berjaya` dipanggil dengan zon baharu (seperti web: toast, kemudian ke Hari ini).
    func kesan(berjaya: @escaping (Zon) -> Void = { _ in }) {
        guard !mengesan else { return }
        kesanGagal = false
        kesanTiadaZon = false
        mengesan = true
        Task {
            defer { mengesan = false }
            guard await lokasi.mintaIzin() else { kesanGagal = true; return }
            let (z, dibaca) = await lokasi.hasilKesan(api: api)
            var t = stor.baca()
            if kesanSemula(&t, dikesan: z), let z {
                stor.ubah { kesanSemula(&$0, dikesan: z) }
                berjaya(z)
            } else if dibaca {
                kesanTiadaZon = true
            } else {
                kesanGagal = true
            }
        }
    }

    // MARK: Akaun

    /// Pengguna bertukar (log keluar, atau akaun lain log masuk): buang keadaan padam milik uid lain.
    func penggunaBerubah(_ uid: String?) {
        guard padam != .memadam else { return }
        padam = keadaanUntuk(padam, uidPadam: uidPadam, uidSemasa: uid)
    }

    func logMasuk(_ akaun: Akaun) {
        guard !sedangMasuk else { return }
        sedangMasuk = true
        logMasukGagal = false
        Task {
            defer { sedangMasuk = false }
            do {
                try await akaun.masukGoogle()
            } catch let e as GIDSignInError where e.code == .canceled {
                // Dibatalkan pengguna: tiada mesej.
            } catch {
                print("TetapanModel: masuk gagal: \(error)")
                logMasukGagal = true
            }
        }
    }

    func logKeluar(_ akaun: Akaun) {
        if padam != .memadam { padam = .sedia }
        akaun.keluar()
    }

    /**
     * Padam akaun. `sahkanSemula` hanya dipanggil selepas rekod dipadam, jadi jika ia gagal atau
     * dibatalkan, rekod sudah hilang tetapi akaun kekal (`akaunKekal`). Boleh dijalankan semula.
     */
    func padamAkaun(_ akaun: Akaun) {
        guard let user = akaun.pengguna, padam != .memadam else { return }
        // Cuba semula tanpa dialog hanya sah untuk pengguna yang rekodnya sudah dipadam.
        if padam == .akaunKekal && uidPadam != user.uid {
            padam = .sedia
            return
        }
        uidPadam = user.uid
        padam = .memadam
        Task {
            var rekodDipadam = false
            do {
                try await MariSolat.padamAkaun(db: Firestore.firestore(), user: user) {
                    rekodDipadam = true
                    return try await akaun.kelayakanGoogle()
                }
                akaun.keluar()
                padam = .siap
            } catch {
                print("TetapanModel: padam gagal: \(error)")
                padam = rekodDipadam ? .akaunKekal : .gagal
            }
        }
    }
}
