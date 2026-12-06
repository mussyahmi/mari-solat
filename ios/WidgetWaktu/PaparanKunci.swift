import SwiftUI
import Teras
import WidgetKit

/// "4:29 PM" / "4:29" dalam MYT.
private func jamKunci(_ d: Date, ampm: Bool) -> String {
    let f = DateFormatter()
    f.locale = Locale(identifier: "en_US_POSIX")
    f.timeZone = MYT
    f.dateFormat = ampm ? "h:mm a" : "h:mm"
    return f.string(from: d)
}

/**
 * Widget skrin kunci (aksesori). Sistem melukisnya satu warna (vibrant), jadi tiada warna waktu:
 * susunan dan pemberat huruf sahaja yang membezakan. Isi sama dengan widget skrin utama:
 * waktu seterusnya, masanya, baki masa yang berdetik, dan zon.
 */
struct PaparanKunci: View {
    let e: EntriWaktu
    let keluarga: WidgetFamily

    var body: some View {
        if let isi = e.isi {
            switch keluarga {
            case .accessoryInline: sebaris(isi)
            case .accessoryCircular: bulat(isi)
            default: segiEmpat(isi)
            }
        } else {
            Text(e.adaZon ? TeksWidget.kemasKini(bahasa: e.bahasa) : TeksWidget.pilihZon(bahasa: e.bahasa))
                .font(.system(size: 12, weight: .medium))
                .minimumScaleFactor(0.7)
        }
    }

    private func baki(_ isi: IsiWidget) -> Text {
        Text(TeksWidget.dalam(bahasa: e.bahasa) + " ")
            + Text(timerInterval: e.date...max(e.date, isi.masa), countsDown: true)
    }

    /// Di atas jam: "Asar 4:29 PM".
    private func sebaris(_ isi: IsiWidget) -> some View {
        Text("\(Image(systemName: "moon.stars.fill")) \(TeksAzan.nama(isi.waktu)) \(jamKunci(isi.masa, ampm: true))")
    }

    /// Bulatan: nama waktu kecil di atas, masa besar di bawah.
    private func bulat(_ isi: IsiWidget) -> some View {
        ZStack {
            AccessoryWidgetBackground()
            VStack(spacing: 0) {
                Text(TeksAzan.nama(isi.waktu))
                    .font(.system(size: 11, weight: .semibold))
                    .lineLimit(1).minimumScaleFactor(0.6)
                    .widgetAccentable()
                Text(jamKunci(isi.masa, ampm: false))
                    .font(.system(size: 17, weight: .bold, design: .rounded).monospacedDigit())
                    .lineLimit(1).minimumScaleFactor(0.6)
            }
            .padding(.horizontal, 4)
        }
    }

    /// Segi empat: "Asar 4:29 PM", baki yang berdetik, dan zon.
    private func segiEmpat(_ isi: IsiWidget) -> some View {
        VStack(alignment: .leading, spacing: 1) {
            HStack(spacing: 4) {
                Text(TeksAzan.nama(isi.waktu)).font(.system(size: 15, weight: .bold)).widgetAccentable()
                Text(jamKunci(isi.masa, ampm: true)).font(.system(size: 15, weight: .bold, design: .rounded))
            }
            .lineLimit(1)
            baki(isi)
                .font(.system(size: 13, weight: .medium).monospacedDigit())
                .lineLimit(1)
            if let z = e.namaZon, !z.isEmpty {
                Text("\(Image(systemName: "mappin")) \(z)")
                    .font(.system(size: 12))
                    .lineLimit(1)
                    .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
