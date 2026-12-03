import SwiftUI

/// Tanda MariSolat: mihrab di atas kecerunan "Sky" yang tetap (#38bdf8 → #818cf8 → #e879f9),
/// tidak mengikut tema. Lukisan sama dengan components/Logo.tsx (kotak 64 x 64).
struct Logo: View {
    var saiz: CGFloat = 40

    var body: some View {
        Canvas { ctx, size in
            ctx.scaleBy(x: size.width / 64, y: size.height / 64)
            Logo.lukis(&ctx)
        }
        .frame(width: saiz, height: saiz)
        .accessibilityElement()
        .accessibilityLabel(T.teks("logo_desc"))
        .accessibilityAddTraits(.isImage)
    }

    private static func hex(_ v: UInt32, _ a: Double = 1) -> Color {
        Color(.sRGB, red: Double(v >> 16 & 0xFF) / 255, green: Double(v >> 8 & 0xFF) / 255,
              blue: Double(v & 0xFF) / 255, opacity: a)
    }

    private static func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x, y: y) }

    /// Lukis dalam ruang 64 x 64.
    static func lukis(_ ctx: inout GraphicsContext) {
        let jubin = Path(roundedRect: CGRect(x: 0, y: 0, width: 64, height: 64), cornerRadius: 15, style: .circular)
        ctx.fill(jubin, with: .linearGradient(
            Gradient(stops: [.init(color: hex(0x38BDF8), location: 0), .init(color: hex(0x818CF8), location: 0.55),
                             .init(color: hex(0xE879F9), location: 1)]),
            startPoint: p(0, 0), endPoint: p(64, 64)))

        var gerbang = Path()
        gerbang.move(to: p(14, 56)); gerbang.addLine(to: p(14, 30))
        gerbang.addQuadCurve(to: p(32, 7), control: p(14, 15))
        gerbang.addQuadCurve(to: p(50, 30), control: p(50, 15))
        gerbang.addLine(to: p(50, 56))
        ctx.stroke(gerbang, with: .color(.white.opacity(0.95)), style: StrokeStyle(lineWidth: 2.6, lineCap: .round))

        var dalam = Path()
        dalam.move(to: p(19, 56)); dalam.addLine(to: p(19, 31))
        dalam.addQuadCurve(to: p(32, 13), control: p(19, 19.5))
        dalam.addQuadCurve(to: p(45, 31), control: p(45, 19.5))
        dalam.addLine(to: p(45, 56)); dalam.closeSubpath()
        ctx.fill(dalam, with: .color(.white.opacity(0.16)))

        // Bulan sabit: bulatan (31, 25) r 7.4 tolak bulatan (35.4, 21.4) r 5.6.
        let bulan = Path(ellipseIn: CGRect(x: 31 - 7.4, y: 25 - 7.4, width: 14.8, height: 14.8))
            .subtracting(Path(ellipseIn: CGRect(x: 35.4 - 5.6, y: 21.4 - 5.6, width: 11.2, height: 11.2)))
        ctx.fill(bulan, with: .color(.white))

        var bintang = Path()
        var t = p(37.6, 15.6)
        bintang.move(to: t)
        for (dx, dy) in [(1, 2.3), (2.3, 1), (-2.3, 1), (-1, 2.3), (-1, -2.3), (-2.3, -1), (2.3, -1)] as [(CGFloat, CGFloat)] {
            t = p(t.x + dx, t.y + dy); bintang.addLine(to: t)
        }
        bintang.closeSubpath()
        let kb = bintang.boundingRect
        ctx.fill(bintang, with: .linearGradient(Gradient(colors: [hex(0xFFF3C4), hex(0xFFC94A)]),
                                                 startPoint: kb.origin, endPoint: p(kb.maxX, kb.maxY)))

        var kubah = Path()
        kubah.move(to: p(32, 36))
        kubah.addCurve(to: p(24, 45.5), control1: p(27, 39), control2: p(24, 41.5))
        kubah.addCurve(to: p(26, 49), control1: p(24, 47.5), control2: p(25, 48.6))
        kubah.addLine(to: p(38, 49))
        kubah.addCurve(to: p(40, 45.5), control1: p(39, 48.6), control2: p(40, 47.5))
        kubah.addCurve(to: p(32, 36), control1: p(40, 41.5), control2: p(37, 39))
        kubah.closeSubpath()
        ctx.fill(kubah, with: .color(.white))

        ctx.fill(Path(roundedRect: CGRect(x: 23.5, y: 49, width: 17, height: 7), cornerRadius: 1.2),
                 with: .color(.white.opacity(0.9)))

        var pintu = Path()
        pintu.move(to: p(30, 56)); pintu.addLine(to: p(30, 52.6))
        pintu.addRelativeArc(center: p(32, 52.6), radius: 2, startAngle: .degrees(180), delta: .degrees(180))
        pintu.addLine(to: p(34, 56)); pintu.closeSubpath()
        ctx.fill(pintu, with: .color(hex(0x818CF8)))
    }
}
