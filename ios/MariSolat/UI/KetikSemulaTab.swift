import SwiftUI
import UIKit

/// Mengesan ketikan sebenar pada butang tab yang SUDAH dipilih (ketik semula), yang tidak
/// dilaporkan dengan boleh dipercayai oleh `TabView(selection:)`: binding pilihan kadang-kadang
/// tidak dipanggil untuk ketik semula, dan kadang-kadang dipanggil semasa lukis semula tanpa
/// sebarang ketikan (pepijat 7 Dis 2026: Peringatan tertutup sendiri sebaik dibuka).
///
/// Pengecam ketikan dipasang pada `UITabBar` sistem dengan `cancelsTouchesInView = false`,
/// jadi bar tab berfungsi seperti biasa. Tab yang dipilih dirakam ketika jari MULA menyentuh
/// (sebelum SwiftUI menukar pilihan), supaya beralih ke tab lain tidak dikira ketik semula.
struct KetikSemulaTab: UIViewRepresentable {
    /// Indeks tab yang dipilih sekarang (dibaca ketika sentuhan bermula).
    var dipilih: Int
    var bilangan: Int
    var onKetikSemula: (Int) -> Void

    func makeUIView(context: Context) -> Pemasang {
        let v = Pemasang()
        v.isUserInteractionEnabled = false
        return v
    }

    func updateUIView(_ v: Pemasang, context: Context) {
        v.dipilih = dipilih
        v.bilangan = bilangan
        v.onKetikSemula = onKetikSemula
    }

    final class Pemasang: UIView, UIGestureRecognizerDelegate {
        var dipilih = 0
        var bilangan = 1
        var onKetikSemula: (Int) -> Void = { _ in }
        private weak var bar: UITabBar?
        private var dipilihSemasaMula = -1

        override func didMoveToWindow() {
            super.didMoveToWindow()
            pasang(cubaan: 0)
        }

        /// TabView membina bar tabnya selepas paparan ini masuk tetingkap: cuba beberapa kali.
        private func pasang(cubaan: Int) {
            guard bar == nil, let w = window else { return }
            if let b = Self.cariBar(dalam: w) {
                let g = UITapGestureRecognizer(target: self, action: #selector(diketik(_:)))
                g.cancelsTouchesInView = false
                g.delaysTouchesBegan = false
                g.delaysTouchesEnded = false
                g.delegate = self
                b.addGestureRecognizer(g)
                bar = b
            } else if cubaan < 20 {
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.25) { [weak self] in
                    self?.pasang(cubaan: cubaan + 1)
                }
            }
        }

        func gestureRecognizer(_ g: UIGestureRecognizer, shouldReceive t: UITouch) -> Bool {
            dipilihSemasaMula = dipilih
            return true
        }

        func gestureRecognizer(_ g: UIGestureRecognizer,
                               shouldRecognizeSimultaneouslyWith o: UIGestureRecognizer) -> Bool { true }

        @objc private func diketik(_ g: UITapGestureRecognizer) {
            guard let b = bar, g.state == .ended else { return }
            let i = Self.indeks(dalam: b, titik: g.location(in: b), bilangan: bilangan)
            if i >= 0, i == dipilihSemasaMula { onKetikSemula(i) }
        }

        private static func cariBar(dalam v: UIView) -> UITabBar? {
            if let b = v as? UITabBar, !b.isHidden { return b }
            for s in v.subviews { if let b = cariBar(dalam: s) { return b } }
            return nil
        }

        /// Butang tab disusun dari kiri; jika butang tidak dapat dikenal pasti, bahagi lebar bar.
        static func indeks(dalam b: UITabBar, titik p: CGPoint, bilangan n: Int) -> Int {
            var butang: [CGRect] = []
            func kumpul(_ v: UIView) {
                for s in v.subviews {
                    if s is UIControl, s.bounds.width > 20, s.bounds.height > 20 {
                        butang.append(s.convert(s.bounds, to: b))
                    } else { kumpul(s) }
                }
            }
            kumpul(b)
            butang.sort { $0.minX < $1.minX }
            if butang.count == n {
                return butang.firstIndex { $0.minX <= p.x && p.x <= $0.maxX } ?? -1
            }
            guard n > 0, b.bounds.width > 0 else { return -1 }
            return min(n - 1, max(0, Int(p.x / (b.bounds.width / CGFloat(n)))))
        }
    }
}
