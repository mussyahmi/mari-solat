import Foundation

/// Warna sRGB dengan saluran 0...1 (sudah dikepit). Pemetaan ke `Color` SwiftUI dibuat dalam aplikasi.
public struct RGB: Equatable, Sendable, CustomStringConvertible {
    public let r: Double
    public let g: Double
    public let b: Double

    public init(_ r: Double, _ g: Double, _ b: Double) { self.r = r; self.g = g; self.b = b }

    public var description: String { String(format: "RGB(%.4f, %.4f, %.4f)", r, g, b) }
}

/// OKLCH ke sRGB: OKLab, kemudian sRGB linear, kemudian gamma, dengan setiap saluran dikepit. `h` dalam darjah.
/// Sama dengan android/.../ui/tema/Oklch.kt.
public func oklch(_ l: Double, _ c: Double, _ h: Double) -> RGB {
    let rad = h * .pi / 180
    return oklab(l, c * cos(rad), c * sin(rad))
}

/// Satu warna dalam ruang OKLab, untuk `color-mix(in oklab, ...)` seperti di web.
public struct Lab: Equatable, Sendable {
    public let l: Double
    public let a: Double
    public let b: Double

    public init(_ l: Double, _ a: Double, _ b: Double) { self.l = l; self.a = a; self.b = b }

    /// `peratus` bahagian warna ini, selebihnya `lain`.
    public func campur(_ lain: Lab, _ peratus: Double) -> Lab {
        Lab(l * peratus + lain.l * (1 - peratus),
            a * peratus + lain.a * (1 - peratus),
            b * peratus + lain.b * (1 - peratus))
    }

    public var rgb: RGB { oklab(l, a, b) }
}

public func labDariOklch(_ l: Double, _ c: Double, _ h: Double) -> Lab {
    let rad = h * .pi / 180
    return Lab(l, c * cos(rad), c * sin(rad))
}

public func oklab(_ l: Double, _ a: Double, _ b: Double) -> RGB {
    let l_ = l + 0.3963377774 * a + 0.2158037573 * b
    let m_ = l - 0.1055613458 * a - 0.0638541728 * b
    let s_ = l - 0.0894841775 * a - 1.2914855480 * b
    let lc = l_ * l_ * l_
    let mc = m_ * m_ * m_
    let sc = s_ * s_ * s_
    let r = 4.0767416621 * lc - 3.3077115913 * mc + 0.2309699292 * sc
    let g = -1.2684380046 * lc + 2.6097574011 * mc - 0.3413193965 * sc
    let bl = -0.0041960863 * lc - 0.7034186147 * mc + 1.7076147010 * sc
    return RGB(gamma(r), gamma(g), gamma(bl))
}

private func gamma(_ v: Double) -> Double {
    let x = min(max(v, 0), 1)
    let g = x <= 0.0031308 ? 12.92 * x : 1.055 * pow(x, 1 / 2.4) - 0.055
    return min(max(g, 0), 1)
}
