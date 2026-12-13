package im.nmds.oss.facehash

import im.nmds.oss.facehash.core.FacehashAffineTransform
import im.nmds.oss.facehash.core.FacehashEye
import im.nmds.oss.facehash.core.FacehashPalette
import im.nmds.oss.facehash.core.FacehashPose
import im.nmds.oss.facehash.core.FacehashRenderModel
import im.nmds.oss.facehash.core.FacehashRestPose
import im.nmds.oss.facehash.core.FacehashRotation
import im.nmds.oss.facehash.core.FacehashStyle
import im.nmds.oss.facehash.core.Intensity3D
import im.nmds.oss.facehash.core.createFacehashScene
import im.nmds.oss.facehash.core.eyeTransform
import im.nmds.oss.facehash.core.posedAt
import im.nmds.oss.facehash.core.toRenderModel
import im.nmds.oss.facehash.faces.FaceType
import im.nmds.oss.facehash.faces.PathCommand
import im.nmds.oss.facehash.faces.faceGeometry
import im.nmds.oss.facehash.faces.parseSvgPath
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FacehashRenderModelTest {

    private fun near(expected: Float, actual: Float, message: String = "") {
        assertTrue(abs(expected - actual) < 1e-3f, "$message expected $expected but was $actual")
    }

    private fun decode(a: FloatArray): List<PathCommand> {
        val out = mutableListOf<PathCommand>()
        var i = 0
        while (i < a.size) {
            when (a[i++].toInt()) {
                FacehashRenderModel.OP_MOVE -> { out += PathCommand.MoveTo(a[i], a[i + 1]); i += 2 }
                FacehashRenderModel.OP_LINE -> { out += PathCommand.LineTo(a[i], a[i + 1]); i += 2 }
                FacehashRenderModel.OP_CUBIC -> {
                    out += PathCommand.CubicTo(a[i], a[i + 1], a[i + 2], a[i + 3], a[i + 4], a[i + 5]); i += 6
                }
                FacehashRenderModel.OP_CLOSE -> out += PathCommand.Close
                else -> error("bad op")
            }
        }
        return out
    }

    /** A name whose face is of [type]. */
    private fun nameFor(type: FaceType): String =
        (0..10_000).map { "face-$it" }.first { createFacehashScene(it, 5).data.faceType == type }

    @Test
    fun eyeCommandsAndSvgMatchGeometryForEveryFaceType() {
        for (type in FaceType.entries) {
            val name = nameFor(type)
            val scene = createFacehashScene(name, 5)
            val model = scene.toRenderModel(side = 100f)
            val geometry = faceGeometry(type)
            assertEquals(geometry.leftEyeCommands.flatten(), decode(model.leftEyeCommands), "$type left")
            assertEquals(geometry.rightEyeCommands.flatten(), decode(model.rightEyeCommands), "$type right")
            assertEquals(geometry.leftEyeCommands.flatten(), parseSvgPath(model.leftEyeSvg), "$type left svg")
            assertEquals(geometry.rightEyeCommands.flatten(), parseSvgPath(model.rightEyeSvg), "$type right svg")
        }
    }

    @Test
    fun eyeTransformsMatchScene() {
        val scene = createFacehashScene("John", 5, Intensity3D.DRAMATIC)
        val model = scene.toRenderModel(side = 80f, originX = 5f, originY = 7f, leftBlink = 0.2f, rightBlink = 1f)
        val left = scene.eyeTransform(80f, 5f, 7f, FacehashEye.LEFT, 0.2f)
        val right = scene.eyeTransform(80f, 5f, 7f, FacehashEye.RIGHT, 1f)
        assertEquals(left, FacehashAffineTransform(
            model.leftEyeA, model.leftEyeB, model.leftEyeC, model.leftEyeD, model.leftEyeTx, model.leftEyeTy
        ))
        assertEquals(right, FacehashAffineTransform(
            model.rightEyeA, model.rightEyeB, model.rightEyeC, model.rightEyeD, model.rightEyeTx, model.rightEyeTy
        ))
    }

    @Test
    fun identityProjectionMapsEyeBoundsIntoFaceBox() {
        val side = 200f
        val ox = 13f
        val oy = 29f
        for (type in FaceType.entries) {
            val scene = createFacehashScene(nameFor(type), 5, Intensity3D.NONE)
            val g = scene.faceGeometry
            val t = scene.eyeTransform(side, ox, oy)
            val k = side / 100f
            val topLeft = t.map(0f, 0f)
            val bottomRight = t.map(g.viewBoxWidth, g.viewBoxHeight)
            near(scene.faceBox.x * k + ox, topLeft.x, "$type x0")
            near(scene.faceBox.y * k + oy, topLeft.y, "$type y0")
            near((scene.faceBox.x + scene.faceBox.width) * k + ox, bottomRight.x, "$type x1")
            near((scene.faceBox.y + scene.faceBox.height) * k + oy, bottomRight.y, "$type y1")
            // Eye bounds corners stay inside the face box.
            val b = g.leftEyeBounds
            for ((x, y) in listOf(b.left to b.top, b.right to b.bottom)) {
                val p = t.map(x, y)
                assertTrue(p.x >= topLeft.x - 1e-3f && p.x <= bottomRight.x + 1e-3f)
                assertTrue(p.y >= topLeft.y - 1e-3f && p.y <= bottomRight.y + 1e-3f)
            }
        }
    }

    @Test
    fun textHighlightAndBackground() {
        val scene = createFacehashScene("john", 5, Intensity3D.DRAMATIC)
        val side = 150f
        val m = scene.toRenderModel(side = side, originX = 10f, originY = 20f)
        assertEquals("J", m.text)
        assertEquals(FacehashPalette.DEFAULT_COLORS_ARGB[scene.data.colorIndex], m.backgroundArgb)
        near(10f + scene.gradientCenter.x / 100f * side, m.highlightCenterX)
        near(20f + scene.gradientCenter.y / 100f * side, m.highlightCenterY)
        near(FacehashStyle.GRADIENT_RADIUS_FRACTION * side, m.highlightRadius)
        near(10f + 50f * 1.5f, m.textX)
        near(20f + 70f * 1.5f, m.textY)
        near(26f * 1.5f, m.textFontSize)
        near(FacehashStyle.MOUTH_Y_FRACTION * side + 20f, m.mouthY)
        assertEquals(scene.rotation.x, m.rotationX)
        assertEquals(scene.restRotation.y, m.restRotationY)

        assertEquals("", scene.toRenderModel(side = side, showInitial = false).text)
        assertEquals("x", scene.toRenderModel(side = side, showInitial = false, mouth = "x").text)
        assertEquals("x", scene.toRenderModel(side = side, mouth = "x").text)
    }

    @Test
    fun primitiveBuildMatchesSceneBuild() {
        val rotation = FacehashRotation(0.4f, -0.6f)
        val viaPrimitives = FacehashRenderModel.build(
            "Alice", 5, Intensity3D.MEDIUM, FacehashRestPose.SEED_AVOID_FRONT,
            rotation.x, rotation.y, 64f, 1f, 0.3f, true, null
        )
        val scene = createFacehashScene("Alice", 5, Intensity3D.MEDIUM, FacehashRestPose.SEED_AVOID_FRONT, FacehashPose.FRONT)
            .posedAt(rotation)
        val viaScene = FacehashRenderModel.build(
            scene, 64f, 0f, 0f, FacehashPalette.DEFAULT_COLORS_ARGB[scene.data.colorIndex], 1f, 0.3f, true, null
        )
        assertEquals(viaScene.leftEyeTx, viaPrimitives.leftEyeTx)
        assertEquals(viaScene.rightEyeD, viaPrimitives.rightEyeD)
        assertEquals(viaScene.textTx, viaPrimitives.textTx)
        assertEquals(viaScene.highlightCenterX, viaPrimitives.highlightCenterX)
        assertEquals(viaScene.restRotationX, viaPrimitives.restRotationX)
        assertEquals("A", viaPrimitives.text)
        val rest = FacehashRenderModel.restRotation("h", FacehashRestPose.SEED_AVOID_FRONT)
        assertEquals(listOf(0f, 1f), rest.toList())
    }
}
