package im.nmds.oss.facehash.faces

/**
 * Static geometry of a face: view-box size and the SVG path data of each eye.
 */
data class FaceGeometry(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val leftEyePaths: List<String>,
    val rightEyePaths: List<String>
)

internal fun faceGeometry(faceType: FaceType): FaceGeometry = when (faceType) {
    FaceType.ROUND -> FaceGeometry(
        FacePaths.Round.VIEWBOX_WIDTH,
        FacePaths.Round.VIEWBOX_HEIGHT,
        listOf(FacePaths.Round.LEFT_EYE),
        listOf(FacePaths.Round.RIGHT_EYE)
    )
    FaceType.CROSS -> FaceGeometry(
        FacePaths.Cross.VIEWBOX_WIDTH,
        FacePaths.Cross.VIEWBOX_HEIGHT,
        listOf(FacePaths.Cross.LEFT_EYE),
        listOf(FacePaths.Cross.RIGHT_EYE)
    )
    FaceType.LINE -> FaceGeometry(
        FacePaths.Line.VIEWBOX_WIDTH,
        FacePaths.Line.VIEWBOX_HEIGHT,
        listOf(FacePaths.Line.LEFT_EYE_1, FacePaths.Line.LEFT_EYE_2),
        listOf(FacePaths.Line.RIGHT_EYE_1, FacePaths.Line.RIGHT_EYE_2)
    )
    FaceType.CURVED -> FaceGeometry(
        FacePaths.Curved.VIEWBOX_WIDTH,
        FacePaths.Curved.VIEWBOX_HEIGHT,
        listOf(FacePaths.Curved.LEFT_EYE),
        listOf(FacePaths.Curved.RIGHT_EYE)
    )
}
