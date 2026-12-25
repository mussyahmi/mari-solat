import CoreLocation
import FirebaseFirestore
import Foundation
import Observation
import Teras

/// Ringkasan ibadah hari ini, baca sahaja (StatusIbadah Android).
struct StatusIbadah: Equatable {
    var solat: Set<String>
    var zikirAda: Bool
    /// Waktu yang senarai zikirnya lengkap (`slotLengkap`, seperti StatusHariIni web).
    var zikirSiap: Set<String>
    var quranAda: Bool
    var quranHalaman: Int
    var quranSasaran: Int
    var quranUnit: String?
    var quranPenanda: Penanda?
}

enum RalatLokasi { case ditolak, gagal, tiadaZon }

/**
 * Port HariIniViewModel Android: segar semula dan kesan zon setiap kali skrin disambung,
 * butang "Kesan lokasi saya" dan "Pilih zon", notis privasi, dan status ibadah (baca sahaja).
 * Setiap perubahan zon diikuti `StorWaktu.segarkan` dan `jadualSemula` melalui Bekas.
 */
@MainActor @Observable
final class HariIniModel {
    /// Bertambah setiap kali data waktu di cakera mungkin berubah.
    private(set) var versi = 0
    private(set) var mengesan = false
    private(set) var ralatLokasi: RalatLokasi?
    private(set) var status: StatusIbadah?
    /// Solat yang ditanda semalam (cincin dan tanda pada tab Semalam); nil sehingga log tiba.
    private(set) var solatSemalam: Set<String>?

    @ObservationIgnored private let bekas = Bekas.kongsi
    @ObservationIgnored let api = ApiSolat()
    @ObservationIgnored private let lokasi = LokasiKasar()
    /// Satu kerja zon pada satu masa (Mutex Android).
    @ObservationIgnored private var rantai: Task<Void, Never>?
    @ObservationIgnored private var logStatus: [Int: [String: LogHari]] = [:]
    /// Lokasi sudah diminta sendiri sekali (buka pertama tanpa zon).
    @ObservationIgnored private var sudahMinta = false
    /// Kesan senyap seterusnya dilangkau: kembali dari amaran izin, `kesanLokasi` sudah mengesan.
    @ObservationIgnored private var langkauKesanSenyap = false

    /// Nilai `users/{uid}.privasiDilihat` untuk `uidPrivasi`; hanya sah bila `privasiDimuat`.
    private(set) var privasiAkaun: String?
    private(set) var privasiDimuat = false
    @ObservationIgnored private var uidPrivasi: String?
    @ObservationIgnored private var diciptaPrivasi: Date?

    /// Notis dasar privasi: hanya untuk akaun, dan hanya selepas nilai akaun dimuat (tiada kelipan).
    func tunjukPrivasi(_ t: Tetapan) -> Bool {
        privasiDimuat && keputusanPrivasi(
            masuk: uidPrivasi != nil, akaun: privasiAkaun,
            peranti: t.privasiDilihat, dicipta: diciptaPrivasi) == .tunjuk
    }

    /// Muat nilai akaun bila pengguna bertukar; tandakan senyap bagi migrasi dan akaun baharu.
    func muatPrivasi(uid: String?, dicipta: Date?) async {
        uidPrivasi = uid
        diciptaPrivasi = dicipta
        privasiDimuat = false
        privasiAkaun = nil
        guard let uid else { return }
        guard let d = try? await Firestore.firestore().document("users/\(uid)").getDocument(),
              uidPrivasi == uid else { return }
        privasiAkaun = d.data()?["privasiDilihat"] as? String
        privasiDimuat = true
        if keputusanPrivasi(masuk: true, akaun: privasiAkaun, peranti: bekas.tetapan.baca().privasiDilihat,
                            dicipta: dicipta) == .tandaDiam {
            tulisPrivasi(uid)
        }
    }

    /// Tutup atau baca notis: tanda pada akaun (semua peranti) dan pada peranti ini.
    func tandaPrivasiDilihat() {
        bekas.tetapan.ubah { $0.privasiDilihat = PRIVASI_BERKUAT }
        if let uid = uidPrivasi { tulisPrivasi(uid) }
    }

    private func tulisPrivasi(_ uid: String) {
        privasiAkaun = PRIVASI_BERKUAT
        Firestore.firestore().document("users/\(uid)")
            .setData(["privasiDilihat": PRIVASI_BERKUAT], merge: true)
    }

    private func bersiri(_ kerja: @escaping @MainActor () async -> Void) {
        let sebelum = rantai
        rantai = Task { await sebelum?.value; await kerja() }
    }

    private func bil(_ zon: String) async -> Int {
        await bekas.waktu.julat(zon: zon, dari: tarikhMyt(), bilangan: 62).count
    }

    /**
     * Setiap kali skrin disambung semula: segarkan waktu, kesan zon jika dibenarkan (dan zon
     * bukan pilihan sendiri), kemudian jadualkan semula azan jika zon atau data berubah.
     */
    func disambung() {
        // Buka pertama tanpa zon: minta lokasi sekali dan kesan zon, seperti web (mintaLokasi),
        // tanpa menunggu ketikan "Kesan lokasi saya". Selepas itu izin sudah ditentukan.
        if !sudahMinta, bekas.tetapan.baca().zon == nil, lokasi.status == .notDetermined {
            sudahMinta = true
            langkauKesanSenyap = true
            kesanLokasi()
        }
        bersiri { [self] in
            let t = bekas.tetapan.baca()
            var jadual = false
            if let z = t.zon {
                let sebelum = await bil(z)
                _ = try? await bekas.waktu.segarkan(zon: z, kini: Date())
                if await bil(z) != sebelum { jadual = true }
            }
            versi += 1
            if !t.zonManual && lokasi.adaIzin && langkauKesanSenyap {
                langkauKesanSenyap = false
            } else if !t.zonManual && lokasi.adaIzin {
                mengesan = true
                let dikesan = await lokasi.zonDikesan(api: api)
                if await terapDikesan(dikesan) { jadual = true }
                mengesan = false
            }
            if jadual { await bekas.penjadual.jadualSemula() }
            versi += 1
        }
    }

    /// Butang "Kesan lokasi saya": minta izin jika belum ditentukan, kemudian kesan.
    func kesanLokasi() {
        Task { [self] in
            if lokasi.ditolak { langkauKesanSenyap = false; ralatLokasi = .ditolak; return }
            guard await lokasi.mintaIzin() else { langkauKesanSenyap = false; ralatLokasi = .ditolak; return }
            kesan()
        }
    }

    private func kesan() {
        bersiri { [self] in
            ralatLokasi = nil
            mengesan = true
            defer { mengesan = false }
            let (z, dibaca) = await lokasi.hasilKesan(api: api)
            var t = bekas.tetapan.baca()
            if kesanSemula(&t, dikesan: z), let z {
                // Gagal tidak mengubah apa-apa: zon dan bendera manual kekal.
                bekas.tetapan.ubah { kesanSemula(&$0, dikesan: z) }
                _ = try? await bekas.waktu.segarkan(zon: z.jakimCode, kini: Date())
                await bekas.penjadual.jadualSemula()
            } else {
                ralatLokasi = dibaca ? .tiadaZon : .gagal
            }
            versi += 1
        }
    }

    /// True jika zon bertukar.
    private func terapDikesan(_ z: Zon?) async -> Bool {
        let t = bekas.tetapan.baca()
        let baru = putuskanZon(t, dikesan: z)
        guard baru != t, let zon = baru.zon else { return false }
        bekas.tetapan.ubah { $0 = putuskanZon($0, dikesan: z) }
        _ = try? await bekas.waktu.segarkan(zon: zon, kini: Date())
        return true
    }

    func pilihZon(_ z: Zon) {
        bersiri { [self] in
            ralatLokasi = nil
            bekas.tetapan.ubah { pilihManual(&$0, z) }
            _ = try? await bekas.waktu.segarkan(zon: z.jakimCode, kini: Date())
            await bekas.penjadual.jadualSemula()
            versi += 1
        }
    }

    /// Waktu untuk `tarikh`: dari cakera serta-merta, rangkaian hanya untuk yang tiada.
    func muatan(zon: String, tarikh: String) -> AsyncStream<Muatan> {
        aliranMuatan(stor: bekas.waktu, zon: zon, tarikh: tarikh)
    }

    /// Dengar status ibadah hari ini untuk `uid` sehingga tugas dibatalkan; nil jika tidak dapat dibaca.
    func pantauStatus(uid: String?, tarikh: String) async {
        status = nil
        solatSemalam = nil
        guard let uid, let tahun = Int(tarikh.prefix(4)) else { return }
        // Pada 1 Januari, semalam berada dalam dokumen tahun lepas.
        let semalam = tambahHari(tarikh, -1)
        let tahunSemalam = Int(semalam.prefix(4)) ?? tahun
        let repo = RepoAmalan()
        var dalaman: Task<Void, Never>?
        defer { dalaman?.cancel() }
        do {
            for try await senarai in repo.amalan(uid: uid) {
                dalaman?.cancel()
                let solat = senarai.first { $0.jenis == "solat" }
                let zikir = senarai.first { $0.jenis == "zikir" }
                let quran = senarai.first { adalahQuran($0) }
                logStatus = [:]
                dalaman = Task { [self] in
                    await withTaskGroup(of: Void.self) { g in
                        // 3: log Solat tahun semalam, hanya jika lain daripada tahun ini.
                        let senaraiDengar: [(Int, Amalan?, Int)] = [(0, solat, tahun), (1, zikir, tahun), (2, quran, tahun)]
                            + (tahunSemalam != tahun ? [(3, solat, tahunSemalam)] : [])
                        for (i, a, th) in senaraiDengar {
                            guard let id = a?.id else { logStatus[i] = [:]; continue }
                            g.addTask { @MainActor [self] in
                                do {
                                    for try await l in repo.log(uid: uid, id: id, tahun: th) {
                                        logStatus[i] = l
                                        kiraStatus(solat: solat, zikir: zikir, quran: quran, tarikh: tarikh)
                                    }
                                } catch {
                                    status = nil
                                }
                            }
                        }
                        kiraStatus(solat: solat, zikir: zikir, quran: quran, tarikh: tarikh)
                    }
                }
            }
        } catch {
            status = nil
        }
    }

    /// Seperti `combine` Android: hanya selepas ketiga-tiga log tiba sekurang-kurangnya sekali.
    private func kiraStatus(solat: Amalan?, zikir: Amalan?, quran: Amalan?, tarikh: String) {
        guard let ls = logStatus[0], let lz = logStatus[1], let lq = logStatus[2] else { return }
        let semalam = tambahHari(tarikh, -1)
        let logSemalam = semalam.prefix(4) == tarikh.prefix(4) ? ls : logStatus[3]
        if let logSemalam { solatSemalam = Set((logSemalam[semalam]?.solat ?? []).filter { SLOT.contains($0) }) }
        let n = zikir?.item?.count ?? 0
        var logZikir = lz[tarikh]
        logZikir?.n = n
        status = StatusIbadah(
            solat: Set((ls[tarikh]?.solat ?? []).filter { SLOT.contains($0) }),
            zikirAda: zikir != nil,
            zikirSiap: zikir == nil ? [] : Set(SLOT.filter { slotLengkap(logZikir, $0, n) }),
            quranAda: quran != nil,
            quranHalaman: lq[tarikh]?.jumlah ?? 0,
            quranSasaran: quran?.sasaran ?? 1,
            quranUnit: quran?.unit,
            quranPenanda: quran?.penanda)
    }
}
