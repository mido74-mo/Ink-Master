package app.inkmaster.domain.scoring

import kotlin.math.abs

enum class Tolerance { FORGIVING, NORMAL, STRICT }

data class ScoringConfig(
    val resampleCount: Int = 32,
    val dtwWindow: Int = 4,
    val weightShape: Float = 0.30f,
    val weightDirection: Float = 0.20f,
    val weightStart: Float = 0.15f,
    val weightEnd: Float = 0.15f,
    val weightPosition: Float = 0.10f,
    val weightTurn: Float = 0.10f,
    val passThreshold: Float = 72f,
    // Sigmas were tuned against the synthetic golden corpus (Task 10); see
    // docs/04-quality-gates.md. The old 0.10/0.12 values accepted offset and
    // wrong-shape traces.
    val shapeSigma: Float = 0.05f,
    val endpointSigma: Float = 0.07f,
    val directionSigma: Float = 0.6f,
    val positionSigma: Float = 0.07f,
    val turnSigma: Float = 0.45f,
    val masteryThreshold: Float = 85f,
    val masteryStreak: Int = 3
) {
    val weightSum: Float
        get() = weightShape + weightDirection + weightStart + weightEnd + weightPosition + weightTurn

    init {
        require(resampleCount >= 4) { "resampleCount too small" }
        require(dtwWindow >= 0) { "dtwWindow must be non-negative" }
        require(abs(weightSum - 1f) < 1e-4f) { "weights must sum to 1.0, got $weightSum" }
        require(listOf(weightShape, weightDirection, weightStart, weightEnd, weightPosition, weightTurn).all { it in 0f..1f }) {
            "weights must be within 0..1"
        }
        require(passThreshold in 0f..100f) { "passThreshold must be within 0..100" }
        require(masteryThreshold in 0f..100f) { "masteryThreshold must be within 0..100" }
        require(masteryStreak >= 1) { "masteryStreak must be at least 1" }
        require(listOf(shapeSigma, endpointSigma, directionSigma, positionSigma, turnSigma).all { it > 0f }) {
            "sigmas must be positive"
        }
    }

    fun withTolerance(tolerance: Tolerance): ScoringConfig = when (tolerance) {
        Tolerance.NORMAL -> normal()
        Tolerance.FORGIVING -> normal().copy(
            passThreshold = 62f,
            shapeSigma = 0.125f,
            endpointSigma = 0.15f,
            positionSigma = 0.15f,
            directionSigma = 0.75f,
            turnSigma = 0.8f
        )
        Tolerance.STRICT -> normal().copy(
            passThreshold = 80f,
            shapeSigma = 0.042f,
            endpointSigma = 0.058f,
            positionSigma = 0.058f,
            directionSigma = 0.50f,
            turnSigma = 0.375f
        )
    }

    companion object {
        fun normal(): ScoringConfig = ScoringConfig()
    }
}
