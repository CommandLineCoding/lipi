package `in`.commandlinecoding.lipi.scan

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import `in`.commandlinecoding.lipi.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The page outline found in the latest camera frame, in the upright picture of [width] by [height] pixels. */
data class LiveOutline(val quad: PageQuad, val width: Int, val height: Int)

/**
 * Runs the detector on camera frames (RGBA) and publishes a steadied outline. Frames arrive on the analysis thread, one
 * at a time; slow frames are dropped by the camera, so the outline always follows the newest picture that could be handled.
 */
class LiveDetector(private val detector: PageDetector) : ImageAnalysis.Analyzer, AutoCloseable {
    private val _outline = MutableStateFlow<LiveOutline?>(null)
    val outline: StateFlow<LiveOutline?> = _outline.asStateFlow()

    private val _hint = MutableStateFlow<QualityHint?>(null)

    /** What is wrong with the picture right now (too dark, blurry), or null. Checked on every third frame. */
    val hint: StateFlow<QualityHint?> = _hint.asStateFlow()
    private val hints = QualityHints()
    private var frameCount = 0

    private var smoother: QuadSmoother? = null
    private var smootherWidth = 0
    private var smootherHeight = 0
    private val latency = LatencyLog("LipiDetect")
    @Volatile private var closed = false

    override fun analyze(image: ImageProxy) {
        try {
            if (closed) return
            val plane = image.planes[0]
            val width = image.width
            val height = image.height
            val started = System.nanoTime()
            val found = detector.detect(plane.buffer, width, height, plane.rowStride)
            if (BuildConfig.DEBUG) latency.record((System.nanoTime() - started) / 1e6, found?.confidence?.toDouble() ?: 0.0)

            if (smoother == null || smootherWidth != width || smootherHeight != height) {
                smoother?.close()
                smoother = QuadSmoother(width, height)
                smootherWidth = width
                smootherHeight = height
            }
            // The network always answers with a quad; a low confidence means there is probably no page to see.
            val corners = found?.takeIf { it.confidence >= MIN_CONFIDENCE }?.corners
            val steady = smoother?.update(corners, image.imageInfo.timestamp / 1e9)
            if (frameCount++ % QUALITY_EVERY == 0) {
                val area = steady?.let { boundingBox(it, width, height) } ?: centre(width, height)
                val quality = FrameQualityMeter.measure(plane.buffer, width, height, plane.rowStride, area[0], area[1], area[2], area[3])
                _hint.value = hints.update(quality, checkSharpness = steady != null)
                // For tuning the thresholds on a phone: adb logcat -s LipiQuality
                if (BuildConfig.DEBUG && quality != null) {
                    android.util.Log.d("LipiQuality", "brightness=%.0f sharpness=%.0f page=%b hint=%s".format(quality.brightness, quality.sharpness, steady != null, _hint.value))
                }
            }
            val turns = image.imageInfo.rotationDegrees / 90
            val quad = steady?.let { PageQuad.fromPixels(it, width, height) }?.rotatedClockwise(turns)
            _outline.value = quad?.let {
                if (turns % 2 == 0) LiveOutline(it, width, height) else LiveOutline(it, height, width)
            }
        } finally {
            image.close()
        }
    }

    /** Stops the analysis and frees the native detector. Frames that arrive afterwards are ignored. */
    override fun close() {
        closed = true
        smoother?.close()
        smoother = null
        detector.close()
    }

    companion object {
        /**
         * Below this the outline is not shown. The confidence is the lowest corner heat-map peak, which tops out at about 0.06
         * (see models/page-net/MODEL_CARD.md). On the held-out real photos 0.04 keeps 94% of the detections that overlap
         * the page by 0.9 or more and drops most of the poor ones.
         */
        const val MIN_CONFIDENCE = 0.04f

        /** The picture is judged on every this-many-th frame; the camera delivers about twenty a second. */
        private const val QUALITY_EVERY = 3

        /** The box around the four corners ([xy] in pixels), a little larger so the page edge is inside it: left, top, right, bottom. */
        internal fun boundingBox(xy: FloatArray, width: Int, height: Int): IntArray {
            val xs = floatArrayOf(xy[0], xy[2], xy[4], xy[6])
            val ys = floatArrayOf(xy[1], xy[3], xy[5], xy[7])
            val padX = 0.04f * width
            val padY = 0.04f * height
            return intArrayOf((xs.min() - padX).toInt(), (ys.min() - padY).toInt(), (xs.max() + padX).toInt(), (ys.max() + padY).toInt())
        }

        /** The middle 70% of the frame, used when no page is in view. */
        internal fun centre(width: Int, height: Int) = intArrayOf((width * 0.15f).toInt(), (height * 0.15f).toInt(), (width * 0.85f).toInt(), (height * 0.85f).toInt())
    }
}
