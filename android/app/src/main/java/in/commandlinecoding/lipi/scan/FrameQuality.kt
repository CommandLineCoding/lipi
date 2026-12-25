package `in`.commandlinecoding.lipi.scan

import java.nio.ByteBuffer

/** How bright and how sharp the page area of a camera frame is. */
data class FrameQuality(
    /** Mean brightness, 0 (black) to 255 (white). */
    val brightness: Float,
    /** Variance of the Laplacian on a fixed [FrameQualityMeter.GRID] by GRID view of the page: high for crisp edges, low when blurred. */
    val sharpness: Float,
)

/** What is wrong with the picture, if anything. The hints stop auto-capture. */
enum class QualityHint { TooDark, Blurry }

/** Measures [FrameQuality] from an RGBA camera frame. */
object FrameQualityMeter {
    const val GRID = 160

    /**
     * Measures the area ([x0], [y0]) to ([x1], [y1]) of the frame (pixels, in the frame's own orientation). The area is
     * averaged down to GRID x GRID so that the result does not depend on the camera resolution or on how much of the
     * frame the page fills. Returns null when the area is smaller than the grid in either direction: a page that small
     * cannot be judged, and the hint then stays as it was.
     */
    fun measure(frame: ByteBuffer, width: Int, height: Int, rowStride: Int, x0: Int, y0: Int, x1: Int, y1: Int): FrameQuality? {
        val left = x0.coerceIn(0, width - 1)
        val top = y0.coerceIn(0, height - 1)
        val right = x1.coerceIn(left + 1, width)
        val bottom = y1.coerceIn(top + 1, height)
        val rw = right - left
        val rh = bottom - top
        if (rw < GRID || rh < GRID) return null
        val luma = FloatArray(GRID * GRID)
        val count = IntArray(GRID * GRID)
        // Reading every other pixel of a large area is enough for an average and halves the work.
        val step = maxOf(1, minOf(rw, rh) / GRID)
        var y = top
        while (y < bottom) {
            val cell = (y - top) * GRID / rh * GRID
            var x = left
            while (x < right) {
                val i = y * rowStride + x * 4
                val l = (77 * (frame.get(i).toInt() and 0xFF) + 150 * (frame.get(i + 1).toInt() and 0xFF) + 29 * (frame.get(i + 2).toInt() and 0xFF)) shr 8
                val c = cell + (x - left) * GRID / rw
                luma[c] += l.toFloat()
                count[c]++
                x += step
            }
            y += step
        }
        for (k in luma.indices) if (count[k] > 0) luma[k] /= count[k] else return null
        return FrameQuality(mean(luma), laplacianVariance(luma, GRID, GRID))
    }

    fun mean(values: FloatArray): Float {
        var sum = 0.0
        for (v in values) sum += v
        return (sum / values.size).toFloat()
    }

    /** Variance of the 4-neighbour Laplacian over the inside of a [w] by [h] picture. */
    fun laplacianVariance(g: FloatArray, w: Int, h: Int): Float {
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val l = 4 * g[y * w + x] - g[(y - 1) * w + x] - g[(y + 1) * w + x] - g[y * w + x - 1] - g[y * w + x + 1]
                sum += l
                sumSq += l * l
                n++
            }
        }
        val m = sum / n
        return (sumSq / n - m * m).toFloat()
    }
}

/** The numbers behind the hints; see ml/README.md ("Capture quality hints") for how they were chosen. */
data class QualityThresholds(
    /** Mean brightness below this is "too dark". */
    val minBrightness: Float = 70f,
    /** Laplacian variance below this (and not too dark) is "blurry". */
    val minSharpness: Float = 100f,
    /** A hint appears after this many bad measurements in a row, and goes after as many good ones. */
    val framesToChange: Int = 3,
)

/**
 * Turns a stream of measurements into the hint to show. A single odd frame (a hand passing, a shake) does not make a
 * hint flicker: it takes [QualityThresholds.framesToChange] in a row to show or clear one. Darkness wins over blur,
 * since a dark picture is also low in contrast and would always look blurry.
 */
class QualityHints(private val thresholds: QualityThresholds = QualityThresholds()) {
    private var shown: QualityHint? = null
    private var candidate: QualityHint? = null
    private var streak = 0

    /** [measured] is the latest measurement, or null when none could be made; [checkSharpness] is false when no page is in view. */
    fun update(measured: FrameQuality?, checkSharpness: Boolean): QualityHint? {
        val now = when {
            measured == null -> shown            // nothing to judge: keep what was shown
            measured.brightness < thresholds.minBrightness -> QualityHint.TooDark
            checkSharpness && measured.sharpness < thresholds.minSharpness -> QualityHint.Blurry
            else -> null
        }
        if (now == candidate) streak++ else { candidate = now; streak = 1 }
        if (streak >= thresholds.framesToChange) shown = candidate
        return shown
    }

    fun reset() {
        shown = null
        candidate = null
        streak = 0
    }
}
