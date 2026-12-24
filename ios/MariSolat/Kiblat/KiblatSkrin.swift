import CoreLocation
import Observation
import SwiftUI
import Teras
import UIKit

/**
 * Port android/.../kiblat/KiblatSkrin.kt (dan app/arah-kiblat/page.tsx): bearing ke Kaabah
 * daripada lokasi kasar, kompas berputar mengikut `trueHeading`, dan keadaan menghadap (5 darjah).
 */

/// Arah telefon semasa daripada CLLocationManager, dilicinkan seperti Android (alfa 0.15).
/// Hanya berjalan semasa skrin kelihatan; tiada lokasi latar.
@MainActor @Observable
final class Kompas: NSObject, CLLocationManagerDelegate {
    /// Tiada pada simulator dan peranti tanpa magnetometer.
    let tersedia = CLLocationManager.headingAvailable()
    private(set) var heading: Double?
    private(set) var perluKalibrasi = false
    @ObservationIgnored private let pengurus = CLLocationManager()
    @ObservationIgnored private(set) var berjalan = false

    override init() {
        super.init()
        pengurus.delegate = self
        pengurus.headingFilter = 1
        pengurus.headingOrientation = .portrait
        pengurus.desiredAccuracy = kCLLocationAccuracyReduced
    }

    func mula() {
        guard tersedia, !berjalan else { return }
        berjalan = true
        pengurus.startUpdatingHeading()
        // `trueHeading` sah hanya bila kemas kini lokasi juga berjalan (latar depan sahaja).
        let s = pengurus.authorizationStatus
        if s == .authorizedWhenInUse || s == .authorizedAlways { pengurus.startUpdatingLocation() }
    }

    func henti() {
        guard berjalan else { return }
        berjalan = false
        pengurus.stopUpdatingHeading()
        pengurus.stopUpdatingLocation()
    }

    private func terima(_ h: CLHeading) {
        // Ketepatan negatif = bacaan tidak sah; melebihi 25 darjah = sensor perlu dikalibrasi.
        perluKalibrasi = h.headingAccuracy < 0 || h.headingAccuracy > 25
        guard h.headingAccuracy >= 0 else { return }
        let baru = h.trueHeading >= 0 ? h.trueHeading : h.magneticHeading
        heading = heading.map { lancarkanSudut($0, baru, alfa: 0.15) } ?? baru
    }

    nonisolated func locationManager(_ m: CLLocationManager, didUpdateHeading h: CLHeading) {
        Task { @MainActor in self.terima(h) }
    }

    nonisolated func locationManager(_ m: CLLocationManager, didUpdateLocations l: [CLLocation]) {}
    nonisolated func locationManager(_ m: CLLocationManager, didFailWithError e: Error) {}
    nonisolated func locationManagerShouldDisplayHeadingCalibration(_ m: CLLocationManager) -> Bool { false }
}

/// Lokasi untuk bearing: izin, mencari, gagal atau koordinat.
@MainActor @Observable
final class KiblatModel {
    enum Keadaan: Equatable { case tiadaIzin(ditolak: Bool), mencari, gagal, ada(lat: Double, lng: Double) }

    private(set) var keadaan: Keadaan = .mencari
    @ObservationIgnored private let lokasi = LokasiKasar()
    @ObservationIgnored private var tugas: Task<Void, Never>?
    @ObservationIgnored private var sudahMinta = false

    /// Setiap kali skrin muncul atau aplikasi aktif semula (izin mungkin diberi di Tetapan).
    func disambung() {
        if case .ada = keadaan, lokasi.adaIzin { return }
        if keadaan == .mencari && tugas != nil { return } // carian sedang berjalan
        if lokasi.ditolak { keadaan = .tiadaIzin(ditolak: true); return }
        if !lokasi.adaIzin {
            // Minta sekali secara automatik, seperti Android; selepas itu butang.
            if sudahMinta { keadaan = .tiadaIzin(ditolak: false); return }
            sudahMinta = true
            minta()
            return
        }
        cari()
    }

    func minta() {
        Task {
            if await lokasi.mintaIzin() { cari() } else { keadaan = .tiadaIzin(ditolak: lokasi.ditolak) }
        }
    }

    /// Satu carian pada satu masa: LokasiKasar hanya melayan satu permintaan, jadi carian kedua
    /// (cth. onAppear dan scenePhase aktif serentak semasa pelancaran) tidak boleh membatalkan yang pertama.
    func cari() {
        guard lokasi.adaIzin else { keadaan = .tiadaIzin(ditolak: lokasi.ditolak); return }
        if keadaan == .mencari && tugas != nil { return }
        keadaan = .mencari
        tugas = Task {
            let l = await lokasi.lokasi()
            tugas = nil
            if let l { keadaan = .ada(lat: l.coordinate.latitude, lng: l.coordinate.longitude) } else { keadaan = .gagal }
        }
    }
}

struct KiblatSkrin: View {
    @Environment(Tema.self) private var tema
    @Environment(\.scenePhase) private var fasaApl
    @State private var model = KiblatModel()
    @State private var kompas = Kompas()
    /// TabView menyimpan tab yang pernah dilawati, jadi pengendali di bawah boleh berjalan semasa
    /// tab ini tersembunyi; kompas hanya dimulakan bila tab Kiblat kelihatan.
    @State private var kelihatan = false

    var body: some View {
        SkrolTab(jarak: 20) {
            TajukHalaman(tajuk: T.teks("kiblat_tajuk"), lede: T.teks("kiblat_lede"))
            switch model.keadaan {
            case .tiadaIzin(let ditolak):
                KadRalat(isi: T.teks("kiblat_ditolak"), butang: T.teks(ditolak ? "kiblat_buka_tetapan" : "kiblat_benarkan")) {
                    if ditolak {
                        if let u = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(u) }
                    } else {
                        model.minta()
                    }
                }
            case .gagal:
                KadRalat(isi: T.teks("kiblat_gagal_isi"), butang: T.teks("kiblat_cuba_lagi")) { model.cari() }
            case .mencari:
                Kad {
                    HStack(spacing: 8) {
                        ProgressView().controlSize(.small).tint(tema.onSurfaceVariant)
                        Text(T.teks("kiblat_mencari")).foregroundStyle(tema.onSurfaceVariant)
                    }
                }
            case .ada(let lat, let lng):
                KandunganKiblat(bearing: bearingKiblat(lat: lat, lng: lng), kompas: kompas, lat: lat, lng: lng)
            }
        }
        .onAppear { kelihatan = true; model.disambung(); kompas.mula() }
        .onDisappear { kelihatan = false; kompas.henti() }
        .onChange(of: fasaApl) { _, f in
            guard kelihatan else { return }
            if f == .active { model.disambung(); kompas.mula() } else if f == .background { kompas.henti() }
        }
        .onChange(of: model.keadaan) { _, _ in
            // Izin baru diberi: mulakan semula supaya kemas kini lokasi (trueHeading) turut berjalan,
            // tetapi hanya jika kompas sedang berjalan (tab kelihatan).
            guard kelihatan, kompas.berjalan else { return }
            kompas.henti(); kompas.mula()
        }
    }
}

/// Kad ralat lokasi (web): tajuk paparan, huraian dan butang utama.
private struct KadRalat: View {
    @Environment(Tema.self) private var tema
    let isi: String?
    let butang: String
    let aksi: () -> Void

    var body: some View {
        Kad(padding: 24) {
            Text(T.teks("kiblat_tidak_dikesan")).paparan(24)
            if let isi {
                Text(isi).font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurfaceVariant).padding(.top, 8)
            }
            ButangPil(label: butang, aksi: aksi).padding(.top, 16)
        }
    }
}

private struct KandunganKiblat: View {
    @Environment(Tema.self) private var tema
    @Environment(\.colorScheme) private var skema
    let bearing: Double
    let kompas: Kompas
    let lat: Double
    let lng: Double
    @State private var masjid = CariMasjid()

    var body: some View {
        let heading = kompas.tersedia ? kompas.heading : nil
        let ada = heading != nil
        let beza = heading.map { selisih(bearing, $0) } ?? 180
        let hadap = ada && menghadap(beza)
        let darjah = Int(bearing.rounded())

        // Kad utama: bearing sebagai fakta halaman, kompas sebagai alat (seperti web).
        Kad(latar: hadap ? tema.primaryContainer : nil, jarak: 12) {
            HStack(spacing: 12) {
                CipIkon("safari", i: wKiblat, saiz: 44)
                Text(T.teks("kiblat_kiblat")).paparan(24)
                if hadap {
                    Text(T.teks("kiblat_menghadap"))
                        .font(Fon.jakarta(12, 600))
                        .foregroundStyle(tema.onPrimary)
                        .padding(.horizontal, 12).padding(.vertical, 4)
                        .background(tema.primary, in: Capsule())
                }
            }
            Text(T.teks("kiblat_darjah", darjah))
                .angkaPaparan(88)
                .foregroundStyle(hadap ? tema.primary : Palet.w[wKiblat])
                .lineLimit(1)
                .minimumScaleFactor(0.6)
            // Di atas primaryContainer (menghadap), teks memakai onPrimaryContainer, bukan kelabu.
            Text(T.teks("kiblat_dari_utara", namaArah(bearing, bahasa: T.bahasa)))
                .foregroundStyle(hadap ? tema.onPrimaryContainer : tema.onSurfaceVariant)
            Dail(kiblat: bearing, heading: heading, hadap: hadap)
                .frame(width: 240, height: 240)
                .frame(maxWidth: .infinity)
                .padding(.top, 12)
                .accessibilityHidden(true)
            if !kompas.tersedia {
                teksTengah(T.teks("kiblat_tiada_kompas"), hadap: hadap)
            } else if !hadap && kompas.perluKalibrasi {
                teksTengah(T.teks("kiblat_kalibrasi"), hadap: hadap)
            }
        }

        // Tiga jubin statistik berwarna.
        HStack(spacing: 10) {
            let arahAnda = heading.map { "\(Int($0.rounded()) % 360)°" } ?? "-"
            let bezaSudut = ada ? "\(Int(abs(beza).rounded()))°" : "-"
            let status = !kompas.tersedia ? "kiblat_tiada_sensor" : (ada ? "kiblat_aktif" : "kiblat_belum_aktif")
            Jubin(nilai: arahAnda, label: T.teks("kiblat_arah_anda"), i: wKiblat, angka: true, hadap: hadap)
            Jubin(nilai: bezaSudut, label: T.teks("kiblat_beza_sudut"), i: wKiblat, angka: true, hadap: hadap)
            Jubin(nilai: T.teks(status), label: T.teks("kiblat_kompas"), i: wKiblat, angka: false, hadap: false)
        }
        .fixedSize(horizontal: false, vertical: true) // tiga jubin sama tinggi

        // Cari masjid di sini, bukan di Hari ini: halaman ini menjawab "di mana", lokasi sudah ada,
        // jadi peta dibuka terus tanpa meminta kebenaran lagi.
        Kad(padding: 8) {
            BarisLagi(ikon: "mappin.and.ellipse", i: 1, tajuk: T.teks("lagi_cari_masjid"), web: true,
                      petunjuk: T.teks("lagi_buka_peta")) {
                masjid.buka(CLLocationCoordinate2D(latitude: lat, longitude: lng))
            }
        }

        Kad {
            CipIkon("globe", i: wKiblat)
            Text(T.teks("kiblat_cara_dikira")).paparan(24).padding(.top, 16)
            Text(T.teks("kiblat_penerangan")).font(Fon.badan).lineSpacing(6)
                .foregroundStyle(tema.onSurfaceVariant).padding(.top, 8)
        }

        Kad {
            Text(T.teks("kiblat_nombor_tajuk")).paparan(18)
            Text(T.teks("kiblat_nombor_teks", darjah)).font(Fon.badan).lineSpacing(6)
                .foregroundStyle(tema.onSurfaceVariant).padding(.top, 8)
            let cip: [(String, Int)] = [("powerplug", wKiblat), ("infinity", wKiblat), ("iphone", wKiblat)]
            VStack(spacing: 0) {
                ForEach(0..<3, id: \.self) { i in
                    if i > 0 { Rectangle().fill(tema.warnaPembahagi).frame(height: 1) }
                    HStack(alignment: .top, spacing: 16) {
                        CipIkon(cip[i].0, i: cip[i].1)
                        Text(T.teks("kiblat_petua.\(i)")).font(Fon.badan).lineSpacing(6)
                            .foregroundStyle(tema.onSurfaceVariant)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .padding(.top, 16).padding(.bottom, i == 2 ? 0 : 16)
                }
            }
            .padding(.top, 12)
        }

        HStack(alignment: .top, spacing: 16) {
            CipIkon("building.columns", warna: WarnaAmaran.teks, lembut: tema.surfaceContainer)
            VStack(alignment: .leading, spacing: 4) {
                Text(T.teks("kiblat_ragu")).paparan(18)
                Text(T.teks("kiblat_ragu_teks")).font(Fon.badan).lineSpacing(6)
                    .foregroundStyle(tema.onSurface)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(20)
        .background(WarnaAmaran.lembut, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private func teksTengah(_ s: String, hadap: Bool) -> some View {
        Text(s).font(Fon.kecil).foregroundStyle(hadap ? tema.onPrimaryContainer : tema.onSurfaceVariant)
            .multilineTextAlignment(.center).frame(maxWidth: .infinity)
    }
}

/// Warna bahagian Arah Kiblat (WARNA_SEKSYEN): hijau.
private let wKiblat = indeksSeksyen("/arah-kiblat")

private struct Jubin: View {
    @Environment(Tema.self) private var tema
    let nilai: String
    let label: String
    let i: Int
    let angka: Bool
    let hadap: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Group {
                if angka { Text(nilai).angkaPaparan(24) } else { Text(nilai).font(Fon.jakarta(16, 600)) }
            }
            .foregroundStyle(hadap && angka ? tema.primary : Palet.w[i])
            .lineLimit(2).minimumScaleFactor(0.8)
            Text(label).font(Fon.jakarta(12)).foregroundStyle(tema.onSurface)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(16)
        .background(Palet.lembut[i], in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }
}

/**
 * Dail kompas (QiblaCard web, kotak 300): cincin dan penanda kiblat berputar mengikut arah
 * telefon; jarum tetap menunjuk ke atas, iaitu arah hadapan telefon.
 */
private struct Dail: View {
    @Environment(Tema.self) private var tema
    let kiblat: Double
    let heading: Double?
    let hadap: Bool

    var body: some View {
        let mata = (0..<4).map { T.teks("kiblat_mata_angin.\($0)") }
        Canvas { ctx, size in
            let s = min(size.width, size.height) / 300
            let c = CGPoint(x: size.width / 2, y: size.height / 2)
            let r = 118 * s
            func titik(_ sudut: Double, _ j: CGFloat) -> CGPoint {
                let a = (sudut - 90) * .pi / 180
                return CGPoint(x: c.x + cos(a) * j, y: c.y + sin(a) * j)
            }
            func bulatan(_ jejari: CGFloat) -> Path {
                Path(ellipseIn: CGRect(x: c.x - jejari, y: c.y - jejari, width: 2 * jejari, height: 2 * jejari))
            }
            if hadap { ctx.stroke(bulatan(r + 8 * s), with: .color(tema.primary.opacity(0.3)), lineWidth: 14 * s) }

            var putar = ctx
            putar.translateBy(x: c.x, y: c.y)
            putar.rotate(by: .degrees(-(heading ?? 0)))
            putar.translateBy(x: -c.x, y: -c.y)
            putar.fill(bulatan(r), with: .color(hadap ? tema.primaryContainer.opacity(0.6) : tema.surfaceContainer))
            putar.stroke(bulatan(r), with: .color(hadap ? tema.primary : tema.outlineVariant), lineWidth: (hadap ? 2.5 : 1.75) * s)
            for i in 0..<12 {
                let major = i % 3 == 0
                var p = Path()
                p.move(to: titik(Double(i) * 30, r - (major ? 14 : 7) * s))
                p.addLine(to: titik(Double(i) * 30, r))
                putar.stroke(p, with: .color(tema.onSurface.opacity(major ? 0.55 : 0.3)),
                             style: StrokeStyle(lineWidth: (major ? 1.5 : 1) * s, lineCap: .round))
            }
            for (i, m) in mata.enumerated() {
                putar.draw(Text(m).font(Fon.jakarta(11 * s, 600)).foregroundColor(tema.onSurfaceVariant),
                           at: titik(Double(i) * 90, r - 30 * s))
            }
            var tanda = Path()
            tanda.move(to: titik(kiblat, r - 8 * s))
            tanda.addLine(to: titik(kiblat - 5, r - 26 * s))
            tanda.addLine(to: titik(kiblat + 5, r - 26 * s))
            tanda.closeSubpath()
            putar.fill(tanda, with: .color(hadap ? tema.primary : Palet.w[4]))

            let latar = tema.onSurface
            var garis = Path()
            garis.move(to: CGPoint(x: c.x, y: c.y - 10 * s))
            garis.addLine(to: CGPoint(x: c.x, y: c.y - (118 - 28) * s))
            ctx.stroke(garis, with: .color(latar.opacity(0.8)), style: StrokeStyle(lineWidth: 2 * s, lineCap: .round))
            var jarum = Path()
            jarum.move(to: CGPoint(x: c.x, y: c.y - (118 - 12) * s))
            jarum.addLine(to: CGPoint(x: c.x - 6 * s, y: c.y - (118 - 30) * s))
            jarum.addLine(to: CGPoint(x: c.x + 6 * s, y: c.y - (118 - 30) * s))
            jarum.closeSubpath()
            ctx.fill(jarum, with: .color(latar.opacity(0.8)))
            var ekor = Path()
            ekor.move(to: CGPoint(x: c.x, y: c.y + 10 * s))
            ekor.addLine(to: CGPoint(x: c.x, y: c.y + (118 - 52) * s))
            ctx.stroke(ekor, with: .color(latar.opacity(0.35)), style: StrokeStyle(lineWidth: 1.5 * s, lineCap: .round))
            ctx.fill(bulatan(5 * s), with: .color(tema.surfaceContainer))
            ctx.stroke(bulatan(5 * s), with: .color(tema.outlineVariant), lineWidth: 1.5 * s)
        }
        .animation(.linear(duration: 0.1), value: heading)
    }
}
