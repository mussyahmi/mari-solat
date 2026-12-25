import Foundation
import GoogleSignIn
import Observation
import Teras

/// Data yang dimuatkan untuk satu pengguna. `memuat` sehingga snapshot pertama setiap log tiba.
struct DataJejak: Equatable {
    var amalan: [Amalan] = []
    var log: [String: LogTahun] = [:]
    var memuat = true
    var gagal = false
}

/// Kunci tulisan optimis: (id amalan, tarikh).
struct KunciLog: Hashable {
    let id: String
    let tarikh: String
}

/// Sama ada `pastikanLalai` sedang/sudah dicuba dalam satu `pantau`; dilepaskan jika gagal.
@MainActor
private final class BenderaLalai { var dicuba = false }

/// Kotak kongsi bagi log setiap (amalan, tahun) semasa aliran dimuatkan (MainActor sahaja).
@MainActor
private final class HimpunLog {
    var tahun: [String: [Int: LogTahun]] = [:]
    var diterima = Set<KunciLog>()
}

/**
 * Port JejakViewModel Android: dengar amalan dan log (setiap tahun dari `mula` hingga tahun
 * semasa, supaya baki Quran yang bermula tahun lalu sepadan dengan web), tindih tulisan optimis
 * (`logEfektif`) dan bersihkan selepas berjaya (`bersihkanTertunda`), dan `pastikanLalai` sekali
 * selepas log masuk.
 */
@MainActor @Observable
final class JejakModel {
    private(set) var hariIni = tarikhMyt()
    private var dipilihMentah: String?
    private(set) var hijri = Hijri(ofset: 0)
    /// Waktu solat hari ini (untuk label "sekarang" pada kad zikir); kosong tanpa data di cakera.
    private(set) var masaHariIni: [Waktu: Date] = [:]
    /// Waktu solat bagi hari dipilih (masa kad Solat, label "sekarang", pengawal belum masuk); kosong tanpa data di cakera.
    private(set) var masaDipilih: [Waktu: Date] = [:]
    /// Toast dengan butang Buat asal selepas zikir dibuang.
    var tostBuatAsal: Tost?
    private(set) var data: DataJejak?
    private(set) var lokal: [KunciLog: LogHari] = [:]
    /// Senarai zikir tulisan optimis per amalan: asas suntingan seterusnya dan paparan sehingga snapshot sama.
    private(set) var itemLokal: [String: [ItemZikir]] = [:]
    /// Gambar sebelum pembuangan pertama selagi toast Buat asal untuk amalan itu masih dipaparkan.
    @ObservationIgnored private var petikanTertunda: (id: String, petikan: PetikanBuang)?
    /// Bertambah setiap kali tulisan gagal (paparan menunjukkan mesej sebentar).
    private(set) var gagalSimpan = 0
    /// Kunci teks untuk mesej gagal terakhir (tanda dibatalkan, atau penanda tidak disimpan).
    private(set) var kunciGagal = "jejak_gagal_simpan"
    /// Argumen teks bagi mesej (cth. nama amalan yang dipadam).
    private(set) var argToast: String?
    private(set) var ralatMasuk = false
    private(set) var sedangMasuk = false
    /// Bertambah apabila pengguna menekan "Cuba lagi" selepas gagal dimuatkan.
    private(set) var cubaan = 0

    @ObservationIgnored private let repo = RepoAmalan()
    @ObservationIgnored private var uid: String?

    /// Tarikh dipilih; lalai hari ini, dan sentiasa antara `mula` amalan terawal dan hari ini (seperti web).
    var dipilih: String {
        if let d = dipilihMentah, d <= hariIni, d >= awalNav { return d }
        return hariIni
    }

    /// Hari paling awal yang boleh dilayari anak panah: `mula` terawal antara amalan.
    var awalNav: String { awalNavigasi(data?.amalan ?? [], hariIni: hariIni) }

    var awal: String { tambahHari(hariIni, -29) }

    func pilih(_ tarikh: String) {
        if tarikh != dipilih { masaDipilih = [:] }
        dipilihMentah = tarikh
    }

    /// Panggil setiap kali skrin disambung: hari MYT mungkin sudah bertukar.
    func segarkanHari() {
        let h = tarikhMyt()
        if h != hariIni { hariIni = h }
    }

    func cubaLagi() { cubaan += 1 }

    /// Hijri hari ini dari data waktu zon semasa di cakera; tiada data = ofset 0.
    func muatHijri(zon: String?) async {
        let h = hariIni
        var baru = Hijri(ofset: 0)
        var masa: [Waktu: Date] = [:]
        if let zon, let w = await Bekas.kongsi.waktu.hari(zon: zon, tarikh: h) {
            baru = Hijri.dariApi(w.hijri, hariIni: h)
            masa = w.masa
        }
        if masa != masaHariIni { masaHariIni = masa }
        if baru.ofset != hijri.ofset { hijri = baru }
    }

    /// Waktu solat hari dipilih dari data zon di cakera.
    func muatMasa(zon: String?) async {
        let d = dipilih
        var masa: [Waktu: Date] = [:]
        if let zon, let w = await Bekas.kongsi.waktu.hari(zon: zon, tarikh: d) { masa = w.masa }
        guard !Task.isCancelled else { return }
        if masa != masaDipilih { masaDipilih = masa }
    }

    /// Tanda solat yang waktunya belum masuk ditolak dengan mesej (`belumMasuk` web).
    func tolakBelumMasuk(_ nama: String) { beritahu("jejak_belum_masuk", arg: nama) }

    /// Dengar data `uid` sehingga tugas dibatalkan (uid, tahun atau cubaan bertukar).
    func pantau(uid: String?, bahasa: String) async {
        lokal = [:]
        itemLokal = [:]
        petikanTertunda = nil
        self.uid = uid
        guard let uid else { data = nil; return }
        data = DataJejak()
        let tahunSemasa = String(hariIni.prefix(4))
        let lalai = BenderaLalai()
        var dalaman: Task<Void, Never>?
        defer { dalaman?.cancel() }
        do {
            for try await senarai in repo.amalan(uid: uid) {
                if !lalai.dicuba {
                    lalai.dicuba = true
                    let repo = repo
                    Task {
                        do { try await repo.pastikanLalai(uid: uid, bahasa: bahasa) } catch {
                            // Biasanya luar talian: cuba lagi pada snapshot seterusnya, tanpa mesej kepada pengguna.
                            print("JejakModel: pastikanLalai ditangguh: \(error)")
                            lalai.dicuba = false
                        }
                    }
                }
                dalaman?.cancel()
                dalaman = Task { [weak self] in await self?.muatLog(uid: uid, senarai: senarai, hari: "\(tahunSemasa)-01-01") }
            }
        } catch {
            if !Task.isCancelled {
                print("JejakModel: muat gagal: \(error)")
                data = DataJejak(memuat: false, gagal: true)
            }
        }
    }

    /// Satu aliran bagi setiap (amalan, tahun); diterbitkan selepas setiap satu tiba sekurang-kurangnya sekali.
    private func muatLog(uid: String, senarai: [Amalan], hari: String) async {
        let kerja = senarai.flatMap { a in tahunDimuat(a.mula, hari).map { KunciLog(id: a.id, tarikh: String($0)) } }
        let himpun = HimpunLog()
        let terbit = { [weak self] in
            guard let self, !Task.isCancelled, himpun.diterima.count == kerja.count else { return }
            var log: [String: LogTahun] = [:]
            for a in senarai {
                var gabung: LogTahun = [:]
                for (_, l) in (himpun.tahun[a.id] ?? [:]).sorted(by: { $0.key < $1.key }) { gabung.merge(l) { _, b in b } }
                log[a.id] = gabung
            }
            self.data = DataJejak(amalan: senarai, log: log, memuat: false)
            for (id, l) in self.itemLokal {
                let baki = tindihanSelepasSnapshot(senarai.first { $0.id == id }?.item, l)
                if baki == nil { self.itemLokal[id] = nil }
            }
        }
        if kerja.isEmpty { terbit(); return }
        let repo = repo
        do {
            try await withThrowingTaskGroup(of: Void.self) { g in
                for k in kerja {
                    g.addTask { @MainActor in
                        let tahun = Int(k.tarikh) ?? 0
                        for try await l in repo.log(uid: uid, id: k.id, tahun: tahun) {
                            himpun.tahun[k.id, default: [:]][tahun] = l
                            himpun.diterima.insert(k)
                            terbit()
                        }
                    }
                }
                try await g.waitForAll()
            }
        } catch {
            if !Task.isCancelled {
                print("JejakModel: log gagal: \(error)")
                data = DataJejak(memuat: false, gagal: true)
            }
        }
    }

    /// Amalan dengan senarai zikir ditindih tulisan optimis (paparan dan asas suntingan).
    func amalanEfektif(_ senarai: [Amalan]) -> [Amalan] {
        senarai.map { a in
            guard let l = itemLokal[a.id] else { return a }
            var b = a
            b.item = itemEfektif(a.item, l)
            return b
        }
    }

    /// Log efektif bagi satu amalan: data Firestore ditindih tulisan optimis.
    func logEfektifAmalan(_ id: String) -> LogTahun {
        var l = data?.log[id] ?? [:]
        for (k, v) in lokal where k.id == id { l[k.tarikh] = v }
        return l
    }

    /// Kemas kini optimis, kemudian tulis; jika gagal, pulihkan dan beritahu.
    /// [tulisKhas]: tulis selain seluruh log hari (cth. arrayRemove untuk Buat asal); paparan setempat tetap ikut [reducer].
    func ubah(_ id: String, _ tarikh: String,
              tulisKhas: (@Sendable (RepoAmalan, String) async throws -> Void)? = nil,
              _ reducer: (LogHari?) throws -> LogHari) {
        guard let uid, let d = data, !d.memuat, !d.gagal else { return }
        let kunci = KunciLog(id: id, tarikh: tarikh)
        guard let baru = try? reducer(logEfektif(d.log[id]?[tarikh], lokal[kunci])) else { return }
        lokal[kunci] = baru
        let repo = repo
        let adalahSolat = QadaAutoIO.amalanSolat(d.amalan)?.id == id
        Task { [weak self] in
            do {
                if let tulisKhas { try await tulisKhas(repo, uid) } else { try await repo.tulis(uid: uid, id: id, tarikh: tarikh, log: baru) }
                guard let self, self.uid == uid else { return }
                self.lokal = bersihkanTertunda(self.lokal, kunci, baru)
                if adalahSolat { await self.selepasTulisSolat(uid: uid, habitId: id, tarikhDitulis: tarikh) }
            } catch {
                print("JejakModel: tulis gagal: \(error)")
                guard let self, self.uid == uid else { return }
                if self.lokal[kunci] == baru { self.lokal[kunci] = nil }
                self.beritahu("jejak_gagal_simpan")
            }
        }
    }

    /// Sekali apabila Jejak dibuka (qada automatik): selaraskan tanpa toast.
    func selaraskanQada() async {
        guard let uid else { return }
        do { _ = try await QadaAutoIO.selaraskan(uid: uid) } catch { print("JejakModel: qada automatik gagal: \(error)") }
    }

    /// Selepas tulis log Solat: selaraskan qada automatik, dan beritahu (dengan Buat asal) jika ada yang dikeluarkan.
    /// Terus ke peringkat uid (ia menyemak suis semula), tidak bergantung pada keadaan skrin.
    private func selepasTulisSolat(uid: String, habitId: String, tarikhDitulis: String) async {
        let r: Rancangan?
        do { r = try await QadaAutoIO.selaraskan(uid: uid) } catch {
            print("JejakModel: qada automatik gagal: \(error)")
            return
        }
        guard self.uid == uid, let r, let pilih = pilihBuang(r.buang, tarikhDitulis: tarikhDitulis) else { return }
        let (tarikh, slot) = (pilih.tarikh, pilih.slot)
        petikanTertunda = nil
        tostBuatAsal = Tost(teksBuang(tarikh: tarikh, slot: slot, bahasa: T.bahasa),
                            tindakan: (T.teks("jejak_buat_asal"), { [weak self] in
            // Nyahtanda waktu itu pada tarikh itu; menulisnya menyelaraskan semula dan menambahnya kembali.
            self?.ubah(habitId, tarikh, tulisKhas: { repo, uid in
                try await repo.buangSolat(uid: uid, id: habitId, tarikh: tarikh, slot: slot)
            }) { l in
                var b = l ?? LogHari()
                b.solat = (b.solat ?? []).filter { $0 != slot }
                return b
            }
        }))
    }

    func simpanPenanda(_ id: String, surah: Int, ayat: Int) {
        guard let uid else { return }
        let repo = repo
        Task { [weak self] in
            do { try await repo.kemasPenanda(uid: uid, id: id, surah: surah, ayat: ayat) } catch {
                print("JejakModel: penanda gagal: \(error)")
                self?.beritahu("jejak_gagal_penanda")
            }
        }
    }

    /// Simpan amalan (baru jika `asal` nil). Benar jika berjaya; jika gagal, mesej ditunjukkan dan borang kekal.
    func simpanAmalan(_ d: DrafAmalan, asal: Amalan?) async -> Bool {
        guard let uid, let sedia = data?.amalan else { return false }
        let id = asal?.id ?? repo.idBaharu(uid: uid)
        let susunan = asal?.susunan ?? susunanBaru(sedia)
        let a = amalanDariDraf(d, id: id, susunan: susunan, unitGanti: T.teks("borang_unit_ganti"), asal: asal)
        do {
            try await repo.simpan(uid: uid, amalan: a)
            return true
        } catch {
            print("JejakModel: simpan amalan gagal: \(error)")
            beritahu("jejak_gagal_simpan_amalan")
            return false
        }
    }

    /// Padam amalan dan semua log tahunnya. Benar jika berjaya.
    func padamAmalan(_ a: Amalan) async -> Bool {
        guard let uid else { return false }
        do {
            try await repo.padam(uid: uid, id: a.id)
            beritahu("jejak_dipadam", arg: namaPapar(a, bahasa: T.bahasa))
            return true
        } catch {
            print("JejakModel: padam amalan gagal: \(error)")
            beritahu("jejak_gagal_padam")
            return false
        }
    }

    /// Alih amalan ke-`i` (dalam senarai tersusun) ke atas (-1) atau bawah (+1).
    func alihAmalan(_ i: Int, _ arah: Int) {
        guard let uid, let sedia = data?.amalan,
              let baru = tukarSusunan(susunAmalan(sedia), i, arah) else { return }
        let warna = warnaDikekalkan(susunAmalan(sedia), i, arah)
        let repo = repo
        Task { [weak self] in
            do { try await repo.tukarSusunan(uid: uid, susunan: baru, warna: warna) } catch {
                print("JejakModel: susun gagal: \(error)")
                self?.beritahu("jejak_gagal_susun")
            }
        }
    }

    /// Tulis senarai zikir; jika hari ini sudah ditanda, tanda hari ini disesuaikan juga (seperti web `simpanSenarai`).
    func simpanSenarai(_ a: Amalan, _ senarai: [ItemZikir], hariDipilih: String) {
        guard let uid, let d = data, !d.memuat, !d.gagal else { return }
        let repo = repo
        let id = a.id
        itemLokal[id] = senarai
        Task { [weak self] in
            do { try await repo.kemasItem(uid: uid, id: id, item: senarai) } catch {
                print("JejakModel: senarai zikir gagal: \(error)")
                guard let self, self.uid == uid else { return }
                if self.itemLokal[id] == senarai { self.itemLokal[id] = nil }
                self.beritahu("jejak_gagal_ubah_senarai")
            }
        }
        guard hariDipilih == hariIni else { return }
        let tanda = logEfektifAmalan(id)[hariIni]
        if let baru = logSelepasSenarai(tanda, senarai) { ubah(id, hariIni) { _ in baru } }
    }

    /// Buang satu zikir terus, dengan Buat asal dalam toast: senarai dan tanda hari ini dipulihkan tepat.
    /// Apabila toast tamat atau skrin ditutup, pembuangan kekal.
    func buangZikir(_ a: Amalan, _ it: ItemZikir, hariDipilih: String) {
        let item = itemEfektif(a.item, itemLokal[a.id]) ?? []
        guard item.count > 1 else { return }
        // Selagi toast untuk amalan ini masih ada, kekalkan gambar asal supaya Buat asal memulihkan semua yang dibuang.
        let petikan: PetikanBuang
        if tostBuatAsal != nil, let t = petikanTertunda, t.id == a.id {
            petikan = t.petikan
        } else {
            petikan = petikanBuang(item, logEfektifAmalan(a.id)[hariIni], hariIni: hariDipilih == hariIni)
        }
        petikanTertunda = (a.id, petikan)
        simpanSenarai(a, buangItemZikir(item, it.id), hariDipilih: hariDipilih)
        tostBuatAsal = Tost(T.teks("jejak_zikir_dibuang", it.nama), tindakan: (T.teks("jejak_buat_asal"), { [weak self] in
            self?.petikanTertunda = nil
            self?.pulihZikir(a.id, petikan)
        }))
    }

    private func pulihZikir(_ id: String, _ p: PetikanBuang) {
        guard let uid else { return }
        let repo = repo
        itemLokal[id] = p.item
        Task { [weak self] in
            do { try await repo.kemasItem(uid: uid, id: id, item: p.item) } catch {
                print("JejakModel: pulih zikir gagal: \(error)")
                if let self, self.uid == uid, self.itemLokal[id] == p.item { self.itemLokal[id] = nil }
                self?.beritahu("jejak_gagal_ubah_senarai")
            }
        }
        if let log = logPulih(p) { ubah(id, hariIni) { _ in log } }
    }

    private func beritahu(_ kunci: String, arg: String? = nil) {
        kunciGagal = kunci
        argToast = arg
        gagalSimpan += 1
    }

    func masukGoogle(_ akaun: Akaun) {
        guard !sedangMasuk else { return }
        sedangMasuk = true
        ralatMasuk = false
        Task {
            defer { sedangMasuk = false }
            do {
                try await akaun.masukGoogle()
            } catch let e as GIDSignInError where e.code == .canceled {
                // Dibatalkan pengguna: tiada mesej.
            } catch {
                print("JejakModel: masuk gagal: \(error)")
                // Teks pengecualian mentah tidak ditunjukkan; mesej umum sahaja.
                ralatMasuk = true
            }
        }
    }
}
