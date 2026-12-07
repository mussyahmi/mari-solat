import os
import SwiftUI
import Teras
import WidgetKit

private let KUMPULAN = "group.my.marisolat"
#if DEBUG
private let logWidget = Logger(subsystem: "my.marisolat.widget", category: "timeline")
#endif

/**
 * Membaca fail Kumpulan Aplikasi: `StorTetapan` untuk zon, bahasa dan rupa, `StorWaktu.julat`
 * untuk waktu. Satu-satunya rangkaian dari sini ialah `ZonWidget.semak` (zon automatik semasa
 * berjalan jauh, dalam `getTimeline` sahaja); aplikasi memuat semula timeline selepas data atau
 * tetapan berubah.
 */
struct Penyedia: TimelineProvider {
    private func baca(kini: Date) async -> (Tetapan, [WaktuHari]) {
        let t = StorTetapan(defaults: UserDefaults(suiteName: KUMPULAN) ?? .standard).baca()
        guard let zon = t.zon,
              let akar = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: KUMPULAN)
        else { return (t, []) }
        let stor = StorWaktu(akar: akar, ambilBulan: { _, _, _ in throw ApiRalat("widget baca sahaja") })
        // Tiga hari: entri dua hari, dan hari ketiga untuk senarai esok selepas Isyak hari kedua.
        return (t, await stor.julat(zon: zon, dari: tarikhMyt(kini), bilangan: 3))
    }

    private func entri(_ d: Date, _ t: Tetapan, _ hari: [WaktuHari]) -> EntriWaktu {
        EntriWaktu(date: d, isi: isiPada(d, hari: hari), bahasa: t.bahasa, aksen: t.aksen, gelap: t.gelap,
                   adaZon: t.zon != nil, namaZon: t.namaZon)
    }

    func placeholder(in context: Context) -> EntriWaktu { Self.contoh(kini: .now) }

    func getSnapshot(in context: Context, completion: @escaping (EntriWaktu) -> Void) {
        Task {
            let kini = Date()
            let (t, hari) = await baca(kini: kini)
            let e = entri(kini, t, hari)
            completion(e.isi == nil && context.isPreview ? Self.contoh(kini: kini, t: t) : e)
        }
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<EntriWaktu>) -> Void) {
        Task {
            let kini = Date()
            // Zon dahulu (berhad masa), supaya timeline di bawah dibina daripada zon terkini.
            _ = await ZonWidget.semak(kumpulan: KUMPULAN, kini: kini)
            let (t, hari) = await baca(kini: kini)
            let auto = await ZonWidget.auto(t)
            let masa = entriTimeline(hari: Array(hari.prefix(2)), kini: kini)
            let senarai = masa.map { entri($0, t, hari) }
            #if DEBUG
            let f = ISO8601DateFormatter()
            f.timeZone = MYT
            for e in senarai {
                logWidget.notice("entri \(f.string(from: e.date), privacy: .public) -> \(e.isi.map { "\($0.waktu.rawValue) \(f.string(from: $0.masa)) sorot=\($0.disorot.rawValue) senarai=\($0.senarai.first.map { f.string(from: $0.masa) } ?? "-")" } ?? "tiada", privacy: .public)")
            }
            #endif
            // Selepas entri terakhir (Isyak esok) minta timeline baharu; tiada data = cuba lagi sejam;
            // zon automatik = paling lewat setiap 30 minit supaya perjalanan dikesan.
            let polisi: TimelineReloadPolicy = masaMuatWidget(kini: kini, adaEntri: senarai.count > 1, auto: auto)
                .map { .after($0) } ?? .atEnd
            completion(Timeline(entries: senarai, policy: polisi))
        }
    }

    /// Contoh untuk galeri widget sebelum ada data.
    static func contoh(kini: Date, t: Tetapan = Tetapan()) -> EntriWaktu {
        let k = kalendarMYT
        let mula = k.startOfDay(for: kini)
        func pada(_ j: Int, _ m: Int) -> Date { k.date(byAdding: .minute, value: j * 60 + m, to: mula)! }
        let masa: [Waktu: Date] = [
            .subuh: pada(5, 52), .zohor: pada(13, 10), .asar: pada(16, 33),
            .maghrib: pada(19, 8), .isyak: pada(20, 22),
        ]
        let senarai = Waktu.fardu.map { WaktuMasa(waktu: $0, masa: masa[$0]!) }
        let isi = IsiWidget(waktu: .zohor, masa: kini.addingTimeInterval(3900), senarai: senarai)
        return EntriWaktu(date: kini, isi: isi, bahasa: t.bahasa, aksen: t.aksen, gelap: t.gelap,
                          namaZon: t.namaZon ?? "Kuala Lumpur")
    }
}

struct PaparanEntri: View {
    let e: EntriWaktu
    @Environment(\.widgetFamily) private var keluarga
    @Environment(\.colorScheme) private var skema

    var body: some View {
        switch keluarga {
        case .accessoryInline, .accessoryCircular, .accessoryRectangular:
            // Skrin kunci: sistem melukis latar sendiri.
            PaparanKunci(e: e, keluarga: keluarga)
                .containerBackground(for: .widget) { Color.clear }
                .widgetURL(URL_HARI_INI)
        default:
            PaparanWidget(e: e, keluarga: keluarga, skemaSistem: skema)
                .containerBackground(for: .widget) { latarWidget(e, skemaSistem: skema) }
                .widgetURL(URL_HARI_INI)
        }
    }
}

struct WidgetWaktu: Widget {
    var body: some WidgetConfiguration {
        let bahasa = StorTetapan(defaults: UserDefaults(suiteName: KUMPULAN) ?? .standard).baca().bahasa
        return StaticConfiguration(kind: "my.marisolat.widget", provider: Penyedia()) { PaparanEntri(e: $0) }
            .configurationDisplayName("MariSolat")
            .description(TeksWidget.penerangan(bahasa: bahasa))
            .supportedFamilies([.systemSmall, .systemMedium, .accessoryInline, .accessoryCircular, .accessoryRectangular])
    }
}

@main
struct PakejWidget: WidgetBundle {
    var body: some Widget { WidgetWaktu() }
}
