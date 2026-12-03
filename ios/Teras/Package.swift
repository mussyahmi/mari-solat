// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "Teras",
    platforms: [.iOS(.v17), .macOS(.v14)],
    products: [.library(name: "Teras", targets: ["Teras"])],
    targets: [
        .target(name: "Teras"),
        .testTarget(
            name: "TerasTests",
            dependencies: ["Teras"],
            resources: [.copy("Resources")]
        ),
    ],
    swiftLanguageModes: [.v5]
)
