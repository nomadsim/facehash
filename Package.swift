// swift-tools-version: 5.9
import PackageDescription

// SwiftUI reference renderer for Facehash. It consumes the flat `FacehashRenderModel` of the
// `FacehashCore` XCFramework.
//
// On release tags the workflow rewrites `facehashCoreSource` to the URL and checksum of the
// `FacehashCore.xcframework.zip` attached to that GitHub release, so
// `.package(url: "https://github.com/nomadsim/facehash", from: "2.2.0")` just works.
//
// Everywhere else (`main`, branches) it stays `.local` and points at your own build output:
//
//     ./gradlew :facehash-core:assembleFacehashCoreReleaseXCFramework
enum FacehashCoreSource {
    case local
    case remote(url: String, checksum: String)
}

// RELEASE-CI: rewritten by .github/workflows/publish.yml. Keep on a single line.
let facehashCoreSource: FacehashCoreSource = .remote(url: "https://github.com/nomadsim/facehash/releases/download/v2.2.0/FacehashCore.xcframework.zip", checksum: "3a049995eb4cee66b45d62bbd8fdc47ece6577658ac41649c8c94d0da8341fc2")

let facehashCoreTarget: Target
switch facehashCoreSource {
case .local:
    facehashCoreTarget = .binaryTarget(
        name: "FacehashCore",
        path: "facehash-core/build/XCFrameworks/release/FacehashCore.xcframework"
    )
case let .remote(url, checksum):
    facehashCoreTarget = .binaryTarget(name: "FacehashCore", url: url, checksum: checksum)
}

let package = Package(
    name: "FacehashSwiftUI",
    platforms: [.iOS(.v17)],
    products: [
        .library(name: "FacehashSwiftUI", targets: ["FacehashSwiftUI"]),
        .library(name: "FacehashCore", targets: ["FacehashCore"])
    ],
    targets: [
        facehashCoreTarget,
        .target(
            name: "FacehashSwiftUI",
            dependencies: ["FacehashCore"],
            path: "swift/Sources/FacehashSwiftUI"
        )
    ]
)
