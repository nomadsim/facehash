#if canImport(FacehashCore)
import FacehashCore
#else
import ComposeApp
#endif
import SwiftUI

/// Deterministic avatar face generated from any string. Mirrors the Compose `Facehash` composable and
/// draws only from the flat `FacehashRenderModel` of the shared core.
///
/// - Parameters:
///   - name: Seed of the face (shape, colour, rest pose, blink timing).
///   - size: Side of the square avatar, in points.
///   - variant: `.gradient` adds a soft highlight, `.solid` is a plain background.
///   - intensity3d: Strength of the 3D tilt effect.
///   - interactive: Whether touches / hover move the face.
///   - showInitial: Draws the first letter of `name` (ignored when a mouth is given).
///   - colors: Background palette; empty falls back to the defaults.
///   - enableBlink: Periodic blinking.
///   - rotation: Caller-driven pose (x tips up, y turns right, both in [-1, 1]). When set, the face
///     is posed there and no internal animation, hover, touch tracking or glances run. Wrap changes in
///     `withAnimation` to animate them.
///   - restPose: Which rotation the face rests at (`.seed` or `.seedAvoidFront`).
///   - interaction: `.hover` looks straight while hovered or pressed; `.lookAtTouch` follows a touch and
///     springs back on release.
///   - idleGlances: Occasionally glances around while at rest.
///   - reduceMotion: Snap instead of animating and skip idle glances. `nil` follows the system setting.
///   - mouthLetter: Letter drawn with the initial's style instead of the initial (only on the
///     initializer without a custom `mouth`).
///   - mouth: Optional custom view centred on the mouth position.
public struct FacehashView<Mouth: View>: View {
    private let name: String
    private let size: CGFloat
    private let variant: FacehashVariant
    private let intensity3d: Intensity3D
    private let interactive: Bool
    private let showInitial: Bool
    private let palette: [Color]
    private let enableBlink: Bool
    private let rotation: FacehashRotation?
    private let restPose: FacehashRestPose
    private let interaction: FacehashInteraction
    private let idleGlances: Bool
    private let reduceMotionOverride: Bool?
    private let mouthLetter: String?
    private let mouth: Mouth
    private let hasMouth: Bool
    private let blinkTiming: BlinkTiming
    private let rest: FacehashLook

    @Environment(\.accessibilityReduceMotion) private var systemReduceMotion
    /// Pose sources, highest priority first: caller `rotation`, `touchLook`, hover/press (front),
    /// `glanceLook`, then the seed's rest pose.
    @State private var touchLook: FacehashLook?
    @State private var glanceLook: FacehashLook?
    @State private var hovered = false
    @State private var pressed = false
    @State private var blinkStart = Date()

    public init(
        name: String,
        size: CGFloat = 40,
        variant: FacehashVariant = .gradient,
        intensity3d: Intensity3D = .dramatic,
        interactive: Bool = true,
        showInitial: Bool = true,
        colors: [Color] = FacehashDefaults.colors,
        enableBlink: Bool = false,
        rotation: FacehashRotation? = nil,
        restPose: FacehashRestPose = .seed,
        interaction: FacehashInteraction = .hover,
        idleGlances: Bool = false,
        reduceMotion: Bool? = nil,
        @ViewBuilder mouth: () -> Mouth
    ) {
        self.init(
            name: name, size: size, variant: variant, intensity3d: intensity3d, interactive: interactive,
            showInitial: showInitial, colors: colors, enableBlink: enableBlink, rotation: rotation,
            restPose: restPose, interaction: interaction, idleGlances: idleGlances,
            reduceMotion: reduceMotion, mouthLetter: nil, mouthContent: mouth()
        )
    }

    fileprivate init(
        name: String,
        size: CGFloat,
        variant: FacehashVariant,
        intensity3d: Intensity3D,
        interactive: Bool,
        showInitial: Bool,
        colors: [Color],
        enableBlink: Bool,
        rotation: FacehashRotation?,
        restPose: FacehashRestPose,
        interaction: FacehashInteraction,
        idleGlances: Bool,
        reduceMotion: Bool?,
        mouthLetter: String?,
        mouthContent: Mouth
    ) {
        self.name = name
        self.size = size
        self.variant = variant
        self.intensity3d = intensity3d
        self.interactive = interactive
        self.showInitial = showInitial
        self.palette = colors.isEmpty ? FacehashDefaults.colors : colors
        self.enableBlink = enableBlink
        self.rotation = rotation
        self.restPose = restPose
        self.interaction = interaction
        self.idleGlances = idleGlances
        self.reduceMotionOverride = reduceMotion
        self.mouth = mouthContent
        self.hasMouth = Mouth.self != EmptyView.self
        // A letter never reaches the canvas when a custom mouth view is present.
        self.mouthLetter = hasMouth ? nil : mouthLetter
        let seed = FacehashRenderModel.companion.build(
            name: name,
            colorsLength: Int32(self.palette.count),
            intensity3d: intensity3d,
            restPose: restPose,
            rotationX: 0,
            rotationY: 0,
            side: 1,
            leftBlink: 1,
            rightBlink: 1,
            showInitial: false,
            mouth: nil
        )
        self.rest = FacehashLook(x: CGFloat(seed.restRotationX), y: CGFloat(seed.restRotationY))
        self.blinkTiming = BlinkTiming(delay: seed.blinkDelaySeconds, duration: seed.blinkDurationSeconds)
    }

    private var reduceMotion: Bool { reduceMotionOverride ?? systemReduceMotion }
    private var tracksPointer: Bool { interactive && rotation == nil }
    private var interacting: Bool { hovered || pressed || touchLook != nil }
    private var holdsFront: Bool { hovered || pressed }
    private var glancesActive: Bool { idleGlances && !reduceMotion && rotation == nil }

    public var body: some View {
        let look = rotation.map { FacehashLook(x: CGFloat($0.x), y: CGFloat($0.y)) }
            ?? touchLook
            ?? (holdsFront ? .front : nil)
            ?? glanceLook
            ?? rest
        let style = FacehashStyle.shared

        ZStack {
            TimelineView(.animation(minimumInterval: nil, paused: !enableBlink)) { timeline in
                let elapsed = Float(timeline.date.timeIntervalSince(blinkStart))
                let blink = enableBlink ? CGFloat(blinkTiming.scaleAt(elapsedSeconds: elapsed)) : 1
                FacehashCanvas(
                    name: name,
                    palette: palette,
                    intensity3d: intensity3d,
                    restPose: restPose,
                    gradient: variant == .gradient,
                    showInitial: showInitial && !hasMouth,
                    mouthLetter: mouthLetter,
                    blink: blink,
                    look: look
                )
            }

            if hasMouth {
                mouth.position(x: size / 2, y: size * CGFloat(style.MOUTH_Y_FRACTION))
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: CGFloat(style.CORNER_RADIUS_DP)))
        .background(FacehashTouchAnchor(enabled: tracksPointer, onEvent: handle))
        .onHover { isHovered in
            // Leaving is always honoured so the face can never stay stuck looking at the front.
            guard !isHovered || (tracksPointer && interaction == .hover) else { return }
            guard hovered != isHovered else { return }
            animateHover { hovered = isHovered }
        }
        .onChange(of: tracksPointer) { _, _ in resetInteraction() }
        .onChange(of: interaction) { _, _ in resetInteraction() }
        .onChange(of: interacting) { _, nowInteracting in
            if nowInteracting { glanceLook = nil }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text(name))
        .onChange(of: enableBlink) { _, enabled in
            if enabled { blinkStart = Date() }
        }
        .onChange(of: blinkKey) { _, _ in
            blinkStart = Date()
        }
        .task(id: "\(glancesActive && !interacting)|\(name)|\(restPose.name)") {
            await runGlances()
        }
    }

    /// Changes whenever the blink timings do, so the cycle restarts from its delay.
    private var blinkKey: [Float] { [blinkTiming.delay, blinkTiming.duration] }

    // MARK: Interaction

    private func animate(_ animation: Animation, _ change: () -> Void) {
        withAnimation(reduceMotion ? nil : animation, change)
    }

    private func animateHover(_ change: () -> Void) {
        let curve = FacehashStyle.shared.HOVER_EASING
        let seconds = Double(FacehashStyle.shared.HOVER_TRANSITION_MILLIS) / 1000
        animate(.timingCurve(
            Double(curve.x1), Double(curve.y1), Double(curve.x2), Double(curve.y2), duration: seconds
        ), change)
    }

    private func animateRelease(_ change: () -> Void) {
        let style = FacehashStyle.shared
        animate(.spring(
            response: Double(style.RELEASE_SPRING_RESPONSE_SECONDS),
            dampingFraction: Double(style.RELEASE_SPRING_DAMPING)
        ), change)
    }

    /// Clears every pointer-driven pose (used when interactivity or the interaction mode changes).
    private func resetInteraction() {
        guard hovered || pressed || touchLook != nil else { return }
        animateRelease {
            hovered = false
            pressed = false
            touchLook = nil
        }
    }

    private func handle(_ event: FacehashTouchEvent) {
        let style = FacehashStyle.shared
        switch event {
        case .moved(let point):
            switch interaction {
            case .hover:
                guard !pressed else { return }
                animateHover { pressed = true }
            case .lookAtTouch:
                animate(.spring(
                    response: Double(style.FOLLOW_SPRING_RESPONSE_SECONDS),
                    dampingFraction: Double(style.FOLLOW_SPRING_DAMPING)
                )) { touchLook = .lookAt(point) }
            }
        case .ended:
            // Clears touch state whatever the current mode is.
            if touchLook != nil {
                animateRelease {
                    touchLook = nil
                    pressed = false
                }
            } else if pressed {
                animateHover { pressed = false }
            }
        }
    }

    /// Loops `FacehashGlances.next()`: wait, turn to the target, hold, turn back. Runs only while the
    /// face rests (the task restarts when interaction starts or ends, or name / rest pose change).
    @MainActor
    private func runGlances() async {
        glanceLook = nil
        guard glancesActive && !interacting else { return }
        let style = FacehashStyle.shared
        let curve = style.HOVER_EASING
        let transition = Double(style.GLANCE_TRANSITION_MILLIS) / 1000
        let animation = Animation.timingCurve(
            Double(curve.x1), Double(curve.y1), Double(curve.x2), Double(curve.y2), duration: transition
        )
        func pause(_ seconds: Double) async {
            try? await Task.sleep(nanoseconds: UInt64(max(seconds, 0) * 1_000_000_000))
        }
        while !Task.isCancelled {
            let glance = FacehashGlances.shared.next()
            await pause(Double(glance.waitMillis) / 1000)
            if Task.isCancelled { return }
            withAnimation(animation) { glanceLook = FacehashLook(glance.target) }
            await pause(transition + Double(glance.holdMillis) / 1000)
            if Task.isCancelled { return }
            withAnimation(animation) { glanceLook = nil }
            await pause(transition)
        }
    }
}

public extension FacehashView where Mouth == EmptyView {
    init(
        name: String,
        size: CGFloat = 40,
        variant: FacehashVariant = .gradient,
        intensity3d: Intensity3D = .dramatic,
        interactive: Bool = true,
        showInitial: Bool = true,
        colors: [Color] = FacehashDefaults.colors,
        enableBlink: Bool = false,
        rotation: FacehashRotation? = nil,
        restPose: FacehashRestPose = .seed,
        interaction: FacehashInteraction = .hover,
        idleGlances: Bool = false,
        reduceMotion: Bool? = nil,
        mouthLetter: String? = nil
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
            rotation: rotation,
            restPose: restPose,
            interaction: interaction,
            idleGlances: idleGlances,
            reduceMotion: reduceMotion,
            mouthLetter: mouthLetter,
            mouthContent: EmptyView()
        )
    }
}

/// Draws the avatar from a `FacehashRenderModel` built per frame. `look` is animatable, so SwiftUI
/// re-renders the canvas every frame while it animates.
private struct FacehashCanvas: View, Animatable {
    let name: String
    let palette: [Color]
    let intensity3d: Intensity3D
    let restPose: FacehashRestPose
    let gradient: Bool
    let showInitial: Bool
    let mouthLetter: String?
    let blink: CGFloat
    var look: FacehashLook

    var animatableData: AnimatablePair<CGFloat, CGFloat> {
        get { AnimatablePair(look.x, look.y) }
        set { look = FacehashLook(x: newValue.first, y: newValue.second) }
    }

    var body: some View {
        Canvas { context, canvasSize in
            draw(in: context, canvasSize: canvasSize)
        }
    }

    private func draw(in context: GraphicsContext, canvasSize: CGSize) {
        let side = min(canvasSize.width, canvasSize.height)
        guard side > 0 else { return }
        let model = FacehashRenderModel.companion.build(
            name: name,
            colorsLength: Int32(palette.count),
            intensity3d: intensity3d,
            restPose: restPose,
            rotationX: Float(look.x),
            rotationY: Float(look.y),
            side: Float(side),
            leftBlink: Float(blink),
            rightBlink: Float(blink),
            showInitial: showInitial,
            mouth: mouthLetter
        )
        let fullRect = Path(CGRect(origin: .zero, size: canvasSize))

        var ctx = context
        ctx.fill(fullRect, with: .color(palette[Int(model.colorIndex) % palette.count]))
        ctx.translateBy(x: (canvasSize.width - side) / 2, y: (canvasSize.height - side) / 2)

        if gradient {
            let alpha = Double(model.highlightAlpha)
            let shading = GraphicsContext.Shading.radialGradient(
                Gradient(stops: [
                    .init(color: .white.opacity(alpha), location: 0),
                    .init(color: .white.opacity(0), location: CGFloat(model.highlightFadeStop)),
                    .init(color: .white.opacity(0), location: 1)
                ]),
                center: CGPoint(x: CGFloat(model.highlightCenterX), y: CGFloat(model.highlightCenterY)),
                startRadius: 0,
                endRadius: CGFloat(model.highlightRadius)
            )
            ctx.fill(fullRect, with: shading)
        }

        let left = FacehashEyeCache.path(svg: model.leftEyeSvg, commands: model.leftEyeCommands)
        let right = FacehashEyeCache.path(svg: model.rightEyeSvg, commands: model.rightEyeCommands)
        ctx.fill(left.applying(model.leftTransform), with: .color(.black))
        ctx.fill(right.applying(model.rightTransform), with: .color(.black))

        if !model.text.isEmpty {
            let text = ctx.resolve(
                Text(model.text)
                    .font(.system(size: CGFloat(model.textFontSize), weight: .bold, design: .monospaced))
                    .foregroundColor(.black)
            )
            ctx.concatenate(model.textTransform)
            ctx.draw(text, at: CGPoint(x: CGFloat(model.textX), y: CGFloat(model.textY)), anchor: .center)
        }
    }
}
