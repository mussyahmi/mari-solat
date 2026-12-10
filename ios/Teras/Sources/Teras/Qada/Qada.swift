import Foundation

// Logik tulen Qada Solat: port `app/qada-solat/page.tsx` dan `lib/qada.ts` (web).
// Tiada Firebase di sini; stor Firestore dibina di atasnya.

public enum SolatQada: String, CaseIterable, Sendable {
    case subuh, zohor, asar, maghrib, isyak
}

/// Baki (atau bilangan) qada bagi lima waktu.
public struct KiraQada: Equatable, Sendable {
    public var subuh: Int, zohor: Int, asar: Int, maghrib: Int, isyak: Int

    public init(subuh: Int = 0, zohor: Int = 0, asar: Int = 0, maghrib: Int = 0, isyak: Int = 0) {
        self.subuh = subuh; self.zohor = zohor; self.asar = asar
        self.maghrib = maghrib; self.isyak = isyak
    }

    public static let kosong = KiraQada()

    public subscript(s: SolatQada) -> Int {
        get {
            switch s {
            case .subuh: return subuh
            case .zohor: return zohor
            case .asar: return asar
            case .maghrib: return maghrib
            case .isyak: return isyak
            }
        }
        set {
            switch s {
            case .subuh: subuh = newValue
            case .zohor: zohor = newValue
            case .asar: asar = newValue
            case .maghrib: maghrib = newValue
            case .isyak: isyak = newValue
            }
        }
    }

    public var jumlah: Int { SolatQada.allCases.reduce(0) { $0 + self[$1] } }

    /// Peta Firestore `{subuh: n, ...}`.
    func peta() -> [String: Int] {
        Dictionary(uniqueKeysWithValues: SolatQada.allCases.map { ($0.rawValue, self[$0]) })
    }

    /// Nilai bukan nombor menjadi 0 (seperti `{...DEFAULT, ...data}` web).
    init(peta: [String: Any]) {
        self.init()
        for s in SolatQada.allCases { self[s] = angka(peta[s.rawValue]) ?? 0 }
    }
}

/// Nombor Firestore (NSNumber, Int atau Double) kepada Int; selain itu nil.
/// Boolean sebenar ditolak (NSNumber 0/1 ialah nombor, bukan boolean).
private func angka(_ v: Any?) -> Int? {
    guard let v else { return nil }
    if let n = v as? NSNumber {
        if CFGetTypeID(n) == CFBooleanGetTypeID() { return nil }
        if let i = Int(exactly: n.int64Value), Double(i) == n.doubleValue { return i }
        let d = n.doubleValue
        return d.isFinite ? Int(exactly: d.rounded(.towardZero)) : nil
    }
    if let i = v as? Int { return i }
    if let d = v as? Double, d.isFinite { return Int(exactly: d.rounded(.towardZero)) }
    return nil
}

/// Dokumen `users/{uid}/qada/counts`.
public struct RekodQada: Equatable, Sendable {
    public var kira: KiraQada
    public var kadarHarian: Int
    public var jumlahAwal: Int
    public var streak: Int
    public var logTerakhir: String
    public var solatDikemaskini: String?
    public var masaDikemaskini: String
    public var logHariIni: KiraQada
    public var sebelumLog: KiraQada?

    public static let baharu = RekodQada(
        kira: .kosong, kadarHarian: 1, jumlahAwal: 0, streak: 0, logTerakhir: "",
        solatDikemaskini: nil, masaDikemaskini: "", logHariIni: .kosong, sebelumLog: nil)

    public init(kira: KiraQada, kadarHarian: Int, jumlahAwal: Int, streak: Int, logTerakhir: String,
                solatDikemaskini: String?, masaDikemaskini: String, logHariIni: KiraQada,
                sebelumLog: KiraQada?) {
        self.kira = kira; self.kadarHarian = kadarHarian; self.jumlahAwal = jumlahAwal
        self.streak = streak; self.logTerakhir = logTerakhir
        self.solatDikemaskini = solatDikemaskini; self.masaDikemaskini = masaDikemaskini
        self.logHariIni = logHariIni; self.sebelumLog = sebelumLog
    }

    public init(peta m: [String: Any]) {
        kira = KiraQada(peta: m)
        kadarHarian = angka(m["dailyRate"]) ?? 1
        jumlahAwal = angka(m["initialTotal"]) ?? 0
        streak = angka(m["streak"]) ?? 0
        logTerakhir = m["lastLogDate"] as? String ?? ""
        solatDikemaskini = m["lastUpdatedPrayer"] as? String
        masaDikemaskini = m["lastUpdatedAt"] as? String ?? ""
        logHariIni = (m["todayLog"] as? [String: Any]).map(KiraQada.init(peta:)) ?? .kosong
        sebelumLog = (m["preLogCounts"] as? [String: Any]).map(KiraQada.init(peta:))
    }

    /// Semua 13 medan, ditulis penuh (tanpa gabung). `nil` menjadi `NSNull`.
    public func peta() -> [String: Any] {
        var m: [String: Any] = [:]
        for s in SolatQada.allCases { m[s.rawValue] = kira[s] }
        m["dailyRate"] = kadarHarian
        m["initialTotal"] = jumlahAwal
        m["streak"] = streak
        m["lastLogDate"] = logTerakhir
        m["lastUpdatedPrayer"] = solatDikemaskini.map { $0 as Any } ?? NSNull()
        m["lastUpdatedAt"] = masaDikemaskini
        m["todayLog"] = logHariIni.peta()
        m["preLogCounts"] = sebelumLog.map { $0.peta() as Any } ?? NSNull()
        return m
    }
}

/// Dokumen `challenge/{bulan}/participants/{uid}`.
public struct PesertaCabaran: Equatable, Sendable {
    public var uid: String
    public var alias: String
    public var streak: Int
    public var longestStreak: Int
    public var activeDays: Int
    public var totalQada: Int
    public var lastLogDate: String
    public var qadaDone: Bool

    public init(uid: String, alias: String, streak: Int, longestStreak: Int, activeDays: Int,
                totalQada: Int, lastLogDate: String, qadaDone: Bool) {
        self.uid = uid; self.alias = alias; self.streak = streak; self.longestStreak = longestStreak
        self.activeDays = activeDays; self.totalQada = totalQada
        self.lastLogDate = lastLogDate; self.qadaDone = qadaDone
    }

    public init(peta m: [String: Any]) {
        uid = m["uid"] as? String ?? ""
        alias = m["alias"] as? String ?? ""
        streak = angka(m["streak"]) ?? 0
        longestStreak = angka(m["longestStreak"]) ?? 0
        activeDays = angka(m["activeDays"]) ?? 0
        totalQada = angka(m["totalQada"]) ?? 0
        lastLogDate = m["lastLogDate"] as? String ?? ""
        qadaDone = m["qadaDone"] as? Bool ?? false
    }

    public func peta() -> [String: Any] {
        ["uid": uid, "alias": alias, "streak": streak, "longestStreak": longestStreak,
         "activeDays": activeDays, "totalQada": totalQada, "lastLogDate": lastLogDate,
         "qadaDone": qadaDone]
    }
}

public struct HasilLog: Equatable {
    public var rekod: RekodQada
    public var dikurang: Int
    public var deltaCabaran: Int
    public var patutKemaskiniCabaran: Bool
    public var logPertamaHariIni: Bool
}

public struct Anggaran: Equatable {
    /// Ayat penuh, cth. "11 tahun 3 bulan lagi".
    public var label: String
    public var nilai: Int
    public var unit: String
    public var tarikh: Date
}

/// Bulan pertama cabaran (`CHALLENGE_START` web): 2026-04.
private let mulaCabaranTahun = 2026
private let mulaCabaranBulan = 4

/// Tarikh tempatan `YYYY-MM-DD` (seperti `localDateStr` web). Sentiasa Gregorian: hanya zon waktu
/// [kalendar] yang digunakan, supaya kalendar Islam atau lain pada peranti tidak mengubah kunci.
public func tarikhTempatan(_ d: Date, kalendar: Calendar = kalendarTempatan) -> String {
    let c = gregorian(dalamZon: kalendar.timeZone).dateComponents([.year, .month, .day], from: d)
    return String(format: "%04d-%02d-%02d", c.year!, c.month!, c.day!)
}

/// Bilangan hari dari [a] ke [b] (`YYYY-MM-DD`); 999 jika salah satu kosong.
public func hariAntara(_ a: String, _ b: String) -> Int {
    if a.isEmpty || b.isEmpty { return 999 }
    var k = Calendar(identifier: .gregorian)
    k.timeZone = TimeZone(identifier: "UTC")!
    func tarik(_ s: String) -> Date? {
        let p = s.split(separator: "-").compactMap { Int($0) }
        guard p.count == 3 else { return nil }
        return k.date(from: DateComponents(year: p[0], month: p[1], day: p[2]))
    }
    guard let da = tarik(a), let db = tarik(b) else { return 999 }
    return Int((db.timeIntervalSince(da) / 86400).rounded())
}

private func bulanSama(_ tarikh: String, _ hariIni: String) -> Bool {
    tarikh.hasPrefix(String(hariIni.prefix(7)))
}

/// Blok muat selepas log masuk: streak mati jika terputus (bulan lain atau jarak > 2 hari);
/// log hari ini dibuang jika bukan hari ini. `tulisSemula` bila streak perlu ditulis semula sebagai 0.
public func muatRekod(_ r: RekodQada, hariIni: String) -> (rekod: RekodQada, tulisSemula: Bool) {
    var h = r
    let hidup = bulanSama(r.logTerakhir, hariIni) && hariAntara(r.logTerakhir, hariIni) <= 2
    if !hidup { h.streak = 0 }
    if r.logTerakhir != hariIni {
        h.logHariIni = .kosong
        h.sebelumLog = nil
    }
    return (h, !hidup && r.streak > 0)
}

/// `confirmLog` web: kurangkan baki mengikut [input] (dihadkan pada baki), kemas streak dan log hari ini.
public func logQada(_ r: RekodQada, input: KiraQada, hariIni: String, kini: String) -> HasilLog {
    let sudahLog = r.logTerakhir == hariIni
    let mula = sudahLog
        ? KiraQada(subuh: r.kira.subuh + r.logHariIni.subuh, zohor: r.kira.zohor + r.logHariIni.zohor,
                   asar: r.kira.asar + r.logHariIni.asar, maghrib: r.kira.maghrib + r.logHariIni.maghrib,
                   isyak: r.kira.isyak + r.logHariIni.isyak)
        : r.kira
    var baru = mula
    var dikurang = 0
    for s in SolatQada.allCases {
        let kurang = min(input[s], mula[s])
        baru[s] = mula[s] - kurang
        dikurang += kurang
    }
    let delta = sudahLog ? dikurang - r.logHariIni.jumlah : dikurang
    let patutLog = !sudahLog && (dikurang > 0 || r.kira.jumlah == 0)
    var h = r
    h.kira = baru
    h.logHariIni = input
    if !sudahLog { h.sebelumLog = r.kira }
    if patutLog {
        let baik = bulanSama(r.logTerakhir, hariIni) && hariAntara(r.logTerakhir, hariIni) <= 2
        h.streak = baik ? r.streak + 1 : 1
        h.logTerakhir = hariIni
    }
    let dilog = SolatQada.allCases.filter { input[$0] > 0 }
    if !dilog.isEmpty {
        h.solatDikemaskini = dilog.map(\.rawValue).joined(separator: ", ")
        h.masaDikemaskini = kini
    }
    return HasilLog(rekod: h, dikurang: dikurang, deltaCabaran: delta,
                    patutKemaskiniCabaran: patutLog || sudahLog, logPertamaHariIni: !sudahLog)
}

/// Satu ketikan: input baharu untuk [logQada], atau nil jika tiada perubahan.
public func qadaSatu(_ r: RekodQada, solat: SolatQada, delta: Int, hariIni: String) -> KiraQada? {
    let sudah = r.logTerakhir == hariIni
    let asas = sudah ? r.logHariIni : KiraQada.kosong
    let maks = r.kira[solat] + (sudah ? r.logHariIni[solat] : 0)
    let nilai = min(maks, max(0, asas[solat] + delta))
    if nilai == asas[solat] { return nil }
    var input = asas
    input[solat] = nilai
    return input
}

/// `updateChallengeOnLog` web: dokumen peserta baharu daripada yang sedia ada (atau nil).
public func kemaskiniCabaran(_ ada: PesertaCabaran?, uid: String, alias: String, delta: Int,
                             kiraBaru: KiraQada, jumlahAwal: Int, hariIni: String,
                             bulan: String) -> PesertaCabaran {
    let lalu = ada?.lastLogDate ?? ""
    let bulanBaharu = !lalu.isEmpty && !lalu.hasPrefix(bulan)
    let sehari = lalu == hariIni
    var streak = bulanBaharu ? 0 : (ada?.streak ?? 0)
    var hari = bulanBaharu ? 0 : (ada?.activeDays ?? 0)
    var jumlah = bulanBaharu ? 0 : (ada?.totalQada ?? 0)
    var terpanjang = bulanBaharu ? 0 : (ada?.longestStreak ?? 0)
    if !sehari {
        let beza = !lalu.isEmpty && !bulanBaharu ? hariAntara(lalu, hariIni) : 999
        streak = beza <= 2 ? streak + 1 : 1
        hari += 1
        terpanjang = max(terpanjang, streak)
    }
    jumlah += delta
    return PesertaCabaran(uid: uid, alias: alias, streak: streak, longestStreak: terpanjang,
                          activeDays: hari, totalQada: jumlah, lastLogDate: hariIni,
                          qadaDone: jumlahAwal > 0 && kiraBaru.jumlah == 0)
}

/// `undoToday` web: pulihkan baki sebelum log, streak -1, kosongkan tarikh log.
/// Batal hanya untuk log hari ini ([hariIni] diambil ketika ketikan). Selepas tengah malam log
/// semalam tidak boleh dibatalkan: dokumen peserta bulan ini mungkin bukan bulan log itu.
public func bolehBatal(_ r: RekodQada, hariIni: String) -> Bool {
    !r.logTerakhir.isEmpty && r.logTerakhir == hariIni
}

public func batalLog(_ r: RekodQada) -> RekodQada {
    var h = r
    h.kira = r.sebelumLog ?? r.kira
    h.streak = max(0, r.streak - 1)
    h.logTerakhir = ""
    h.sebelumLog = nil
    return h
}

/// Suntingan terus baki satu waktu (`commitPrayerEdit` web).
public func ubahKira(_ r: RekodQada, solat: SolatQada, nilai: Int, kini: String) -> RekodQada {
    var h = r
    h.kira[solat] = max(0, nilai)
    h.solatDikemaskini = solat.rawValue
    h.masaDikemaskini = kini
    return h
}

public func ubahKadar(_ r: RekodQada, delta: Int) -> RekodQada {
    var h = r
    h.kadarHarian = max(1, r.kadarHarian + delta)
    return h
}

/// `estimateCompletion` web. [bahasa] ialah "ms" atau "en".
/// Tarikh siap ditambah dalam kalendar Gregorian zon [kalendar].
public func anggaranSiap(jumlah: Int, kadar: Int, bahasa: String, kini: Date,
                         kalendar: Calendar = kalendarTempatan) -> Anggaran? {
    if jumlah <= 0 || kadar <= 0 { return nil }
    let ms = bahasa == "ms"
    func s(_ n: Int, _ satu: String, _ banyak: String) -> String { n == 1 ? satu : banyak }
    let hari = Int((Double(jumlah) / Double(kadar)).rounded(.up))
    let tarikh = gregorian(dalamZon: kalendar.timeZone).date(byAdding: .day, value: hari, to: kini)!
    let label: String, nilai: Int, unit: String
    if hari < 30 {
        label = hari == 1 ? (ms ? "Esok" : "Tomorrow")
            : (ms ? "\(hari) hari lagi" : "\(hari) \(s(hari, "day", "days")) to go")
        nilai = hari; unit = ms ? "hari" : s(hari, "day", "days")
    } else if hari < 365 {
        let bln = hari / 30, baki = hari % 30
        if baki > 0 {
            label = ms ? "\(bln) bulan \(baki) hari lagi"
                : "\(bln) \(s(bln, "month", "months")) \(baki) \(s(baki, "day", "days")) to go"
        } else {
            label = ms ? "\(bln) bulan lagi" : "\(bln) \(s(bln, "month", "months")) to go"
        }
        nilai = bln; unit = ms ? "bulan" : s(bln, "month", "months")
    } else {
        // Dikira daripada jumlah bulan supaya baki tidak pernah "12 bulan" (seperti web).
        let bulan = Int((Double(hari) / 30.44).rounded())
        let thn = bulan / 12, bln = bulan % 12
        if bln > 0 {
            label = ms ? "\(thn) tahun \(bln) bulan lagi"
                : "\(thn) \(s(thn, "year", "years")) \(bln) \(s(bln, "month", "months")) to go"
        } else {
            label = ms ? "\(thn) tahun lagi" : "\(thn) \(s(thn, "year", "years")) to go"
        }
        nilai = thn; unit = ms ? "tahun" : s(thn, "year", "years")
    }
    return Anggaran(label: label, nilai: nilai, unit: unit, tarikh: tarikh)
}

/// Kunci bulan untuk pemilih cabaran: bulan ini ke belakang, sehingga 24 bulan dan tidak lebih awal
/// daripada permulaan cabaran (2026-04). Terbaharu dahulu. Gregorian dalam zon [kalendar].
public func pilihanBulan(kini: Date, kalendar: Calendar = kalendarTempatan) -> [String] {
    let c = gregorian(dalamZon: kalendar.timeZone).dateComponents([.year, .month], from: kini)
    var y = c.year!, m = c.month!
    var hasil: [String] = []
    for _ in 0..<24 {
        if y < mulaCabaranTahun || (y == mulaCabaranTahun && m < mulaCabaranBulan) { break }
        hasil.append(String(format: "%04d-%02d", y, m))
        m -= 1
        if m == 0 { m = 12; y -= 1 }
    }
    return hasil
}

/// Jumlah bersama: peserta dengan hari aktif sahaja (penapis `activeDays > 0` web).
public func jumlahBersama(_ p: [PesertaCabaran]) -> (peserta: Int, qada: Int, hari: Int) {
    p.filter { $0.activeDays > 0 }.reduce((peserta: 0, qada: 0, hari: 0)) {
        ($0.peserta + 1, $0.qada + $1.totalQada, $0.hari + $1.activeDays)
    }
}
