package im.nmds.oss.facehash.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
    when (faceType) {
        FaceType.ROUND -> RoundFace(color = color, modifier = modifier)
        FaceType.CROSS -> CrossFace(color = color, modifier = modifier)
        FaceType.LINE -> LineFace(color = color, modifier = modifier)
        FaceType.CURVED -> CurvedFace(color = color, modifier = modifier)
    }
}

@Composable
private fun RoundFace(
    color: Color,
    modifier: Modifier = Modifier
) {
    val leftEyePath = remember { PathParser().parsePathString(FacePaths.Round.LEFT_EYE).toPath() }
    val rightEyePath = remember { PathParser().parsePathString(FacePaths.Round.RIGHT_EYE).toPath() }

    FaceCanvas(
        viewBoxWidth = FacePaths.Round.VIEWBOX_WIDTH,
        viewBoxHeight = FacePaths.Round.VIEWBOX_HEIGHT,
        color = color,
        paths = listOf(leftEyePath, rightEyePath),
        modifier = modifier
    )
}

@Composable
private fun CrossFace(
    color: Color,
    modifier: Modifier = Modifier
) {
    val leftEyePath = remember { PathParser().parsePathString(FacePaths.Cross.LEFT_EYE).toPath() }
    val rightEyePath = remember { PathParser().parsePathString(FacePaths.Cross.RIGHT_EYE).toPath() }

    FaceCanvas(
        viewBoxWidth = FacePaths.Cross.VIEWBOX_WIDTH,
        viewBoxHeight = FacePaths.Cross.VIEWBOX_HEIGHT,
        color = color,
        paths = listOf(leftEyePath, rightEyePath),
        modifier = modifier
    )
}

@Composable
private fun LineFace(
    color: Color,
    modifier: Modifier = Modifier
) {
    val leftEye1 = remember { PathParser().parsePathString(FacePaths.Line.LEFT_EYE_1).toPath() }
    val leftEye2 = remember { PathParser().parsePathString(FacePaths.Line.LEFT_EYE_2).toPath() }
    val rightEye1 = remember { PathParser().parsePathString(FacePaths.Line.RIGHT_EYE_1).toPath() }
    val rightEye2 = remember { PathParser().parsePathString(FacePaths.Line.RIGHT_EYE_2).toPath() }

    FaceCanvas(
        viewBoxWidth = FacePaths.Line.VIEWBOX_WIDTH,
        viewBoxHeight = FacePaths.Line.VIEWBOX_HEIGHT,
        color = color,
        paths = listOf(leftEye1, leftEye2, rightEye1, rightEye2),
        modifier = modifier
    )
}

@Composable
private fun CurvedFace(
    color: Color,
    modifier: Modifier = Modifier
) {
    val leftEyePath = remember { PathParser().parsePathString(FacePaths.Curved.LEFT_EYE).toPath() }
    val rightEyePath = remember { PathParser().parsePathString(FacePaths.Curved.RIGHT_EYE).toPath() }

    FaceCanvas(
        viewBoxWidth = FacePaths.Curved.VIEWBOX_WIDTH,
        viewBoxHeight = FacePaths.Curved.VIEWBOX_HEIGHT,
        color = color,
        paths = listOf(leftEyePath, rightEyePath),
        modifier = modifier
    )
}

/**
 * Generic canvas that renders SVG paths scaled to fit the container.
 */
@Composable
private fun FaceCanvas(
    viewBoxWidth: Float,
    viewBoxHeight: Float,
    color: Color,
    paths: List<Path>,
    modifier: Modifier = Modifier
) {
    val aspectRatio = viewBoxWidth / viewBoxHeight

    Canvas(
        modifier = modifier.aspectRatio(aspectRatio)
    ) {
        val scale = minOf(
            size.width / viewBoxWidth,
            size.height / viewBoxHeight
        )

        // Center the paths
        val offsetX = (size.width - viewBoxWidth * scale) / 2
        val offsetY = (size.height - viewBoxHeight * scale) / 2

        translate(left = offsetX, top = offsetY) {
            scale(scale = scale, pivot = Offset.Zero) {
                paths.forEach { path ->
                    drawPath(path = path, color = color)
                }
            }
        }
    }
}
