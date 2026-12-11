import FirebaseAuth
import FirebaseFirestore
import Foundation
import Observation
import Teras

/**
 * Satu-satunya tempat Qada Solat bercakap dengan Firestore. Port I/O `app/qada-solat/page.tsx`
 * (kesan muat `onAuthStateChanged`, `saveQada`, `updateChallengeOnLog`, `confirmLog`, `undoToday`,
 * `loadLeaderboard`), dengan dokumen dan medan yang sama supaya web dan aplikasi kekal serasi.
 * Logik tulen ada dalam Teras (`Qada.swift`).
 *
 * Keadaan dipegang untuk satu uid sahaja: bila uid bertukar, semua dikosongkan, dan hasil
 * permintaan yang masih berjalan untuk uid lama dibuang.
 */
@MainActor @Observable
final class StorQada {
    private(set) var rekod: RekodQada = .baharu
    /// Dokumen peserta bulan ini; nil jika belum menyertai (atau belum dimuat).
    private(set) var cabaranSaya: PesertaCabaran?
    private(set) var bersama: (peserta: Int, qada: Int, hari: Int)?
    private(set) var bulanBersama: String = ""
    private(set) var samaran: String = ""
    private(set) var memuat = false
    private(set) var memuatBersama = false
    private(set) var menyimpan = false
    /// Kunci Localizable untuk toast ralat (`qada_gagal_*`).
    var ralat: String?
    /// Teks berjaya yang sudah diformat ("n qada dikurangkan").
    var berjaya: String?

    /// Keadaan peserta sebelum log pertama hari ini, untuk Batal (`preChallenge` web).
    /// Dipegang dalam ingatan sahaja untuk sesi aplikasi, seperti web.
    private enum SebelumCabaran: Equatable {
        /// Tidak diketahui: Batal tidak menyentuh dokumen peserta.
        case tidakDiketahui
        /// Diketahui; nil = dokumen tiada (Batal memadamnya).
        case diketahui(PesertaCabaran?)
    }

    @ObservationIgnored private var uid: String?
    /// Suntingan baki tiba semasa tulisan lain berjalan; disimpan bila tulisan itu selesai.
    @ObservationIgnored private var bakiTertunda = false
    @ObservationIgnored private var sebelumCabaran: SebelumCabaran = .tidakDiketahui
    /// `qada/counts` uid ini sudah berjaya dibaca. Tiada tulisan sebelum itu, supaya muat yang gagal
    /// tidak pernah menulis nilai lalai (semua 0) di atas baki sebenar.
    /// Diperhati (baca sahaja di luar) supaya UI tidak memaparkan kawalan bila stor tidak boleh menulis.
    private(set) var rekodDimuat = false
    /// Bulan yang dokumen pesertanya berjaya dibaca ke `cabaranSaya` (jadi nil bermaksud "tiada");
    /// nil jika belum diketahui.
    @ObservationIgnored private var bulanCabaran: String?
    /// Naik pada setiap muat dan pada `kosongkan()` sahaja: hasil muat yang lebih lama dibuang.
    /// Tulisan tidak menaikkannya (tulisan tidak boleh bermula semasa muat).
    @ObservationIgnored private var generasi = 0
    @ObservationIgnored private weak var profil: ProfilAkaun?
    @ObservationIgnored private let db = Firestore.firestore()

    init(profil: ProfilAkaun? = nil) {
        self.profil = profil
    }

    // MARK: - Muat

    /// Muat semula untuk [uid] (setiap kali tab Qada muncul, bila apl kembali aktif dan bila uid bertukar).
    func muat(uid u: String) async {
        if uid != u {
            kosongkan()
            uid = u
        }
        // Simpanan sedang berjalan: keadaan tempatan lebih baharu daripada yang akan dibaca.
        // (Sebaliknya, tulisan diabaikan semasa `memuat`, jadi kedua-duanya tidak pernah bertindih.)
        guard !menyimpan else { return }
        generasi += 1
        let gen = generasi
        memuat = true
        defer { if generasi == gen, uid == u { memuat = false } }

        do {
            let alias = try await pastikanSamaran(uid: u)
            guard masih(u, gen) else { return }
            samaran = alias
            profil?.samaranDiketahui(alias, uid: u)

            let snap = try await rujukRekod(u).getDocument()
            guard masih(u, gen) else { return }
            let hariIni = tarikhTempatan(Date())
            if snap.exists, let data = snap.data() {
                let h = muatRekod(RekodQada(peta: data), hariIni: hariIni)
                rekod = h.rekod
                if h.tulisSemula {
                    try await rujukRekod(u).setData(h.rekod.peta())
                    guard masih(u, gen) else { return }
                }
            } else {
                // Tiada dokumen: nilai lalai, tiada tulisan (seperti web).
                rekod = .baharu
            }
            rekodDimuat = true
            // Log hari ini sudah tiada (hari baharu, atau dibatalkan di web): keadaan pra-log lapuk.
            if rekod.logTerakhir != hariIni { sebelumCabaran = .tidakDiketahui }

            let bulan = kunciBulanTempatan(Date())
            let p = try await rujukPeserta(u, bulan: bulan).getDocument()
            guard masih(u, gen) else { return }
            cabaranSaya = p.exists ? p.data().map(PesertaCabaran.init(peta:)) : nil
            bulanCabaran = bulan
        } catch {
            guard masih(u, gen) else { return }
            print("StorQada: muat gagal: \(error)")
            // Muat semula gagal: rekod dalam ingatan mungkin lapuk, jadi tiada tulisan sehingga muat berjaya.
            rekodDimuat = false
            ralat = "qada_gagal_muat"
        }
    }

    /// Log keluar atau pengguna lain: buang semua keadaan milik uid lama.
    func kosongkan() {
        uid = nil
        generasi += 1
        rekod = .baharu
        cabaranSaya = nil
        bulanCabaran = nil
        rekodDimuat = false
        sebelumCabaran = .tidakDiketahui
        bersama = nil
        bulanBersama = ""
        samaran = ""
        memuat = false
        memuatBersama = false
        menyimpan = false
        bakiTertunda = false
        ralat = nil
        berjaya = nil
    }

    /// Samaran `users/{uid}.alias`; jika tiada, cipta seperti web (20 percubaan untuk calon bebas,
    /// tulis `users/{uid}` dengan gabung dan `aliases/{alias}`). Ralat baca dilempar (web: muat gagal),
    /// supaya kegagalan rangkaian tidak pernah menulis samaran baharu di atas yang sedia ada.
    private func pastikanSamaran(uid u: String) async throws -> String {
        let pengguna = db.document("users/\(u)")
        if let a = try await pengguna.getDocument().data()?["alias"] as? String, !a.isEmpty { return a }
        let calon = try await calonBebas(cuba: 20) { c in
            try await !self.db.document("aliases/\(c)").getDocument().exists
        }
        guard uid == u else { return calon }
        try await pengguna.setData(["alias": calon], merge: true)
        try await db.document("aliases/\(calon)").setData(["uid": u])
        return calon
    }

    // MARK: - Tulis

    /// Satu ketikan +1 / -1 (`qadaSatu` → `confirmLog` web).
    func qadaSatu(_ s: SolatQada, delta: Int) async {
        guard let u = uid, rekodDimuat, !memuat, !menyimpan else { return }
        let hariIni = tarikhTempatan(Date())
        guard let input = inputSatu(rekod, solat: s, delta: delta, hariIni: hariIni) else { return }
        await menulis(uid: u) {
            let hasil = logQada(rekod, input: input, hariIni: hariIni, kini: kiniISO())
            if hasil.logPertamaHariIni {
                // Hanya jika dokumen bulan ini sudah dibaca; jika tidak, Batal tidak menyentuhnya.
                sebelumCabaran = bulanCabaran == kunciBulanTempatan(Date())
                    ? .diketahui(cabaranSaya) : .tidakDiketahui
            }
            rekod = hasil.rekod
            let disimpan = await simpan(hasil.rekod, uid: u)
            guard uid == u else { return }
            // Web tetap mengemas kini cabaran walaupun simpanan baki gagal.
            if hasil.patutKemaskiniCabaran {
                await kemaskiniCabaranSelepasLog(uid: u, delta: hasil.deltaCabaran, rekod: hasil.rekod,
                                                 hariIni: hariIni)
                guard uid == u else { return }
                if hasil.dikurang > 0, disimpan { berjaya = T.teks("qada_dikurang", hasil.dikurang) }
            }
        }
    }

    /// `updateChallengeOnLog` web: baca dokumen peserta, tulis penuh. Ralat hanya dilog (seperti web).
    private func kemaskiniCabaranSelepasLog(uid u: String, delta: Int, rekod r: RekodQada,
                                           hariIni: String) async {
        let alias = profil?.samaran ?? samaran
        guard !alias.isEmpty else { return }
        let bulan = kunciBulanTempatan(Date())
        let rujuk = rujukPeserta(u, bulan: bulan)
        do {
            let snap = try await rujuk.getDocument()
            guard uid == u else { return }
            let ada = snap.exists ? snap.data().map(PesertaCabaran.init(peta:)) : nil
            let baru = kemaskiniCabaran(ada, uid: u, alias: alias, delta: delta, kiraBaru: r.kira,
                                        jumlahAwal: r.jumlahAwal, hariIni: hariIni, bulan: bulan)
            try await rujuk.setData(baru.peta())
            guard uid == u else { return }
            cabaranSaya = baru
            bulanCabaran = bulan
        } catch {
            print("StorQada: kemas kini cabaran gagal: \(error)")
        }
    }

    /// Batal log hari ini (`undoToday` web). Tiada apa-apa jika log terakhir bukan hari ini (tarikh
    /// diambil ketika ketikan): selepas tengah malam, dokumen peserta bulan ini mungkin bukan bulan log.
    func batal() async {
        guard let u = uid, rekodDimuat, !memuat, !menyimpan,
              bolehBatal(rekod, hariIni: tarikhTempatan(Date())) else { return }
        await menulis(uid: u) {
            let baru = batalLog(rekod)
            rekod = baru
            _ = await simpan(baru, uid: u)
            guard uid == u else { return }
            guard case .diketahui(let lama) = sebelumCabaran else { return }
            let bulan = kunciBulanTempatan(Date())
            let rujuk = rujukPeserta(u, bulan: bulan)
            do {
                if let lama { try await rujuk.setData(lama.peta()) } else { try await rujuk.delete() }
            } catch {
                print("StorQada: pulih cabaran gagal: \(error)")
                if uid == u { ralat = "qada_gagal_simpan" }
                return
            }
            guard uid == u else { return }
            cabaranSaya = lama
            bulanCabaran = bulan
            sebelumCabaran = .tidakDiketahui
        }
    }

    /// Suntingan terus baki satu waktu (nombor ditaip, atau −/+ pada baris yang sedang ditaip).
    func ubahKira(_ s: SolatQada, nilai: Int) async {
        await suntingBaki { kiraDiubah($0, solat: s, nilai: nilai, kini: kiniISO()) }
    }

    /// −/+ baki satu waktu, dikira daripada baki terkini dalam stor (termasuk nombor ditaip yang
    /// baru disimpan pada ketikan yang sama), bukan daripada nilai yang dilukis.
    func tambahKira(_ s: SolatQada, delta: Int) async {
        await suntingBaki { kiraDiubah($0, solat: s, nilai: $0.kira[s] + delta, kini: kiniISO()) }
    }

    /// Suntingan baki tidak diabaikan semasa simpanan lain berjalan: satu ketikan di luar medan boleh
    /// menyimpan nombor ditaip dan menekan butang serentak. Ia digunakan pada rekod tempatan serta-merta
    /// dan disimpan oleh `menulis` sebaik tulisan semasa selesai.
    private func suntingBaki(_ ubah: (RekodQada) -> RekodQada) async {
        guard let u = uid, rekodDimuat, !memuat else { return }
        rekod = ubah(rekod)
        if menyimpan {
            bakiTertunda = true
            return
        }
        await menulis(uid: u) { _ = await simpan(rekod, uid: u) }
    }

    /// Kadar harian −/+ (minimum 1).
    func ubahKadar(_ delta: Int) async {
        guard let u = uid, rekodDimuat, !memuat, !menyimpan else { return }
        let baru = kadarDiubah(rekod, delta: delta)
        await menulis(uid: u) {
            rekod = baru
            _ = await simpan(baru, uid: u)
        }
    }

    /// Satu tulisan di bawah `menyimpan`. Suntingan baki yang tiba semasa itu disimpan sebelum
    /// `menyimpan` dilepaskan, supaya muat semula tidak boleh menyelit dan menimpanya.
    private func menulis(uid u: String, _ kerja: () async -> Void) async {
        menyimpan = true
        defer { if uid == u { menyimpan = false } }
        await kerja()
        while uid == u, bakiTertunda {
            bakiTertunda = false
            _ = await simpan(rekod, uid: u)
        }
    }

    /// `saveQada` web: tulis penuh tanpa gabung. Gagal → toast; keadaan tempatan dikekalkan (seperti web).
    private func simpan(_ r: RekodQada, uid u: String) async -> Bool {
        do {
            try await rujukRekod(u).setData(r.peta())
            if uid == u { profil?.muatBaki() }
            return true
        } catch {
            print("StorQada: simpan gagal: \(error)")
            if uid == u { ralat = "qada_gagal_simpan" }
            return false
        }
    }

    // MARK: - Bersama

    /// Jumlah bersama bagi [bulan] (`loadLeaderboard` web): peserta dengan hari aktif sahaja.
    func muatBersama(bulan: String) async {
        guard let u = uid else { return }
        bulanBersama = bulan
        // Jumlah bulan lain tidak dipaparkan di bawah bulan ini (juga jika muat ini gagal).
        bersama = nil
        memuatBersama = true
        do {
            let snap = try await db.collection("challenge/\(bulan)/participants").getDocuments()
            guard uid == u, bulanBersama == bulan else { return }
            bersama = jumlahBersama(snap.documents.map { PesertaCabaran(peta: $0.data()) })
        } catch {
            guard uid == u, bulanBersama == bulan else { return }
            print("StorQada: muat jumlah bersama gagal: \(error)")
            ralat = "qada_gagal_muat_bersama"
        }
        memuatBersama = false
    }

    // MARK: - Bantuan

    private func masih(_ u: String, _ gen: Int) -> Bool {
        uid == u && generasi == gen && Auth.auth().currentUser?.uid == u
    }

    private func rujukRekod(_ u: String) -> DocumentReference {
        db.document("users/\(u)/qada/counts")
    }

    private func rujukPeserta(_ u: String, bulan: String) -> DocumentReference {
        db.document("challenge/\(bulan)/participants/\(u)")
    }

    /// Seperti `new Date().toISOString()` web.
    private func kiniISO() -> String {
        let f = ISO8601DateFormatter()
        f.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return f.string(from: Date())
    }
}

// Nama kaedah StorQada membayangi fungsi Teras yang sama nama (dan `Teras` ialah juga enum,
// jadi `Teras.qadaSatu` tidak boleh digunakan); pembalut peringkat fail memanggilnya terus.
private func inputSatu(_ r: RekodQada, solat: SolatQada, delta: Int, hariIni: String) -> KiraQada? {
    qadaSatu(r, solat: solat, delta: delta, hariIni: hariIni)
}

private func kiraDiubah(_ r: RekodQada, solat: SolatQada, nilai: Int, kini: String) -> RekodQada {
    ubahKira(r, solat: solat, nilai: nilai, kini: kini)
}

private func kadarDiubah(_ r: RekodQada, delta: Int) -> RekodQada {
    ubahKadar(r, delta: delta)
}
