package app.inkmaster.practice

import app.inkmaster.domain.scoring.CharacterScore
import app.inkmaster.domain.scoring.CharacterScorer
import app.inkmaster.domain.scoring.ScoringConfig
import app.inkmaster.domain.scoring.StrokeScore
import app.inkmaster.domain.stroke.ExpectedStroke
import app.inkmaster.domain.stroke.Point
import app.inkmaster.domain.stroke.Stroke
import app.inkmaster.domain.stroke.distance
import app.inkmaster.domain.usecase.ScoreStroke
import app.inkmaster.domain.usecase.StrokeVerdict

enum class FlashKind { CORRECT, WRONG }

/** A transient flash drawn over the canvas. It is cleared by the UI clock (see [PracticeEvent.Tick]). */
data class StrokeFlash(
    val kind: FlashKind,
    val points: List<Point>,
    val startedAtMillis: Long,
    val durationMillis: Long
)

/**
 * Pure, immutable state of one character attempt. All points are in the unit
 * writing box (0..1, origin top-left).
 */
data class PracticeState(
    val strokeCount: Int,
    val index: Int = 0,
    val acceptedStrokes: List<List<Point>> = emptyList(),
    val scores: List<StrokeScore> = emptyList(),
    val activePoints: List<Point> = emptyList(),
    val flash: StrokeFlash? = null,
    val lastFailure: StrokeVerdict? = null,
    val completed: CharacterScore? = null,
    val hintActive: Boolean = false,
    val assisted: Boolean = false
) {
    val isComplete: Boolean get() = completed != null
    val canUndo: Boolean get() = acceptedStrokes.isNotEmpty()
    val canClear: Boolean get() = acceptedStrokes.isNotEmpty() || activePoints.isNotEmpty()
}

sealed interface PracticeEvent {
    data class PointerDown(val point: Point) : PracticeEvent
    data class PointerMove(val point: Point) : PracticeEvent
    data class PointerUp(val nowMillis: Long) : PracticeEvent
    data class Tick(val nowMillis: Long) : PracticeEvent
    data object Undo : PracticeEvent
    data object Clear : PracticeEvent
    data class AssistAccept(val nowMillis: Long) : PracticeEvent
    data class SetHint(val active: Boolean) : PracticeEvent
}

/**
 * Deterministic stroke-by-stroke state machine for one character. It owns no
 * Android types, timers or threads: callers send events and render the result.
 */
class PracticeEngine(
    private val expected: List<ExpectedStroke>,
    val config: ScoringConfig = ScoringConfig.normal()
) {
    init {
        require(expected.isNotEmpty()) { "A character needs at least one expected stroke" }
    }

    private val scorer = ScoreStroke(config)

    val expectedStrokeCount: Int get() = expected.size

    fun expectedStroke(index: Int): ExpectedStroke = expected[index]

    fun initialState(): PracticeState = PracticeState(strokeCount = expected.size)

    fun reduce(state: PracticeState, event: PracticeEvent): PracticeState = when (event) {
        is PracticeEvent.PointerDown -> onPointerDown(state, event.point)
        is PracticeEvent.PointerMove -> onPointerMove(state, event.point)
        is PracticeEvent.PointerUp -> onPointerUp(state, event.nowMillis)
        is PracticeEvent.Tick -> onTick(state, event.nowMillis)
        PracticeEvent.Undo -> onUndo(state)
        PracticeEvent.Clear -> initialState()
        is PracticeEvent.AssistAccept -> onAssistAccept(state, event.nowMillis)
        is PracticeEvent.SetHint -> if (state.isComplete) state else state.copy(hintActive = event.active)
    }

    private fun onPointerDown(state: PracticeState, raw: Point): PracticeState {
        if (state.isComplete || !raw.isFinite()) return state
        val point = clamp(raw)
        return state.copy(
            activePoints = listOf(point),
            flash = null,
            lastFailure = null,
            hintActive = false
        )
    }

    private fun onPointerMove(state: PracticeState, raw: Point): PracticeState {
        if (state.isComplete || state.activePoints.isEmpty() || !raw.isFinite()) return state
        val point = clamp(raw)
        val last = state.activePoints.last()
        if (distance(last, point) < MIN_POINT_SPACING) return state
        if (state.activePoints.size >= MAX_POINTS_PER_STROKE) return state
        return state.copy(activePoints = state.activePoints + point)
    }

    private fun onPointerUp(state: PracticeState, nowMillis: Long): PracticeState {
        if (state.isComplete) return state
        val points = state.activePoints
        // A tap is not a stroke. Drop it without scoring or shaming.
        if (points.size < 2) return state.copy(activePoints = emptyList())
        val verdict = scorer.score(expected, state.index, Stroke(points))
        return if (verdict.advanced) {
            acceptStroke(
                state = state,
                points = points,
                score = verdict.score,
                nowMillis = nowMillis,
                assisted = false
            )
        } else {
            state.copy(
                activePoints = emptyList(),
                flash = StrokeFlash(FlashKind.WRONG, points, nowMillis, WRONG_FLASH_MS),
                lastFailure = verdict
            )
        }
    }

    private fun onTick(state: PracticeState, nowMillis: Long): PracticeState {
        val flash = state.flash ?: return state
        if (nowMillis < flash.startedAtMillis) return state
        return if (nowMillis - flash.startedAtMillis >= flash.durationMillis) {
            state.copy(flash = null)
        } else {
            state
        }
    }

    private fun onUndo(state: PracticeState): PracticeState {
        if (state.acceptedStrokes.isEmpty()) {
            return state.copy(activePoints = emptyList())
        }
        return state.copy(
            index = state.index - 1,
            acceptedStrokes = state.acceptedStrokes.dropLast(1),
            scores = state.scores.dropLast(1),
            activePoints = emptyList(),
            flash = null,
            lastFailure = null,
            completed = null,
            hintActive = false
        )
    }

    /**
     * Assist mode accepts the next expected stroke on explicit request (for example
     * from TalkBack or the Accept tool). It never auto-passes a stroke the learner drew.
     */
    private fun onAssistAccept(state: PracticeState, nowMillis: Long): PracticeState {
        if (state.isComplete) return state
        val stroke = expected[state.index]
        val verdict = scorer.score(expected, state.index, Stroke(stroke.points))
        return if (verdict.advanced) {
            acceptStroke(
                state = state,
                points = stroke.points,
                score = verdict.score,
                nowMillis = nowMillis,
                assisted = true
            )
        } else {
            state
        }
    }

    private fun acceptStroke(
        state: PracticeState,
        points: List<Point>,
        score: StrokeScore,
        nowMillis: Long,
        assisted: Boolean
    ): PracticeState {
        val newScores = state.scores + score
        val newAccepted: List<List<Point>> = state.acceptedStrokes + listOf(points)
        val nextIndex = state.index + 1
        val done = if (nextIndex == expected.size) CharacterScorer.score(newScores) else null
        return state.copy(
            index = nextIndex,
            acceptedStrokes = newAccepted,
            scores = newScores,
            activePoints = emptyList(),
            flash = StrokeFlash(FlashKind.CORRECT, points, nowMillis, CORRECT_FLASH_MS),
            lastFailure = null,
            completed = done,
            hintActive = false,
            assisted = state.assisted || assisted
        )
    }

    private fun clamp(p: Point): Point = Point(p.x.coerceIn(0f, 1f), p.y.coerceIn(0f, 1f))

    companion object {
        const val CORRECT_FLASH_MS: Long = 400L
        const val WRONG_FLASH_MS: Long = 350L
        const val MIN_POINT_SPACING: Float = 0.0025f
        const val MAX_POINTS_PER_STROKE: Int = 1024
    }
}
