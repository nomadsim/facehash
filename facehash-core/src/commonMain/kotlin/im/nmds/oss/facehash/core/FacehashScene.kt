package im.nmds.oss.facehash.core

import im.nmds.oss.facehash.faces.FaceGeometry
import im.nmds.oss.facehash.faces.faceGeometry
import kotlin.math.abs
import kotlin.math.max

private const val FaceWidth = 60f
private const val FaceCenterY = 37f
private const val InitialY = 70f
private const val InitialFontSize = 26f
private const val Center = 50f
private const val MinViewBoxHeight = 1f

/** Strength of the projected 3D effect. */
enum class Intensity3D { NONE, SUBTLE, MEDIUM, DRAMATIC }

private data class ProjectionPreset(
    val translate: Float,
    val compress: Float,
    val skewX: Float,
    val skewY: Float,
    val gradientShift: Float
)

private fun Intensity3D.preset(): ProjectionPreset = when (this) {
    Intensity3D.NONE -> ProjectionPreset(0f, 0f, 0f, 0f, 0f)
    Intensity3D.SUBTLE -> ProjectionPreset(2.25f, 0.035f, 1.5f, 0.75f, 2.5f)
    Intensity3D.MEDIUM -> ProjectionPreset(3.5f, 0.055f, 2.5f, 1.25f, 4f)
    Intensity3D.DRAMATIC -> ProjectionPreset(5f, 0.08f, 3.5f, 1.75f, 6f)
}

/** Pose of the face: its seeded rotation, or looking straight ahead. */
enum class FacehashPose { SEED, FRONT }

/**
 * Projection of the face group, in 100x100 view-box units.
 * Translation is in view-box units (= percent of the avatar size), skews in degrees.
 */
data class FacehashProjection(
    val translateX: Float,
    val translateY: Float,
    val scaleX: Float,
    val scaleY: Float,
    val skewX: Float,
    val skewY: Float
)

data class FacehashPoint(val x: Float, val y: Float)

data class FacehashBox(val x: Float, val y: Float, val width: Float, val height: Float)

data class FacehashInitialLayout(val x: Float, val y: Float, val fontSize: Float)

/** Everything needed to draw an avatar, expressed in 100x100 view-box units. */
data class FacehashScene(
    val data: FacehashData,
    val faceGeometry: FaceGeometry,
    val projection: FacehashProjection,
    /** Gradient centre in percent of the avatar size. */
    val gradientCenter: FacehashPoint,
    val faceBox: FacehashBox,
    val initialLayout: FacehashInitialLayout,
    val pose: FacehashPose
)

/** Creates the pure scene description for a name. */
fun createFacehashScene(
    name: String,
    colorsLength: Int = DefaultColorCount,
    intensity3d: Intensity3D = Intensity3D.DRAMATIC,
    pose: FacehashPose = FacehashPose.SEED
): FacehashScene {
    val data = computeFacehash(name = name, colorsLength = colorsLength)
    val rotX = if (pose == FacehashPose.FRONT) 0f else data.rotation.x.toFloat()
    val rotY = if (pose == FacehashPose.FRONT) 0f else data.rotation.y.toFloat()
    val preset = intensity3d.preset()
    val geometry = faceGeometry(data.faceType)
    val aspectRatio = geometry.viewBoxWidth / max(geometry.viewBoxHeight, MinViewBoxHeight)
    val faceHeight = FaceWidth / aspectRatio

    return FacehashScene(
        data = data,
        faceGeometry = geometry,
        projection = FacehashProjection(
            translateX = rotY * preset.translate,
            translateY = rotX * -preset.translate,
            scaleX = 1f - abs(rotY) * preset.compress,
            scaleY = 1f - abs(rotX) * preset.compress,
            skewX = rotX * -preset.skewX,
            skewY = rotY * preset.skewY
        ),
        gradientCenter = FacehashPoint(
            x = Center - rotY * preset.gradientShift,
            y = Center + rotX * preset.gradientShift
        ),
        faceBox = FacehashBox(
            x = Center - FaceWidth / 2f,
            y = FaceCenterY - faceHeight / 2f,
            width = FaceWidth,
            height = faceHeight
        ),
        initialLayout = FacehashInitialLayout(x = Center, y = InitialY, fontSize = InitialFontSize),
        pose = pose
    )
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction

/**
 * Interpolates this scene toward the front-facing pose: [progress] 0 returns this scene,
 * 1 returns an identity projection with the gradient centred. The [pose] field is left unchanged
 * (it describes the scene's seed, not the interpolation state).
 */
fun FacehashScene.lerpToFront(progress: Float): FacehashScene = copy(
    projection = FacehashProjection(
        translateX = lerp(projection.translateX, 0f, progress),
        translateY = lerp(projection.translateY, 0f, progress),
        scaleX = lerp(projection.scaleX, 1f, progress),
        scaleY = lerp(projection.scaleY, 1f, progress),
        skewX = lerp(projection.skewX, 0f, progress),
        skewY = lerp(projection.skewY, 0f, progress)
    ),
    gradientCenter = FacehashPoint(
        x = lerp(gradientCenter.x, Center, progress),
        y = lerp(gradientCenter.y, Center, progress)
    )
)
