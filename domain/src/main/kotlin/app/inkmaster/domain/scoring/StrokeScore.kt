package app.inkmaster.domain.scoring

enum class FailureReason(val defaultHint: String) {
    WRONG_START("Start at the marked dot."),
    WRONG_DIRECTION("This stroke goes the other way."),
    WRONG_SHAPE("Follow the guide more closely."),
    WRONG_POSITION("Keep the stroke inside the guide."),
    OUT_OF_ORDER("That stroke comes later.")
}

data class StrokeScore(
    val total: Float,
    val shape: Float,
    val direction: Float,
    val start: Float,
    val end: Float,
    val position: Float,
    val turnAngle: Float,
    val correct: Boolean,
    val reason: FailureReason? = null,
    val hint: String? = null
)

data class CharacterScore(
    val total: Float,
    val perStroke: List<Float>,
    val weakestDimension: String?,
    val dimensionAverages: Map<String, Float>
)
