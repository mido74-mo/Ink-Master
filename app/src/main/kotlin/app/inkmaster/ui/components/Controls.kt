package app.inkmaster.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.language.Level
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.LocalInkType
import app.inkmaster.ui.theme.LocalReduceMotion
import app.inkmaster.ui.theme.Radius
import app.inkmaster.ui.theme.Spacing
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.bodyStrong
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.label
import app.inkmaster.ui.theme.title

/** Circular 48dp icon button with an optional hairline border. */
@Composable
fun InkIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalInkColors.current.ink,
    bordered: Boolean = false
) {
    val colors = LocalInkColors.current
    Box(
        modifier = modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .then(if (bordered) Modifier.border(1.dp, colors.border, CircleShape) else Modifier)
            .background(if (bordered) colors.surface else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** Filled primary action. Grows vertically at large text sizes. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val colors = LocalInkColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.ink,
            contentColor = colors.paper,
            disabledContainerColor = colors.ink.copy(alpha = 0.38f),
            disabledContentColor = colors.paper
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = LocalInkType.current.bodyStrong,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val colors = LocalInkColors.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = colors.ink,
            disabledContentColor = colors.inkMuted
        ),
        border = BorderStroke(1.dp, if (enabled) colors.borderStrong else colors.border),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = LocalInkType.current.bodyStrong,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
fun TextActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = LocalInkColors.current.onAccentSoft
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = color,
            disabledContentColor = LocalInkColors.current.inkMuted
        )
    ) {
        Text(text, style = MaterialTheme.typography.label, maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
fun InkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalInkColors.current
    val shape = RoundedCornerShape(Radius.lg)
    val border = BorderStroke(1.dp, colors.border)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = colors.surface,
            contentColor = colors.ink,
            border = border
        ) {
            Column(Modifier.padding(padding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = colors.surface,
            contentColor = colors.ink,
            border = border
        ) {
            Column(Modifier.padding(padding), content = content)
        }
    }
}

/** Pill showing the active language; opens a small menu to switch languages. */
@Composable
fun LanguageChip(
    current: LanguageId,
    onSelect: (LanguageId) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalInkColors.current
    var expanded by remember { mutableStateOf(false) }
    val tint = colors.languageAccent(current)
    val selectedBg = when (current) {
        LanguageId.ZH -> colors.accentSoft
        else -> Color.Transparent
    }
    Box(modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = selectedBg,
            contentColor = tint,
            border = BorderStroke(1.dp, tint),
            modifier = Modifier.semantics {
                contentDescription = "Language: ${languageNameEnglish(current)}. Change language"
            }
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 8.dp).heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = current.displayName,
                    style = MaterialTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = tint,
                    maxLines = 1
                )
                Spacer(Modifier.width(2.dp))
                Icon(InkIcons.Chevron, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            LanguageId.entries.forEach { language ->
                val isCurrent = language == current
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                language.displayName,
                                style = MaterialTheme.typography.bodyStrong,
                                color = colors.ink
                            )
                            Text(
                                languageNameEnglish(language),
                                style = MaterialTheme.typography.caption,
                                color = colors.inkMuted
                            )
                        }
                    },
                    leadingIcon = {
                        Box(
                            Modifier.size(8.dp).clip(CircleShape)
                                .background(colors.languageAccent(language))
                        )
                    },
                    trailingIcon = if (isCurrent) {
                        {
                            Icon(
                                InkIcons.Check,
                                contentDescription = "Selected",
                                tint = colors.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelect(language)
                    }
                )
            }
        }
    }
}

@Composable
fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = LocalInkColors.current.accent,
    track: Color = LocalInkColors.current.sunken,
    height: Dp = 6.dp
) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track)
    ) {
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    stroke: Dp = 6.dp,
    color: Color = LocalInkColors.current.accent,
    track: Color = LocalInkColors.current.border,
    label: String? = null,
    contentDescription: String? = null
) {
    val colors = LocalInkColors.current
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(sw)
            )
            if (fraction > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(sw, cap = StrokeCap.Round)
                )
            }
        }
        if (label != null) {
            Text(
                text = label,
                style = LocalInkType.current.label.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = colors.ink,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LocalInkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = Spacing.xl, bottom = Spacing.smd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.title,
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    val colors = LocalInkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, role = Role.Switch, onClick = { onCheckedChange(!checked) })
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.paper,
                checkedTrackColor = colors.accent,
                checkedBorderColor = colors.accent,
                uncheckedThumbColor = colors.inkMuted,
                uncheckedTrackColor = colors.sunken,
                uncheckedBorderColor = colors.borderStrong
            )
        )
    }
}

@Composable
fun ChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val colors = LocalInkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) colors.onAccentSoft else colors.ink
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
            }
        }
        Spacer(Modifier.width(12.dp))
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.onAccentSoft,
                unselectedColor = colors.borderStrong
            )
        )
    }
}

@Composable
fun <T> SegmentedOptions(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalInkColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val shape = RoundedCornerShape(Radius.sm)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (isSelected) colors.accentSoft else colors.surface)
                    .border(1.dp, if (isSelected) colors.onAccentSoft else colors.border, shape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) })
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.label,
                    color = if (isSelected) colors.onAccentSoft else colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalInkColors.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.title, color = colors.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.body,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            PrimaryButton(actionLabel, onAction)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true
) {
    val colors = LocalInkColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.inkSecondary,
        shape = RoundedCornerShape(Radius.lg),
        title = { Text(title, style = MaterialTheme.typography.title) },
        text = { Text(message, style = MaterialTheme.typography.body) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (destructive) colors.danger else colors.onAccentSoft
                )
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.label.copy(fontWeight = FontWeight.SemiBold))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.ink)
            ) {
                Text(dismissLabel, style = MaterialTheme.typography.label.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    )
}

@Composable
fun VerdictPill(
    success: Boolean,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalInkColors.current
    val background = if (success) colors.successSoft else colors.dangerSoft
    val foreground = if (success) colors.success else colors.danger
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(Radius.sm))
            .background(background)
            .padding(
                start = 14.dp,
                end = if (actionLabel != null && onAction != null) 4.dp else 14.dp,
                top = 4.dp,
                bottom = 4.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (success) InkIcons.Check else InkIcons.Info,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.label,
            color = foreground,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.ink)
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.label,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }
}

@Composable
fun NoticeCard(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = InkIcons.Info,
    background: Color = LocalInkColors.current.sunken,
    contentColor: Color = LocalInkColors.current.inkSecondary,
    iconTint: Color = LocalInkColors.current.inkMuted
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.padding(top = 2.dp).size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
    }
}

/** 56dp top app bar with an optional back button and trailing actions. */
@Composable
fun InkTopBar(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    title: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            InkIconButton(icon = InkIcons.Back, contentDescription = "Back", onClick = onBack)
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Box(Modifier.weight(1f).padding(horizontal = 4.dp)) { title() }
        actions()
    }
}

/** The small 46dp level tag used on Home and level cards. */
@Composable
fun LevelTagBox(level: Level, modifier: Modifier = Modifier) {
    val colors = LocalInkColors.current
    val (top, bottom) = levelTag(level)
    Column(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.sunken),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = top,
            style = LocalInkType.current.caption.copy(
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp
            ),
            color = colors.inkSecondary,
            maxLines = 1
        )
        if (bottom.isNotEmpty()) {
            Text(
                text = bottom,
                style = LocalInkType.current.caption.copy(
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.ink,
                maxLines = 1
            )
        }
    }
}

/** Rounded glyph tile on the sunken background, used for continue cards and lists. */
@Composable
fun GlyphBox(
    glyph: String,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    fontSize: Float = 44f
) {
    val colors = LocalInkColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(Radius.lg))
            .background(colors.sunken)
            .border(1.dp, colors.border, RoundedCornerShape(Radius.lg)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            style = LocalInkType.current.characterLarge.copy(fontSize = fontSize.sp, lineHeight = (fontSize * 1.1f).sp),
            color = colors.ink,
            maxLines = 1
        )
    }
}

/** Small status pill: New / Learning / Mastered. Always text, never colour alone. */
@Composable
fun StatusPill(mastered: Boolean, attempts: Int, modifier: Modifier = Modifier) {
    val colors = LocalInkColors.current
    val (label, bg, fg) = when {
        mastered -> Triple("Mastered", colors.successSoft, colors.success)
        attempts > 0 -> Triple("Learning", colors.accentSoft, colors.onAccentSoft)
        else -> Triple("New", colors.sunken, colors.inkSecondary)
    }
    Text(
        text = label,
        style = LocalInkType.current.caption.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/** A thin language-accent progress rule under the top bar. */
@Composable
fun AccentRule(progress: Float, modifier: Modifier = Modifier, color: Color = LocalInkColors.current.accent) {
    val colors = LocalInkColors.current
    Box(
        modifier
            .fillMaxWidth()
            .height(2.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(colors.border.copy(alpha = 0.45f))
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
    }
}

/** Wrapper for sticky screen content that respects the app's horizontal gutter. */
@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.lg),
        content = content
    )
}

/** Small 8dp dot used for legends and reading rows. */
@Composable
fun LegendDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
}

/** Row of stroke progress dots beneath the canvas. */
@Composable
fun StrokeDots(
    total: Int,
    accepted: Int,
    modifier: Modifier = Modifier,
    complete: Boolean = false
) {
    val colors = LocalInkColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 0 until total) {
            val done = complete || i < accepted
            val current = !complete && i == accepted
            val color = when {
                current -> colors.accent
                done -> colors.success.copy(alpha = 0.55f)
                else -> colors.borderStrong
            }
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        }
    }
}

/** Keeps the reduce-motion flag easy to read from screens. */
@Composable
fun reduceMotionNow(): Boolean = LocalReduceMotion.current

/** Simple surface-backed section used inside Settings-like screens. */
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    InkCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), content = content)
}

@Composable
fun CardDivider() {
    HorizontalDivider(color = LocalInkColors.current.border, modifier = Modifier.padding(vertical = 2.dp))
}

/** Centers content in a rounded box; shared by onboarding and calibration. */
@Composable
fun CenteredBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center, content = content)
}
