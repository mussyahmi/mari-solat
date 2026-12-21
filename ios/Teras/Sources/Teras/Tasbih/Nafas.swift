import Foundation

public enum FasaNafas: Sendable { case masuk, keluar }

/// Irama nafas istighfar (app/istighfar/page.tsx web): 4 saat tarik, 6 saat hembus. Semua dalam saat.
public enum Nafas {
    public static let masuk = 4.0
    public static let keluar = 6.0
    public static let satu = 10.0

    /// Bilangan nafas bagi satu tempoh (30 atau 60 saat).
    public static func jumlah(tempoh: Double) -> Int { Int(tempoh / satu) }

    private static func dalam(_ berlalu: Double) -> Double {
        let d = berlalu.truncatingRemainder(dividingBy: satu)
        return d < 0 ? d + satu : d
    }

    public static func fasa(_ berlalu: Double) -> FasaNafas { dalam(berlalu) < masuk ? .masuk : .keluar }

    /// Nafas yang sudah lengkap, dihadkan pada `jumlah`.
    public static func selesai(_ berlalu: Double, jumlah: Int) -> Int {
        min(Int(max(berlalu, 0) / satu), jumlah)
    }

    /// Skala bulatan 0.55...1: pelonggaran sinus, naik ketika tarik, turun ketika hembus.
    public static func skala(_ berlalu: Double) -> Double {
        let d = dalam(berlalu)
        let kadar = d < masuk ? d / masuk : 1 - (d - masuk) / keluar
        return 0.55 + 0.45 * (1 - cos(Double.pi * kadar)) / 2
    }
}
