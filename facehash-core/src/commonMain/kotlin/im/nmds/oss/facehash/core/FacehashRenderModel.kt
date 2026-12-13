package im.nmds.oss.facehash.core

import im.nmds.oss.facehash.faces.FaceGeometry
import im.nmds.oss.facehash.faces.FaceType
import im.nmds.oss.facehash.faces.PathCommand
import im.nmds.oss.facehash.faces.faceGeometry

private const val PercentDivisor = 100f

/**
 * Flat, primitive-only description of one avatar frame, in pixels of a square of [side] pixels at
 * ([originX], [originY]). Made for Swift and other toolkits: no sealed classes, no nested library
 * types, only numbers, strings and primitive arrays.
 *
 * Eye paths are in the face's own view-box coordinates; draw them through the eye transforms
 * (`leftEye*` / `rightEye*`, which already include blink, face box and projection). Transforms
 * use the CoreGraphics convention: (x, y) -> (a*x + c*y + tx, b*x + d*y + ty).
 *
 * Eye command arrays encode `[op, args...]*` with op 0 = move (x, y), 1 = line (x, y),
 * 2 = cubic (x1, y1, x2, y2, x, y), 3 = close (no args); see [OP_MOVE] and friends. The SVG
 * strings hold the same paths as absolute `M`, `L`, `C`, `Z` commands separated by spaces.
 */
@Suppress("LongParameterList")
class FacehashRenderModel(
    val side: Float,
    val originX: Float,
    val originY: Float,
    /** Corner radius in points/dp (not scaled with [side]). */
    val cornerRadius: Float,

    /** Index into the caller's palette. */
    val colorIndex: Int,
    /** Background colour, 0xAARRGGBB. */
    val backgroundArgb: Long,

    /** White radial highlight (GRADIENT variant): centre and radius in pixels. */
    val highlightCenterX: Float,
    val highlightCenterY: Float,
    val highlightRadius: Float,
    /** Highlight alpha at the centre; it fades linearly to 0 at [highlightFadeStop] of the radius. */
    val highlightAlpha: Float,
    val highlightFadeStop: Float,

    val leftEyeSvg: String,
    val rightEyeSvg: String,
    val leftEyeCommands: FloatArray,
    val rightEyeCommands: FloatArray,

    val leftEyeA: Float,
    val leftEyeB: Float,
    val leftEyeC: Float,
    val leftEyeD: Float,
    val leftEyeTx: Float,
    val leftEyeTy: Float,
    val rightEyeA: Float,
    val rightEyeB: Float,
    val rightEyeC: Float,
    val rightEyeD: Float,
    val rightEyeTx: Float,
    val rightEyeTy: Float,

    /** Letter drawn under the eyes (the initial or a custom mouth letter); empty for none. */
    val text: String,
    /** Centre of [text] in pixels before [textA]..[textTy] is applied. */
    val textX: Float,
    val textY: Float,
    /** Font size in pixels; bold monospaced black. */
    val textFontSize: Float,
    /** Projection applied to [text] (and only to it), in pixels. */
    val textA: Float,
    val textB: Float,
    val textC: Float,
    val textD: Float,
    val textTx: Float,
    val textTy: Float,

    /** Centre, in pixels, for a custom mouth view; not projected. */
    val mouthX: Float,
    val mouthY: Float,

    /** Rotation this frame is posed at, and the face's rest rotation. */
    val rotationX: Float,
    val rotationY: Float,
    val restRotationX: Float,
    val restRotationY: Float,

    /** Blink timing in seconds (both eyes share it today). */
    val blinkDelaySeconds: Float,
    val blinkDurationSeconds: Float
) {
    companion object {
        const val OP_MOVE: Int = 0
        const val OP_LINE: Int = 1
        const val OP_CUBIC: Int = 2
        const val OP_CLOSE: Int = 3

        /**
         * Builds a model from a [scene] (already posed at the rotation to draw).
         * [mouth], when non-null, replaces the initial with a custom letter in the same style;
         * [showInitial] false hides the initial (a non-null [mouth] is still shown).
         */
        @Suppress("LongParameterList")
        fun build(
            scene: FacehashScene,
            side: Float,
            originX: Float,
            originY: Float,
            backgroundArgb: Long,
            leftBlink: Float,
            rightBlink: Float,
            showInitial: Boolean,
            mouth: String?
        ): FacehashRenderModel = scene.toRenderModel(
            side, originX, originY, backgroundArgb, leftBlink, rightBlink, showInitial, mouth
        )

        /**
         * Builds a model straight from primitives: [name] posed at ([rotationX], [rotationY]) for a
         * square of [side] pixels at the origin. [colorsLength] is the size of your palette;
         * [FacehashRenderModel.backgroundArgb] comes from the default palette, so with a custom
         * palette use [FacehashRenderModel.colorIndex] instead.
         */
        @Suppress("LongParameterList")
        fun build(
            name: String,
            colorsLength: Int,
            intensity3d: Intensity3D,
            restPose: FacehashRestPose,
            rotationX: Float,
            rotationY: Float,
            side: Float,
            leftBlink: Float,
            rightBlink: Float,
            showInitial: Boolean,
            mouth: String?
        ): FacehashRenderModel = createFacehashScene(
            name = name,
            colorsLength = colorsLength,
            intensity3d = intensity3d,
            rotation = FacehashRotation(rotationX, rotationY),
            restPose = restPose
        ).toRenderModel(
            side = side,
            leftBlink = leftBlink,
            rightBlink = rightBlink,
            showInitial = showInitial,
            mouth = mouth
        )

        /** Rest rotation of [name] as primitives: `[x, y]`. */
        fun restRotation(name: String, restPose: FacehashRestPose): FloatArray {
            val r = facehashRestRotation(name, restPose)
            return floatArrayOf(r.x, r.y)
        }
    }
}

/** Flattened eye paths of one face type, built once. */
private class FlatEyes(geometry: FaceGeometry) {
    val leftSvg: String = toSvg(geometry.leftEyeCommands)
    val rightSvg: String = toSvg(geometry.rightEyeCommands)
    val leftCommands: FloatArray = toArray(geometry.leftEyeCommands)
    val rightCommands: FloatArray = toArray(geometry.rightEyeCommands)
}

private val flatEyes: Map<FaceType, FlatEyes> by lazy {
    FaceType.entries.associateWith { FlatEyes(faceGeometry(it)) }
}

private fun toSvg(paths: List<List<PathCommand>>): String = paths.flatten().joinToString(" ") { c ->
    when (c) {
        is PathCommand.MoveTo -> "M${c.x} ${c.y}"
        is PathCommand.LineTo -> "L${c.x} ${c.y}"
        is PathCommand.CubicTo -> "C${c.x1} ${c.y1} ${c.x2} ${c.y2} ${c.x} ${c.y}"
        PathCommand.Close -> "Z"
    }
}

private fun toArray(paths: List<List<PathCommand>>): FloatArray {
    val out = ArrayList<Float>()
    for (c in paths.flatten()) {
        when (c) {
            is PathCommand.MoveTo -> {
                out += FacehashRenderModel.OP_MOVE.toFloat(); out += c.x; out += c.y
            }
            is PathCommand.LineTo -> {
                out += FacehashRenderModel.OP_LINE.toFloat(); out += c.x; out += c.y
            }
            is PathCommand.CubicTo -> {
                out += FacehashRenderModel.OP_CUBIC.toFloat()
                out += c.x1; out += c.y1; out += c.x2; out += c.y2; out += c.x; out += c.y
            }
            PathCommand.Close -> out += FacehashRenderModel.OP_CLOSE.toFloat()
        }
    }
    return out.toFloatArray()
}

/** Builds the [FacehashRenderModel] of this scene. See [FacehashRenderModel.Companion.build]. */
@Suppress("LongParameterList")
fun FacehashScene.toRenderModel(
    side: Float,
    originX: Float = 0f,
    originY: Float = 0f,
    backgroundArgb: Long = FacehashPalette.DEFAULT_COLORS_ARGB[data.colorIndex % DefaultColorCount],
    leftBlink: Float = 1f,
    rightBlink: Float = 1f,
    showInitial: Boolean = true,
    mouth: String? = null
): FacehashRenderModel {
    val unit = side / FacehashStyle.VIEW_BOX
    val eyes = flatEyes.getValue(data.faceType)
    val left = eyeTransform(side, originX, originY, FacehashEye.LEFT, leftBlink)
    val right = eyeTransform(side, originX, originY, FacehashEye.RIGHT, rightBlink)
    val text = projection.toAffineTransform(side, originX, originY)
    return FacehashRenderModel(
        side = side,
        originX = originX,
        originY = originY,
        cornerRadius = FacehashStyle.CORNER_RADIUS_DP,
        colorIndex = data.colorIndex,
        backgroundArgb = backgroundArgb,
        highlightCenterX = originX + gradientCenter.x / PercentDivisor * side,
        highlightCenterY = originY + gradientCenter.y / PercentDivisor * side,
        highlightRadius = FacehashStyle.GRADIENT_RADIUS_FRACTION * side,
        highlightAlpha = FacehashStyle.GRADIENT_ALPHA,
        highlightFadeStop = FacehashStyle.GRADIENT_FADE_STOP,
        leftEyeSvg = eyes.leftSvg,
        rightEyeSvg = eyes.rightSvg,
        leftEyeCommands = eyes.leftCommands,
        rightEyeCommands = eyes.rightCommands,
        leftEyeA = left.a, leftEyeB = left.b, leftEyeC = left.c, leftEyeD = left.d,
        leftEyeTx = left.tx, leftEyeTy = left.ty,
        rightEyeA = right.a, rightEyeB = right.b, rightEyeC = right.c, rightEyeD = right.d,
        rightEyeTx = right.tx, rightEyeTy = right.ty,
        text = mouth ?: if (showInitial) data.initial else "",
        textX = originX + initialLayout.x * unit,
        textY = originY + initialLayout.y * unit,
        textFontSize = initialLayout.fontSize * unit,
        textA = text.a, textB = text.b, textC = text.c, textD = text.d, textTx = text.tx, textTy = text.ty,
        mouthX = originX + side / 2f,
        mouthY = originY + side * FacehashStyle.MOUTH_Y_FRACTION,
        rotationX = rotation.x,
        rotationY = rotation.y,
        restRotationX = restRotation.x,
        restRotationY = restRotation.y,
        blinkDelaySeconds = data.blinkTimings.left.delay,
        blinkDurationSeconds = data.blinkTimings.left.duration
    )
}
