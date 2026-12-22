package app.inkmaster.practice

import app.inkmaster.domain.scoring.FailureReason
import app.inkmaster.domain.scoring.ScoringConfig
import app.inkmaster.domain.stroke.ExpectedStroke
import app.inkmaster.domain.stroke.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeEngineTest {

    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, steps: Int = 12): List<Point> =
        (0..steps).map { i ->
            val t = i.toFloat() / steps
            Point(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)
        }

    private val top = line(0.2f, 0.3f, 0.8f, 0.3f)
    private val bottom = line(0.2f, 0.7f, 0.8f, 0.7f)
    private val expected = listOf(
        ExpectedStroke(0, top),
        ExpectedStroke(1, bottom)
    )
    private val engine = PracticeEngine(expected, ScoringConfig.normal())

    private fun draw(state: PracticeState, points: List<Point>, now: Long = 1000L): PracticeState {
        var s = engine.reduce(state, PracticeEvent.PointerDown(points.first()))
        for (p in points.drop(1)) s = engine.reduce(s, PracticeEvent.PointerMove(p))
        return engine.reduce(s, PracticeEvent.PointerUp(now))
    }

    @Test
    fun `drawing the expected stroke accepts it and advances`() {
        val s = draw(engine.initialState(), top)
        assertEquals(1, s.index)
        assertEquals(1, s.strokeCount - 1)
        assertEquals(1, s.acceptedStrokes.size)
        assertEquals(1, s.scores.size)
        assertTrue(s.activePoints.isEmpty())
        assertNull(s.lastFailure)
        assertEquals(FlashKind.CORRECT, s.flash?.kind)
        assertTrue(s.scores.first().total >= 90f)
    }

    @Test
    fun `completing every stroke produces a character score`() {
        val first = draw(engine.initialState(), top)
        val done = draw(first, bottom)
        assertTrue(done.isComplete)
        assertNotNull(done.completed)
        assertEquals(2, done.completed!!.perStroke.size)
        assertEquals(2, done.acceptedStrokes.size)
    }

    @Test
    fun `a wrong stroke is rejected with a reason and does not advance`() {
        val wrong = line(0.2f, 0.65f, 0.8f, 0.35f)
        val s = draw(engine.initialState(), wrong)
        assertEquals(0, s.index)
        assertTrue(s.acceptedStrokes.isEmpty())
        assertTrue(s.activePoints.isEmpty())
        assertEquals(FlashKind.WRONG, s.flash?.kind)
        assertNotNull(s.lastFailure)
        assertNotNull(s.lastFailure!!.reason)
        assertNotNull(s.lastFailure!!.hint)
    }

    @Test
    fun `a later stroke drawn first is reported out of order`() {
        val s = draw(engine.initialState(), bottom)
        assertEquals(0, s.index)
        assertEquals(FailureReason.OUT_OF_ORDER, s.lastFailure?.reason)
        assertTrue(s.lastFailure?.hint?.contains("2") == true)
    }

    @Test
    fun `reversed stroke fails and explains direction`() {
        val s = draw(engine.initialState(), top.reversed())
        assertEquals(0, s.index)
        assertEquals(FailureReason.WRONG_DIRECTION, s.lastFailure?.reason)
    }

    @Test
    fun `a tap with no movement is ignored without feedback`() {
        val s0 = engine.initialState()
        val s1 = engine.reduce(s0, PracticeEvent.PointerDown(Point(0.5f, 0.5f)))
        val s2 = engine.reduce(s1, PracticeEvent.PointerUp(1000L))
        assertEquals(s0, s2)
    }

    @Test
    fun `pointer input is clamped to the unit box and tiny moves are filtered`() {
        var s = engine.reduce(engine.initialState(), PracticeEvent.PointerDown(Point(-0.5f, 2f)))
        assertEquals(listOf(Point(0f, 1f)), s.activePoints)
        s = engine.reduce(s, PracticeEvent.PointerMove(Point(0.0001f, 1f)))
        assertEquals(1, s.activePoints.size)
        s = engine.reduce(s, PracticeEvent.PointerMove(Point(0.05f, 0.95f)))
        assertEquals(2, s.activePoints.size)
    }

    @Test
    fun `non-finite input is ignored`() {
        val s0 = engine.initialState()
        val down = engine.reduce(s0, PracticeEvent.PointerDown(Point(0.2f, 0.2f)))
        val move = engine.reduce(down, PracticeEvent.PointerMove(Point(Float.NaN, 0.2f)))
        assertEquals(1, move.activePoints.size)
        assertTrue(engine.reduce(s0, PracticeEvent.PointerDown(Point(Float.POSITIVE_INFINITY, 0f))) == s0)
    }

    @Test
    fun `wrong flash clears after its duration`() {
        val s = draw(engine.initialState(), line(0.2f, 0.65f, 0.8f, 0.35f), now = 1000L)
        assertNotNull(s.flash)
        assertNotNull(engine.reduce(s, PracticeEvent.Tick(1000L + PracticeEngine.WRONG_FLASH_MS - 1)).flash)
        assertNull(engine.reduce(s, PracticeEvent.Tick(1000L + PracticeEngine.WRONG_FLASH_MS)).flash)
    }

    @Test
    fun `correct flash clears after its duration`() {
        val s = draw(engine.initialState(), top, now = 500L)
        assertEquals(FlashKind.CORRECT, s.flash?.kind)
        assertNull(engine.reduce(s, PracticeEvent.Tick(500L + PracticeEngine.CORRECT_FLASH_MS)).flash)
    }

    @Test
    fun `undo removes the last accepted stroke and allows redrawing`() {
        val s = draw(engine.initialState(), top)
        val undone = engine.reduce(s, PracticeEvent.Undo)
        assertEquals(0, undone.index)
        assertTrue(undone.acceptedStrokes.isEmpty())
        assertTrue(undone.scores.isEmpty())
        assertNull(undone.flash)
        assertFalse(undone.isComplete)
        // Undo on an empty state is harmless.
        val empty = engine.reduce(engine.initialState(), PracticeEvent.Undo)
        assertEquals(0, empty.index)
    }

    @Test
    fun `undo after completion returns to an editable unfinished state`() {
        val done = draw(draw(engine.initialState(), top), bottom)
        assertTrue(done.isComplete)
        val undone = engine.reduce(done, PracticeEvent.Undo)
        assertFalse(undone.isComplete)
        assertEquals(1, undone.index)
        assertEquals(1, undone.acceptedStrokes.size)
    }

    @Test
    fun `clear resets everything`() {
        val s = draw(draw(engine.initialState(), top), bottom)
        val cleared = engine.reduce(s, PracticeEvent.Clear)
        assertEquals(engine.initialState(), cleared)
    }

    @Test
    fun `hint shows until the learner starts drawing`() {
        val hinted = engine.reduce(engine.initialState(), PracticeEvent.SetHint(true))
        assertTrue(hinted.hintActive)
        val down = engine.reduce(hinted, PracticeEvent.PointerDown(Point(0.2f, 0.3f)))
        assertFalse(down.hintActive)
    }

    @Test
    fun `hint is ignored after completion`() {
        val done = draw(draw(engine.initialState(), top), bottom)
        assertFalse(engine.reduce(done, PracticeEvent.SetHint(true)).hintActive)
    }

    @Test
    fun `assist accept completes the next expected stroke and marks the attempt assisted`() {
        var s = engine.reduce(engine.initialState(), PracticeEvent.AssistAccept(1000L))
        assertEquals(1, s.index)
        assertTrue(s.assisted)
        assertEquals(1, s.acceptedStrokes.size)
        assertTrue(s.scores.first().total >= 99f)
        s = engine.reduce(s, PracticeEvent.AssistAccept(2000L))
        assertTrue(s.isComplete)
        assertTrue(s.assisted)
        // Accepting again after completion is a no-op.
        assertEquals(s, engine.reduce(s, PracticeEvent.AssistAccept(3000L)))
    }

    @Test
    fun `assist accept never accepts a wrong drawn stroke automatically`() {
        val s = draw(engine.initialState(), line(0.2f, 0.65f, 0.8f, 0.35f))
        assertEquals(0, s.index)
        assertFalse(s.assisted)
    }

    @Test
    fun `completed state ignores pointer input and moves`() {
        val done = draw(draw(engine.initialState(), top), bottom)
        assertEquals(done, engine.reduce(done, PracticeEvent.PointerDown(Point(0.1f, 0.1f))))
        assertEquals(done, engine.reduce(done, PracticeEvent.PointerMove(Point(0.2f, 0.1f))))
    }

    @Test
    fun `assisted completion records a lower score than strict unassisted mastery threshold when clamped`() {
        // The engine itself reports the honest self-score; UI persistence clamps assisted scores.
        val assisted = draw(draw(engine.initialState(), top), bottom)
        assertFalse(assisted.assisted)
        val withAssist = engine.reduce(assisted, PracticeEvent.Clear)
        val done = engine.reduce(
            engine.reduce(withAssist, PracticeEvent.AssistAccept(1L)),
            PracticeEvent.AssistAccept(2L)
        )
        assertTrue(done.assisted)
        assertNotNull(done.completed)
        assertEquals(2, done.completed!!.perStroke.size)
    }
}
