package im.nmds.oss.facehash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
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
import im.nmds.oss.facehash.core.lerpToFront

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
 * @param name String to generate a deterministic face from. Same string always produces the same face.
 * @param modifier Modifier for the composable
 * @param size Size of the avatar in Dp
 * @param variant Background style - GRADIENT adds overlay, SOLID is plain color
 * @param intensity3d 3D effect intensity level
 * @param interactive Enable hover interaction (face "looks straight" on hover)
 * @param showInitial Show first letter of name below the face
 * @param colors Hex color list for backgrounds. Uses DEFAULT_COLORS if not provided.
 * @param onRenderMouth Custom composable to render instead of the initial letter
 * @param enableBlink Enable deterministic eye blinking (each eye scales vertically on a loop)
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
 * ```
 */
@Suppress("LongMethod")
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
    enableBlink: Boolean = false
) {
    val palette = colors.ifEmpty { FacehashDefaults.DEFAULT_COLORS }
    val seedScene = remember(name, palette.size, intensity3d) {
        createFacehashScene(name, palette.size, intensity3d, FacehashPose.SEED)
    }
    val backgroundColor = remember(palette, seedScene.data.colorIndex) {
        getColor(palette, seedScene.data.colorIndex)
    }
    val eyes = remember(seedScene.data.faceType) {
        val geometry = seedScene.faceGeometry
        EyeShapes(
            left = geometry.leftEyePaths.map { PathParser().parsePathString(it).toPath() },
            right = geometry.rightEyePaths.map { PathParser().parsePathString(it).toPath() }
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    // 0 = seed pose, 1 = front pose. Every projection number is linearly interpolated,
    // which equals animating each one with the same tween.
    val poseProgress = animateFloatAsState(
        targetValue = if (interactive && isHovered) 1f else 0f,
        animationSpec = tween(durationMillis = FacehashStyle.HOVER_TRANSITION_MILLIS, easing = HoverEasing),
        label = "pose"
    )

    val timings = seedScene.data.blinkTimings
    val leftBlink = rememberBlinkScale(enableBlink, timings.left)
    val rightBlink = if (timings.left == timings.right) leftBlink else rememberBlinkScale(enableBlink, timings.right)
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(FacehashStyle.CORNER_RADIUS_DP.dp))
            .hoverable(interactionSource = interactionSource, enabled = interactive)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawFacehash(
                scene = seedScene.lerpToFront(poseProgress.value),
                backgroundColor = backgroundColor,
                gradient = variant == Variant.GRADIENT,
                eyes = eyes,
                leftBlink = leftBlink.value,
                rightBlink = rightBlink.value,
                showInitial = showInitial && onRenderMouth == null,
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

private class EyeShapes(val left: List<Path>, val right: List<Path>) {
    val leftCenter: Offset = union(left).center
    val rightCenter: Offset = union(right).center

    private fun union(paths: List<Path>): Rect {
        val bounds = paths.map { it.getBounds() }
        return Rect(
            left = bounds.minOf { it.left },
            top = bounds.minOf { it.top },
            right = bounds.maxOf { it.right },
            bottom = bounds.maxOf { it.bottom }
        )
    }
}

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
                FacehashStyle.BLINK_CLOSED_SCALE at (durationMillis * FacehashStyle.BLINK_CLOSED_AT).toInt() using BlinkEasing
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
    showInitial: Boolean,
    textMeasurer: TextMeasurer
) {
    if (size.minDimension <= 0f) return
    val unit = size.minDimension / FacehashStyle.VIEW_BOX
    val side = size.minDimension
    // 100x100 view-box centred in the canvas (xMidYMid meet).
    val originX = (size.width - side) / 2f
    val originY = (size.height - side) / 2f
    val p = scene.projection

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

    val t = p.toAffineTransform(side, originX, originY)
    val projection = Matrix(
        floatArrayOf(
            t.a, t.b, 0f, 0f,
            t.c, t.d, 0f, 0f,
            0f, 0f, 1f, 0f,
            t.tx, t.ty, 0f, 1f
        )
    )

    withTransform({ transform(projection) }) {
        val box = scene.faceBox
        val geometry = scene.faceGeometry
        withTransform({
            translate(originX + box.x * unit, originY + box.y * unit)
            scale(
                scaleX = box.width * unit / geometry.viewBoxWidth,
                scaleY = box.height * unit / geometry.viewBoxHeight,
                pivot = Offset.Zero
            )
        }) {
            drawEye(eyes.left, eyes.leftCenter, leftBlink)
            drawEye(eyes.right, eyes.rightCenter, rightBlink)
        }

        if (showInitial) {
            val layout = scene.initialLayout
            val result = textMeasurer.measure(
                text = scene.data.initial,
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

private fun DrawScope.drawEye(paths: List<Path>, center: Offset, blinkScale: Float) {
    scale(scaleX = 1f, scaleY = blinkScale, pivot = center) {
        paths.forEach { drawPath(it, Color.Black) }
    }
}
