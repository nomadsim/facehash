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

/**
 * Constants of one [Intensity3D] level. At a full turn on an axis the face moves [translate]
 * view-box units, compresses by [compress] (fraction of its size), skews by [skewX] / [skewY]
 * degrees, and the highlight moves [gradientShift] view-box units the other way.
 */
data class FacehashProjectionPreset(
    val translate: Float,
    val compress: Float,
    val skewX: Float,
    val skewY: Float,
    val gradientShift: Float
)

private val NonePreset = FacehashProjectionPreset(0f, 0f, 0f, 0f, 0f)
private val SubtlePreset = FacehashProjectionPreset(2.25f, 0.035f, 1.5f, 0.75f, 2.5f)
private val MediumPreset = FacehashProjectionPreset(3.5f, 0.055f, 2.5f, 1.25f, 4f)
private val DramaticPreset = FacehashProjectionPreset(5f, 0.08f, 3.5f, 1.75f, 6f)

/** Projection constants of this intensity level. */
val Intensity3D.preset: FacehashProjectionPreset
    get() = when (this) {
        Intensity3D.NONE -> NonePreset
        Intensity3D.SUBTLE -> SubtlePreset
        Intensity3D.MEDIUM -> MediumPreset
        Intensity3D.DRAMATIC -> DramaticPreset
    }

/**
 * Projection of the face group at any [rotation] (clamped to [-1, 1] per axis). At the seeded
 * integer rotations this is exactly the SEED projection; at [FacehashRotation.FRONT] it is the
 * identity.
 */
fun facehashProjection(rotation: FacehashRotation, intensity3d: Intensity3D): FacehashProjection {
    val r = rotation.clamped()
    val preset = intensity3d.preset
    return FacehashProjection(
        translateX = r.y * preset.translate,
        translateY = r.x * -preset.translate,
        scaleX = 1f - abs(r.y) * preset.compress,
        scaleY = 1f - abs(r.x) * preset.compress,
        skewX = r.x * -preset.skewX,
        skewY = r.y * preset.skewY
    )
}

/** Highlight (gradient) centre at [rotation], in percent of the avatar size. */
fun facehashGradientCenter(rotation: FacehashRotation, intensity3d: Intensity3D): FacehashPoint {
    val r = rotation.clamped()
    val preset = intensity3d.preset
    return FacehashPoint(x = Center - r.y * preset.gradientShift, y = Center + r.x * preset.gradientShift)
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
    /** Projection at [rotation]. */
    val projection: FacehashProjection,
    /** Gradient centre in percent of the avatar size. */
    val gradientCenter: FacehashPoint,
    val faceBox: FacehashBox,
    val initialLayout: FacehashInitialLayout,
    /**
     * Pose the scene was created with. Scenes created from an explicit rotation report
     * [FacehashPose.FRONT] when it is (0, 0) and [FacehashPose.SEED] otherwise; [posedAt] keeps it.
     */
    val pose: FacehashPose,
    /** Intensity the projection was computed with; [posedAt] reuses it. */
    val intensity3d: Intensity3D = Intensity3D.DRAMATIC,
    /** Rotation the face rests at (the seed, adjusted by the [FacehashRestPose]). */
    val restRotation: FacehashRotation = data.rotation.toFacehashRotation(),
    /** Rotation [projection] and [gradientCenter] were computed at. */
    val rotation: FacehashRotation = when (pose) {
        FacehashPose.SEED -> data.rotation.toFacehashRotation()
        FacehashPose.FRONT -> FacehashRotation.FRONT
    }
)

/** Creates the pure scene description for a name, in the seeded or front [pose]. */
fun createFacehashScene(
    name: String,
    colorsLength: Int = DefaultColorCount,
    intensity3d: Intensity3D = Intensity3D.DRAMATIC,
    pose: FacehashPose = FacehashPose.SEED
): FacehashScene = createFacehashScene(name, colorsLength, intensity3d, FacehashRestPose.SEED, pose)

/**
 * Creates the scene for a name resting at [restPose]. [pose] SEED projects the rest rotation,
 * FRONT the identity.
 */
fun createFacehashScene(
    name: String,
    colorsLength: Int = DefaultColorCount,
    intensity3d: Intensity3D = Intensity3D.DRAMATIC,
    restPose: FacehashRestPose,
    pose: FacehashPose = FacehashPose.SEED
): FacehashScene {
    val hash = stringHash(name)
    val rest = restRotationForHash(hash, restPose)
    val rotation = if (pose == FacehashPose.FRONT) FacehashRotation.FRONT else rest
    return buildScene(computeFacehash(name, hash, colorsLength), intensity3d, rest, rotation, pose)
}

/**
 * Creates the scene for a name posed at any [rotation]. SEED is the special case
 * `rotation = data.rotation` and FRONT the case (0, 0).
 */
fun createFacehashScene(
    name: String,
    colorsLength: Int = DefaultColorCount,
    intensity3d: Intensity3D = Intensity3D.DRAMATIC,
    rotation: FacehashRotation,
    restPose: FacehashRestPose = FacehashRestPose.SEED
): FacehashScene {
    val pose = if (rotation == FacehashRotation.FRONT) FacehashPose.FRONT else FacehashPose.SEED
    val hash = stringHash(name)
    val rest = restRotationForHash(hash, restPose)
    return buildScene(computeFacehash(name, hash, colorsLength), intensity3d, rest, rotation, pose)
}

private fun buildScene(
    data: FacehashData,
    intensity3d: Intensity3D,
    restRotation: FacehashRotation,
    rotation: FacehashRotation,
    pose: FacehashPose
): FacehashScene {
    val geometry = faceGeometry(data.faceType)
    val aspectRatio = geometry.viewBoxWidth / max(geometry.viewBoxHeight, MinViewBoxHeight)
    val faceHeight = FaceWidth / aspectRatio
    return FacehashScene(
        data = data,
        faceGeometry = geometry,
        projection = facehashProjection(rotation, intensity3d),
        gradientCenter = facehashGradientCenter(rotation, intensity3d),
        faceBox = FacehashBox(
            x = Center - FaceWidth / 2f,
            y = FaceCenterY - faceHeight / 2f,
            width = FaceWidth,
            height = faceHeight
        ),
        initialLayout = FacehashInitialLayout(x = Center, y = InitialY, fontSize = InitialFontSize),
        pose = pose,
        intensity3d = intensity3d,
        restRotation = restRotation,
        rotation = rotation
    )
}

/** This scene re-projected at [rotation], with the same intensity. Cheap: no hashing or parsing. */
fun FacehashScene.posedAt(rotation: FacehashRotation): FacehashScene = copy(
    projection = facehashProjection(rotation, intensity3d),
    gradientCenter = facehashGradientCenter(rotation, intensity3d),
    rotation = rotation
)

private fun lerp(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction

/**
 * Interpolates this scene toward the front-facing pose. Equals `posedAt(rotation * (1 - progress))`
 * for progress in [0, 1]. [progress] 0 returns this scene,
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
    ),
    rotation = FacehashRotation(lerp(rotation.x, 0f, progress), lerp(rotation.y, 0f, progress))
)
