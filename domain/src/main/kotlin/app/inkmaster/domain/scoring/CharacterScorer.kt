package app.inkmaster.domain.scoring

object CharacterScorer {
    fun score(strokes: List<StrokeScore>): CharacterScore {
        require(strokes.isNotEmpty()) { "A character needs at least one stroke" }
        val total = strokes.map { it.total }.average().toFloat()
        val dims = linkedMapOf(
            "shape" to strokes.map { it.shape }.average().toFloat(),
            "direction" to strokes.map { it.direction }.average().toFloat(),
            "start" to strokes.map { it.start }.average().toFloat(),
            "end" to strokes.map { it.end }.average().toFloat(),
            "position" to strokes.map { it.position }.average().toFloat(),
            "turn" to strokes.map { it.turnAngle }.average().toFloat()
        )
        val weakest = dims.minByOrNull { it.value }?.key
        return CharacterScore(
            total = total,
            perStroke = strokes.map { it.total },
            weakestDimension = weakest,
            dimensionAverages = dims
        )
    }
}
