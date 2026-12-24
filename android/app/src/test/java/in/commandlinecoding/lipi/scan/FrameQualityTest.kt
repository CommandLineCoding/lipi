package `in`.commandlinecoding.lipi.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class FrameQualityTest {
    private val width = 480
    private val height = 360
    private val stride = width * 4 + 16  // rows are padded, as a camera may do

    /** An RGBA frame whose grey value at each pixel comes from [grey]. */
    private fun frame(grey: (Int, Int) -> Int): ByteBuffer {
        val b = ByteBuffer.allocate(stride * height)
        for (y in 0 until height) for (x in 0 until width) {
            val v = grey(x, y).coerceIn(0, 255).toByte()
            val i = y * stride + x * 4
            b.put(i, v); b.put(i + 1, v); b.put(i + 2, v); b.put(i + 3, 0xFF.toByte())
        }
        return b
    }

    private fun measure(b: ByteBuffer) = FrameQualityMeter.measure(b, width, height, stride, 0, 0, width, height)

    /** Vertical stripes 3 pixels wide between [lo] and [hi]; [softness] averages neighbouring columns to blur them. */
    private fun stripes(lo: Int, hi: Int, softness: Int = 0) = frame { x, _ ->
        fun raw(px: Int) = if ((px.coerceIn(0, width - 1) / 3) % 2 == 0) hi else lo
        val range = -softness..softness
        range.sumOf { raw(x + it) } / range.count()
    }

    @Test
    fun aFlatFrameHasItsOwnBrightnessAndNoSharpness() {
        val q = measure(frame { _, _ -> 200 })!!
        assertEquals(200f, q.brightness, 1f)
        assertEquals(0f, q.sharpness, 1e-3f)
    }

    @Test
    fun aDarkFrameIsDark() {
        assertTrue(measure(stripes(10, 60))!!.brightness < 70f)
        assertTrue(measure(stripes(150, 230))!!.brightness > 150f)
    }

    @Test
    fun blurringLowersSharpnessAlot() {
        val crisp = measure(stripes(30, 230))!!.sharpness
        val soft = measure(stripes(30, 230, softness = 3))!!.sharpness
        assertTrue("crisp=$crisp soft=$soft", crisp > 1000f)
        assertTrue("crisp=$crisp soft=$soft", soft < crisp / 4)
    }

    @Test
    fun theAreaIsReadWithItsRowPaddingAndOnlyThatArea() {
        val half = frame { x, _ -> if (x < width / 2) 20 else 220 }
        val left = FrameQualityMeter.measure(half, width, height, stride, 0, 0, width / 2 - 8, height)!!
        val right = FrameQualityMeter.measure(half, width, height, stride, width / 2 + 8, 0, width, height)!!
        assertEquals(20f, left.brightness, 1f)
        assertEquals(220f, right.brightness, 1f)
    }

    @Test
    fun aTinyAreaCannotBeMeasured() {
        assertNull(FrameQualityMeter.measure(frame { _, _ -> 100 }, width, height, stride, 10, 10, 30, 30))
    }

    @Test
    fun theBoxAroundAPageIsALittleLargerThanTheCorners() {
        val box = LiveDetector.boundingBox(floatArrayOf(100f, 50f, 200f, 60f, 190f, 180f, 90f, 170f), 400, 300)
        assertEquals(listOf(74, 38, 216, 192), box.toList())  // 4% of 400 = 16 and of 300 = 12 around x 90..200, y 50..180
        assertEquals(listOf(60, 45, 340, 255), LiveDetector.centre(400, 300).toList())
    }

    // The hints

    private val dark = FrameQuality(brightness = 40f, sharpness = 500f)
    private val blurry = FrameQuality(brightness = 120f, sharpness = 20f)
    private val good = FrameQuality(brightness = 120f, sharpness = 900f)
    private val darkAndFlat = FrameQuality(brightness = 40f, sharpness = 5f)

    private fun QualityHints.feed(q: FrameQuality?, times: Int, sharp: Boolean = true): QualityHint? {
        var last: QualityHint? = null
        repeat(times) { last = update(q, sharp) }
        return last
    }

    @Test
    fun aHintNeedsSeveralBadFramesInARow() {
        val hints = QualityHints()
        assertNull(hints.feed(dark, 2))
        assertEquals(QualityHint.TooDark, hints.feed(dark, 1))
    }

    @Test
    fun aHintGoesAfterSeveralGoodFramesAndOneGoodFrameDoesNotClearIt() {
        val hints = QualityHints()
        hints.feed(blurry, 3)
        assertEquals(QualityHint.Blurry, hints.feed(good, 1))
        assertEquals(QualityHint.Blurry, hints.feed(good, 1))
        assertNull(hints.feed(good, 1))
    }

    @Test
    fun aSingleBadFrameInTheMiddleOfGoodOnesShowsNothing() {
        val hints = QualityHints()
        hints.feed(good, 5)
        assertNull(hints.feed(blurry, 1))
        assertNull(hints.feed(good, 5))
    }

    @Test
    fun darknessWinsOverBlur() {
        assertEquals(QualityHint.TooDark, QualityHints().feed(darkAndFlat, 3))
    }

    @Test
    fun blurIsNotJudgedWithoutAPage() {
        assertNull(QualityHints().feed(blurry, 10, sharp = false))
        assertEquals(QualityHint.TooDark, QualityHints().feed(dark, 3, sharp = false))
    }

    @Test
    fun aFrameThatCouldNotBeMeasuredKeepsWhatWasShown() {
        val hints = QualityHints()
        hints.feed(dark, 3)
        assertEquals(QualityHint.TooDark, hints.feed(null, 10))
    }

    @Test
    fun theThresholdsAreTheOnesChosenOnTheCorpus() {
        val t = QualityThresholds()
        assertNotNull(t)
        assertEquals(70f, t.minBrightness, 0f)
        assertEquals(100f, t.minSharpness, 0f)
    }
}
