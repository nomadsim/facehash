#if canImport(FacehashCore)
import FacehashCore
#else
import ComposeApp
#endif
import CoreGraphics
import Foundation
import SwiftUI

// Helpers for FacehashView: options, colours and conversion of the flat render model to SwiftUI.

/// Background style of a `FacehashView`.
public enum FacehashVariant {
    /// Adds a soft white radial highlight over the background.
    case gradient
    /// Plain background colour.
    case solid
}

/// What a pointer does to an interactive `FacehashView`.
public enum FacehashInteraction {
    /// The face looks straight ahead while hovered (iPad pointer) or pressed.
    case hover
    /// The face looks toward a touch on it, follows it while it moves, and springs back on release.
    /// Touches are only observed (see `FacehashTouchTracker`), so scrolling and taps keep working.
    case lookAtTouch
}

public enum FacehashDefaults {
    /// Default background palette, built from the shared ARGB values.
    public static let colors: [Color] = FacehashPalette.shared.DEFAULT_COLORS_ARGB.map { color(argb: $0.int64Value) }
}

/// Creates a colour from a 0xAARRGGBB value.
func color(argb: Int64) -> Color {
    let value = UInt32(truncatingIfNeeded: argb)
    return Color(
        .sRGB,
        red: Double((value >> 16) & 0xFF) / 255,
        green: Double((value >> 8) & 0xFF) / 255,
        blue: Double(value & 0xFF) / 255,
        opacity: Double((value >> 24) & 0xFF) / 255
    )
}

/// A rotation as plain doubles, so SwiftUI can animate it. x tips up, y turns right, both in [-1, 1].
struct FacehashLook: Equatable {
    var x: CGFloat
    var y: CGFloat

    init(x: CGFloat, y: CGFloat) {
        self.x = x
        self.y = y
    }

    init(_ rotation: FacehashRotation) {
        self.init(x: CGFloat(rotation.x), y: CGFloat(rotation.y))
    }

    static let front = FacehashLook(x: 0, y: 0)

    /// Where the face looks when pointing at `point`, in fractions of the avatar side.
    static func lookAt(_ point: CGPoint) -> FacehashLook {
        FacehashLook(FacehashRotation.companion.lookAt(x: Float(point.x), y: Float(point.y)))
    }
}

// MARK: - Render model to SwiftUI

extension FacehashRenderModel {
    var leftTransform: CGAffineTransform {
        CGAffineTransform(
            a: CGFloat(leftEyeA), b: CGFloat(leftEyeB), c: CGFloat(leftEyeC),
            d: CGFloat(leftEyeD), tx: CGFloat(leftEyeTx), ty: CGFloat(leftEyeTy)
        )
    }

    var rightTransform: CGAffineTransform {
        CGAffineTransform(
            a: CGFloat(rightEyeA), b: CGFloat(rightEyeB), c: CGFloat(rightEyeC),
            d: CGFloat(rightEyeD), tx: CGFloat(rightEyeTx), ty: CGFloat(rightEyeTy)
        )
    }

    var textTransform: CGAffineTransform {
        CGAffineTransform(
            a: CGFloat(textA), b: CGFloat(textB), c: CGFloat(textC),
            d: CGFloat(textD), tx: CGFloat(textTx), ty: CGFloat(textTy)
        )
    }
}

/// Converts a flat command array (`[op, args...]*`) to one `Path` (one subpath per move).
private func facehashPath(from commands: KotlinFloatArray) -> Path {
    var path = Path()
    let count = Int(commands.size)
    var i = 0
    func value(_ offset: Int) -> CGFloat { CGFloat(commands.get(index: Int32(i + offset))) }
    while i < count {
        let op = Int32(commands.get(index: Int32(i)))
        i += 1
        switch op {
        case FacehashRenderModel.companion.OP_MOVE:
            path.move(to: CGPoint(x: value(0), y: value(1)))
            i += 2
        case FacehashRenderModel.companion.OP_LINE:
            path.addLine(to: CGPoint(x: value(0), y: value(1)))
            i += 2
        case FacehashRenderModel.companion.OP_CUBIC:
            path.addCurve(
                to: CGPoint(x: value(4), y: value(5)),
                control1: CGPoint(x: value(0), y: value(1)),
                control2: CGPoint(x: value(2), y: value(3))
            )
            i += 6
        case FacehashRenderModel.companion.OP_CLOSE:
            path.closeSubpath()
        default:
            return path
        }
    }
    return path
}

/// Eye paths, converted once per distinct shape (keyed by the model's SVG string).
enum FacehashEyeCache {
    private static let lock = NSLock()
    private static var cache: [String: Path] = [:]

    static func path(svg: String, commands: KotlinFloatArray) -> Path {
        lock.lock()
        defer { lock.unlock() }
        if let cached = cache[svg] { return cached }
        let path = facehashPath(from: commands)
        cache[svg] = path
        return path
    }
}
