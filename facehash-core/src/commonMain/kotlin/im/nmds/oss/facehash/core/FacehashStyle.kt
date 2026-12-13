package im.nmds.oss.facehash.core

/** Visual constants shared by every renderer so they stay pixel-consistent. */
object FacehashStyle {
    /** Side of the square view-box the scene is expressed in. */
    const val VIEW_BOX: Float = 100f

    /** Vertical position of the mouth / initial as a fraction of the avatar side. */
    const val MOUTH_Y_FRACTION: Float = 0.7f

    /** Duration of the hover (look-straight) transition. */
    const val HOVER_TRANSITION_MILLIS: Int = 300

    /** Peak alpha of the white radial gradient overlay. */
    const val GRADIENT_ALPHA: Float = 0.15f

    /** Gradient radius as a fraction of the avatar side. */
    const val GRADIENT_RADIUS_FRACTION: Float = 0.7f

    /** Gradient stop (0..1) at which the overlay has faded to transparent. */
    const val GRADIENT_FADE_STOP: Float = 0.6f

    /** Corner radius in points/dp at any size (not scaled with the avatar). */
    const val CORNER_RADIUS_DP: Float = 8f

    /** Blink cycle fraction until which the eyes stay open. */
    const val BLINK_OPEN_UNTIL: Float = 0.92f

    /** Blink cycle fraction at which the eyes are fully closed. */
    const val BLINK_CLOSED_AT: Float = 0.96f

    /** Vertical eye scale when closed. */
    const val BLINK_CLOSED_SCALE: Float = 0.05f

    /** Easing applied to every blink keyframe segment. */
    val BLINK_EASING = CubicBezier(0.42f, 0f, 0.58f, 1f)

    /** Hover (look-straight) easing, fast-out-slow-in. */
    val HOVER_EASING = CubicBezier(0.4f, 0f, 0.2f, 1f)

    /** Duration of the turn into and out of an idle glance. Uses [HOVER_EASING]. */
    const val GLANCE_TRANSITION_MILLIS: Int = 450

    /**
     * Response (period) of the spring the face settles back with after touch tracking, as in
     * SwiftUI `.spring(response:dampingFraction:)`. Compose: `stiffness = (2 * PI / response)^2`.
     */
    const val RELEASE_SPRING_RESPONSE_SECONDS: Float = 0.4f

    /** Damping fraction of the release spring (Compose `dampingRatio`). */
    const val RELEASE_SPRING_DAMPING: Float = 0.6f

    /** Response of the spring the face follows a pointer with while it is down. */
    const val FOLLOW_SPRING_RESPONSE_SECONDS: Float = 0.15f

    /** Damping fraction of the follow spring. */
    const val FOLLOW_SPRING_DAMPING: Float = 1f
}
