package app.inkmaster.domain.scoring

import app.inkmaster.domain.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeClassifierTest {

    private val config = ScoringConfig.normal()
    private val expected = Fixtures.horizontal()

    @Test
    fun `default config weights sum to one and match the spec`() {
        assertEquals(1f, config.weightSum, 1e-6f)
        assertEquals(0.30f, config.weightShape, 1e-6f)
        assertEquals(0.20f, config.weightDirection, 1e-6f)
        assertEquals(0.15f, config.weightStart, 1e-6f)
        assertEquals(0.15f, config.weightEnd, 1e-6f)
        assertEquals(0.10f, config.weightPosition, 1e-6f)
        assertEquals(0.10f, config.weightTurn, 1e-6f)
        assertEquals(72f, config.passThreshold, 0f)
        assertEquals(32, config.resampleCount)
        assertEquals(4, config.dtwWindow)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `config rejects weights that do not sum to one`() {
        ScoringConfig(weightShape = 0.5f)
    }

    @Test
    fun `tolerance presets adjust thresholds not weights`() {
        val forgiving = config.withTolerance(Tolerance.FORGIVING)
        val strict = config.withTolerance(Tolerance.STRICT)
        assertTrue(forgiving.passThreshold < config.passThreshold)
        assertTrue(strict.passThreshold > config.passThreshold)
        assertEquals(1f, forgiving.weightSum, 1e-6f)
        assertEquals(1f, strict.weightSum, 1e-6f)
    }

    @Test
    fun `exact path scores 100 and is correct`() {
        val s = StrokeClassifier.classify(expected, expected, config)
        assertEquals(100f, s.total, 0.01f)
        assertTrue(s.correct)
        assertNull(s.reason)
        assertNull(s.hint)
        assertEquals(100f, s.shape, 0.01f)
        assertEquals(100f, s.direction, 0.01f)
        assertEquals(100f, s.start, 0.01f)
        assertEquals(100f, s.end, 0.01f)
        assertEquals(100f, s.position, 0.01f)
        assertEquals(100f, s.turnAngle, 0.01f)
    }

    @Test
    fun `slightly wobbly path is still correct`() {
        val s = StrokeClassifier.classify(Fixtures.noisy(expected, 0.006f), expected, config)
        assertTrue("wobbly score was ${s.total}", s.correct)
        assertTrue(s.total > 85f)
        assertNull(s.reason)
    }

    @Test
    fun `reversed path is wrong with direction reason`() {
        val s = StrokeClassifier.classify(expected.reversed(), expected, config)
        assertFalse(s.correct)
        assertEquals(FailureReason.WRONG_DIRECTION, s.reason)
        assertNotNull(s.hint)
        assertTrue(s.hint!!.isNotBlank())
        assertTrue("reversed score was ${s.total}", s.total < 60f)
    }

    @Test
    fun `shifted stroke is wrong`() {
        val s = StrokeClassifier.classify(Fixtures.shifted(expected, 0f, 0.15f), expected, config)
        assertFalse("shifted score was ${s.total}", s.correct)
        assertNotNull(s.reason)
        assertNotNull(s.hint)
    }

    @Test
    fun `different shape is wrong`() {
        // A diagonal across the box is a different stroke from a horizontal.
        val diagonal = Fixtures.line(0.2f, 0.2f, 0.8f, 0.8f)
        val s = StrokeClassifier.classify(diagonal, expected, config)
        assertFalse(s.correct)
        assertNotNull(s.reason)
        assertNotNull(s.hint)
    }

    @Test
    fun `forgiving tolerance accepts a moderately shifted stroke that normal rejects`() {
        val shifted = Fixtures.shifted(expected, 0f, 0.12f)
        val normal = StrokeClassifier.classify(shifted, expected, config)
        val forgiving = StrokeClassifier.classify(shifted, expected, config.withTolerance(Tolerance.FORGIVING))
        assertFalse(normal.correct)
        assertTrue("forgiving score was ${forgiving.total}", forgiving.correct)
    }

    @Test
    fun `single point user stroke is scored without crashing`() {
        val s = StrokeClassifier.classify(listOf(expected.first()), expected, config)
        assertFalse(s.correct)
        assertNotNull(s.reason)
    }
}
