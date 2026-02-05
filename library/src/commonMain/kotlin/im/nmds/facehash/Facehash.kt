package im.nmds.facehash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import im.nmds.facehash.core.computeFacehash
import im.nmds.facehash.faces.FaceRenderer
import androidx.compose.material3.Text

private const val FontSizeRatio = 0.26f
private const val GradientAlpha = 0.15f
private const val MouthTopPaddingRatio = 0.08f
private const val FaceWidthFraction = 0.6f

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
@Suppress("LongParameterList", "LongMethod")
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
    onRenderMouth: (@Composable () -> Unit)? = null
) {
    val density = LocalDensity.current

    // Compute deterministic face data from name
    val facehashData = remember(name, colors.size) {
        computeFacehash(name = name, colorsLength = colors.size)
    }

    // Get the background color
    val backgroundColor = remember(colors, facehashData.colorIndex) {
        getColor(colors, facehashData.colorIndex)
    }

    // Hover interaction
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    // Animated rotation values
    val targetRotationX = if (isHovered && interactive) 0f else facehashData.rotation.x * intensity3d.rotateRange
    val targetRotationY = if (isHovered && interactive) 0f else facehashData.rotation.y * intensity3d.rotateRange

    val animatedRotationX by animateFloatAsState(
        targetValue = targetRotationX,
        animationSpec = tween(durationMillis = 300),
        label = "rotationX"
    )
    val animatedRotationY by animateFloatAsState(
        targetValue = targetRotationY,
        animationSpec = tween(durationMillis = 300),
        label = "rotationY"
    )

    // Calculate font size based on avatar size (26% of size, matching CSS 26cqw)
    val fontSize = with(density) { (size.value * FontSizeRatio).dp.toSp() }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .hoverable(interactionSource = interactionSource, enabled = interactive)
            .then(
                if (variant == Variant.GRADIENT) {
                    Modifier.drawWithContent {
                        drawContent()
                        // Gradient overlay - radial gradient from center
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = GradientAlpha),
                                    Color.Transparent
                                ),
                                radius = this.size.minDimension
                            )
                        )
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Face container with 3D transform
        // Center items in container; mouth has 8% top padding
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (intensity3d != Intensity3D.NONE) {
                        rotationX = animatedRotationX
                        rotationY = animatedRotationY
                        cameraDistance = intensity3d.cameraDistance * density.density
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val mouthTopPadding = size * MouthTopPaddingRatio

            // Face (eyes) - width: 60%, height determined by aspect ratio
            FaceRenderer(
                faceType = facehashData.faceType,
                color = Color.Black,
                modifier = Modifier.fillMaxWidth(FaceWidthFraction)
            )

            // Mouth area: custom renderer or initial letter
            if (onRenderMouth != null || showInitial) {
                Spacer(modifier = Modifier.height(mouthTopPadding))
            }

            if (onRenderMouth != null) {
                Box(contentAlignment = Alignment.Center) {
                    onRenderMouth()
                }
            } else if (showInitial) {
                Text(
                    text = facehashData.initial,
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
