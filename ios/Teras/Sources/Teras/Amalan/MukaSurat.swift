/// Muka surat mushaf Madinah (604 muka). Port lib/mukaSurat.ts; jadual ayat terakhir tiap muka
/// ada di MukaSuratData.swift (dijana, dikongsi dengan web dan Android).

public let JUMLAH_MUKA = AKHIR_MUKA.count

/// Sebelum (< 0), sama (0) atau selepas (> 0), ikut susunan mushaf.
private func banding(_ p: Penanda, _ b: (surah: Int, ayat: Int)) -> Int {
    p.surah != b.surah ? p.surah - b.surah : p.ayat - b.ayat
}

/// Muka surat (1 hingga 604) yang memuatkan ayat ini.
public func mukaBagi(_ p: Penanda) -> Int {
    var lo = 0
    var hi = JUMLAH_MUKA - 1
    while lo < hi {
        let tengah = (lo + hi) / 2
        if banding(p, AKHIR_MUKA[tengah]) <= 0 { hi = tengah } else { lo = tengah + 1 }
    }
    return lo + 1
}

private func akhir(_ muka: Int) -> Penanda {
    let a = AKHIR_MUKA[muka - 1]
    return Penanda(surah: a.surah, ayat: a.ayat)
}

/// +1 muka: penanda di tengah muka ke ayat terakhir muka itu; yang sudah di hujung ke hujung muka
/// seterusnya. Selepas muka 604 kembali ke hujung muka 1.
public func tambahMuka(_ p: Penanda) -> Penanda {
    let muka = mukaBagi(p)
    if banding(p, AKHIR_MUKA[muka - 1]) < 0 { return akhir(muka) }
    return akhir(muka == JUMLAH_MUKA ? 1 : muka + 1)
}

/// -1 muka: ke ayat terakhir muka sebelumnya (dari muka 1 kembali ke hujung muka 604).
public func tolakMuka(_ p: Penanda) -> Penanda {
    let muka = mukaBagi(p)
    return akhir(muka == 1 ? JUMLAH_MUKA : muka - 1)
}
