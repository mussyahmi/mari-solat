import SwiftUI
import Teras
import UIKit

/// ilmu.json dimuat sekali daripada bundle (sumber: lib/ilmu.ts web).
enum MuatIlmu {
    static let kongsi: Ilmu? = {
        guard let url = Bundle.main.url(forResource: "ilmu", withExtension: "json"),
              let data = try? Data(contentsOf: url) else { return nil }
        return try? Ilmu.nyahkod(data)
    }()
}

/// Rangka bersama empat halaman Ilmu: butang kembali, tajuk dan lede, kandungan; leret dari
/// tepi kiri untuk kembali (seperti PeringatanSkrin).
private struct RangkaIlmu<Isi: View>: View {
    @Environment(Tema.self) private var tema
    let tajuk: String
    let lede: String
    let onTutup: () -> Void
    @ViewBuilder var isi: () -> Isi

    var body: some View {
        SkrolTab {
            VStack(alignment: .leading, spacing: 16) {
                Button(action: onTutup) {
                    HStack(spacing: 4) {
                        Image(systemName: "chevron.left").font(.system(size: 14, weight: .semibold))
                        Text(T.teks("tab_lagi")).font(Fon.jakarta(14, 600))
                    }
                    .foregroundStyle(tema.primary)
                    .kawasanSentuh()
                }
                .buttonStyle(.plain)
                TajukHalaman(tajuk: tajuk, lede: lede)
                    .padding(.bottom, -16)
                isi()
            }
        }
        .simultaneousGesture(
            DragGesture(minimumDistance: 20).onEnded { g in
                if g.startLocation.x < 32 && g.translation.width > 80 && abs(g.translation.height) < 60 { onTutup() }
            }
        )
    }
}

/// Cip nombor berwarna (`angka-paparan` web, size-10, rounded-2xl) dengan warna palet ke-`i`.
private struct CipNombor: View {
    let n: Int
    var body: some View {
        let i = (n - 1) % 6
        Text(verbatim: "\(n)")
            .angkaPaparan(18)
            .foregroundStyle(Palet.w[i])
            .frame(width: 40, height: 40)
            .background(Palet.lembut[i], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .accessibilityHidden(true)
    }
}

/// Baris dalam kad berbaris: pemisah nipis antara baris (divide-y web).
private struct SenaraiBerbaris<Isi: View>: View {
    @Environment(Tema.self) private var tema
    let bilangan: Int
    @ViewBuilder var baris: (Int) -> Isi
    var body: some View {
        Kad(padding: 0) {
            ForEach(0..<bilangan, id: \.self) { i in
                if i > 0 { Rectangle().fill(tema.warnaSempadan).frame(height: 1).padding(.horizontal, 16) }
                baris(i).padding(.horizontal, 16).padding(.vertical, 16)
            }
        }
    }
}

// MARK: Rukun Solat

struct RukunSkrin: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void
    @State private var tapis = "all"

    var body: some View {
        if let h = MuatIlmu.kongsi?.rukun.untuk(T.bahasa) {
            RangkaIlmu(tajuk: h.tajuk, lede: h.lede, onTutup: onTutup) {
                PilSegmen(pilihan: [("all", h.semua), ("fi'li", "Fi'li"), ("qauli", "Qauli"), ("qalbi", "Qalbi")],
                          terpilih: tapis) { tapis = $0 }
                let nampak = h.senarai.enumerated().filter { tapis == "all" || $0.element.type == tapis }
                SenaraiBerbaris(bilangan: nampak.count) { k in
                    let (no, item) = nampak[k]
                    HStack(alignment: .top, spacing: 16) {
                        CipNombor(n: no + 1)
                        VStack(alignment: .leading, spacing: 8) {
                            // Bintang tama'ninah: superskrip malap, dibaca oleh nota kaki di bawah.
                            (Text(item.name).font(Fon.jakarta(18, 500)).foregroundStyle(tema.onSurface)
                             + (item.note == nil ? Text(verbatim: "") : Text(verbatim: "*").font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant).baselineOffset(6)))
                            lencanaJenis(item.type)
                        }
                        .padding(.top, 6)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .accessibilityElement(children: .combine)
                }
                Text(h.notaTamaninah)
                    .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                    .padding(.horizontal, 4)
            }
        } else {
            // ilmu.json gagal dimuat: kekalkan butang kembali dan leret kembali.
            RangkaIlmu(tajuk: "", lede: "", onTutup: onTutup) { EmptyView() }
        }
    }

    /// Pil lembut + maksud (RukunLabel web): fi'li w6, qauli w5, qalbi w4.
    private func lencanaJenis(_ jenis: String) -> some View {
        let i = jenis == "fi'li" ? 5 : jenis == "qauli" ? 4 : 3
        let nama = jenis == "fi'li" ? "Fi'li" : jenis == "qauli" ? "Qauli" : "Qalbi"
        let maksud: String
        switch jenis {
        case "fi'li": maksud = T.teks("ilmu_fili_huraian")
        case "qauli": maksud = T.teks("ilmu_qauli_huraian")
        default: maksud = T.teks("ilmu_qalbi_huraian")
        }
        return Alir(jarak: 8, jarakBaris: 4) {
            Text(nama).font(Fon.jakarta(12, 600)).foregroundStyle(Palet.w[i])
                .padding(.horizontal, 10).padding(.vertical, 2)
                .background(Palet.lembut[i], in: Capsule())
            Text(maksud).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
        }
    }
}

// MARK: Syarat Wajib

struct SyaratWajibSkrin: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void

    var body: some View {
        if let h = MuatIlmu.kongsi?.syaratWajib.untuk(T.bahasa) {
            RangkaIlmu(tajuk: h.tajuk, lede: h.lede, onTutup: onTutup) {
                SenaraiBerbaris(bilangan: h.senarai.count) { k in
                    let item = h.senarai[k]
                    HStack(alignment: .top, spacing: 16) {
                        CipNombor(n: k + 1)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(item.name).font(Fon.jakarta(18, 500)).foregroundStyle(tema.onSurface)
                            if let n = item.note {
                                Text(n).font(Fon.badan).lineSpacing(4).foregroundStyle(tema.onSurfaceVariant)
                            }
                        }
                        .padding(.top, 6)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .accessibilityElement(children: .combine)
                }
                VStack(alignment: .leading, spacing: 16) {
                    Text(h.tonton).paparan(24).accessibilityAddTraits(.isHeader)
                    // Video dibuka di luar aplikasi (YouTube atau pelayar), bukan dibenamkan.
                    Kad(padding: 16, onClick: {
                        if let u = URL(string: URL_VIDEO_SYARAT_WAJIB) { UIApplication.shared.open(u) }
                    }) {
                        HStack(spacing: 12) {
                            CipIkon("play.fill", i: 4)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(h.tajukVideo).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                                Text(T.teks("ilmu_buka_video")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            Image(systemName: "arrow.up.right.square").font(.system(size: 15))
                                .foregroundStyle(tema.onSurfaceVariant).accessibilityHidden(true)
                        }
                    }
                    .accessibilityAddTraits(.isLink)
                }
                .padding(.top, 24)
            }
        } else {
            // ilmu.json gagal dimuat: kekalkan butang kembali dan leret kembali.
            RangkaIlmu(tajuk: "", lede: "", onTutup: onTutup) { EmptyView() }
        }
    }
}

// MARK: Syarat Sah

struct SyaratSahSkrin: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void

    var body: some View {
        if let h = MuatIlmu.kongsi?.syaratSah.untuk(T.bahasa) {
            RangkaIlmu(tajuk: h.tajuk, lede: h.lede, onTutup: onTutup) {
                VStack(spacing: 16) {
                    ForEach(Array(h.senarai.enumerated()), id: \.offset) { i, item in
                        Kad {
                            HStack(alignment: .top, spacing: 16) {
                                CipNombor(n: i + 1)
                                VStack(alignment: .leading, spacing: 6) {
                                    Text(item.name).font(Fon.jakarta(18, 500)).foregroundStyle(tema.onSurface)
                                    Text(item.desc).font(Fon.badan).lineSpacing(4).foregroundStyle(tema.onSurfaceVariant)
                                    if let q = item.quote {
                                        // Dalil dalam blok berwarna lembut sepadan dengan nombornya.
                                        VStack(alignment: .leading, spacing: 6) {
                                            Text(q.text).font(Fon.jakartaCondong(14)).lineSpacing(4)
                                                .foregroundStyle(tema.onSurface.opacity(0.8))
                                            Text(q.source).font(Fon.jakarta(12, 500)).foregroundStyle(Palet.w[i % 6])
                                        }
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                        .padding(.horizontal, 16).padding(.vertical, 12)
                                        .background(Palet.lembut[i % 6], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                                        .padding(.top, 10)
                                    }
                                }
                                .padding(.top, 6)
                                .frame(maxWidth: .infinity, alignment: .leading)
                            }
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                // Kotak amaran "jika sedar selepas bersolat" (bg-amaran-lembut web).
                VStack(alignment: .leading, spacing: 12) {
                    Text(h.selepasTajuk).paparan(24).foregroundStyle(WarnaAmaran.teks)
                        .accessibilityAddTraits(.isHeader)
                    Text(h.selepasIsi).font(Fon.badan).lineSpacing(5).foregroundStyle(tema.onSurface.opacity(0.8))
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(20)
                .background(WarnaAmaran.lembut, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
                .padding(.top, 8)
            }
        } else {
            // ilmu.json gagal dimuat: kekalkan butang kembali dan leret kembali.
            RangkaIlmu(tajuk: "", lede: "", onTutup: onTutup) { EmptyView() }
        }
    }
}

// MARK: Pembatal Solat

struct PembatalSkrin: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void

    var body: some View {
        if let h = MuatIlmu.kongsi?.pembatal.untuk(T.bahasa) {
            RangkaIlmu(tajuk: h.tajuk, lede: h.lede, onTutup: onTutup) {
                // Senarai perkara, bukan urutan: tanda silang, bukan nombor (seperti web).
                SenaraiBerbaris(bilangan: h.senarai.count) { k in
                    HStack(alignment: .top, spacing: 16) {
                        Image(systemName: "xmark").font(.system(size: 17, weight: .semibold))
                            .foregroundStyle(Palet.w[k % 6])
                            .frame(width: 40, height: 40)
                            .background(Palet.lembut[k % 6], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                            .accessibilityHidden(true)
                        Text(h.senarai[k]).font(Fon.jakarta(18)).lineSpacing(3).foregroundStyle(tema.onSurface)
                            .padding(.top, 6)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .accessibilityElement(children: .combine)
                }
            }
        } else {
            // ilmu.json gagal dimuat: kekalkan butang kembali dan leret kembali.
            RangkaIlmu(tajuk: "", lede: "", onTutup: onTutup) { EmptyView() }
        }
    }
}
