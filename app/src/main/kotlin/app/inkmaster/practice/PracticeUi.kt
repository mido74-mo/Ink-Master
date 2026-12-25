package app.inkmaster.practice

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.inkmaster.data.AppSettings
import app.inkmaster.data.GhostStage
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.scoring.CharacterScore
import app.inkmaster.domain.scoring.ScoringConfig
import app.inkmaster.domain.scoring.Tolerance
import app.inkmaster.domain.stroke.Point
import app.inkmaster.progress.Stats
import app.inkmaster.ui.components.AccentRule
import app.inkmaster.ui.components.ConfirmDialog
import app.inkmaster.ui.components.GlyphBox
import app.inkmaster.ui.components.InkIconButton
import app.inkmaster.ui.components.NoticeCard
import app.inkmaster.ui.components.PrimaryButton
import app.inkmaster.ui.components.ProgressBar
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.StrokeDots
import app.inkmaster.ui.components.TextActionButton
import app.inkmaster.ui.components.drawUnitStroke
import app.inkmaster.ui.components.formatPercent
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.LocalInkType
import app.inkmaster.ui.theme.LocalReduceMotion
import app.inkmaster.ui.theme.Motion
import app.inkmaster.ui.theme.Radius
import app.inkmaster.ui.theme.Spacing
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.h1
import app.inkmaster.ui.theme.label
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Holds the immutable practice state plus ephemeral UI animation flags for one attempt. */
@Stable
class PracticeController(val engine: PracticeEngine) {
    var state by mutableStateOf(engine.initialState())
        private set

    var replaying by mutableStateOf(false)
    var replayIndex by mutableStateOf<Int?>(null)
    var replayProgress by mutableFloatStateOf(1f)

    val expectedStrokeCount: Int get() = engine.expectedStrokeCount

    fun dispatch(event: PracticeEvent) {
        state = engine.reduce(state, event)
    }

    fun restart() {
        replaying = false
        replayIndex = null
        replayProgress = 1f
        state = engine.initialState()
    }

    fun startReplay() {
        replaying = true
        replayIndex = 0
        replayProgress = 0f
        dispatch(PracticeEvent.SetHint(false))
    }

    fun stopReplay() {
        replaying = false
        replayIndex = null
    }
}

/** Effective scoring configuration: Assist mode widens tolerances but never changes mastery rules. */
fun effectiveConfig(settings: AppSettings): ScoringConfig {
    val tolerance = if (settings.assistMode) Tolerance.FORGIVING else settings.tolerance
    return ScoringConfig.normal().withTolerance(tolerance)
}

@Composable
fun rememberPracticeController(character: Character, settings: AppSettings): PracticeController {
    val config = effectiveConfig(settings)
    return remember(character.id, config) {
        PracticeController(PracticeEngine(character.strokes, config))
    }
}

/**
 * The hero surface: ghost character, grid, strokes, hint animation, stroke counter,
 * verdict line, and the "This character" mini progress card. Render [PracticeToolbar]
 * separately at the bottom of the screen.
 */
@Composable
fun PracticeWorkspace(
    character: Character,
    settings: AppSettings,
    controller: PracticeController,
    onComplete: (CharacterScore, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    priorBest: Float = 0f,
    maxSide: Dp = 420.dp,
    showProgressCard: Boolean = true,
    listenMode: Boolean = false
) {
    val colors = LocalInkColors.current
    val state = controller.state
    val reduceMotion = LocalReduceMotion.current
    val currentOnComplete by rememberUpdatedState(onComplete)
    val haptics = LocalHapticFeedback.current

    var hintProgress by remember(character.id) { mutableFloatStateOf(1f) }

    // Report completion once per completion key.
    LaunchedEffect(state.completed) {
        val done = state.completed
        if (done != null) {
            controller.stopReplay()
            currentOnComplete(done, state.assisted)
        }
    }

    // Clear flashes on the UI clock and fire haptics.
    LaunchedEffect(state.flash) {
        val flash = state.flash ?: return@LaunchedEffect
        if (settings.haptics) {
            val type = if (flash.kind == FlashKind.CORRECT) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
            haptics.performHapticFeedback(type)
        }
        if (reduceMotion) {
            controller.dispatch(PracticeEvent.Tick(flash.startedAtMillis + flash.durationMillis))
        } else {
            val remaining = flash.startedAtMillis + flash.durationMillis - SystemClock.uptimeMillis()
            if (remaining > 0L) delay(remaining)
            controller.dispatch(PracticeEvent.Tick(SystemClock.uptimeMillis()))
        }
    }

    // Hint loop: animate the current stroke along its arc length, repeating gently.
    LaunchedEffect(state.hintActive, state.index, state.completed, settings.hintSpeed, reduceMotion) {
        if (!state.hintActive || state.completed != null || reduceMotion) {
            hintProgress = 1f
            return@LaunchedEffect
        }
        val durationNanos = ((Motion.strokeHint / settings.hintSpeed) * 1_000_000f).toLong().coerceAtLeast(120_000_000L)
        while (true) {
            hintProgress = 0f
            val start = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val p = ((now - start).toFloat() / durationNanos).coerceIn(0f, 1f)
                hintProgress = p
                if (p >= 1f) break
            }
            delay(420)
        }
    }

    // Whole-character replay (long press on Hint).
    LaunchedEffect(controller.replaying, reduceMotion, character.id) {
        if (!controller.replaying) {
            controller.replayIndex = null
            return@LaunchedEffect
        }
        if (reduceMotion) {
            controller.stopReplay()
            return@LaunchedEffect
        }
        val perStrokeNanos = Motion.replay * 1_000_000f
        for (i in 0 until controller.expectedStrokeCount) {
            controller.replayIndex = i
            controller.replayProgress = 0f
            val start = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val p = ((now - start).toFloat() / perStrokeNanos).coerceIn(0f, 1f)
                controller.replayProgress = p
                if (p >= 1f) break
            }
            delay(90)
        }
        controller.stopReplay()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PracticeCanvas(
            character = character,
            settings = settings,
            controller = controller,
            hintProgress = hintProgress,
            maxSide = maxSide,
            listenMode = listenMode
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val total = state.strokeCount
            val label = if (state.isComplete) "All $total strokes accepted" else "Stroke ${(state.index + 1).coerceAtMost(total)} of $total"
            Text(
                text = label,
                style = MaterialTheme.typography.label,
                color = colors.inkSecondary
            )
            StrokeDots(total = total, accepted = state.acceptedStrokes.size, complete = state.isComplete)
        }

        Spacer(Modifier.height(10.dp))

        VerdictLine(
            state = state,
            accentColor = colors.languageAccent(character.language),
            listenMode = listenMode,
            onShowHint = {
                controller.stopReplay()
                controller.dispatch(PracticeEvent.SetHint(true))
            }
        )

        if (showProgressCard) {
            Spacer(Modifier.height(12.dp))
            ThisCharacterCard(
                state = state,
                priorBest = priorBest
            )
        }
    }
}

@Composable
private fun VerdictLine(
    state: PracticeState,
    accentColor: Color,
    listenMode: Boolean,
    onShowHint: () -> Unit
) {
    val colors = LocalInkColors.current
    val failure = state.lastFailure
    when {
        state.isComplete -> {
            VerdictPillRow(
                message = if (state.assisted) "Assisted trace accepted. It counts as practice, not mastery." else "Character complete.",
                background = if (state.assisted) colors.accentSoft else colors.successSoft,
                foreground = if (state.assisted) colors.onAccentSoft else colors.success,
                icon = InkIcons.Check
            )
        }
        failure != null -> {
            val message = failure.hint?.takeIf { it.isNotBlank() }
                ?: failure.reason?.defaultHint
                ?: "Follow the guide more closely."
            VerdictPillRow(
                message = message,
                background = colors.dangerSoft,
                foreground = colors.danger,
                icon = InkIcons.Info,
                actionLabel = "Show me",
                onAction = onShowHint
            )
        }
        else -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(InkIcons.Info, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                val neutralText = when {
                    state.hintActive -> "Follow the dashed stroke."
                    listenMode -> "Write the character you heard."
                    state.index == 0 -> "Start at the dot."
                    else -> "Start at the next dot."
                }
                Text(
                    text = neutralText,
                    style = MaterialTheme.typography.label,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (!state.hintActive && !listenMode) {
                    TextActionButton(text = "Show me", onClick = onShowHint, color = accentColor)
                }
            }
        }
    }
}

@Composable
private fun VerdictPillRow(
    message: String,
    background: Color,
    foreground: Color,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalInkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(Radius.sm))
            .background(background)
            .padding(start = 12.dp, end = if (actionLabel != null) 2.dp else 12.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.label,
            color = foreground,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            TextActionButton(text = actionLabel, onClick = onAction, color = colors.ink)
        }
    }
}

@Composable
private fun ThisCharacterCard(
    state: PracticeState,
    priorBest: Float
) {
    val colors = LocalInkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(Radius.md))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "This character",
                style = MaterialTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink
            )
            val best = maxOf(priorBest, state.completed?.let { if (state.assisted) it.total.coerceAtMost(AssistScoring.MASTERY_CLAMP) else it.total } ?: 0f)
            Text(
                text = if (best > 0f) "best ${formatPercent(best)}" else "no score yet",
                style = MaterialTheme.typography.caption,
                color = colors.inkMuted
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (i in 0 until state.strokeCount) {
                val score = state.scores.getOrNull(i)
                val color = when {
                    score == null -> colors.sunken
                    score.total >= 85f -> colors.success
                    else -> colors.success.copy(alpha = 0.6f)
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }
        if (state.assisted) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Assisted trace. It counts as practice, not mastery.",
                style = MaterialTheme.typography.caption,
                color = colors.onAccentSoft
            )
        }
    }
}

@Composable
private fun PracticeCanvas(
    character: Character,
    settings: AppSettings,
    controller: PracticeController,
    hintProgress: Float,
    maxSide: Dp,
    listenMode: Boolean
) {
    val colors = LocalInkColors.current
    val reduceMotion = LocalReduceMotion.current
    val state = controller.state
    val accent = colors.languageAccent(character.language)
    val shape = RoundedCornerShape(Radius.lg)

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val side = (maxWidth - 8.dp).coerceAtMost(maxSide).coerceAtLeast(120.dp)
        Box(
            modifier = Modifier
                .size(side)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.border, shape)
                .semantics {
                    contentDescription = if (listenMode) {
                        "Writing area. Write the character you heard. " +
                            "Stroke ${(state.index + 1).coerceAtMost(state.strokeCount)} of ${state.strokeCount}."
                    } else {
                        "Writing area for ${character.glyph}, ${character.reading}, ${character.meaning}. " +
                            "Stroke ${(state.index + 1).coerceAtMost(state.strokeCount)} of ${state.strokeCount}."
                    }
                    stateDescription = when {
                        state.isComplete -> "Complete"
                        state.assisted -> "Assisted trace in progress"
                        else -> "${state.acceptedStrokes.size} of ${state.strokeCount} strokes accepted"
                    }
                    if (settings.assistMode && !state.isComplete) {
                        onClick(label = "Accept stroke") {
                            controller.stopReplay()
                            controller.dispatch(PracticeEvent.AssistAccept(SystemClock.uptimeMillis()))
                            true
                        }
                    }
                }
                .pointerInput(
                    character.id,
                    settings.assistMode,
                    settings.calibrationOffsetX,
                    settings.calibrationOffsetY,
                    settings.calibrationScale
                ) {
                    val calibration = Calibration(
                        settings.calibrationOffsetX,
                        settings.calibrationOffsetY,
                        settings.calibrationScale
                    )
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        controller.stopReplay()
                        val sizePx = size.width.toFloat().coerceAtLeast(1f)
                        val transform = CanvasTransform(sizePx, calibration)
                        var smoothed: Point? = null
                        fun smooth(p: Point): Point {
                            if (!settings.assistMode) return p
                            val prev = smoothed
                            val next = if (prev == null) {
                                p
                            } else {
                                Point(prev.x + (p.x - prev.x) * 0.55f, prev.y + (p.y - prev.y) * 0.55f)
                            }
                            smoothed = next
                            return next
                        }
                        val start = smooth(transform.touchToUnit(down.position.x, down.position.y))
                        controller.dispatch(PracticeEvent.PointerDown(start))
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val p = smooth(transform.touchToUnit(change.position.x, change.position.y))
                            controller.dispatch(PracticeEvent.PointerMove(p))
                            change.consume()
                        }
                        controller.dispatch(PracticeEvent.PointerUp(SystemClock.uptimeMillis()))
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawPracticeSurface(
                    character = character,
                    state = state,
                    settings = settings,
                    controller = controller,
                    hintProgress = hintProgress,
                    reduceMotion = reduceMotion,
                    accent = accent,
                    colors = colors,
                    listenMode = listenMode
                )
            }
        }
    }
}

private fun DrawScope.drawPracticeSurface(
    character: Character,
    state: PracticeState,
    settings: AppSettings,
    controller: PracticeController,
    hintProgress: Float,
    reduceMotion: Boolean,
    accent: Color,
    colors: app.inkmaster.ui.theme.InkColors,
    listenMode: Boolean
) {
    val w = size.width
    val h = size.height
    val engine = controller.engine

    if (settings.showGrid) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(w * 0.026f, w * 0.026f))
        // Centre lines (dashed).
        drawLine(
            color = colors.gridCenter,
            start = Offset(w * 0.5f, 0f),
            end = Offset(w * 0.5f, h),
            strokeWidth = w * 0.007f,
            pathEffect = dash
        )
        drawLine(
            color = colors.gridCenter,
            start = Offset(0f, h * 0.5f),
            end = Offset(w, h * 0.5f),
            strokeWidth = w * 0.007f,
            pathEffect = dash
        )
        // Diagonals (dashed).
        drawLine(
            color = colors.gridLine,
            start = Offset(0f, 0f),
            end = Offset(w, h),
            strokeWidth = w * 0.006f,
            pathEffect = dash
        )
        drawLine(
            color = colors.gridLine,
            start = Offset(w, 0f),
            end = Offset(0f, h),
            strokeWidth = w * 0.006f,
            pathEffect = dash
        )
        // Inner border (田-style frame).
        val inset = w * 0.025f
        drawRect(
            color = colors.gridLine,
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(w - inset * 2f, h - inset * 2f),
            style = Stroke(width = w * 0.006f)
        )
    }

    // Ghost character: expected strokes the learner has not accepted yet.
    // Listen-and-write hides the outline so the learner writes from audio alone.
    if (state.completed == null && !listenMode) {
        val ghostColor = when (settings.ghostStage) {
            GhostStage.FULL -> colors.ghostFull
            GhostStage.FAINT -> colors.ghostFaint
            GhostStage.HIDDEN -> null
        }
        if (ghostColor != null) {
            for (i in state.index until engine.expectedStrokeCount) {
                drawUnitStroke(engine.expectedStroke(i).points, ghostColor, CanvasTransform.GHOST_STROKE_FRACTION)
            }
        }
    }

    // Accepted strokes.
    state.acceptedStrokes.forEach { points ->
        drawUnitStroke(points, colors.ghostAccepted, CanvasTransform.GHOST_STROKE_FRACTION)
    }

    // Active stroke.
    if (state.activePoints.isNotEmpty()) {
        drawUnitStroke(state.activePoints, colors.userInk, CanvasTransform.DEFAULT_STROKE_FRACTION)
    }

    // Flash verdict.
    val flash = state.flash
    if (flash != null) {
        val flashColor = if (flash.kind == FlashKind.CORRECT) colors.strokeCorrect else colors.strokeWrong
        drawUnitStroke(flash.points, flashColor, 0.032f)
    }

    // Replay or hint for the next stroke.
    if (state.completed == null && state.activePoints.isEmpty()) {
        if (controller.replaying) {
            val replayIndex = controller.replayIndex
            if (replayIndex != null && replayIndex < engine.expectedStrokeCount) {
                val points = engine.expectedStroke(replayIndex).points
                val prefix = if (reduceMotion) points else PathGeometry.partialPolyline(points, controller.replayProgress)
                drawHintStroke(prefix, colors.hint, 0.030f, dashed = false)
            }
        } else if (state.hintActive) {
            val points = engine.expectedStroke(state.index).points
            val prefix = if (reduceMotion) points else PathGeometry.partialPolyline(points, hintProgress)
            drawHintStroke(prefix, colors.hint, 0.027f, dashed = true)
        }
    }

    // Start dot for the next expected stroke.
    if (state.completed == null && !controller.replaying && !listenMode) {
        val start = engine.expectedStroke(state.index).points.first()
        val centre = Offset(start.x * w, start.y * h)
        drawCircle(colors.surface, radius = w * 0.030f, center = centre)
        drawCircle(accent, radius = w * 0.017f, center = centre)
    }
}

private fun DrawScope.drawHintStroke(
    points: List<Point>,
    color: Color,
    widthFraction: Float,
    dashed: Boolean
) {
    if (points.isEmpty()) return
    val w = size.width
    val sw = w * widthFraction
    if (points.size == 1) {
        drawCircle(color, radius = sw / 2f, center = Offset(points[0].x * w, points[0].y * size.height))
        return
    }
    val path = Path().apply {
        moveTo(points[0].x * w, points[0].y * size.height)
        for (i in 1 until points.size) {
            lineTo(points[i].x * w, points[i].y * size.height)
        }
    }
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(sw * 1.8f, sw * 1.5f)) else null
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect)
    )
}

/** Fixed bottom toolbar: Undo, Clear, Hint (tap hint, long press replay), Grid, optional Accept. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PracticeToolbar(
    settings: AppSettings,
    controller: PracticeController,
    onToggleGrid: () -> Unit,
    modifier: Modifier = Modifier,
    listenMode: Boolean = false
) {
    val colors = LocalInkColors.current
    val state = controller.state
    var confirmClear by remember { mutableStateOf(false) }

    Column(modifier.fillMaxWidth().background(colors.surface)) {
        HorizontalDivider(color = colors.border)
        val tools = buildList {
            add(
                ToolSpec(
                    key = "undo",
                    icon = InkIcons.Undo,
                    label = "Undo",
                    description = "Undo last stroke",
                    enabled = state.canUndo && !state.isComplete,
                    active = false,
                    onClick = { controller.stopReplay(); controller.dispatch(PracticeEvent.Undo) }
                )
            )
            add(
                ToolSpec(
                    key = "clear",
                    icon = InkIcons.Eraser,
                    label = "Clear",
                    description = "Clear canvas",
                    enabled = state.canClear && !state.isComplete,
                    active = false,
                    onClick = {
                        if (state.acceptedStrokes.size > 3) confirmClear = true
                        else {
                            controller.stopReplay()
                            controller.dispatch(PracticeEvent.Clear)
                        }
                    }
                )
            )
            if (!listenMode) {
                add(
                    ToolSpec(
                        key = "hint",
                        icon = InkIcons.Bulb,
                        label = "Hint",
                        description = "Hint. Long press to replay the whole character.",
                        enabled = !state.isComplete && !controller.replaying,
                        active = state.hintActive || controller.replaying,
                        onClick = {
                            if (state.hintActive) {
                                controller.dispatch(PracticeEvent.SetHint(false))
                            } else {
                                controller.stopReplay()
                                controller.dispatch(PracticeEvent.SetHint(true))
                            }
                        },
                        onLongClick = {
                            if (!state.isComplete) {
                                controller.startReplay()
                            }
                        }
                    )
                )
            }
            add(
                ToolSpec(
                    key = "grid",
                    icon = InkIcons.Grid,
                    label = "Grid",
                    description = "Toggle grid",
                    enabled = true,
                    active = settings.showGrid,
                    onClick = { onToggleGrid() }
                )
            )
            if (settings.assistMode) {
                add(
                    ToolSpec(
                        key = "accept",
                        icon = InkIcons.Check,
                        label = "Accept",
                        description = "Accept this stroke as an assisted trace",
                        enabled = !state.isComplete,
                        active = state.assisted,
                        onClick = {
                            controller.stopReplay()
                            controller.dispatch(PracticeEvent.AssistAccept(SystemClock.uptimeMillis()))
                        }
                    )
                )
            }
        }
        val ordered = if (settings.leftHand) tools.asReversed() else tools
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ordered.forEach { tool ->
                ToolButton(tool = tool, modifier = Modifier.weight(1f), accent = colors.languageAccent(settings.language))
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear the canvas?",
            message = "This removes the strokes you have written for this character.",
            confirmLabel = "Clear",
            dismissLabel = "Keep going",
            onConfirm = {
                confirmClear = false
                controller.stopReplay()
                controller.dispatch(PracticeEvent.Clear)
            },
            onDismiss = { confirmClear = false }
        )
    }
}

private data class ToolSpec(
    val key: String,
    val icon: ImageVector,
    val label: String,
    val description: String,
    val enabled: Boolean,
    val active: Boolean,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolButton(
    tool: ToolSpec,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalInkColors.current
    val tint = when {
        !tool.enabled -> colors.inkMuted
        tool.active -> accent
        else -> colors.inkSecondary
    }
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .alpha(if (tool.enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(Radius.sm))
            .combinedClickable(
                enabled = tool.enabled,
                onClick = tool.onClick,
                onLongClick = tool.onLongClick,
                onClickLabel = tool.description,
                onLongClickLabel = tool.onLongClick?.let { "Replay the whole character" }
            )
            .semantics {
                contentDescription = tool.description
                role = Role.Button
            }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(tool.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = tool.label,
            style = MaterialTheme.typography.caption,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/** Bottom sheet shown after a character is completed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreSheet(
    glyph: String,
    heading: String,
    score: Float,
    perStroke: List<Float>,
    weakestDimension: String?,
    assisted: Boolean,
    note: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    secondaryLabel: String? = "Try again",
    onSecondary: (() -> Unit)? = null
) {
    val colors = LocalInkColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.ink,
        scrimColor = colors.scrim,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.borderStrong) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlyphBox(
                    glyph = glyph,
                    size = 58.dp,
                    fontSize = 34f,
                    modifier = Modifier
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(heading, style = MaterialTheme.typography.label, color = colors.inkSecondary)
                    Text(
                        text = formatPercent(score),
                        style = MaterialTheme.typography.h1,
                        color = colors.ink
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            perStroke.forEachIndexed { index, value ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stroke ${index + 1}",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkSecondary,
                        modifier = Modifier.width(68.dp)
                    )
                    ProgressBar(
                        progress = value / 100f,
                        modifier = Modifier.weight(1f),
                        color = if (value >= 85f) colors.success else colors.accent,
                        track = colors.sunken,
                        height = 6.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = formatPercent(value),
                        style = MaterialTheme.typography.caption.copy(fontFeatureSettings = "tnum"),
                        color = colors.ink,
                        modifier = Modifier.width(42.dp),
                        textAlign = TextAlign.End
                    )
                }
            }

            if (weakestDimension != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Needs the most work: ${Stats.dimensionLabel(weakestDimension)}",
                    style = MaterialTheme.typography.caption,
                    color = colors.inkSecondary
                )
            }

            Spacer(Modifier.height(12.dp))
            NoticeCard(
                text = note,
                background = if (assisted) colors.accentSoft else colors.sunken,
                contentColor = if (assisted) colors.onAccentSoft else colors.inkSecondary,
                iconTint = if (assisted) colors.onAccentSoft else colors.inkMuted
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onSecondary != null && secondaryLabel != null) {
                    SecondaryButton(
                        text = secondaryLabel,
                        onClick = onSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                PrimaryButton(
                    text = primaryLabel,
                    onClick = onPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
