#if canImport(FacehashCore)
import FacehashCore
#else
import ComposeApp
#endif
import CoreGraphics
import Foundation
import SwiftUI

// Pure helpers for FacehashView: colours and path conversion.

/// Background style of a `FacehashView`.
enum FacehashVariant {
    /// Adds a soft white radial highlight over the background.
    case gradient
    /// Plain background colour.
    case solid
}

enum FacehashDefaults {
    /// Default background palette, built from the shared ARGB values.
    static let colors: [Color] = FacehashPalette.shared.DEFAULT_COLORS_ARGB.map { color(argb: $0.int64Value) }
}

/// Creates a colour from a 0xAARRGGBB value.
private func color(argb: Int64) -> Color {
    let value = UInt32(truncatingIfNeeded: argb)
    return Color(
        .sRGB,
        red: Double((value >> 16) & 0xFF) / 255,
        green: Double((value >> 8) & 0xFF) / 255,
        blue: Double(value & 0xFF) / 255,
        opacity: Double((value >> 24) & 0xFF) / 255
    )
}

// MARK: - Path conversion

/// Converts one sub-path worth of commands to a SwiftUI `Path`.
private func facehashPath(from commands: [PathCommand]) -> Path {
    var path = Path()
    for command in commands {
        if let move = command as? PathCommand.MoveTo {
            path.move(to: CGPoint(x: CGFloat(move.x), y: CGFloat(move.y)))
        } else if let line = command as? PathCommand.LineTo {
            path.addLine(to: CGPoint(x: CGFloat(line.x), y: CGFloat(line.y)))
        } else if let cubic = command as? PathCommand.CubicTo {
            path.addCurve(
                to: CGPoint(x: CGFloat(cubic.x), y: CGFloat(cubic.y)),
                control1: CGPoint(x: CGFloat(cubic.x1), y: CGFloat(cubic.y1)),
                control2: CGPoint(x: CGFloat(cubic.x2), y: CGFloat(cubic.y2))
            )
        } else if command is PathCommand.Close {
            path.closeSubpath()
        }
    }
    return path
}

/// Eye shapes of one face type, converted once and cached.
struct FacehashEyePaths {
    let left: [Path]
    let right: [Path]
    let leftCenter: CGPoint
    let rightCenter: CGPoint

    private static let byFaceType: [String: FacehashEyePaths] = {
        var result: [String: FacehashEyePaths] = [:]
        for type in FaceType.entries {
            let geometry = FaceGeometryKt.faceGeometry(faceType: type)
            result[type.name] = FacehashEyePaths(
                left: geometry.leftEyeCommands.map(facehashPath(from:)),
                right: geometry.rightEyeCommands.map(facehashPath(from:)),
                leftCenter: CGPoint(x: CGFloat(geometry.leftEyeBounds.centerX), y: CGFloat(geometry.leftEyeBounds.centerY)),
                rightCenter: CGPoint(x: CGFloat(geometry.rightEyeBounds.centerX), y: CGFloat(geometry.rightEyeBounds.centerY))
            )
        }
        return result
    }()

    static func forFaceType(_ type: FaceType) -> FacehashEyePaths {
        byFaceType[type.name]!
    }
}
