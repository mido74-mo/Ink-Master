package app.inkmaster.domain.usecase

import app.inkmaster.domain.scoring.FailureReason
import app.inkmaster.domain.scoring.ScoringConfig
import app.inkmaster.domain.scoring.StrokeClassifier
import app.inkmaster.domain.scoring.StrokeScore
import app.inkmaster.domain.stroke.ExpectedStroke
import app.inkmaster.domain.stroke.Stroke

data class StrokeVerdict(
    val score: StrokeScore,
    val nextIndex: Int,
    val advanced: Boolean,
    val reason: FailureReason?,
    val hint: String?
)

class ScoreStroke(private val config: ScoringConfig = ScoringConfig.normal()) {

    fun score(expected: List<ExpectedStroke>, index: Int, user: Stroke): StrokeVerdict {
        require(expected.isNotEmpty()) { "No expected strokes" }
        require(index in expected.indices) { "Stroke index $index out of range" }

        val current = expected[index]
        val currentScore = StrokeClassifier.classify(user.points, current.points, config)
        if (currentScore.correct) {
            return StrokeVerdict(
                score = currentScore.copy(reason = null, hint = null),
                nextIndex = index + 1,
                advanced = true,
                reason = null,
                hint = null
            )
        }

        // A stroke that belongs to a later position is out of order, not a bad shape.
        val later = expected.drop(index + 1)
            .firstOrNull { StrokeClassifier.classify(user.points, it.points, config).correct }
        if (later != null) {
            val hint = "Stroke ${later.index + 1} comes next."
            val verdictScore = currentScore.copy(
                correct = false,
                reason = FailureReason.OUT_OF_ORDER,
                hint = hint
            )
            return StrokeVerdict(verdictScore, index, false, FailureReason.OUT_OF_ORDER, hint)
        }

        return StrokeVerdict(currentScore, index, false, currentScore.reason, currentScore.hint)
    }
}
