package app.inkmaster.domain.usecase

import app.inkmaster.domain.Fixtures
import app.inkmaster.domain.scoring.FailureReason
import app.inkmaster.domain.scoring.ScoringConfig
import app.inkmaster.domain.stroke.ExpectedStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreStrokeTest {

    private val top = Fixtures.horizontal(y = 0.3f)
    private val bottom = Fixtures.horizontal(y = 0.7f)
    private val expected = Fixtures.expected(top, bottom)
    private val scorer = ScoreStroke(ScoringConfig.normal())

    @Test
    fun `correct next stroke advances the index`() {
        val verdict = scorer.score(expected, 0, Fixtures.stroke(top))
        assertTrue(verdict.advanced)
        assertEquals(1, verdict.nextIndex)
        assertNull(verdict.reason)
        assertNull(verdict.hint)
    }

    @Test
    fun `last correct stroke advances past the end`() {
        val verdict = scorer.score(expected, 1, Fixtures.stroke(bottom))
        assertTrue(verdict.advanced)
        assertEquals(2, verdict.nextIndex)
        assertEquals(2, expected.size)
    }

    @Test
    fun `drawing a later stroke first is rejected as out of order and does not advance`() {
        val verdict = scorer.score(expected, 0, Fixtures.stroke(bottom))
        assertFalse(verdict.advanced)
        assertEquals(0, verdict.nextIndex)
        assertEquals(FailureReason.OUT_OF_ORDER, verdict.reason)
        assertEquals(FailureReason.OUT_OF_ORDER, verdict.score.reason)
        assertTrue(verdict.hint!!.isNotBlank())
        assertTrue(verdict.hint!!.contains("2"))
    }

    @Test
    fun `wrong stroke does not advance and explains itself`() {
        val verdict = scorer.score(expected, 0, Fixtures.stroke(Fixtures.line(0.2f, 0.8f, 0.8f, 0.2f)))
        assertFalse(verdict.advanced)
        assertEquals(0, verdict.nextIndex)
        assertNotNull(verdict.reason)
        assertNotNull(verdict.hint)
        assertTrue(verdict.hint!!.isNotBlank())
        assertFalse(verdict.score.correct)
        assertEquals(verdict.reason, verdict.score.reason)
    }

    @Test
    fun `reversed stroke is wrong direction and does not advance`() {
        val verdict = scorer.score(expected, 0, Fixtures.stroke(top.reversed()))
        assertFalse(verdict.advanced)
        assertEquals(FailureReason.WRONG_DIRECTION, verdict.reason)
        assertEquals(0, verdict.nextIndex)
    }

    @Test
    fun `every rejection carries a reason and a human hint`() {
        val wrongInputs = listOf(
            Fixtures.stroke(top.reversed()),
            Fixtures.stroke(Fixtures.shifted(top, 0f, 0.15f)),
            Fixtures.stroke(Fixtures.line(0.2f, 0.2f, 0.8f, 0.8f)),
            Fixtures.stroke(bottom)
        )
        for (input in wrongInputs) {
            val verdict = scorer.score(expected, 0, input)
            assertFalse(verdict.advanced)
            assertNotNull(verdict.reason)
            assertNotNull(verdict.hint)
            assertTrue(verdict.hint!!.isNotBlank())
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `index out of range is rejected`() {
        scorer.score(expected, 2, Fixtures.stroke(top))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty expected list is rejected`() {
        scorer.score(emptyList<ExpectedStroke>(), 0, Fixtures.stroke(top))
    }
}
