package `in`.commandlinecoding.lipi.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoCaptureTest {
    private val config = AutoCaptureConfig(holdMillis = 1000, maxCornerShift = 0.02f, minArea = 0.15f, cooldownMillis = 1500, leaveShift = 0.1f)

    private fun page(dx: Float = 0f, dy: Float = 0f, inset: Float = 0.1f) = PageQuad.of(
        listOf(
            Corner(inset + dx, inset + dy), Corner(1 - inset + dx, inset + dy),
            Corner(1 - inset + dx, 1 - inset + dy), Corner(inset + dx, 1 - inset + dy),
        ),
    )!!

    /** Calls update every 50 ms from [from] to [to] with the same outline and returns the last answer. */
    private fun AutoCaptureTracker.run(q: PageQuad?, from: Long, to: Long, blocked: Boolean = false): AutoCaptureState {
        var last: AutoCaptureState = AutoCaptureState.Searching
        var t = from
        while (t <= to) { last = update(q, t, blocked); t += 50 }
        return last
    }

    @Test
    fun aSteadyPageIsCapturedAfterTheHoldTime() {
        val tracker = AutoCaptureTracker(config)
        assertEquals(AutoCaptureState.Holding(0f), tracker.update(page(), 0))
        val half = tracker.update(page(), 500) as AutoCaptureState.Holding
        assertEquals(0.5f, half.progress, 1e-6f)
        assertEquals(AutoCaptureState.Capture, tracker.update(page(), 1000))
    }

    @Test
    fun capturingHappensOncePerPhoto() {
        val tracker = AutoCaptureTracker(config)
        tracker.run(page(), 0, 1000)
        // Still holding the same page afterwards: no second photo, however long it stays.
        assertEquals(AutoCaptureState.Waiting, tracker.run(page(), 1050, 10_000))
    }

    @Test
    fun movingTheWholePageStartsTheHoldAgain() {
        val tracker = AutoCaptureTracker(config)
        tracker.run(page(), 0, 800)
        assertEquals(AutoCaptureState.Holding(0f), tracker.update(page(dx = 0.05f), 850))
        assertTrue(tracker.update(page(dx = 0.05f), 1700) is AutoCaptureState.Holding)  // 850 ms since the move
        assertEquals(AutoCaptureState.Capture, tracker.update(page(dx = 0.05f), 1850))
    }

    @Test
    fun smallJitterDoesNotRestartTheHold() {
        val tracker = AutoCaptureTracker(config)
        tracker.update(page(), 0)
        assertTrue(tracker.update(page(dx = 0.01f), 400) is AutoCaptureState.Holding)
        assertEquals(AutoCaptureState.Capture, tracker.update(page(dy = -0.01f), 1000))
    }

    @Test
    fun slowDriftAddsUpAgainstTheStartingPosition() {
        val tracker = AutoCaptureTracker(config)
        tracker.update(page(), 0)
        tracker.update(page(dx = 0.012f), 300)
        // Each step is small, but 0.024 from where the hold began is more than the limit.
        assertEquals(AutoCaptureState.Holding(0f), tracker.update(page(dx = 0.024f), 600))
    }

    @Test
    fun losingThePageOrATinyOutlineMeansNoPhoto() {
        val tracker = AutoCaptureTracker(config)
        tracker.run(page(), 0, 600)
        assertEquals(AutoCaptureState.Searching, tracker.update(null, 650))
        assertEquals(AutoCaptureState.Holding(0f), tracker.update(page(), 700))  // starts from zero again
        val tiny = page(inset = 0.4f)  // 20% x 20% = 4% of the picture
        assertEquals(AutoCaptureState.Searching, tracker.run(tiny, 750, 5000))
    }

    @Test
    fun aBlockingHintPausesTheHoldAndItStartsAgainWhenItClears() {
        val tracker = AutoCaptureTracker(config)
        tracker.run(page(), 0, 700)
        assertEquals(AutoCaptureState.Searching, tracker.update(page(), 750, blocked = true))
        assertEquals(AutoCaptureState.Searching, tracker.run(page(), 800, 3000, blocked = true))
        assertEquals(AutoCaptureState.Holding(0f), tracker.update(page(), 3050))
    }

    @Test
    fun theNextPhotoNeedsTheCooldownAndAMovedPage() {
        val tracker = AutoCaptureTracker(config)
        tracker.run(page(), 0, 1000)                       // photo at 1000
        // The page is taken away straight after: still waiting until the cooldown (2500) has passed.
        assertEquals(AutoCaptureState.Waiting, tracker.update(null, 1200))
        assertEquals(AutoCaptureState.Waiting, tracker.update(page(dx = 0.12f, inset = 0.15f), 2000))
        // Past the cooldown and a clearly moved page: a new hold begins.
        assertEquals(AutoCaptureState.Holding(0f), tracker.update(page(dx = 0.12f, inset = 0.15f), 2600))
        assertEquals(AutoCaptureState.Capture, tracker.run(page(dx = 0.12f, inset = 0.15f), 2650, 3600))
    }

    @Test
    fun areaAndShiftAreMeasuredAsFractionsOfThePicture() {
        assertEquals(0.64f, AutoCaptureTracker.area(page()), 1e-5f)
        assertEquals(0.05f, AutoCaptureTracker.shift(page(), page(dx = 0.05f)), 1e-5f)
    }
}
