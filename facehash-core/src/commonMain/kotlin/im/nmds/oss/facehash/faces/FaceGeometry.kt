package im.nmds.oss.facehash.faces

/**
 * Static geometry of a face: view-box size and the SVG path data of each eye.
 */
data class FaceGeometry(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val leftEyePaths: List<String>,
    val rightEyePaths: List<String>
) {
    /** Parsed left-eye path commands, one list per path. */
    val leftEyeCommands: List<List<PathCommand>> by lazy { leftEyePaths.map(::parseSvgPath) }

    /** Parsed right-eye path commands, one list per path. */
    val rightEyeCommands: List<List<PathCommand>> by lazy { rightEyePaths.map(::parseSvgPath) }

    /** Union of the tight bounds of all left-eye paths, in view-box units. */
    val leftEyeBounds: FacehashRect by lazy { unionBounds(leftEyeCommands) }

    /** Union of the tight bounds of all right-eye paths, in view-box units. */
    val rightEyeBounds: FacehashRect by lazy { unionBounds(rightEyeCommands) }

    private fun unionBounds(paths: List<List<PathCommand>>): FacehashRect {
        val b = paths.map(::pathBounds)
        return FacehashRect(
            left = b.minOf { it.left },
            top = b.minOf { it.top },
            right = b.maxOf { it.right },
            bottom = b.maxOf { it.bottom }
        )
    }
}

private val geometries: Map<FaceType, FaceGeometry> by lazy { FaceType.entries.associateWith(::buildGeometry) }

/** Returns the cached static [FaceGeometry] (view-box and eye paths) of [faceType]. */
fun faceGeometry(faceType: FaceType): FaceGeometry = geometries.getValue(faceType)

private fun buildGeometry(faceType: FaceType): FaceGeometry = when (faceType) {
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
