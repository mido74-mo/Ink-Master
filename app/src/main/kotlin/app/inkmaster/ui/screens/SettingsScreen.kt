package app.inkmaster.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.inkmaster.data.AppSettings
import app.inkmaster.data.GhostStage
import app.inkmaster.data.ThemeMode
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.scoring.Tolerance
import app.inkmaster.practice.Calibration
import app.inkmaster.ui.components.CardDivider
import app.inkmaster.ui.components.ChoiceRow
import app.inkmaster.ui.components.ConfirmDialog
import app.inkmaster.ui.components.InkTopBar
import app.inkmaster.ui.components.NoticeCard
import app.inkmaster.ui.components.SecondaryButton
import app.inkmaster.ui.components.SectionHeader
import app.inkmaster.ui.components.SegmentedOptions
import app.inkmaster.ui.components.SettingsCard
import app.inkmaster.ui.components.SwitchRow
import app.inkmaster.ui.components.TextActionButton
import app.inkmaster.ui.components.calibrationSummary
import app.inkmaster.ui.components.languageNameEnglish
import app.inkmaster.ui.components.languageReadingLabel
import app.inkmaster.ui.components.languageScriptLabel
import app.inkmaster.ui.icons.InkIcons
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.body
import app.inkmaster.ui.theme.caption
import app.inkmaster.ui.theme.label
import app.inkmaster.ui.theme.title

/**
 * Settings: language, practice tuning, reading aids, appearance, accessibility,
 * calibration, data export/import/reset, and about. Every change is saved at once.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    dataMessage: String?,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onOpenAttribution: () -> Unit,
    onOpenCalibration: () -> Unit,
    onResetLanguage: () -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit
) {
    val colors = LocalInkColors.current
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var notificationsBlocked by remember { mutableStateOf(false) }
    val hasNotificationPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    val currentCalibration = remember(settings) {
        Calibration(settings.calibrationOffsetX, settings.calibrationOffsetY, settings.calibrationScale)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationsBlocked = false
            onSettingsChange(settings.copy(remindersEnabled = true))
        } else {
            notificationsBlocked = true
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExport(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImport(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        InkTopBar(
            onBack = onBack,
            title = { Text("Settings", style = MaterialTheme.typography.title, color = colors.ink) }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Language
            SectionHeader(title = "Language")
            SettingsCard {
                LanguageId.entries.forEachIndexed { index, language ->
                    if (index > 0) CardDivider()
                    ChoiceRow(
                        title = language.displayName,
                        subtitle = languageScriptLabel(language),
                        selected = settings.language == language,
                        onClick = {
                            if (language != settings.language) {
                                onSettingsChange(settings.copy(language = language))
                            }
                        }
                    )
                }
            }
            Text(
                text = "Switching languages keeps every language's progress separate.",
                style = MaterialTheme.typography.caption,
                color = colors.inkMuted,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )

            // Practice
            SectionHeader(title = "Practice")
            SettingsCard {
                SettingLabel("Stroke tolerance")
                SegmentedOptions(
                    options = listOf(
                        Tolerance.FORGIVING to "Forgiving",
                        Tolerance.NORMAL to "Normal",
                        Tolerance.STRICT to "Strict"
                    ),
                    selected = settings.tolerance,
                    onSelect = { onSettingsChange(settings.copy(tolerance = it)) }
                )
                Spacer(Modifier.height(4.dp))
                CardDivider()
                SettingLabel("Hint speed")
                SegmentedOptions(
                    options = listOf(0.5f to "0.5×", 1.0f to "1×", 1.5f to "1.5×"),
                    selected = settings.hintSpeed,
                    onSelect = { onSettingsChange(settings.copy(hintSpeed = it)) }
                )
                Spacer(Modifier.height(4.dp))
                CardDivider()
                SwitchRow(
                    title = "Show grid",
                    subtitle = "Guide lines on the writing canvas.",
                    checked = settings.showGrid,
                    onCheckedChange = { onSettingsChange(settings.copy(showGrid = it)) }
                )
                CardDivider()
                SettingLabel("Ghost character")
                SegmentedOptions(
                    options = listOf(
                        GhostStage.FULL to "Full",
                        GhostStage.FAINT to "Faint",
                        GhostStage.HIDDEN to "Hidden"
                    ),
                    selected = settings.ghostStage,
                    onSelect = { onSettingsChange(settings.copy(ghostStage = it)) }
                )
                Spacer(Modifier.height(4.dp))
            }

            // Reading aids
            SectionHeader(title = "Reading aids")
            SettingsCard {
                SwitchRow(
                    title = "Show readings",
                    subtitle = "${languageReadingLabel(settings.language)} under characters, words, and sentences.",
                    checked = settings.readingAids,
                    onCheckedChange = { onSettingsChange(settings.copy(readingAids = it)) }
                )
            }

            // Appearance
            SectionHeader(title = "Appearance")
            SettingsCard {
                SettingLabel("Theme")
                SegmentedOptions(
                    options = listOf(
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.DARK to "Dark",
                        ThemeMode.SYSTEM to "System"
                    ),
                    selected = settings.theme,
                    onSelect = { onSettingsChange(settings.copy(theme = it)) }
                )
                Spacer(Modifier.height(4.dp))
                CardDivider()
                SettingLabel("Text size")
                SegmentedOptions(
                    options = listOf(1.0f to "100%", 1.25f to "125%", 1.5f to "150%", 2.0f to "200%"),
                    selected = settings.textScale,
                    onSelect = { onSettingsChange(settings.copy(textScale = it)) }
                )
                Spacer(Modifier.height(4.dp))
                CardDivider()
                SwitchRow(
                    title = "Reduce motion",
                    subtitle = "Shorten or remove animations.",
                    checked = settings.reduceMotion,
                    onCheckedChange = { onSettingsChange(settings.copy(reduceMotion = it)) }
                )
            }

            // Accessibility
            SectionHeader(title = "Accessibility")
            SettingsCard {
                SwitchRow(
                    title = "Left-handed layout",
                    subtitle = "Mirrors the practice toolbar so primary tools sit on the left.",
                    checked = settings.leftHand,
                    onCheckedChange = { onSettingsChange(settings.copy(leftHand = it)) }
                )
                CardDivider()
                SwitchRow(
                    title = "Assist mode",
                    subtitle = "Larger tolerances, smoother strokes, and an Accept tool. Assisted traces never count toward mastery.",
                    checked = settings.assistMode,
                    onCheckedChange = { onSettingsChange(settings.copy(assistMode = it)) }
                )
                CardDivider()
                SwitchRow(
                    title = "Haptic feedback",
                    subtitle = "A short vibration when a stroke is accepted or needs another try.",
                    checked = settings.haptics,
                    onCheckedChange = { onSettingsChange(settings.copy(haptics = it)) }
                )
            }

            // Calibration
            SectionHeader(title = "Calibration")
            SettingsCard {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text("Touch calibration", style = MaterialTheme.typography.label, color = colors.ink)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = calibrationSummary(currentCalibration),
                        style = MaterialTheme.typography.body,
                        color = colors.inkSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Measured on this device by tracing a cross. It corrects small touch offsets and scale differences.",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton(
                        text = "Recalibrate",
                        onClick = onOpenCalibration,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!currentCalibration.isDefault) {
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton(
                            text = "Reset calibration",
                            onClick = {
                                onSettingsChange(
                                    settings.copy(
                                        calibrationOffsetX = 0f,
                                        calibrationOffsetY = 0f,
                                        calibrationScale = 1f
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Reminders
            SectionHeader(title = "Reminders")
            SettingsCard {
                SwitchRow(
                    title = "Daily practice reminder",
                    subtitle = "One quiet notification a day, at a time you choose, to review due characters.",
                    checked = settings.remindersEnabled,
                    onCheckedChange = { checked ->
                        if (!checked) {
                            notificationsBlocked = false
                            onSettingsChange(settings.copy(remindersEnabled = false))
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            notificationsBlocked = false
                            onSettingsChange(settings.copy(remindersEnabled = true))
                        }
                    }
                )
                if (settings.remindersEnabled) {
                    CardDivider()
                    SettingLabel("Reminder time")
                    val presets = listOf(
                        (8 to 0) to "8 AM",
                        (12 to 0) to "Noon",
                        (19 to 0) to "7 PM",
                        (21 to 0) to "9 PM"
                    )
                    SegmentedOptions(
                        options = presets,
                        selected = settings.reminderHour to settings.reminderMinute,
                        onSelect = { (hour, minute) ->
                            onSettingsChange(
                                settings.copy(reminderHour = hour, reminderMinute = minute)
                            )
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Reminders are scheduled on this device only. Android may delay them by a few minutes to save battery.",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
                if (notificationsBlocked || (settings.remindersEnabled && !hasNotificationPermission)) {
                    Spacer(Modifier.height(6.dp))
                    NoticeCard(
                        text = "Notifications are off for Ink Master, so reminders cannot appear. Allow notifications in system settings, then turn the reminder on again."
                    )
                }
            }

            // Data
            SectionHeader(title = "Data")
            SettingsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Text(
                        text = "Progress stays on this device. Export writes one JSON file with every language; import merges newer records and never rolls progress back.",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    NoticeCard(
                        text = "Reinstalling or uninstalling Ink Master erases saved progress, because Android backup is turned off. Export a backup before you uninstall or reinstall."
                    )
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton(
                        text = "Export progress",
                        icon = InkIcons.Download,
                        onClick = { exportLauncher.launch("ink-master-progress.json") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(
                        text = "Import progress",
                        icon = InkIcons.Upload,
                        onClick = {
                            importLauncher.launch(
                                arrayOf("application/json", "text/plain", "application/octet-stream")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (dataMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        NoticeCard(text = dataMessage)
                    }
                    Spacer(Modifier.height(10.dp))
                    CardDivider()
                    Spacer(Modifier.height(4.dp))
                    TextActionButton(
                        text = "Reset ${languageNameEnglish(settings.language)} progress",
                        onClick = { confirmReset = true },
                        color = colors.danger,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // About
            SectionHeader(title = "About")
            SettingsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    SecondaryButton(
                        text = "Attribution and licenses",
                        icon = InkIcons.Book,
                        onClick = onOpenAttribution,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    NoticeCard(
                        text = "Ink Master works fully offline. There are no accounts, ads, analytics, or network permission. Everything stays on this device."
                    )
                    Spacer(Modifier.height(8.dp))
                    NoticeCard(
                        text = "Read-aloud uses your device's built-in text-to-speech voice and the app requests no network permission. Offline voices are preferred; if none is installed for a language, audio depends on the device's text-to-speech engine."
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Version 0.3.0",
                        style = MaterialTheme.typography.caption,
                        color = colors.inkMuted
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Developed by Mohamed yahia",
                style = MaterialTheme.typography.caption,
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(28.dp))
        }
    }

    if (confirmReset) {
        val name = languageNameEnglish(settings.language)
        ConfirmDialog(
            title = "Reset $name progress?",
            message = "This permanently removes saved character progress and practice history for ${settings.language.displayName} on this device. Your other languages and settings are not affected.",
            confirmLabel = "Reset progress",
            dismissLabel = "Cancel",
            onConfirm = {
                confirmReset = false
                onResetLanguage()
            },
            onDismiss = { confirmReset = false }
        )
    }
}

@Composable
private fun SettingLabel(text: String) {
    val colors = LocalInkColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.label,
        color = colors.inkSecondary,
        modifier = Modifier.padding(start = 2.dp, top = 10.dp, bottom = 8.dp)
    )
}
