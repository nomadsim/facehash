#if canImport(FacehashCore)
import FacehashCore
#else
import ComposeApp
#endif
import SwiftUI

/// Deterministic avatar face generated from any string. Mirrors the Compose `Facehash` composable.
struct FacehashView<Mouth: View>: View {
    private let name: String
    private let size: CGFloat
    private let variant: FacehashVariant
    private let interactive: Bool
    private let showInitial: Bool
    private let palette: [Color]
    private let enableBlink: Bool
    private let mouth: Mouth
    private let hasMouth: Bool
    private let seedScene: FacehashScene
    private let eyes: FacehashEyePaths

    @State private var hovered = false
    @GestureState private var pressed = false
    @State private var blinkStart = Date()

    init(
        name: String,
        size: CGFloat = 40,
        variant: FacehashVariant = .gradient,
        intensity3d: Intensity3D = .dramatic,
        interactive: Bool = true,
        showInitial: Bool = true,
        colors: [Color] = FacehashDefaults.colors,
        enableBlink: Bool = false,
        @ViewBuilder mouth: () -> Mouth
    ) {
        self.name = name
        self.size = size
        self.variant = variant
        self.interactive = interactive
        self.showInitial = showInitial
        self.palette = colors.isEmpty ? FacehashDefaults.colors : colors
        self.enableBlink = enableBlink
        self.mouth = mouth()
        self.hasMouth = Mouth.self != EmptyView.self
        let scene = FacehashSceneKt.createFacehashScene(
            name: name,
            colorsLength: Int32(self.palette.count),
            intensity3d: intensity3d,
            pose: .seed
        )
        self.seedScene = scene
        self.eyes = FacehashEyePaths.forFaceType(scene.data.faceType)
    }

    var body: some View {
        let isLookingStraight = interactive && (hovered || pressed)
        let background = palette[Int(seedScene.data.colorIndex) % palette.count]
        let timings = seedScene.data.blinkTimings
        let hoverSeconds = Double(FacehashStyle.shared.HOVER_TRANSITION_MILLIS) / 1000
        let style = FacehashStyle.shared
        let hover = style.HOVER_EASING

        ZStack {
            TimelineView(.animation(minimumInterval: nil, paused: !enableBlink)) { timeline in
                let elapsed = Float(timeline.date.timeIntervalSince(blinkStart))
                FacehashCanvas(
                    scene: seedScene,
                    eyes: eyes,
                    background: background,
                    gradient: variant == .gradient,
                    showInitial: showInitial && !hasMouth,
                    leftBlink: enableBlink ? CGFloat(timings.left.scaleAt(elapsedSeconds: elapsed)) : 1,
                    rightBlink: enableBlink ? CGFloat(timings.right.scaleAt(elapsedSeconds: elapsed)) : 1,
                    progress: isLookingStraight ? 1 : 0
                )
                .animation(
                    .timingCurve(
                        Double(hover.x1), Double(hover.y1), Double(hover.x2), Double(hover.y2),
                        duration: hoverSeconds
                    ),
                    value: isLookingStraight
                )
            }

            if hasMouth {
                mouth.position(x: size / 2, y: size * CGFloat(style.MOUTH_Y_FRACTION))
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: CGFloat(style.CORNER_RADIUS_DP)))
        .contentShape(Rectangle())
        .onHover { hovered = $0 }
        .simultaneousGesture(
            DragGesture(minimumDistance: 0).updating($pressed) { _, state, _ in state = true },
            including: interactive ? .all : .subviews
        )
        .accessibilityLabel(Text(name))
        .onChange(of: enableBlink) { _, enabled in
            if enabled { blinkStart = Date() }
        }
        .onChange(of: blinkKey) { _, _ in
            blinkStart = Date()
        }
    }

    /// Changes whenever the blink timings do, so the cycle restarts from its delay.
    private var blinkKey: [Float] {
        let timings = seedScene.data.blinkTimings
        return [timings.left.delay, timings.left.duration, timings.right.delay, timings.right.duration]
    }
}

extension FacehashView where Mouth == EmptyView {
    init(
        name: String,
        size: CGFloat = 40,
        variant: FacehashVariant = .gradient,
        intensity3d: Intensity3D = .dramatic,
        interactive: Bool = true,
        showInitial: Bool = true,
        colors: [Color] = FacehashDefaults.colors,
        enableBlink: Bool = false
    ) {
        self.init(
            name: name,
            size: size,
            variant: variant,
            intensity3d: intensity3d,
            interactive: interactive,
            showInitial: showInitial,
            colors: colors,
            enableBlink: enableBlink,
            mouth: { EmptyView() }
        )
    }
}

/// Draws the avatar. `progress` (0 = seed pose, 1 = front pose) is animatable, so SwiftUI
/// re-renders the canvas every frame while it animates.
private struct FacehashCanvas: View, @preconcurrency Animatable {
    let scene: FacehashScene
    let eyes: FacehashEyePaths
    let background: Color
    let gradient: Bool
    let showInitial: Bool
    let leftBlink: CGFloat
    let rightBlink: CGFloat
    var progress: CGFloat

    var animatableData: CGFloat {
        get { progress }
        set { progress = newValue }
    }

    var body: some View {
        Canvas { context, canvasSize in
            draw(in: context, canvasSize: canvasSize)
        }
    }

    private func draw(in context: GraphicsContext, canvasSize: CGSize) {
        let side = min(canvasSize.width, canvasSize.height)
        guard side > 0 else { return }
        let style = FacehashStyle.shared
        let unit = side / CGFloat(style.VIEW_BOX)
        let originX = (canvasSize.width - side) / 2
        let originY = (canvasSize.height - side) / 2
        let current = scene.lerpToFront(progress: Float(min(max(progress, 0), 1)))

        var ctx = context
        ctx.fill(Path(CGRect(origin: .zero, size: canvasSize)), with: .color(background))

        if gradient {
            let white = Color.white
            let center = CGPoint(
                x: originX + CGFloat(current.gradientCenter.x) / 100 * side,
                y: originY + CGFloat(current.gradientCenter.y) / 100 * side
            )
            let shading = GraphicsContext.Shading.radialGradient(
                Gradient(stops: [
                    .init(color: white.opacity(Double(style.GRADIENT_ALPHA)), location: 0),
                    .init(color: white.opacity(0), location: CGFloat(style.GRADIENT_FADE_STOP)),
                    .init(color: white.opacity(0), location: 1)
                ]),
                center: center,
                startRadius: 0,
                endRadius: CGFloat(style.GRADIENT_RADIUS_FRACTION) * side
            )
            ctx.fill(Path(CGRect(origin: .zero, size: canvasSize)), with: shading)
        }

        let t = current.projection.toAffineTransform(side: Float(side), originX: Float(originX), originY: Float(originY))
        let projection = CGAffineTransform(
            a: CGFloat(t.a), b: CGFloat(t.b), c: CGFloat(t.c), d: CGFloat(t.d), tx: CGFloat(t.tx), ty: CGFloat(t.ty)
        )

        let box = current.faceBox
        let geometry = current.faceGeometry
        let boxTransform = CGAffineTransform(
            scaleX: CGFloat(box.width) * unit / CGFloat(geometry.viewBoxWidth),
            y: CGFloat(box.height) * unit / CGFloat(geometry.viewBoxHeight)
        )
            .concatenating(CGAffineTransform(
                translationX: originX + CGFloat(box.x) * unit,
                y: originY + CGFloat(box.y) * unit
            ))
        let eyeToCanvas = boxTransform.concatenating(projection)

        drawEye(eyes.left, center: eyes.leftCenter, blink: leftBlink, transform: eyeToCanvas, in: ctx)
        drawEye(eyes.right, center: eyes.rightCenter, blink: rightBlink, transform: eyeToCanvas, in: ctx)

        if showInitial {
            let layout = current.initialLayout
            let text = ctx.resolve(
                Text(current.data.initial)
                    .font(.system(size: CGFloat(layout.fontSize) * unit, weight: .bold, design: .monospaced))
                    .foregroundColor(.black)
            )
            ctx.transform = projection
            ctx.draw(
                text,
                at: CGPoint(x: originX + CGFloat(layout.x) * unit, y: originY + CGFloat(layout.y) * unit),
                anchor: .center
            )
        }
    }

    private func drawEye(
        _ paths: [Path],
        center: CGPoint,
        blink: CGFloat,
        transform: CGAffineTransform,
        in context: GraphicsContext
    ) {
        let blinkTransform = CGAffineTransform(translationX: -center.x, y: -center.y)
            .concatenating(CGAffineTransform(scaleX: 1, y: blink))
            .concatenating(CGAffineTransform(translationX: center.x, y: center.y))
            .concatenating(transform)
        for path in paths {
            context.fill(path.applying(blinkTransform), with: .color(.black))
        }
    }
}
