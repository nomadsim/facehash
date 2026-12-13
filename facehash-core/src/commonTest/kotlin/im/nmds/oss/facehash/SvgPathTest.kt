package im.nmds.oss.facehash

import im.nmds.oss.facehash.faces.FaceType
import im.nmds.oss.facehash.faces.PathCommand
import im.nmds.oss.facehash.faces.faceGeometry
import im.nmds.oss.facehash.faces.parseSvgPath
import im.nmds.oss.facehash.faces.pathBounds
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SvgPathTest {
    private fun near(e: Float, a: Float) = assertTrue(abs(e - a) < 1e-3f, "expected $e but was $a")

    @Test
    fun allFacePathsParse() {
        for (type in FaceType.entries) {
            val g = faceGeometry(type)
            for (p in g.leftEyePaths + g.rightEyePaths) {
                val cmds = parseSvgPath(p)
                assertIs<PathCommand.MoveTo>(cmds.first())
                assertTrue(cmds.size > 1)
            }
        }
    }

    @Test
    fun relativeAndImplicit() {
        assertEquals(
            listOf(
                PathCommand.MoveTo(1f, 2f),
                PathCommand.LineTo(4f, 6f),
                PathCommand.LineTo(4f, 9f),
                PathCommand.LineTo(7f, 9f),
                PathCommand.Close
            ),
            parseSvgPath("m1 2 3 4 v3 H7z")
        )
        assertEquals(
            listOf(PathCommand.MoveTo(0f, 0f), PathCommand.LineTo(3f, 4f), PathCommand.LineTo(5f, 6f)),
            parseSvgPath("M0,0 L3,4 5,6")
        )
    }

    @Test
    fun numberFormats() {
        assertEquals(PathCommand.MoveTo(-1.5f, 0.5f), parseSvgPath("M-1.5.5")[0])
        val c = parseSvgPath("M0 0 L1.2.3")
        assertEquals(PathCommand.LineTo(1.2f, 0.3f), c[1])
        assertEquals(PathCommand.LineTo(10f, -5f), parseSvgPath("M0 0 L10-5")[1])
        assertEquals(PathCommand.LineTo(0.001f, 2f), parseSvgPath("M0 0 L1e-3 2")[1])
    }

    @Test
    fun unknownCommandThrows() {
        assertFailsWith<IllegalArgumentException> { parseSvgPath("M0 0 Q1 1 2 2") }
    }

    @Test
    fun roundLeftEyeBoundsAreTheCircle() {
        val b = pathBounds(parseSvgPath(faceGeometry(FaceType.ROUND).leftEyePaths.single()))
        near(0f, b.left); near(0f, b.top); near(14.4f, b.right); near(14.4f, b.bottom)
        near(7.2f, b.centerX); near(7.2f, b.centerY)
        val g = faceGeometry(FaceType.ROUND)
        near(7.2f, g.leftEyeBounds.centerX)
        near(55.2f, g.rightEyeBounds.centerX)
    }

    @Test
    fun boundsIncludeCubicExtrema() {
        // Control points reach y=10 but the curve peaks at 7.5.
        val b = pathBounds(parseSvgPath("M0 0 C0 10 10 10 10 0"))
        near(7.5f, b.bottom)
    }

    @Test
    fun closeResetsCursorToSubpathStart() {
        // After Z the cursor returns to (0,10); the cubic then peaks at y = 17.5.
        val b = pathBounds(parseSvgPath("M 0 10 L 0 0 Z C 0 20 10 20 10 10"))
        near(17.5f, b.bottom)
    }

    @Test
    fun linePathsBoundsAreUnionOfPaths() {
        val g = faceGeometry(FaceType.LINE)
        val each = g.leftEyeCommands.map(::pathBounds)
        val union = g.leftEyeBounds
        near(each.minOf { it.left }, union.left)
        near(each.minOf { it.top }, union.top)
        near(each.maxOf { it.right }, union.right)
        near(each.maxOf { it.bottom }, union.bottom)
        assertTrue(each.size > 1)
        for (b in each) assertTrue(union.right - union.left > b.right - b.left)
    }
}
