import SwiftUI
import Teras

/*
 * Rangka bersama skrin Kategori Waktu dan Satu Pertiga Malam: butang kembali, tajuk dan lede, dan
 * keadaan tiada zon / tiada data. Waktu dibaca dari cakera seperti Hari ini (`aliranMuatan`) dan
 * paparan dikemas kini setiap saat, pada sempadan saat.
 */

/// Hari yang dibaca dari cakera, dan masa semasa, untuk satu skrin waktu.
struct DataWaktu {
    let hari: WaktuHari
    let semalam: WaktuHari?
    let esok: WaktuHari?
    let kini: Date
}

/// Saiz nombor besar: 14% lebar skrin (14vw web, 14% lebar Android), dengan had untuk skrin lebar.
func saizAngkaBesar() -> CGFloat { min(UIScreen.main.bounds.width * 0.14, 64) }

struct RangkaWaktu<Isi: View>: View {
    @Environment(Tema.self) private var tema
    let tajuk: String
    let lede: String
    /// Awalan kunci teks panduan tiada zon: `<awalan>_tiada_zon_tajuk` dan `<awalan>_tiada_zon_teks`.
    let awalan: String
    /// Kunci label butang kembali: skrin yang membukanya (Hari ini atau Lagi).
    let kembali: String
    let onTutup: () -> Void
    let onTetapan: () -> Void
    @ViewBuilder var isi: (DataWaktu) -> Isi

    @State private var kini = Date()
    @State private var muatan: Muatan?
    @State private var kunciMuatan: String?
    /// Bertambah bila "Cuba lagi" diketik: memulakan semula bacaan dan pengambilan data.
    @State private var ulang = 0

    var body: some View {
        let zon = tema.tetapan.zon
        let tarikh = tarikhMyt(kini)
        let kunci = zon.map { "\($0)|\(tarikh)" }
        SkrolTab {
            VStack(alignment: .leading, spacing: 16) {
                Button(action: onTutup) {
                    HStack(spacing: 4) {
                        Image(systemName: "chevron.left").font(.system(size: 14, weight: .semibold))
                        Text(T.teks(kembali)).font(Fon.jakarta(14, 600))
                    }
                    .foregroundStyle(tema.primary)
                    .kawasanSentuh()
                }
                .buttonStyle(.plain)
                TajukHalaman(tajuk: tajuk, lede: lede)
                    .padding(.bottom, -16)
                if zon == nil {
                    Panduan(tajuk: T.teks("\(awalan)_tiada_zon_tajuk"), teks: T.teks("\(awalan)_tiada_zon_teks"),
                            butang: T.teks("kat_ke_tetapan"), aksi: onTetapan)
                } else if kunciMuatan == kunci, let m = muatan {
                    if let hari = m.hari {
                        isi(DataWaktu(hari: hari, semalam: m.semalam, esok: m.esok, kini: kini))
                    } else {
                        Panduan(tajuk: T.teks("data_gagal_tajuk"), teks: T.teks("data_gagal_isi"),
                                butang: T.teks("data_cuba_lagi")) {
                            kunciMuatan = nil
                            muatan = nil
                            ulang += 1
                        }
                    }
                } else {
                    // Belum ada apa-apa dalam simpanan: rangka sebentuk halaman sebenar (seperti web).
                    RangkaKosong(awalan: awalan)
                }
            }
        }
        .task {
            // Detik pada sempadan saat supaya kiraan detik tidak melangkau.
            while !Task.isCancelled {
                kini = Date()
                let baki = 1 - kini.timeIntervalSince1970.truncatingRemainder(dividingBy: 1)
                try? await Task.sleep(for: .seconds(baki))
            }
        }
        .task(id: kunci.map { "\($0)|\(ulang)" }) {
            guard let zon, let kunci else { return }
            for await baru in aliranMuatan(stor: Bekas.kongsi.waktu, zon: zon, tarikh: tarikh) {
                muatan = baru
                kunciMuatan = kunci
            }
        }
        // Leret dari tepi kiri untuk kembali, seperti tolakan navigasi iOS.
        .simultaneousGesture(
            DragGesture(minimumDistance: 20).onEnded { g in
                if g.startLocation.x < 32 && g.translation.width > 80 && abs(g.translation.height) < 60 { onTutup() }
            }
        )
    }
}

/// Rangka semasa data belum tiba: Kategori (kad semasa, empat jubin, jalur) atau Satu Pertiga Malam
/// (kad kiraan detik dan butiran), mengikut bentuk skeleton web.
private struct RangkaKosong: View {
    @Environment(Tema.self) private var tema
    let awalan: String

    private func blok(_ l: CGFloat, _ t: CGFloat, kad: Bool = false) -> some View {
        RoundedRectangle(cornerRadius: 6, style: .continuous)
            .fill(kad ? tema.surfaceContainer.opacity(0.7) : tema.surfaceVariant.opacity(0.8))
            .frame(width: l, height: t)
    }

    var body: some View {
        VStack(spacing: 16) {
            if awalan == "sp" {
                VStack(alignment: .leading, spacing: 16) {
                    HStack {
                        RoundedRectangle(cornerRadius: 16, style: .continuous).fill(tema.surfaceContainer.opacity(0.7)).frame(width: 44, height: 44)
                        blok(100, 24, kad: true)
                        Spacer()
                        Capsule().fill(tema.surfaceContainer.opacity(0.7)).frame(width: 110, height: 28)
                    }
                    HStack(spacing: 16) {
                        ForEach(0..<3, id: \.self) { _ in blok(saizAngkaBesar() * 0.9, saizAngkaBesar(), kad: true) }
                    }
                    blok(240, 16, kad: true)
                    blok(160, 16, kad: true)
                    Capsule().fill(tema.surfaceContainer.opacity(0.7)).frame(height: 12)
                }
                .padding(20)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(tema.primaryContainer.opacity(0.6), in: RoundedRectangle(cornerRadius: 28, style: .continuous))
                ForEach(0..<2, id: \.self) { _ in
                    Kad(padding: 20, jarak: 10) {
                        blok(120, 18)
                        blok(260, 14)
                        blok(200, 14)
                    }
                }
            } else {
                VStack(alignment: .leading, spacing: 12) {
                    blok(160, 14, kad: true)
                    HStack(spacing: 16) {
                        RoundedRectangle(cornerRadius: 16, style: .continuous).fill(tema.surfaceContainer.opacity(0.7)).frame(width: 56, height: 56)
                        blok(saizAngkaBesar() * 3.6, saizAngkaBesar() * 0.8, kad: true)
                    }
                    blok(240, 14, kad: true)
                }
                .padding(20)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(tema.primaryContainer.opacity(0.6), in: RoundedRectangle(cornerRadius: 28, style: .continuous))
                LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)], spacing: 10) {
                    ForEach(0..<4, id: \.self) { _ in
                        Kad(padding: 16, jarak: 8) { blok(56, 12); blok(96, 20) }
                    }
                }
                Kad(padding: 20, jarak: 12) {
                    Capsule().fill(tema.surfaceVariant.opacity(0.8)).frame(height: 16)
                    HStack { blok(56, 12); Spacer(); blok(56, 12) }
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(T.teks("hari_memuat"))
    }
}

/// Kad panduan (Panduan web): tiada zon, atau data tidak dapat dimuatkan.
private struct Panduan: View {
    @Environment(Tema.self) private var tema
    let tajuk: String
    let teks: String
    let butang: String?
    let aksi: () -> Void

    var body: some View {
        Kad(padding: 24, jarak: 8) {
            Text(tajuk).paparan(24).accessibilityAddTraits(.isHeader)
            Text(teks).font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurfaceVariant)
            if let butang {
                ButangPil(label: butang, aksi: aksi).padding(.top, 8)
            }
        }
    }
}

/// "Waktu" dalam MYT tanpa AM/PM ("5:52"), seperti `fmt12` satu-pertiga-malam web.
func formatJamRingkas(_ d: Date) -> String {
    let k = kalendarMYT.dateComponents([.hour, .minute], from: d)
    return String(format: "%d:%02d", (k.hour ?? 0) % 12 == 0 ? 12 : (k.hour ?? 0) % 12, k.minute ?? 0)
}

/// Teks dengan kata-kata tertentu diwarnakan dan ditebalkan (span berwarna dalam ayat web).
func teksSorot(_ teks: String, _ sorot: [(kata: String, warna: Color)], tebal: Font.Weight = .medium, terakhir: Bool = false) -> Text {
    var a = AttributedString(teks)
    for (kata, warna) in sorot {
        // `terakhir`: ayat tengah malam bermula dengan "12:00", jadi warnakan kemunculan terakhir.
        if let r = terakhir ? lastRange(a, kata) : a.range(of: kata) {
            a[r].foregroundColor = warna
            a[r].inlinePresentationIntent = nil
            a[r].font = Fon.jakarta(16, tebal == .semibold ? 600 : 500)
        }
    }
    return Text(a)
}

/// Julat kemunculan terakhir `kata` dalam `a` (AttributedString tiada carian ke belakang).
private func lastRange(_ a: AttributedString, _ kata: String) -> Range<AttributedString.Index>? {
    let s = String(a.characters)
    guard let r = s.range(of: kata, options: .backwards),
          let dari = AttributedString.Index(r.lowerBound, within: a),
          let ke = AttributedString.Index(r.upperBound, within: a) else { return nil }
    return dari..<ke
}
