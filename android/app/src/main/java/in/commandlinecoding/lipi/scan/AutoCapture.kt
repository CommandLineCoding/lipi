package `in`.commandlinecoding.lipi.scan

import kotlin.math.abs
import kotlin.math.hypot

/**
 * How steady and how long a page must be held before Lipi takes the photo by itself. The distances are fractions of the
 * picture (the corners are stored that way), so they do not depend on the camera resolution.
 */
data class AutoCaptureConfig(
    /** The page must stay within [maxCornerShift] of where it started for this long. */
    val holdMillis: Long = 1000,
    /** The most any corner may drift from the starting position while holding, as a fraction of the picture. */
    val maxCornerShift: Float = 0.02f,
    /** An outline smaller than this share of the picture is more likely a false detection than a page. */
    val minArea: Float = 0.15f,
    /** After a photo, wait at least this long before the next one. */
    val cooldownMillis: Long = 1500,
    /** After a photo, the page must move this far (or disappear) before the next photo can be taken. */
    val leaveShift: Float = 0.1f,
)

sealed interface AutoCaptureState {
    /** No usable page, or something is in the way (a hint is shown, a photo is being taken). */
    data object Searching : AutoCaptureState

    /** A page is being held; [progress] runs from 0 to 1 and the photo is taken at 1. */
    data class Holding(val progress: Float) : AutoCaptureState

    /** Take the photo now. Returned once per photo. */
    data object Capture : AutoCaptureState

    /** A photo was just taken; waiting for the page to be moved or taken away. */
    data object Waiting : AutoCaptureState
}

/**
 * Decides when to take a photo by itself: when an outline of a plausible size has stayed put for [AutoCaptureConfig.holdMillis].
 * Feed it the current outline (or null) and the time, repeatedly, whether or not the outline changed: a perfectly steady
 * page produces no new frames, so the clock has to drive it. Not thread-safe; call it from one place.
 */
class AutoCaptureTracker(private val config: AutoCaptureConfig = AutoCaptureConfig()) {
    private var reference: PageQuad? = null
    private var holdingSince = 0L
    private var firedQuad: PageQuad? = null
    private var firedAt = 0L

    /** [blocked] is true while something should stop the photo, for example a "too dark" hint: the hold starts again once it clears. */
    fun update(quad: PageQuad?, nowMillis: Long, blocked: Boolean = false): AutoCaptureState {
        firedQuad?.let { fired ->
            val cooled = nowMillis - firedAt >= config.cooldownMillis
            val left = quad == null || shift(quad, fired) > config.leaveShift
            if (!(cooled && left)) return AutoCaptureState.Waiting
            firedQuad = null
        }
        if (quad == null || blocked || area(quad) < config.minArea) {
            reference = null
            return AutoCaptureState.Searching
        }
        val start = reference
        if (start == null || shift(quad, start) > config.maxCornerShift) {
            reference = quad
            holdingSince = nowMillis
            return AutoCaptureState.Holding(0f)
        }
        val held = nowMillis - holdingSince
        if (held >= config.holdMillis) {
            firedQuad = quad
            firedAt = nowMillis
            reference = null
            return AutoCaptureState.Capture
        }
        return AutoCaptureState.Holding(held.toFloat() / config.holdMillis)
    }

    /** Forget everything, for example when auto-capture is switched off. */
    fun reset() {
        reference = null
        firedQuad = null
    }

    companion object {
        /** The largest distance any corner of [a] is from the same corner of [b], as a fraction of the picture. */
        fun shift(a: PageQuad, b: PageQuad): Float =
            a.corners.indices.maxOf { hypot(a.corners[it].x - b.corners[it].x, a.corners[it].y - b.corners[it].y) }

        /** The share of the picture the outline covers (shoelace formula). */
        fun area(q: PageQuad): Float {
            var sum = 0f
            for (i in 0 until 4) {
                val p = q.corners[i]
                val n = q.corners[(i + 1) % 4]
                sum += p.x * n.y - n.x * p.y
            }
            return abs(sum) / 2f
        }
    }
}
