import FirebaseFirestore
import Foundation
import Observation
import Teras
import SwiftUI

/**
 * Qada automatik: I/O Firestore dan pemerhati tetapan. Port `components/useQadaAuto.ts` web.
 * Logik tulen (rancangan, kiraan, teks) ada dalam Teras `QadaAuto.swift`.
 *
 * Data: `users/{uid}.qadaAuto = {hidup, mula}`, `users/{uid}/qada/auto = {ditambah, baru, diselesaikanHingga}`.
 * Semua tulisan ke `qada/auto` dan `qada/counts` oleh penyelarasan berlaku dalam satu transaksi.
 */

/// Hasil penyelarasan: rancangan, dengan `buang` hanya waktu yang benar-benar menurunkan kiraan.
private struct HasilSelaras: @unchecked Sendable { let rancangan: Rancangan }

enum QadaAutoIO {
    private static var db: Firestore { Firestore.firestore() }

    /// Amalan Solat yang sama dipilih web: `susunan` terkecil (seri ikut urutan dokumen).
    static func amalanSolat(_ senarai: [Amalan]) -> Amalan? {
        senarai.enumerated().filter { $0.element.jenis == "solat" }
            .min { ($0.element.susunan, $0.offset) < ($1.element.susunan, $1.offset) }?.element
    }

    static func tetapanDari(_ data: [String: Any]?) -> TetapanQadaAuto? {
        guard let m = data?["qadaAuto"] as? [String: Any], let mula = m["mula"] as? String else { return nil }
        return TetapanQadaAuto(hidup: m["hidup"] as? Bool ?? false, mula: mula)
    }

    static func lejarDari(_ data: [String: Any]?) -> LejarQadaAuto {
        guard let d = data else { return .kosong }
        return LejarQadaAuto(ditambah: d["ditambah"] as? [String: [String]] ?? [:],
                             baru: d["baru"] as? [String: [String]] ?? [:],
                             diselesaikanHingga: d["diselesaikanHingga"] as? String)
    }

    private static func lejarPeta(_ l: LejarQadaAuto) -> [String: Any] {
        ["ditambah": l.ditambah, "baru": l.baru, "diselesaikanHingga": l.diselesaikanHingga.map { $0 as Any } ?? NSNull()]
    }

    private static func adaIsi(_ m: [String: [String]]) -> Bool { m.values.contains { !$0.isEmpty } }

    /// Selaraskan qada automatik untuk [uid]: satu transaksi membaca tetapan, lejar, kiraan dan log Solat,
    /// lalu menulis lejar dan kiraan bersama. Nil jika suis mati atau tiada amalan Solat.
    static func selaraskan(uid: String) async throws -> Rancangan? {
        let refP = db.document("users/\(uid)")
        guard let tetapan = tetapanDari(try await refP.getDocument().data()), tetapan.hidup else { return nil }

        // Transaksi tidak boleh membuat pertanyaan: senarai amalan dan uzur dibaca di luar.
        let sA = try await db.collection("users/\(uid)/amalan").getDocuments()
        let sU = try await db.collection("users/\(uid)/uzur").getDocuments()
        let senarai = sA.documents.compactMap { Amalan.dariDokumen(id: $0.documentID, $0.data()) }
        guard let solat = amalanSolat(senarai) else { return nil }
        let uzur: [Uzur] = sU.documents.compactMap { d in
            let x = d.data(with: .estimate)
            guard let j = x["jenis"] as? String, let m = x["mula"] as? String, let t = x["tamat"] as? String else { return nil }
            return Uzur(id: d.documentID, jenis: j, mula: m, tamat: t)
        }

        let kini = Date()
        let hariIni = tarikhMyt(kini)
        let bekas = await MainActor.run { Bekas.kongsi }
        var subuh: Date?
        if let zon = bekas.tetapan.baca().zon { subuh = await bekas.waktu.hari(zon: zon, tarikh: hariIni)?.masa[.subuh] }
        let hingga = selesaiHingga(hariIni: hariIni, subuhHariIni: subuh, kini: kini)

        let mulaTahun = tahunMulaLog(mula: solat.mula, hingga: hingga), hinggaTahun = Int(hingga.prefix(4)) ?? 0
        let refLejar = db.document("users/\(uid)/qada/auto")
        let refKiraan = db.document("users/\(uid)/qada/counts")
        let refTahun = mulaTahun <= hinggaTahun
            ? (mulaTahun...hinggaTahun).map { db.document("users/\(uid)/amalan/\(solat.id)/tahun/\($0)") } : []
        let mulaSolat = solat.mula

        let hasil = try await db.runTransaction { @Sendable (tx, errPtr) -> Any? in
            do {
                // Semua bacaan dahulu, kemudian tulisan.
                let sp = try tx.getDocument(refP)
                let sl = try tx.getDocument(refLejar)
                let sk = try tx.getDocument(refKiraan)
                let st = try refTahun.map { try tx.getDocument($0) }
                guard let tetapanKini = tetapanDari(sp.data()), tetapanKini.hidup else { return nil }

                var logSolat: [String: [String]] = [:]
                for s in st {
                    for (tarikh, v) in s.data() ?? [:] {
                        logSolat[tarikh] = ((v as? [String: Any])?["solat"] as? [String]) ?? []
                    }
                }
                let r = rancangQadaAuto(tetapan: tetapanKini, lejar: lejarDari(sl.data()), logSolat: logSolat,
                                        uzur: uzur, mulaSolat: mulaSolat, hingga: hingga)
                if !adaIsi(r.tambah) && !adaIsi(r.buang) { return HasilSelaras(rancangan: r) }

                let data = sk.data()
                let rekod = RekodQada(peta: data ?? [:])
                var asal: [String: Int] = [:]
                for s in SolatQada.allCases { asal[s.rawValue] = rekod.kira[s] }
                let baharu = terapkanKiraan(asal, rekod.jumlahAwal, r)

                tx.setData(lejarPeta(r.lejar), forDocument: refLejar)
                var lima: [String: Any] = [:]
                for s in SLOT { lima[s] = baharu.counts[s] ?? 0 }
                if sk.exists {
                    lima["initialTotal"] = baharu.initialTotal
                    tx.updateData(lima, forDocument: refKiraan)
                } else {
                    var penuh = RekodQada.baharu
                    for s in SolatQada.allCases { penuh.kira[s] = baharu.counts[s.rawValue] ?? 0 }
                    penuh.jumlahAwal = baharu.initialTotal
                    tx.setData(penuh.peta(), forDocument: refKiraan)
                }

                // Hanya waktu yang benar-benar menurunkan kiraan (belum 0) dilaporkan sebagai dikeluarkan.
                var baki: [String: Int] = [:]
                for s in SLOT { baki[s] = (asal[s] ?? 0) + r.tambah.values.filter { $0.contains(s) }.count }
                var buang: [String: [String]] = [:]
                for tarikh in r.buang.keys.sorted() {
                    for s in r.buang[tarikh] ?? [] where (baki[s] ?? 0) > 0 {
                        baki[s]! -= 1
                        buang[tarikh, default: []].append(s)
                    }
                }
                var hasil = r
                hasil.buang = buang
                return HasilSelaras(rancangan: hasil)
            } catch {
                errPtr?.pointee = error as NSError
                return nil
            }
        }
        return (hasil as? HasilSelaras)?.rancangan
    }

    /// Suis. Hidup: `qadaAuto = {hidup: true, mula: hari ini}` dan lejar dikosongkan (waktu yang sudah ditambah
    /// kekal sebagai qada biasa). Mati: `hidup: false` sahaja.
    static func tukar(uid: String, hidup: Bool) async throws {
        let pengguna = db.document("users/\(uid)")
        if hidup {
            // Satu kelompok: lejar kosong dan suis hidup berlaku bersama, atau tidak langsung.
            let b = db.batch()
            b.setData(lejarPeta(.kosong), forDocument: db.document("users/\(uid)/qada/auto"))
            b.setData(["qadaAuto": ["hidup": true, "mula": tarikhMyt()]], forDocument: pengguna, merge: true)
            try await b.commit()
        } else {
            try await pengguna.setData(["qadaAuto": ["hidup": false]], merge: true)
        }
    }

    /// Buang daripada `baru` hanya waktu yang sudah dipaparkan; yang tiba kemudian kekal.
    static func lihat(uid: String, dilihat: [String: [String]]) async throws {
        let ref = db.document("users/\(uid)/qada/auto")
        _ = try await db.runTransaction { @Sendable (tx, errPtr) -> Any? in
            do {
                let s = try tx.getDocument(ref)
                guard s.exists else { return nil }
                var sisa: [String: [String]] = [:]
                for (tarikh, slot) in lejarDari(s.data()).baru {
                    let kekal = slot.filter { !(dilihat[tarikh] ?? []).contains($0) }
                    if !kekal.isEmpty { sisa[tarikh] = kekal }
                }
                tx.updateData(["baru": sisa], forDocument: ref)
                return nil
            } catch {
                errPtr?.pointee = error as NSError
                return nil
            }
        }
    }
}

/// Tetapan dan lejar langsung (pendengar snapshot), seperti `useQadaAuto` web. Dikosongkan bila uid bertukar.
@MainActor @Observable
final class StorQadaAuto {
    private(set) var tetapan: TetapanQadaAuto?
    /// Tetapan sudah dibaca untuk uid semasa (suis dimatikan sebelum itu).
    private(set) var dimuat = false
    private(set) var baru: [String: [String]] = [:]
    private(set) var ditambah: [String: [String]] = [:]
    @ObservationIgnored private var uid: String?
    @ObservationIgnored private var dengarP: ListenerRegistration?
    @ObservationIgnored private var dengarL: ListenerRegistration?

    func penggunaBerubah(_ u: String?) {
        guard u != uid else { return }
        dengarP?.remove(); dengarL?.remove()
        dengarP = nil; dengarL = nil
        uid = u
        tetapan = nil; dimuat = false; baru = [:]; ditambah = [:]
        guard let u else { return }
        let db = Firestore.firestore()
        dengarP = db.document("users/\(u)").addSnapshotListener { [weak self] snap, err in
            let t = QadaAutoIO.tetapanDari(snap?.data())
            // Seperti web dan Android: ralat menandakan tetapan dimuat dengan nilai nil, supaya suis boleh digunakan.
            let ada = snap != nil || err != nil
            Task { @MainActor in
                guard let self, self.uid == u else { return }
                self.tetapan = err != nil ? nil : t
                if ada { self.dimuat = true }
            }
        }
        dengarL = db.document("users/\(u)/qada/auto").addSnapshotListener { [weak self] snap, _ in
            let l = QadaAutoIO.lejarDari(snap?.data())
            Task { @MainActor in
                guard let self, self.uid == u else { return }
                self.baru = l.baru
                self.ditambah = l.ditambah
            }
        }
    }

    func tukar(_ hidup: Bool) async throws {
        guard let uid else { return }
        try await QadaAutoIO.tukar(uid: uid, hidup: hidup)
    }

    func lihat(_ dilihat: [String: [String]]) async throws {
        guard let uid else { return }
        try await QadaAutoIO.lihat(uid: uid, dilihat: dilihat)
    }
}

// MARK: - Paparan

/// Baris senyap (tint merah jambu seksyen Qada) apabila solat yang tidak ditanda baru ditambah ke qada.
/// Memaparkannya mengosongkan `baru` dalam lejar; teks ditahan di sini supaya ia tidak hilang sebaik lejar
/// dikemas kini, dan entri baharu dari peranti lain digabung, bukan menggantikan.
struct NotisQadaAutoBaris: View {
    @Environment(Tema.self) private var tema
    @Environment(StorQadaAuto.self) private var stor
    @State private var tunjuk: [String: [String]] = [:]

    var body: some View {
        // Sembunyikan waktu yang sudah tiada dalam lejar (cth. ditanda kemudian).
        // Entri baharu dari lejar terus dipaparkan juga: tanpanya baris kosong, `.task` di bawah tidak
        // pernah berjalan pada Group kosong, dan `tunjuk` tidak pernah diisi.
        var semua = tunjuk
        for (tarikh, slot) in stor.baru where !slot.isEmpty {
            let gabung = Set(semua[tarikh] ?? []).union(slot)
            semua[tarikh] = SLOT.filter { gabung.contains($0) }
        }
        var kekal: [String: [String]] = [:]
        for (tarikh, slot) in semua {
            let s = slot.filter { (stor.ditambah[tarikh] ?? []).contains($0) }
            if !s.isEmpty { kekal[tarikh] = s }
        }
        let teks = teksNotis(baru: kekal, hariIni: tarikhMyt(), bahasa: tema.tetapan.bahasa)
        return Group {
            if let teks {
                HStack(alignment: .top, spacing: 10) {
                    Image(systemName: "info.circle").font(.system(size: 15, weight: .medium)).padding(.top, 2)
                        .accessibilityHidden(true)
                    Text(teks).font(Fon.kecil).fixedSize(horizontal: false, vertical: true)
                }
                .foregroundStyle(Palet.w[wQada])
                .padding(.horizontal, 16).padding(.vertical, 12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Palet.lembut[wQada], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                .accessibilityElement(children: .combine)
            }
        }
        .task(id: stor.baru) {
            let b = stor.baru
            guard b.values.contains(where: { !$0.isEmpty }) else { return }
            for (tarikh, slot) in b {
                let gabung = Set(tunjuk[tarikh] ?? []).union(slot)
                tunjuk[tarikh] = SLOT.filter { gabung.contains($0) }
            }
            try? await stor.lihat(b)
        }
    }
}

/// Kad suis di bawah baki: mati secara lalai; hanya untuk pengguna log masuk.
struct KadSuisQadaAuto: View {
    @Environment(Tema.self) private var tema
    @Environment(StorQadaAuto.self) private var stor
    let onGagal: () -> Void

    var body: some View {
        Kad(padding: 16) {
            Toggle(isOn: Binding(
                get: { stor.tetapan?.hidup ?? false },
                set: { v in Task { do { try await stor.tukar(v) } catch { onGagal() } } }
            )) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(T.teks("qada_auto_tajuk")).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                    Text(T.teks("qada_auto_huraian")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .tint(tema.primary)
            .disabled(!stor.dimuat)
        }
    }
}
