package im.nmds.oss.facehash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import im.nmds.oss.facehash.core.FacehashAffineTransform
import im.nmds.oss.facehash.core.FacehashEye
import im.nmds.oss.facehash.core.FacehashGlances
import im.nmds.oss.facehash.core.FacehashRestPose
import im.nmds.oss.facehash.core.FacehashRotation
import im.nmds.oss.facehash.core.eyeTransform
import im.nmds.oss.facehash.core.posedAt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.random.Random
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import im.nmds.oss.facehash.core.BlinkTiming
import im.nmds.oss.facehash.core.CubicBezier
import im.nmds.oss.facehash.core.FacehashPose
import im.nmds.oss.facehash.core.FacehashScene
import im.nmds.oss.facehash.core.FacehashStyle
import im.nmds.oss.facehash.core.toAffineTransform
import im.nmds.oss.facehash.core.createFacehashScene

private const val PercentDivisor = 100f
private const val MillisPerSecond = 1000f

private val BlinkEasing = FacehashStyle.BLINK_EASING.toCompose()
private val HoverEasing = FacehashStyle.HOVER_EASING.toCompose()

private fun CubicBezier.toCompose() = CubicBezierEasing(x1, y1, x2, y2)

/**
 * Facehash - Deterministic avatar faces from any string.
 *
 * Generates a unique face avatar based on the input name string.
 * Same string always produces the same face, making it perfect for
 * user avatars, identicons, or any scenario requiring deterministic
 * visual identifiers.
 *
 * The face targets, highest priority first: [rotation] (caller driven), a pressed pointer
 * ([FacehashInteraction.LOOK_AT_TOUCH]), hover ([FacehashInteraction.HOVER]), an idle glance
 * ([idleGlances]), then the rest rotation ([restPose]).
 *
 * @param name String to generate a deterministic face from. Same string always produces the same face.
 * @param modifier Modifier for the composable
 * @param size Size of the avatar in Dp
 * @param variant Background style - GRADIENT adds overlay, SOLID is plain color
 * @param intensity3d 3D effect intensity level
 * @param interactive Enable pointer interaction as chosen by [interaction]
 * @param showInitial Show first letter of name below the face
 * @param colors Hex color list for backgrounds. Uses DEFAULT_COLORS if not provided.
 * @param onRenderMouth Custom composable to render instead of the initial letter. Takes precedence over
 *   [showInitial] and [mouth].
 * @param enableBlink Enable deterministic eye blinking (each eye scales vertically on a loop). Blinking is
 *   not affected by [reduceMotion]; turn it off with this flag.
 * @param rotation When non-null, drives the pose directly on every frame (the caller animates it) and the
 *   built-in hover, touch and glance animation is bypassed. Axes are clamped to [-1, 1].
 * @param restPose Rotation the face rests at: the name's seeded rotation, or the seed with a straight-ahead
 *   seed replaced by a deterministic off-centre one.
 * @param interaction What a pointer does when [interactive] is true: look straight on hover, or look toward
 *   a pressed pointer. Touch tracking only observes pointer events, it never consumes them, so taps and
 *   scrolling in parent containers keep working.
 * @param idleGlances While at rest (no [rotation], not pressed, not hovered), occasionally glance to a random
 *   direction and back. Each avatar uses its own random source. Ignored when [reduceMotion] is true.
 * @param reduceMotion Snap every pose change instead of animating it, and disable [idleGlances].
 * @param mouth A custom letter (or short text) drawn like the built-in initial, instead of the initial. Shown
 *   even when [showInitial] is false. [onRenderMouth] takes precedence.
 *
 * @sample
 * ```kotlin
 * // Basic usage
 * Facehash(name = "John")
 *
 * // Custom size and solid background
 * Facehash(
 *     name = "Alice",
 *     size = 56.dp,
 *     variant = Variant.SOLID
 * )
 *
 * // Custom colors
 * Facehash(
 *     name = "Bob",
 *     colors = listOf(Color.Red, Color.Blue, Color.Green)
 * )
 *
 * // Face follows a finger or mouse button held on it
 * Facehash(name = "Eve", interaction = FacehashInteraction.LOOK_AT_TOUCH)
 * ```
 */
@Suppress("LongMethod", "LongParameterList", "CyclomaticComplexMethod")
@Composable
fun Facehash(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = FacehashDefaults.DEFAULT_SIZE,
    variant: Variant = FacehashDefaults.DEFAULT_VARIANT,
    intensity3d: Intensity3D = FacehashDefaults.DEFAULT_INTENSITY,
    interactive: Boolean = true,
    showInitial: Boolean = true,
    colors: List<Color> = FacehashDefaults.DEFAULT_COLORS,
    onRenderMouth: (@Composable () -> Unit)? = null,
    enableBlink: Boolean = false,
    rotation: FacehashRotation? = null,
    restPose: FacehashRestPose = FacehashRestPose.SEED,
    interaction: FacehashInteraction = FacehashInteraction.HOVER,
    idleGlances: Boolean = false,
    reduceMotion: Boolean = false,
    mouth: String? = null
) {
    val palette = colors.ifEmpty { FacehashDefaults.DEFAULT_COLORS }
    val scene = remember(name, palette.size, intensity3d, restPose) {
        createFacehashScene(name, palette.size, intensity3d, restPose = restPose, pose = FacehashPose.SEED)
    }
    val backgroundColor = remember(palette, scene.data.colorIndex) {
        getColor(palette, scene.data.colorIndex)
    }
    val eyes = remember(scene.data.faceType) {
        val geometry = scene.faceGeometry
        EyeShapes(
            left = geometry.leftEyePaths.map { PathParser().parsePathString(it).toPath() },
            right = geometry.rightEyePaths.map { PathParser().parsePathString(it).toPath() }
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val hovered = interactive && interaction == FacehashInteraction.HOVER && isHovered
    var touchRotation by remember { mutableStateOf<FacehashRotation?>(null) }

    val restRotation = scene.restRotation
    val animator = remember(restRotation) { RotationAnimator(restRotation) }
    val overridden = rotation != null
    val bookkeeping = remember { PoseBookkeeping() }
    if (rotation != null) bookkeeping.lastOverride = rotation

    val glanceRandom = remember { Random(Random.nextLong()) }

    // Targets, highest priority first: override > touch > hover (front) > glance > rest.
    // One effect owns the animator, so any change (including turning glances off mid-glance)
    // first settles on the new target before an optional glance loop starts.
    LaunchedEffect(animator, overridden, touchRotation, hovered, idleGlances, reduceMotion) {
        if (overridden) return@LaunchedEffect
        // Continue from where the caller's animation stopped instead of jumping.
        bookkeeping.lastOverride?.let { animator.snapTo(it) }
        bookkeeping.lastOverride = null
        val touch = touchRotation
        val target = touch ?: if (hovered) FacehashRotation.FRONT else restRotation
        val spec: AnimationSpec<Float> = when {
            touch != null -> FollowSpring
            bookkeeping.wasTouched -> ReleaseSpring
            else -> HoverTween
        }
        bookkeeping.wasTouched = touch != null
        if (reduceMotion) animator.snapTo(target) else animator.animateTo(target, spec)

        val resting = touch == null && !hovered
        if (!resting || !idleGlances || reduceMotion) return@LaunchedEffect
        while (true) {
            val glance = FacehashGlances.next(glanceRandom)
            delay(glance.waitMillis)
            animator.animateTo(glance.target, GlanceTween)
            delay(glance.holdMillis)
            animator.animateTo(restRotation, GlanceTween)
        }
    }

    val timings = scene.data.blinkTimings
    val leftBlink = rememberBlinkScale(enableBlink, timings.left)
    val rightBlink = if (timings.left == timings.right) leftBlink else rememberBlinkScale(enableBlink, timings.right)
    val textMeasurer = rememberTextMeasurer()

    val letter = if (onRenderMouth != null) null else mouth ?: scene.data.initial.takeIf { showInitial }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(FacehashStyle.CORNER_RADIUS_DP.dp))
            .hoverable(
                interactionSource = interactionSource,
                enabled = interactive && interaction == FacehashInteraction.HOVER && !overridden
            )
            .then(
                if (interactive && interaction == FacehashInteraction.LOOK_AT_TOUCH && !overridden) {
                    Modifier.pointerInput(Unit) {
                        observeTouch { touchRotation = it }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read here, in the draw phase, so animating does not recompose.
            val current = rotation ?: animator.value()
            drawFacehash(
                scene = scene.posedAt(current),
                backgroundColor = backgroundColor,
                gradient = variant == Variant.GRADIENT,
                eyes = eyes,
                leftBlink = leftBlink.value,
                rightBlink = rightBlink.value,
                letter = letter,
                textMeasurer = textMeasurer
            )
        }

        if (onRenderMouth != null) {
            // Centred at 50% / 70% of the face square, not projected.
            Box(
                modifier = Modifier.fillMaxSize().layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    // Same centred square as drawFacehash, so the mouth sits under the eyes.
                    val side = minOf(constraints.maxWidth, constraints.maxHeight)
                    val originY = (constraints.maxHeight - side) / 2f
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(
                            (constraints.maxWidth - placeable.width) / 2,
                            (originY + side * FacehashStyle.MOUTH_Y_FRACTION - placeable.height / 2f).toInt()
                        )
                    }
                }
            ) {
                onRenderMouth()
            }
        }
    }
}

/**
 * Watches pointers on this element without consuming anything. Reports the rotation toward the
 * pressed pointer, or null once it is released, cancelled or taken over by a scroll.
 *
 * Observation happens in [PointerEventPass.Final], after every ancestor and descendant had its
 * chance. If a position change arrives already consumed, an ancestor (a scroll container) took
 * the gesture over, so tracking stops. Consumed down and up events (a parent `clickable`) are
 * deliberately not treated as cancellation.
 */
private suspend fun PointerInputScope.observeTouch(onTouch: (FacehashRotation?) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        try {
            val side = minOf(size.width, size.height).toFloat()
            val originX = (size.width - side) / 2f
            val originY = (size.height - side) / 2f
            fun lookAt(position: Offset) = if (side <= 0f) null else {
                FacehashRotation.lookAt((position.x - originX) / side, (position.y - originY) / side)
            }
            onTouch(lookAt(down.position))
            var tracking = true
            while (tracking) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id }
                tracking = change != null && change.pressed &&
                    !(change.isConsumed && change.positionChangeIgnoreConsumed() != Offset.Zero)
                if (tracking && change != null) onTouch(lookAt(change.position))
            }
        } finally {
            onTouch(null)
        }
    }
}

private class PoseBookkeeping {
    var lastOverride: FacehashRotation? = null
    var wasTouched: Boolean = false
}

/** The animated rotation as two floats. */
private class RotationAnimator(initial: FacehashRotation) {
    private val x = Animatable(initial.x)
    private val y = Animatable(initial.y)

    fun value() = FacehashRotation(x.value, y.value)

    suspend fun snapTo(target: FacehashRotation) {
        x.snapTo(target.x)
        y.snapTo(target.y)
    }

    suspend fun animateTo(target: FacehashRotation, spec: AnimationSpec<Float>) = coroutineScope {
        launch { x.animateTo(target.x, spec) }
        launch { y.animateTo(target.y, spec) }
        Unit
    }
}

private fun springStiffness(responseSeconds: Float): Float {
    val omega = 2f * PI.toFloat() / responseSeconds
    return omega * omega
}

private val HoverTween: AnimationSpec<Float> =
    tween(durationMillis = FacehashStyle.HOVER_TRANSITION_MILLIS, easing = HoverEasing)
private val GlanceTween: AnimationSpec<Float> =
    tween(durationMillis = FacehashStyle.GLANCE_TRANSITION_MILLIS, easing = HoverEasing)
private val FollowSpring: AnimationSpec<Float> = spring(
    dampingRatio = FacehashStyle.FOLLOW_SPRING_DAMPING,
    stiffness = springStiffness(FacehashStyle.FOLLOW_SPRING_RESPONSE_SECONDS)
)
private val ReleaseSpring: AnimationSpec<Float> = spring(
    dampingRatio = FacehashStyle.RELEASE_SPRING_DAMPING,
    stiffness = springStiffness(FacehashStyle.RELEASE_SPRING_RESPONSE_SECONDS)
)

private class EyeShapes(val left: List<Path>, val right: List<Path>)

/** Vertical eye scale: loops 1 -> 1 (92%) -> 0.05 (96%) -> 1 (100%); constant 1 when disabled. */
@Composable
private fun rememberBlinkScale(enabled: Boolean, timing: BlinkTiming): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(1f) }
    val durationMillis = (timing.duration * MillisPerSecond).toInt()
    val delayMillis = (timing.delay * MillisPerSecond).toInt()
    // key: a new timing must restart the transition, animateFloat ignores spec changes.
    return key(timing) { rememberBlinkTransition(durationMillis, delayMillis) }
}

@Composable
private fun rememberBlinkTransition(durationMillis: Int, delayMillis: Int): State<Float> {
    return rememberInfiniteTransition(label = "blink").animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                this.durationMillis = durationMillis
                1f at 0 using BlinkEasing
                1f at (durationMillis * FacehashStyle.BLINK_OPEN_UNTIL).toInt() using BlinkEasing
                FacehashStyle.BLINK_CLOSED_SCALE at
                    (durationMillis * FacehashStyle.BLINK_CLOSED_AT).toInt() using BlinkEasing
                1f at durationMillis
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(delayMillis, StartOffsetType.Delay)
        ),
        label = "blinkScale"
    )
}

@Suppress("LongParameterList", "LongMethod")
private fun DrawScope.drawFacehash(
    scene: FacehashScene,
    backgroundColor: Color,
    gradient: Boolean,
    eyes: EyeShapes,
    leftBlink: Float,
    rightBlink: Float,
    letter: String?,
    textMeasurer: TextMeasurer
) {
    if (size.minDimension <= 0f) return
    val unit = size.minDimension / FacehashStyle.VIEW_BOX
    val side = size.minDimension
    // 100x100 view-box centred in the canvas (xMidYMid meet).
    val originX = (size.width - side) / 2f
    val originY = (size.height - side) / 2f

    drawRect(backgroundColor)
    if (gradient) {
        val white = Color.White
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to white.copy(alpha = FacehashStyle.GRADIENT_ALPHA),
                    FacehashStyle.GRADIENT_FADE_STOP to white.copy(alpha = 0f),
                    1f to white.copy(alpha = 0f)
                ),
                center = Offset(
                    originX + scene.gradientCenter.x / PercentDivisor * side,
                    originY + scene.gradientCenter.y / PercentDivisor * side
                ),
                radius = FacehashStyle.GRADIENT_RADIUS_FRACTION * side
            )
        )
    }

    // Eye paths are in the face's own view-box; eyeTransform folds in box, projection and blink.
    val leftMatrix = scene.eyeTransform(side, originX, originY, FacehashEye.LEFT, leftBlink).toMatrix()
    val rightMatrix = scene.eyeTransform(side, originX, originY, FacehashEye.RIGHT, rightBlink).toMatrix()
    withTransform({ transform(leftMatrix) }) { eyes.left.forEach { drawPath(it, Color.Black) } }
    withTransform({ transform(rightMatrix) }) { eyes.right.forEach { drawPath(it, Color.Black) } }

    if (letter != null) {
        withTransform({ transform(scene.projection.toAffineTransform(side, originX, originY).toMatrix()) }) {
            val layout = scene.initialLayout
            val result = textMeasurer.measure(
                text = letter,
                style = TextStyle(
                    fontSize = (layout.fontSize * unit).toSp(),
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black
                )
            )
            drawText(
                textLayoutResult = result,
                topLeft = Offset(
                    originX + layout.x * unit - result.size.width / 2f,
                    originY + layout.y * unit - result.size.height / 2f
                )
            )
        }
    }
}

private fun FacehashAffineTransform.toMatrix() = Matrix(
    floatArrayOf(
        a, b, 0f, 0f,
        c, d, 0f, 0f,
        0f, 0f, 1f, 0f,
        tx, ty, 0f, 1f
    )
)
