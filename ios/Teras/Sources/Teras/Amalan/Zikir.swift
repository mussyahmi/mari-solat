import Foundation

/// Sunting senarai zikir pada kad Hari ini, sama dengan `BarisZikir` web (`app/amalan/page.tsx`).

/// Tukar nama satu item; nama kosong (selepas dipangkas) atau id tiada tidak mengubah apa-apa.
public func namaSemulaItemZikir(_ item: [ItemZikir], _ id: String, _ nama: String) -> [ItemZikir] {
    let n = nama.trimmingCharacters(in: .whitespacesAndNewlines)
    guard !n.isEmpty, item.contains(where: { $0.id == id }) else { return item }
    return item.map { $0.id == id ? ItemZikir(id: $0.id, nama: n) : $0 }
}

/// Buang satu item; item terakhir tidak boleh dibuang (butang web dilumpuhkan apabila tinggal satu).
public func buangItemZikir(_ item: [ItemZikir], _ id: String) -> [ItemZikir] {
    guard item.count > 1 else { return item }
    return item.filter { $0.id != id }
}

/// Senarai yang dipaparkan dan dijadikan asas suntingan seterusnya: tindihan tempatan (tulisan yang belum
/// kembali dalam snapshot) jika ada, jika tidak senarai pelayan. Mengelakkan suntingan pantas bermula daripada senarai lapuk.
public func itemEfektif(_ pelayan: [ItemZikir]?, _ tempatan: [ItemZikir]?) -> [ItemZikir]? {
    tempatan ?? pelayan
}

/// Tindihan yang masih diperlukan selepas snapshot pelayan: dilepaskan (nil) apabila pelayan sudah sama.
public func tindihanSelepasSnapshot(_ pelayan: [ItemZikir]?, _ tempatan: [ItemZikir]?) -> [ItemZikir]? {
    guard let tempatan, tempatan != pelayan else { return nil }
    return tempatan
}

/// Log hari ini mengikut senarai baharu: hanya id yang masih ada disimpan dan `n` ikut bilangan.
/// Nil jika hari itu tiada tanda zikir (web tidak menulis apa-apa).
public func logSelepasSenarai(_ log: LogHari?, _ senarai: [ItemZikir]) -> LogHari? {
    guard let log, let slot = log.slot else { return nil }
    let ids = Set(senarai.map(\.id))
    var baru: [String: [String]] = [:]
    for s in SLOT { baru[s] = (slot[s] ?? []).filter { ids.contains($0) } }
    var h = log
    h.slot = baru
    h.n = senarai.count
    return h
}

/// Gambar sebelum item dibuang: senarai asal dan tanda hari ini (hanya jika hari yang dipaparkan ialah hari ini).
public struct PetikanBuang: Equatable, Sendable {
    public let item: [ItemZikir]
    public let slot: [String: [String]]?
}

public func petikanBuang(_ item: [ItemZikir], _ log: LogHari?, hariIni: Bool) -> PetikanBuang {
    PetikanBuang(item: item, slot: hariIni ? log?.slot : nil)
}

/// Log yang ditulis semula oleh Buat asal; nil jika tiada tanda hari ini untuk dipulihkan.
public func logPulih(_ p: PetikanBuang) -> LogHari? {
    guard let slot = p.slot else { return nil }
    return LogHari(slot: slot, n: p.item.count)
}

/// Tanda semua (`ids` = semua item) atau kosongkan (`ids` = []) satu waktu; seperti `tulisSlot` web:
/// kelima-lima slot ditulis dan hanya id dalam `idItem` disimpan.
public func tulisSlotZikir(_ log: LogHari?, _ slot: String, _ ids: [String], _ idItem: [String]) -> LogHari {
    var h = log ?? LogHari()
    var s: [String: [String]] = [:]
    for x in SLOT { s[x] = h.slot?[x] ?? [] }
    s[slot] = ids.filter { idItem.contains($0) }
    h.slot = s
    h.n = idItem.count
    return h
}

/// Hari ini dinilai dengan senarai semasa: zikir ditambah selepas ditanda menjadikan waktu itu belum lengkap.
public func logHariIniMengikut(_ log: LogHari?, _ n: Int) -> LogHari? {
    guard var l = log else { return nil }
    l.n = n
    return l
}

/// Bilangan waktu (daripada lima) yang semua zikirnya sudah ditanda.
public func bilWaktuSiap(_ log: LogHari?, _ n: Int) -> Int {
    SLOT.filter { slotLengkap(log, $0, n) }.count
}

/// Waktu fardu terkini yang sudah masuk (label "sekarang"); nil sebelum Subuh atau tanpa data waktu.
public func slotSekarang(_ masa: [Waktu: Date], kini: Date) -> String? {
    for s in SLOT.reversed() {
        if let w = Waktu(rawValue: s), let m = masa[w], m <= kini { return s }
    }
    return nil
}
