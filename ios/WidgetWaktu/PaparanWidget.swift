import SwiftUI
import Teras
import WidgetKit

/// Satu entri timeline: isi pada `date` dan tetapan rupa pada masa timeline dibina.
struct EntriWaktu: TimelineEntry {
    let date: Date
    /// Nil = tiada zon atau tiada data di cakera.
    let isi: IsiWidget?
    let bahasa: String
    let aksen: String
    /// Nil = ikut mod sistem (`colorScheme` widget).
    let gelap: Bool?
    /// Zon sudah dipilih; menentukan teks apabila `isi` nil.
    var adaZon = false
    /// Nama zon (daerah) untuk baris lokasi; nil = tiada baris.
    var namaZon: String? = nil
}

/// Pautan yang dibuka apabila widget diketik: tab Hari ini.
let URL_HARI_INI = URL(string: "marisolat://hari-ini")!

private func warna(_ c: RGB) -> Color { Color(.sRGB, red: c.r, green: c.g, blue: c.b) }

/// "1:06 PM" dalam MYT, sama dengan skrin Hari ini dan web.
private func jam(_ d: Date, ampm: Bool = true) -> String {
    let f = DateFormatter()
    f.locale = Locale(identifier: "en_US_POSIX")
    f.timeZone = MYT
    f.dateFormat = ampm ? "h:mm a" : "h:mm"
    return f.string(from: d)
}

/**
 * Port Kandungan WidgetWaktu.kt: nama waktu seterusnya dalam warna waktunya, baki masa (pemasa
 * sistem, jadi ia berdetik tanpa entri baharu), masa, dan (sederhana) lima waktu fardu hari itu.
 */
struct PaparanWidget: View {
    let e: EntriWaktu
    let keluarga: WidgetFamily
    let skemaSistem: ColorScheme

    var body: some View {
        let w = warnaWidget(aksen: e.aksen, gelap: e.gelap ?? (skemaSistem == .dark))
        Group {
            if let isi = e.isi {
                if keluarga == .systemMedium { sederhana(isi, w) } else { kecil(isi, w) }
            } else {
                Text(e.adaZon ? TeksWidget.kemasKini(bahasa: e.bahasa) : TeksWidget.pilihZon(bahasa: e.bahasa))
                    .font(.system(size: 14, weight: .medium))
                    .foregroundStyle(warna(w.teks))
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            }
        }
        .environment(\.colorScheme, (e.gelap ?? (skemaSistem == .dark)) ? .dark : .light)
    }

    private func baki(_ isi: IsiWidget, _ w: WarnaWidget, saiz: CGFloat) -> some View {
        (Text(TeksWidget.dalam(bahasa: e.bahasa) + " ")
            + Text(timerInterval: e.date...max(e.date, isi.masa), countsDown: true))
            .font(.system(size: saiz, weight: .medium).monospacedDigit())
            .foregroundStyle(warna(w.redup))
            .lineLimit(1)
    }

    /// Baris lokasi: pin + nama zon, redup, dipotong dengan "…" jika panjang.
    @ViewBuilder
    private func lokasi(_ w: WarnaWidget) -> some View {
        if let z = e.namaZon, !z.isEmpty {
            HStack(spacing: 3) {
                Image(systemName: "mappin").font(.system(size: 10, weight: .semibold))
                Text(z).font(.system(size: 11, weight: .medium)).lineLimit(1).truncationMode(.tail)
            }
            .foregroundStyle(warna(w.redup))
        }
    }

    private func cip(_ waktu: Waktu, _ w: WarnaWidget) -> some View {
        let i = indeksWaktu(waktu)
        return HStack(spacing: 5) {
            Circle().fill(warna(w.w[i])).frame(width: 7, height: 7)
            Text(TeksAzan.nama(waktu)).font(.system(size: 14, weight: .bold))
        }
        .foregroundStyle(warna(w.w[i]))
        .padding(.horizontal, 10).padding(.vertical, 5)
        .background(warna(w.lembut[i]), in: Capsule())
    }

    private func kecil(_ isi: IsiWidget, _ w: WarnaWidget) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            cip(isi.waktu, w)
            Spacer(minLength: 4)
            Text(jam(isi.masa))
                .font(.system(size: 30, weight: .bold, design: .rounded))
                .foregroundStyle(warna(w.teks))
                .lineLimit(1).minimumScaleFactor(0.7)
            baki(isi, w, saiz: 13)
            lokasi(w).padding(.top, 2)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }

    private func sederhana(_ isi: IsiWidget, _ w: WarnaWidget) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .center) {
                cip(isi.waktu, w)
                // Teks pemasa minta lebar yang sangat besar; .fixedSize() menolak susun atur keluar
                // dan widget sederhana jadi kosong. Biar ia isi baki ruang, rata kanan.
                baki(isi, w, saiz: 13)
                    .multilineTextAlignment(.trailing)
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    .padding(.leading, 8)
            }
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text(jam(isi.masa))
                    .font(.system(size: 30, weight: .bold, design: .rounded))
                    .foregroundStyle(warna(w.teks))
                    .lineLimit(1)
                    .layoutPriority(1)
                lokasi(w).frame(maxWidth: .infinity, alignment: .trailing)
            }
            .padding(.top, 4)
            Spacer(minLength: 6)
            HStack(spacing: 4) {
                ForEach(isi.senarai, id: \.waktu) { s in
                    let aktif = s.waktu == isi.disorot
                    let i = indeksWaktu(s.waktu)
                    VStack(spacing: 2) {
                        HStack(spacing: 3) {
                            Circle().fill(warna(w.w[i])).frame(width: 6, height: 6)
                            Text(TeksAzan.nama(s.waktu))
                                .font(.system(size: 11, weight: aktif ? .bold : .regular))
                                .foregroundStyle(warna(aktif ? w.w[i] : w.redup))
                                .lineLimit(1).minimumScaleFactor(0.8)
                        }
                        Text(jam(s.masa, ampm: false))
                            .font(.system(size: 13, weight: .bold).monospacedDigit())
                            .foregroundStyle(warna(aktif ? w.w[i] : w.teks))
                            .lineLimit(1)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 6)
                    .background(aktif ? warna(w.lembut[i]) : .clear, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }
}

/// Latar kad widget: warna `kad` tema (bukan bahan sistem), ikut aksen dan mod.
func latarWidget(_ e: EntriWaktu, skemaSistem: ColorScheme) -> Color {
    warna(warnaWidget(aksen: e.aksen, gelap: e.gelap ?? (skemaSistem == .dark)).kad)
}
