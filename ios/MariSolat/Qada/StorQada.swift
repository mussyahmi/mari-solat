import FirebaseAuth
import FirebaseFirestore
import Foundation
import Observation
import Teras

/**
 * Satu-satunya tempat Qada Solat bercakap dengan Firestore. Port I/O `app/qada-solat/page.tsx`
 * (kesan muat `onAuthStateChanged`, `saveQada`, `confirmLog`, `undoToday`), dengan dokumen dan medan yang sama supaya web dan aplikasi kekal serasi.
 * Logik tulen ada dalam Teras (`Qada.swift`, `SegerakQada.swift`).
 *
 * Segerak langsung: selagi skrin Qada dipaparkan, pendengar snapshot pada `qada/counts` membawa perubahan dari peranti lain (web, telefon lain) dalam satu dua saat.
 * Snapshot digunakan seperti muat; ia dipegang semasa simpanan atau menaip baki, dan gema tulisan
 * sendiri diabaikan. Tulisan kekal tulisan penuh daripada keadaan terkini yang digunakan.
 *
 * Keadaan dipegang untuk satu uid sahaja: bila uid bertukar, semua dikosongkan, dan hasil
 * permintaan yang masih berjalan untuk uid lama dibuang.
 */
@MainActor @Observable
final class StorQada {
    private(set) var rekod: RekodQada = .baharu
    private(set) var memuat = false
    private(set) var menyimpan = false
    /// Kunci Localizable untuk toast ralat (`qada_gagal_*`).
    var ralat: String?
    /// Teks berjaya yang sudah diformat ("n qada dikurangkan").
    var berjaya: String?

    @ObservationIgnored private var uid: String?
    /// Suntingan baki tiba semasa tulisan lain berjalan; disimpan bila tulisan itu selesai.
    @ObservationIgnored private var bakiTertunda = false
    /// `qada/counts` uid ini sudah berjaya dibaca. Tiada tulisan sebelum itu, supaya muat yang gagal
    /// tidak pernah menulis nilai lalai (semua 0) di atas baki sebenar.
    /// Diperhati (baca sahaja di luar) supaya UI tidak memaparkan kawalan bila stor tidak boleh menulis.
    private(set) var rekodDimuat = false
    /// Naik pada setiap muat, pasang pendengar, `henti()` dan `kosongkan()`: hasil muat, snapshot dan
    /// pemasa yang lebih lama dibuang. Tulisan tidak menaikkannya (tulisan tidak boleh bermula semasa muat).
    @ObservationIgnored private var generasi = 0
    /// Rekod yang diketahui sama dengan pelayan (daripada snapshot atau tulisan terakhir). Kiraan ditulis sebagai
    /// beza daripadanya di atas dokumen semasa, supaya tambahan qada automatik (peranti ini atau lain) tidak ditimpa.
    @ObservationIgnored private var asasTulis: RekodQada = .baharu
    @ObservationIgnored private weak var profil: ProfilAkaun?
    @ObservationIgnored private let db = Firestore.firestore()

    // Segerak langsung: pendengar snapshot pada `qada/counts`, hidup
    // selagi skrin Qada dipaparkan (keputusan tulen dalam Teras `SegerakQada.swift`).
    /// Snapshot dokumen: `mentah` nil = tiada dokumen (menurut pelayan).
    private struct SnapRekod { let mentah: RekodQada?; let dariCache: Bool }
    @ObservationIgnored private var dengarRekod: ListenerRegistration?
    @ObservationIgnored private var tugasTamat: Task<Void, Never>?
    @ObservationIgnored private var tugasHari: Task<Void, Never>?
    /// Pelayan sudah menjawab (atau masa menunggu tamat) sejak pendengar dipasang.
    @ObservationIgnored private var rekodSegerak = false
    /// Cache yang tiba sebelum pelayan menjawab, digunakan jika pelayan tidak menjawab.
    @ObservationIgnored private var sandaranRekod: SnapRekod?
    /// Snapshot yang tiba semasa simpanan atau menaip; yang terkini digunakan selepas itu.
    @ObservationIgnored private var rekodTertunda: SnapRekod?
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
        pasang(uid: u)
    }

    /// Pasang pendengar `qada/counts` untuk [u] (yang lama ditanggalkan).
    private func pasang(uid u: String) {
        tanggalkan()
        generasi += 1
        let gen = generasi
        memuat = true
        rekodSegerak = false
        let kini = Date()
        hariPasang = tarikhTempatan(kini)
        dengarRekod = rujukRekod(u).addSnapshotListener(includeMetadataChanges: true) { [weak self] snap, err in
            MainActor.assumeIsolated { self?.terimaRekod(snap, err, uid: u, gen: gen) }
        }
        // Pelayan tidak menjawab (luar talian): guna cache, seperti bacaan sekali yang jatuh ke cache.
        tugasTamat = Task { [weak self] in
            try? await Task.sleep(for: .seconds(saatTungguPelayan))
            guard !Task.isCancelled else { return }
            self?.tamatMenunggu(uid: u, gen: gen)
        }
        // Hari baharu semasa skrin terbuka: pasang semula untuk tarikh baharu.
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
        dengarRekod = nil
        tugasTamat?.cancel()
        tugasHari?.cancel()
        tugasTamat = nil
        tugasHari = nil
        sandaranRekod = nil
        rekodTertunda = nil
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
        semakSiap()
    }

    /// Dokumen sudah dijawab pelayan (atau masa tamat): kawalan dihidupkan semula.
    private func semakSiap() {
        guard rekodSegerak else { return }
        tugasTamat?.cancel()
        tugasTamat = nil
        memuat = false
    }

    /// Gunakan snapshot rekod: sama seperti muat (`muatRekod` dengan tarikh tempatan semasa).
    /// Tiada dokumen: rekod baharu, tiada tulisan (seperti web).
    private func terapkanRekod(_ s: SnapRekod, bolehTulisSemula: Bool = true) {
        let hariIni = tarikhTempatan(Date())
        let h = s.mentah.map { muatRekod($0, hariIni: hariIni) } ?? (rekod: .baharu, tulisSemula: false)
        rekod = h.rekod
        asasTulis = h.rekod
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
            let streakMati = h.rekod.logTerakhir
            Task { await menulis(uid: u) { if generasi == gen { await tulisStreakSifar(uid: u, logTerakhir: streakMati) } } }
        }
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
    }

    /// Log keluar atau pengguna lain: buang semua keadaan milik uid lama.
    func kosongkan() {
        tanggalkan()
        uid = nil
        generasi += 1
        rekod = .baharu
        asasTulis = .baharu
        rekodDimuat = false
        memuat = false
        menyimpan = false
        bakiTertunda = false
        tulisSemulaUntuk = nil
        menaip = false
        muatTertunda = false
        ralat = nil
        berjaya = nil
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
            rekod = hasil.rekod
            let disimpan = await simpan(hasil.rekod, uid: u)
            guard uid == u else { return }
            if hasil.dikurang > 0, disimpan { berjaya = T.teks("qada_dikurang", hasil.dikurang) }
        }
    }

    /// Batal log hari ini (`undoToday` web). Tiada apa-apa jika log terakhir bukan hari ini (tarikh
    /// diambil ketika ketikan).
    func batal() async {
        guard let u = uid, rekodDimuat, !memuat, !menyimpan else { return }
        gunaTertunda()
        guard bolehBatal(rekod, hariIni: tarikhTempatan(Date())) else { return }
        await menulis(uid: u) {
            let baru = batalLog(rekod)
            rekod = baru
            _ = await simpan(baru, uid: u)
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

    /// Streak yang mati ditulis semula sebagai 0 dengan `updateData` (bukan tulis penuh), supaya kiraan
    /// yang ditambah peranti lain tidak ditimpa (seperti `updateDoc` web).
    private func tulisStreakSifar(uid u: String, logTerakhir: String) async {
        do {
            try await rujukRekod(u).updateData(["streak": 0, "lastLogDate": logTerakhir])
        } catch {
            print("StorQada: tulis semula streak gagal: \(error)")
            if uid == u { ralat = "qada_gagal_streak" }
        }
    }

    /// `saveQada` web: kiraan (dan jumlah awal) ditulis sebagai beza daripada `asasTulis` di atas dokumen semasa
    /// dalam satu transaksi; medan lain ditulis dari [r]. Gagal → toast dan rekod tersimpan terakhir dipaparkan semula (seperti web).
    private func simpan(_ r: RekodQada, uid u: String) async -> Bool {
        // Tulisan ini menggantikan snapshot rekod yang dipegang sebelum ini.
        if uid == u { rekodTertunda = nil }
        let asas = asasTulis
        let ref = rujukRekod(u)
        do {
            let hasil = try await db.runTransaction { @Sendable (tx, errPtr) -> Any? in
                do {
                    let snap = try tx.getDocument(ref)
                    let semasa = RekodQada(peta: snap.data() ?? [:])
                    var tulis = r
                    for s in SolatQada.allCases { tulis.kira[s] = max(0, semasa.kira[s] + (r.kira[s] - asas.kira[s])) }
                    tulis.jumlahAwal = max(0, semasa.jumlahAwal + (r.jumlahAwal - asas.jumlahAwal))
                    tx.setData(tulis.peta(), forDocument: ref)
                    return TulisanQada(kira: tulis.kira, jumlahAwal: tulis.jumlahAwal)
                } catch {
                    errPtr?.pointee = error as NSError
                    return nil
                }
            }
            if uid == u, let t = hasil as? TulisanQada {
                // Tambahan peranti lain (di atas apa yang ditulis dari sini) masuk ke rekod tempatan.
                var tempatan = rekod
                for s in SolatQada.allCases { tempatan.kira[s] = max(0, tempatan.kira[s] + (t.kira[s] - r.kira[s])) }
                tempatan.jumlahAwal = max(0, tempatan.jumlahAwal + (t.jumlahAwal - r.jumlahAwal))
                rekod = tempatan
                var diketahui = r
                diketahui.kira = t.kira
                diketahui.jumlahAwal = t.jumlahAwal
                asasTulis = diketahui
            }
            if uid == u { profil?.muatBaki() }
            return true
        } catch {
            print("StorQada: simpan gagal: \(error)")
            // Nombor yang tidak disimpan tidak dibiarkan di skrin: rekod tersimpan terakhir dipaparkan semula.
            if uid == u { rekod = asasTulis; ralat = "qada_gagal_simpan" }
            return false
        }
    }

    // MARK: - Bantuan

    private func masih(_ u: String, _ gen: Int) -> Bool {
        uid == u && generasi == gen && Auth.auth().currentUser?.uid == u
    }

    private func rujukRekod(_ u: String) -> DocumentReference {
        db.document("users/\(u)/qada/counts")
    }

    /// Seperti `new Date().toISOString()` web.
    private func kiniISO() -> String {
        let f = ISO8601DateFormatter()
        f.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return f.string(from: Date())
    }
}

/// Hasil transaksi simpan: kiraan dan jumlah awal sebenar di pelayan.
private struct TulisanQada: Sendable { let kira: KiraQada; let jumlahAwal: Int }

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
