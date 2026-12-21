package app.inkmaster.domain.scoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CharacterScorerTest {

    private fun uniformScore(total: Float) = StrokeScore(
        total = total,
        shape = total,
        direction = total,
        start = total,
        end = total,
        position = total,
        turnAngle = total,
        correct = total >= 72f
    )

    @Test
    fun `three strokes 100 80 60 average to 80`() {
        val result = CharacterScorer.score(listOf(uniformScore(100f), uniformScore(80f), uniformScore(60f)))
        assertEquals(80f, result.total, 1e-4f)
        assertEquals(listOf(100f, 80f, 60f), result.perStroke)
    }

    @Test
    fun `weakest dimension is the lowest average`() {
        val a = StrokeScore(90f, shape = 95f, direction = 90f, start = 90f, end = 90f, position = 90f, turnAngle = 90f, correct = true)
        val b = StrokeScore(70f, shape = 80f, direction = 30f, start = 80f, end = 80f, position = 80f, turnAngle = 70f, correct = false)
        val result = CharacterScorer.score(listOf(a, b))
        assertEquals(80f, result.total, 1e-3f)
        assertEquals("direction", result.weakestDimension)
        assertEquals(87.5f, result.dimensionAverages["shape"]!!, 1e-3f)
        assertEquals(60f, result.dimensionAverages["direction"]!!, 1e-3f)
    }

    @Test
    fun `all dimensions are reported`() {
        val result = CharacterScorer.score(listOf(uniformScore(80f)))
        assertEquals(setOf("shape", "direction", "start", "end", "position", "turn"), result.dimensionAverages.keys)
        assertNotNull(result.weakestDimension)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty stroke list is rejected`() {
        CharacterScorer.score(emptyList())
    }
}
