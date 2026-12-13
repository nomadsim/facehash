// swift-tools-version: 5.9
import PackageDescription

// SwiftUI reference renderer for Facehash. It consumes the flat `FacehashRenderModel` of the
// `FacehashCore` XCFramework, which you build first:
//
//     ./gradlew :facehash-core:assembleFacehashCoreReleaseXCFramework
//
// The binary target below points at that local build output. To vend the package from a URL,
// zip the XCFramework and replace `path:` with `url:` and `checksum:` (`swift package compute-checksum`).
let package = Package(
    name: "FacehashSwiftUI",
    platforms: [.iOS(.v17)],
    products: [
        .library(name: "FacehashSwiftUI", targets: ["FacehashSwiftUI"])
    ],
    targets: [
        .binaryTarget(
            name: "FacehashCore",
            path: "facehash-core/build/XCFrameworks/release/FacehashCore.xcframework"
        ),
        .target(
            name: "FacehashSwiftUI",
            dependencies: ["FacehashCore"],
            path: "swift/Sources/FacehashSwiftUI"
        )
    ]
)
