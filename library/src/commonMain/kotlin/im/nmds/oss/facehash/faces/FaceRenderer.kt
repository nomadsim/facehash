package im.nmds.oss.facehash.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/**
 * Renders the face eyes based on the face type.
 *
 * @param faceType The type of face to render
 * @param color The color to fill the paths with (typically black for contrast)
 * @param modifier Modifier for the composable
 */
@Composable
fun FaceRenderer(
    faceType: FaceType,
    color: Color = Color.Black,
    modifier: Modifier = Modifier
) {
    val geometry = remember(faceType) { faceGeometry(faceType) }
    val paths = remember(geometry) {
        (geometry.leftEyePaths + geometry.rightEyePaths).map { PathParser().parsePathString(it).toPath() }
    }
    val viewBoxWidth = geometry.viewBoxWidth
    val viewBoxHeight = geometry.viewBoxHeight

    Canvas(modifier = modifier.aspectRatio(viewBoxWidth / viewBoxHeight)) {
        val scale = minOf(size.width / viewBoxWidth, size.height / viewBoxHeight)
        val offsetX = (size.width - viewBoxWidth * scale) / 2
        val offsetY = (size.height - viewBoxHeight * scale) / 2

        translate(left = offsetX, top = offsetY) {
            scale(scale = scale, pivot = Offset.Zero) {
                paths.forEach { drawPath(path = it, color = color) }
            }
        }
    }
}
