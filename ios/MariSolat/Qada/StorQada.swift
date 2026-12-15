import FirebaseAuth
import FirebaseFirestore
import Foundation
import Observation
import Teras

/**
 * Satu-satunya tempat Qada Solat bercakap dengan Firestore. Port I/O `app/qada-solat/page.tsx`
 * (kesan muat `onAuthStateChanged`, `saveQada`, `updateChallengeOnLog`, `confirmLog`, `undoToday`,
 * `loadLeaderboard`), dengan dokumen dan medan yang sama supaya web dan aplikasi kekal serasi.
 * Logik tulen ada dalam Teras (`Qada.swift`, `SegerakQada.swift`).
 *
 * Segerak langsung: selagi skrin Qada dipaparkan, pendengar snapshot pada `qada/counts` dan dokumen
 * peserta bulan ini membawa perubahan dari peranti lain (web, telefon lain) dalam satu dua saat.
 * Snapshot digunakan seperti muat; ia dipegang semasa simpanan atau menaip baki, dan gema tulisan
 * sendiri diabaikan. Tulisan kekal tulisan penuh daripada keadaan terkini yang digunakan.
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
    /// Naik pada setiap muat, pasang pendengar, `henti()` dan `kosongkan()`: hasil muat, snapshot dan
    /// pemasa yang lebih lama dibuang. Tulisan tidak menaikkannya (tulisan tidak boleh bermula semasa muat).
    @ObservationIgnored private var generasi = 0
    @ObservationIgnored private weak var profil: ProfilAkaun?
    @ObservationIgnored private let db = Firestore.firestore()

    // Segerak langsung: pendengar snapshot pada `qada/counts` dan dokumen peserta bulan ini, hidup
    // selagi skrin Qada dipaparkan (keputusan tulen dalam Teras `SegerakQada.swift`).
    /// Snapshot dokumen: `mentah` nil = tiada dokumen (menurut pelayan).
    private struct SnapRekod { let mentah: RekodQada?; let dariCache: Bool }
    private struct SnapPeserta { let peserta: PesertaCabaran?; let bulan: String }
    @ObservationIgnored private var dengarRekod: ListenerRegistration?
    @ObservationIgnored private var dengarPeserta: ListenerRegistration?
    @ObservationIgnored private var tugasTamat: Task<Void, Never>?
    @ObservationIgnored private var tugasHari: Task<Void, Never>?
    /// Pelayan sudah menjawab (atau masa menunggu tamat) sejak pendengar dipasang.
    @ObservationIgnored private var rekodSegerak = false
    @ObservationIgnored private var pesertaSegerak = false
    /// Cache yang tiba sebelum pelayan menjawab, digunakan jika pelayan tidak menjawab.
    @ObservationIgnored private var sandaranRekod: SnapRekod?
    @ObservationIgnored private var sandaranPeserta: SnapPeserta?
    /// Snapshot yang tiba semasa simpanan atau menaip; yang terkini digunakan selepas itu.
    @ObservationIgnored private var rekodTertunda: SnapRekod?
    @ObservationIgnored private var pesertaTertunda: SnapPeserta?
    /// Dokumen mentah yang streaknya sudah ditulis semula sebagai 0 (sekali sahaja setiap perubahan).
    @ObservationIgnored private var tulisSemulaUntuk: RekodQada?
    /// Tarikh tempatan ketika pendengar dipasang; hari baharu memasangnya semula.
    @ObservationIgnored private var hariPasang = ""
    /// Baki sedang ditaip (medan berfokus atau belum disimpan): snapshot rekod dipegang.
    @ObservationIgnored private var menaip = false
    /// `muat` diminta semasa simpanan; dijalankan bila simpanan selesai.
    @ObservationIgnored private var muatTertunda = false

    init(profil: ProfilAkaun? = nil) {
        self.profil = profil
    }

    // MARK: - Muat

    /// Mula dengar [uid] (bila skrin Qada muncul, bila apl kembali aktif, Cuba lagi, dan bila uid
    /// bertukar). Pendengar sedia ada dipasang semula: kawalan dimatikan (`memuat`) sehingga pelayan
    /// menjawab, supaya data cache yang lapuk tidak ditulis semula. Data yang sudah dimuat kekal dipaparkan.
    func muat(uid u: String) async {
        if uid != u {
            kosongkan()
            uid = u
        }
        // Simpanan sedang berjalan: dipasang bila ia selesai (lihat `menulis`).
        guard !menyimpan else { muatTertunda = true; return }
        generasi += 1
        let gen = generasi
        memuat = true
        do {
            let alias = try await pastikanSamaran(uid: u)
            guard masih(u, gen) else { return }
            samaran = alias
            profil?.samaranDiketahui(alias, uid: u)
            pasang(uid: u)
        } catch {
            guard masih(u, gen) else { return }
            print("StorQada: muat gagal: \(error)")
            gagalMuat()
        }
    }

    /// Pasang pendengar `qada/counts` dan peserta bulan ini untuk [u] (yang lama ditanggalkan).
    private func pasang(uid u: String) {
        tanggalkan()
        generasi += 1
        let gen = generasi
        memuat = true
        rekodSegerak = false
        pesertaSegerak = false
        let kini = Date()
        hariPasang = tarikhTempatan(kini)
        let bulan = kunciBulanTempatan(kini)
        dengarRekod = rujukRekod(u).addSnapshotListener(includeMetadataChanges: true) { [weak self] snap, err in
            MainActor.assumeIsolated { self?.terimaRekod(snap, err, uid: u, gen: gen) }
        }
        dengarPeserta = rujukPeserta(u, bulan: bulan).addSnapshotListener(includeMetadataChanges: true) {
            [weak self] snap, err in
            MainActor.assumeIsolated { self?.terimaPeserta(snap, err, bulan: bulan, uid: u, gen: gen) }
        }
        // Pelayan tidak menjawab (luar talian): guna cache, seperti bacaan sekali yang jatuh ke cache.
        tugasTamat = Task { [weak self] in
            try? await Task.sleep(for: .seconds(saatTungguPelayan))
            guard !Task.isCancelled else { return }
            self?.tamatMenunggu(uid: u, gen: gen)
        }
        // Hari baharu semasa skrin terbuka: pasang semula untuk tarikh (dan bulan) baharu.
        tugasHari = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(60))
                guard !Task.isCancelled, let self, self.masih(u, gen) else { return }
                if patutPasangSemula(hariPasang: self.hariPasang, hariIni: tarikhTempatan(Date()),
                                     menyimpan: self.menyimpan, menaip: self.menaip) {
                    self.pasang(uid: u)
                    return
                }
            }
        }
    }

    /// Buang pendengar dan pemasa, serta snapshot yang dipegang (keadaan yang dimuat dikekalkan).
    private func tanggalkan() {
        dengarRekod?.remove()
        dengarPeserta?.remove()
        dengarRekod = nil
        dengarPeserta = nil
        tugasTamat?.cancel()
        tugasHari?.cancel()
        tugasTamat = nil
        tugasHari = nil
        sandaranRekod = nil
        sandaranPeserta = nil
        rekodTertunda = nil
        pesertaTertunda = nil
    }

    /// Skrin Qada hilang: berhenti mendengar. Data kekal; `muat` memasang semula bila skrin kembali.
    func henti() {
        tanggalkan()
        generasi += 1
        memuat = false
        menaip = false
        muatTertunda = false
    }

    private func gagalMuat() {
        tanggalkan()
        // Panggilan balik pendengar lain yang sudah beratur dibuang: satu toast sahaja.
        generasi += 1
        // Rekod dalam ingatan mungkin lapuk, jadi tiada tulisan sehingga muat berjaya.
        rekodDimuat = false
        memuat = false
        ralat = "qada_gagal_muat"
    }

    private func terimaRekod(_ snap: DocumentSnapshot?, _ err: Error?, uid u: String, gen: Int) {
        guard masih(u, gen) else { return }
        guard let snap else {
            print("StorQada: dengar rekod gagal: \(String(describing: err))")
            gagalMuat()
            return
        }
        let s = SnapRekod(mentah: snap.exists ? snap.data().map(RekodQada.init(peta:)) : nil,
                          dariCache: snap.metadata.isFromCache)
        switch tindakanSnapshot(wujud: snap.exists, tulisanTempatan: snap.metadata.hasPendingWrites,
                                dariCache: s.dariCache, cacheDiterima: rekodSegerak,
                                menyimpan: menyimpan, menaip: menaip) {
        case .abai: break
        case .sandaran: sandaranRekod = s
        case .tahan: rekodTertunda = s
        case .guna: terapkanRekod(s)
        }
        if !s.dariCache, !rekodSegerak {
            rekodSegerak = true
            sandaranRekod = nil
            semakSiap()
        }
    }

    private func terimaPeserta(_ snap: DocumentSnapshot?, _ err: Error?, bulan: String, uid u: String, gen: Int) {
        guard masih(u, gen) else { return }
        guard let snap else {
            print("StorQada: dengar peserta gagal: \(String(describing: err))")
            gagalMuat()
            return
        }
        let s = SnapPeserta(peserta: snap.exists ? snap.data().map(PesertaCabaran.init(peta:)) : nil, bulan: bulan)
        let dariCache = snap.metadata.isFromCache
        switch tindakanSnapshot(wujud: snap.exists, tulisanTempatan: snap.metadata.hasPendingWrites,
                                dariCache: dariCache, cacheDiterima: pesertaSegerak,
                                menyimpan: menyimpan, menaip: false) {
        case .abai: break
        case .sandaran: sandaranPeserta = s
        case .tahan: pesertaTertunda = s
        case .guna: terapkanPeserta(s)
        }
        if !dariCache, !pesertaSegerak {
            pesertaSegerak = true
            sandaranPeserta = nil
            semakSiap()
        }
    }

    private func tamatMenunggu(uid u: String, gen: Int) {
        guard masih(u, gen) else { return }
        if !rekodSegerak {
            switch tamatSegerak(adaSandaran: sandaranRekod != nil, rekodDimuat: rekodDimuat) {
            case .gunaSandaran:
                rekodSegerak = true
                if let s = sandaranRekod { if menyimpan || menaip { rekodTertunda = s } else { terapkanRekod(s) } }
            case .gagal:
                // Pendengar terus menunggu: bila pelayan menjawab, data dipaparkan tanpa Cuba lagi.
                print("StorQada: pelayan tidak menjawab")
                rekodSegerak = true
                rekodDimuat = false
                ralat = "qada_gagal_muat"
            case .tunggu:
                // Tiada cache untuk disahkan: kawalan kekal dimatikan (`memuat`) sehingga pelayan menjawab.
                break
            }
            sandaranRekod = nil
        }
        if !pesertaSegerak {
            pesertaSegerak = true
            if let p = sandaranPeserta { if menyimpan { pesertaTertunda = p } else { terapkanPeserta(p) } }
            sandaranPeserta = nil
        }
        semakSiap()
    }

    /// Kedua-dua dokumen sudah dijawab pelayan (atau masa tamat): kawalan dihidupkan semula.
    private func semakSiap() {
        guard rekodSegerak, pesertaSegerak else { return }
        tugasTamat?.cancel()
        tugasTamat = nil
        memuat = false
    }

    /// Gunakan snapshot rekod: sama seperti muat (`muatRekod` dengan tarikh tempatan semasa).
    /// Tiada dokumen: rekod baharu, tiada tulisan (seperti web).
    private func terapkanRekod(_ s: SnapRekod, bolehTulisSemula: Bool = true) {
        let hariIni = tarikhTempatan(Date())
        let h = s.mentah.map { muatRekod($0, hariIni: hariIni) } ?? (rekod: .baharu, tulisSemula: false)
        // Log hari ini sudah tiada, atau diubah di peranti lain: keadaan pra-log lapuk.
        if lupakanSebelumCabaran(lama: rekod, baru: h.rekod, hariIni: hariIni) { sebelumCabaran = .tidakDiketahui }
        rekod = h.rekod
        rekodDimuat = true
        if bolehTulisSemula, let m = s.mentah, let u = uid, !menyimpan,
           patutTulisSemula(tulisSemula: h.tulisSemula, dariCache: s.dariCache, mentah: m, terakhir: tulisSemulaUntuk) {
            tulisSemulaUntuk = m
            // Ditanda sekarang, supaya tiada tulisan lain bermula sebelum Task berjalan. Jika uid
            // bertukar sebelum itu, `menulis` tidak berbuat apa-apa (`kosongkan` sudah melepaskan
            // `menyimpan`). Jika pendengar ditanggalkan (`henti`) atau dipasang semula, tulisan balik
            // dilangkau tetapi `menulis` tetap melepaskan `menyimpan` dan suntingan yang beratur.
            menyimpan = true
            let gen = generasi
            Task { await menulis(uid: u) { if generasi == gen { _ = await simpan(rekod, uid: u) } } }
        }
    }

    private func terapkanPeserta(_ s: SnapPeserta) {
        cabaranSaya = s.peserta
        bulanCabaran = s.bulan
    }

    /// Baki mula atau berhenti ditaip (RekodQadaTab). Snapshot yang dipegang digunakan bila berhenti.
    func aturMenaip(_ v: Bool) {
        menaip = v
        if !v { lepasTertunda() }
    }

    /// Gunakan snapshot yang dipegang, jika tiada simpanan atau taipan lagi.
    private func lepasTertunda() {
        guard !menyimpan else { return }
        if !menaip, let s = rekodTertunda {
            rekodTertunda = nil
            terapkanRekod(s)
        }
        if let p = pesertaTertunda {
            pesertaTertunda = nil
            terapkanPeserta(p)
        }
    }

    /// Log keluar atau pengguna lain: buang semua keadaan milik uid lama.
    func kosongkan() {
        tanggalkan()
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
        tulisSemulaUntuk = nil
        menaip = false
        muatTertunda = false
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
        gunaTertunda()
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
            // Tulisan ini menggantikan snapshot peserta yang dipegang sebelum ini.
            pesertaTertunda = nil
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
        guard let u = uid, rekodDimuat, !memuat, !menyimpan else { return }
        gunaTertunda()
        guard bolehBatal(rekod, hariIni: tarikhTempatan(Date())) else { return }
        await menulis(uid: u) {
            let baru = batalLog(rekod)
            rekod = baru
            _ = await simpan(baru, uid: u)
            guard uid == u else { return }
            guard case .diketahui(let lama) = sebelumCabaran else { return }
            let bulan = kunciBulanTempatan(Date())
            let rujuk = rujukPeserta(u, bulan: bulan)
            pesertaTertunda = nil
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
        gunaTertunda()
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
        gunaTertunda()
        let baru = kadarDiubah(rekod, delta: delta)
        await menulis(uid: u) {
            rekod = baru
            _ = await simpan(baru, uid: u)
        }
    }

    /// Snapshot rekod yang dipegang semasa menaip digunakan dahulu, supaya tulisan tempatan dibina di
    /// atas perubahan peranti lain dan tidak menimpanya. Streak tidak ditulis semula di sini: tulisan
    /// yang menyusul membawa rekod yang sudah dikira semula.
    private func gunaTertunda() {
        guard !menyimpan, let s = rekodTertunda else { return }
        rekodTertunda = nil
        terapkanRekod(s, bolehTulisSemula: false)
    }

    /// Satu tulisan di bawah `menyimpan`. Suntingan baki yang tiba semasa itu disimpan sebelum
    /// `menyimpan` dilepaskan, supaya muat semula tidak boleh menyelit dan menimpanya. Selepas itu
    /// snapshot yang dipegang semasa simpanan digunakan, dan `muat` yang diminta semasa itu dijalankan.
    private func menulis(uid u: String, _ kerja: () async -> Void) async {
        // Uid bertukar sebelum tulisan bermula (tulisan balik streak yang dijadualkan): `kosongkan`
        // sudah melepaskan `menyimpan`, dan tulisan untuk uid lama tidak dibuat.
        guard uid == u else { return }
        menyimpan = true
        await kerja()
        while uid == u, bakiTertunda {
            bakiTertunda = false
            _ = await simpan(rekod, uid: u)
        }
        guard uid == u else { return }
        menyimpan = false
        lepasTertunda()
        if muatTertunda {
            muatTertunda = false
            // `henti` atau `kosongkan` sebelum Task berjalan menaikkan generasi: skrin sudah tiada,
            // jadi pendengar tidak dipasang semula.
            let gen = generasi
            Task {
                guard uid == u, generasi == gen else { return }
                await muat(uid: u)
            }
        }
    }

    /// `saveQada` web: tulis penuh tanpa gabung. Gagal → toast; keadaan tempatan dikekalkan (seperti web).
    private func simpan(_ r: RekodQada, uid u: String) async -> Bool {
        // Tulisan penuh ini menggantikan snapshot rekod yang dipegang sebelum ini.
        if uid == u { rekodTertunda = nil }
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
