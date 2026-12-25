package app.inkmaster

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.inkmaster.data.AppSettings
import app.inkmaster.data.AttemptRecord
import app.inkmaster.data.ContentLoadException
import app.inkmaster.data.ContentRepository
import app.inkmaster.data.ProgressTransfer
import app.inkmaster.data.SettingsStore
import app.inkmaster.data.SqliteProgressRepository
import app.inkmaster.domain.language.Character
import app.inkmaster.domain.language.ContentBundle
import app.inkmaster.domain.scoring.CharacterScore
import app.inkmaster.domain.search.ContentSearchIndex
import app.inkmaster.domain.search.SearchKind
import app.inkmaster.practice.AssistScoring
import app.inkmaster.practice.Calibration
import app.inkmaster.practice.PracticeOutcome
import app.inkmaster.practice.effectiveConfig
import app.inkmaster.reminders.ReminderScheduler
import app.inkmaster.speech.SpeechReader
import app.inkmaster.ui.components.languageNameEnglish
import app.inkmaster.ui.screens.AttributionScreen
import app.inkmaster.ui.screens.CalibrationScreen
import app.inkmaster.ui.screens.CharacterPracticeScreen
import app.inkmaster.ui.screens.ContentErrorScreen
import app.inkmaster.ui.screens.ContentLoadingScreen
import app.inkmaster.ui.screens.HomeScreen
import app.inkmaster.ui.screens.LevelScreen
import app.inkmaster.ui.screens.OnboardingScreen
import app.inkmaster.ui.screens.ProgressScreen
import app.inkmaster.ui.screens.SearchScreen
import app.inkmaster.ui.screens.SentencePracticeScreen
import app.inkmaster.ui.screens.SettingsScreen
import app.inkmaster.ui.screens.StoryReaderScreen
import app.inkmaster.ui.screens.StoryWriterScreen
import app.inkmaster.ui.theme.InkTheme
import app.inkmaster.ui.theme.LocalInkColors

/** Manual dependency container; everything is local to this process. */
class AppContainer(context: Context) {
    val settingsStore = SettingsStore(context)
    val content = ContentRepository(context)
    val progress = SqliteProgressRepository(context)
    val speech = SpeechReader(context)
    val reminders = ReminderScheduler(context)
}

private sealed interface ContentUiState {
    data object Loading : ContentUiState
    data object Error : ContentUiState
    data class Ready(val bundle: ContentBundle) : ContentUiState
}

sealed interface Screen {
    data object Home : Screen
    data class CharacterPractice(val queue: List<String>, val startIndex: Int) : Screen
    data class ListenPractice(val queue: List<String>, val startIndex: Int) : Screen
    data class SentencePractice(val sentenceId: String) : Screen
    data class StoryReader(val storyId: String) : Screen
    data class StoryWriter(val storyId: String) : Screen
    data class LevelDetail(val levelId: String) : Screen
    data object Search : Screen
    data object Progress : Screen
    data object Settings : Screen
    data object Attribution : Screen
    data object Calibration : Screen
}

@Composable
fun InkApp() {
    val context = LocalContext.current.applicationContext
    val container = remember(context) { AppContainer(context) }
    DisposableEffect(container) {
        onDispose {
            container.progress.close()
            container.speech.shutdown()
        }
    }
    var settings by remember { mutableStateOf(container.settingsStore.load()) }
    val animatorDisabled = rememberSystemAnimatorDisabled(context)

    InkTheme(
        settings = settings,
        systemAnimatorDisabled = animatorDisabled
    ) {
        InkAppContent(
            container = container,
            settings = settings,
            onUpdateSettings = { updated ->
                container.settingsStore.save(updated)
                settings = updated
            }
        )
    }
}

@Composable
private fun InkAppContent(
    container: AppContainer,
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit
) {
    val colors = LocalInkColors.current
    val context = LocalContext.current.applicationContext
    var stack by remember { mutableStateOf<List<Screen>>(listOf(Screen.Home)) }
    var dataVersion by remember { mutableIntStateOf(0) }
    var dataMessage by remember { mutableStateOf<String?>(null) }

    var contentAttempt by remember { mutableIntStateOf(0) }
    var contentState by remember(settings.language, settings.onboardingDone, contentAttempt) {
        mutableStateOf<ContentUiState>(ContentUiState.Loading)
    }
    LaunchedEffect(settings.language, settings.onboardingDone, contentAttempt) {
        if (!settings.onboardingDone) return@LaunchedEffect
        contentState = ContentUiState.Loading
        contentState = try {
            ContentUiState.Ready(container.content.bundle(settings.language))
        } catch (e: ContentLoadException) {
            ContentUiState.Error
        }
    }

    val progress = remember(settings.language, dataVersion) { container.progress.getAll(settings.language) }
    val progressById = remember(progress) { progress.associateBy { it.contentId } }
    val attempts = remember(settings.language, dataVersion) { container.progress.attempts(settings.language) }
    val nowMillis = System.currentTimeMillis()

    LaunchedEffect(settings.remindersEnabled, settings.reminderHour, settings.reminderMinute) {
        container.reminders.sync(settings)
    }

    fun push(screen: Screen) {
        container.speech.stop()
        stack = stack + screen
    }

    fun pop() {
        container.speech.stop()
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    fun resetToHome() {
        container.speech.stop()
        stack = listOf(Screen.Home)
    }

    val applySettings: (AppSettings) -> Unit = { updated ->
        val languageChanged = updated.language != settings.language
        onUpdateSettings(updated)
        if (languageChanged) {
            container.speech.stop()
            stack = listOf(Screen.Home)
            dataMessage = null
        }
    }

    fun record(character: Character, score: CharacterScore, assisted: Boolean): PracticeOutcome {
        val now = System.currentTimeMillis()
        val previous = container.progress.get(character.id)
        val effective = AssistScoring.effectiveScore(score.total, assisted)
        val updated = AssistScoring.persist(
            previous = previous,
            contentId = character.id,
            language = character.language,
            score = score.total,
            assisted = assisted,
            nowMillis = now,
            config = effectiveConfig(settings)
        )
        container.progress.save(updated)
        container.progress.recordAttempt(
            AttemptRecord(
                contentId = character.id,
                language = character.language,
                score = effective,
                weakestDimension = score.weakestDimension,
                timestampMillis = now
            )
        )
        dataVersion++
        return PracticeOutcome(
            score = effective,
            progress = updated,
            note = AssistScoring.note(previous, updated, score.total, assisted),
            assisted = assisted
        )
    }

    fun toggleGrid() {
        applySettings(settings.copy(showGrid = !settings.showGrid))
    }

    fun exportTo(uri: Uri) {
        dataMessage = runCatching {
            val json = ProgressTransfer.encode(
                items = container.progress.getAllLanguages(),
                exportedAtMillis = System.currentTimeMillis(),
                appVersion = "0.3.0"
            )
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Could not open file")
            output.use { stream -> stream.write(json.toByteArray(Charsets.UTF_8)) }
            "Progress exported."
        }.getOrElse { "Export failed. No file was written." }
    }

    fun importFrom(uri: Uri) {
        dataMessage = runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Could not open file")
            val text = input.use { stream -> stream.readBytes().toString(Charsets.UTF_8) }
            val (summary, toSave) = ProgressTransfer.decodeAndPlan(
                existing = container.progress.getAllLanguages(),
                json = text
            )
            toSave.forEach { container.progress.save(it) }
            dataVersion++
            when {
                summary.totalInArchive == 0 -> "No progress records found in that file."
                summary.imported == 0 && summary.skipped == 0 -> "Progress is already up to date."
                summary.imported == 0 ->
                    "Progress is already up to date. ${summary.skipped} older ${if (summary.skipped == 1) "record was" else "records were"} skipped."
                summary.skipped == 0 ->
                    "Imported ${summary.imported} of ${summary.totalInArchive} ${if (summary.totalInArchive == 1) "record" else "records"}."
                else ->
                    "Imported ${summary.imported} of ${summary.totalInArchive} records. ${summary.skipped} older ${if (summary.skipped == 1) "record was" else "records were"} skipped."
            }
        }.getOrElse { "That file could not be imported. Progress was not changed." }
    }

    fun resetLanguageProgress() {
        val language = settings.language
        container.progress.reset(language)
        dataVersion++
        dataMessage = "Progress for ${languageNameEnglish(language)} was reset."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (!settings.onboardingDone) {
            OnboardingScreen(
                initialLanguage = settings.language,
                initialDailyGoal = settings.dailyGoal,
                onFinish = { language, dailyGoal, calibration ->
                    val base = settings.copy(
                        language = language,
                        dailyGoal = dailyGoal,
                        onboardingDone = true
                    )
                    val updated = if (calibration != null) {
                        base.copy(
                            calibrationOffsetX = calibration.offsetX,
                            calibrationOffsetY = calibration.offsetY,
                            calibrationScale = calibration.scale
                        )
                    } else {
                        base
                    }
                    onUpdateSettings(updated)
                    stack = listOf(Screen.Home)
                    dataMessage = null
                }
            )
        } else {
            when (val state = contentState) {
                ContentUiState.Loading -> ContentLoadingScreen()
                ContentUiState.Error -> ContentErrorScreen(onRetry = { contentAttempt++ })
                is ContentUiState.Ready -> {
                    val bundle = state.bundle
                    val searchIndex = remember(bundle) { lazy { ContentSearchIndex.from(bundle) } }
                    BackHandler(enabled = stack.size > 1) { pop() }

                    fun openSearchHit(hit: app.inkmaster.domain.search.SearchHit) {
                        when (hit.kind) {
                            SearchKind.CHARACTER -> {
                                val character = bundle.character(hit.id)
                                if (character == null) {
                                    pop()
                                    return
                                }
                                val queue = bundle.charactersFor(character.levelId).map { it.id }
                                val index = queue.indexOf(character.id).coerceAtLeast(0)
                                if (queue.isEmpty()) pop() else push(Screen.CharacterPractice(queue, index))
                            }
                            SearchKind.WORD -> {
                                val word = bundle.words.firstOrNull { it.id == hit.id }
                                if (word == null) {
                                    pop()
                                    return
                                }
                                val queue = word.characterIds.filter { bundle.character(it) != null }
                                if (queue.isEmpty()) pop() else push(Screen.CharacterPractice(queue, 0))
                            }
                            SearchKind.SENTENCE -> push(Screen.SentencePractice(hit.id))
                            SearchKind.STORY -> push(Screen.StoryReader(hit.id))
                        }
                    }

                    when (val screen = stack.last()) {
                        Screen.Home -> HomeScreen(
                            settings = settings,
                            bundle = bundle,
                            progress = progress,
                            progressById = progressById,
                            attempts = attempts,
                            nowMillis = nowMillis,
                            onLanguageChange = { language -> applySettings(settings.copy(language = language)) },
                            onOpenSearch = { push(Screen.Search) },
                            onOpenProgress = { push(Screen.Progress) },
                            onOpenSettings = { push(Screen.Settings) },
                            onOpenLevel = { level -> push(Screen.LevelDetail(level.id)) },
                            onStartCharacter = { _, queue, index ->
                                push(Screen.CharacterPractice(queue, index))
                            },
                            onStartListen = { queue, index ->
                                push(Screen.ListenPractice(queue, index))
                            }
                        )

                        is Screen.LevelDetail -> {
                            val level = bundle.levels.firstOrNull { it.id == screen.levelId }
                            if (level == null) {
                                MissingScreen(onBack = { pop() })
                            } else {
                                LevelScreen(
                                    level = level,
                                    bundle = bundle,
                                    settings = settings,
                                    progressById = progressById,
                                    speech = container.speech,
                                    onBack = { pop() },
                                    onOpenSearch = { push(Screen.Search) },
                                    onStartListen = { queue, index ->
                                        push(Screen.ListenPractice(queue, index))
                                    },
                                    onPracticeQueue = { queue, index ->
                                        push(Screen.CharacterPractice(queue, index))
                                    },
                                    onOpenSentence = { sentence -> push(Screen.SentencePractice(sentence.id)) },
                                    onOpenStoryReader = { story -> push(Screen.StoryReader(story.id)) },
                                    onOpenStoryWriter = { story -> push(Screen.StoryWriter(story.id)) }
                                )
                            }
                        }

                        is Screen.CharacterPractice -> CharacterPracticeScreen(
                            queue = screen.queue,
                            startIndex = screen.startIndex,
                            bundle = bundle,
                            settings = settings,
                            progressById = progressById,
                            speech = container.speech,
                            onRecord = { character, score, assisted -> record(character, score, assisted) },
                            onBack = { pop() },
                            onToggleGrid = { toggleGrid() }
                        )

                        is Screen.ListenPractice -> CharacterPracticeScreen(
                            queue = screen.queue,
                            startIndex = screen.startIndex,
                            bundle = bundle,
                            settings = settings,
                            progressById = progressById,
                            speech = container.speech,
                            onRecord = { character, score, assisted -> record(character, score, assisted) },
                            onBack = { pop() },
                            onToggleGrid = { toggleGrid() },
                            listenMode = true
                        )

                        is Screen.SentencePractice -> {
                            val sentence = bundle.sentences.firstOrNull { it.id == screen.sentenceId }
                            if (sentence == null) {
                                MissingScreen(onBack = { pop() })
                            } else {
                                SentencePracticeScreen(
                                    sentence = sentence,
                                    bundle = bundle,
                                    settings = settings,
                                    progressById = progressById,
                                    speech = container.speech,
                                    onRecord = { character, score, assisted -> record(character, score, assisted) },
                                    onBack = { pop() },
                                    onToggleGrid = { toggleGrid() }
                                )
                            }
                        }

                        is Screen.StoryReader -> {
                            val story = bundle.stories.firstOrNull { it.id == screen.storyId }
                            if (story == null) {
                                MissingScreen(onBack = { pop() })
                            } else {
                                StoryReaderScreen(
                                    story = story,
                                    bundle = bundle,
                                    settings = settings,
                                    speech = container.speech,
                                    onBack = { pop() },
                                    onOpenWriter = { push(Screen.StoryWriter(story.id)) }
                                )
                            }
                        }

                        is Screen.StoryWriter -> {
                            val story = bundle.stories.firstOrNull { it.id == screen.storyId }
                            if (story == null) {
                                MissingScreen(onBack = { pop() })
                            } else {
                                StoryWriterScreen(
                                    story = story,
                                    bundle = bundle,
                                    settings = settings,
                                    progressById = progressById,
                                    onRecord = { character, score, assisted -> record(character, score, assisted) },
                                    onBack = { pop() },
                                    onToggleGrid = { toggleGrid() }
                                )
                            }
                        }

                        Screen.Search -> SearchScreen(
                            bundle = bundle,
                            settings = settings,
                            speech = container.speech,
                            searchIndex = searchIndex,
                            onOpenHit = { hit -> openSearchHit(hit) },
                            onBack = { pop() }
                        )

                        Screen.Progress -> ProgressScreen(
                            settings = settings,
                            bundle = bundle,
                            progress = progress,
                            attempts = attempts,
                            nowMillis = nowMillis,
                            onBack = { pop() },
                            onLanguageChange = { language -> applySettings(settings.copy(language = language)) },
                            onOpenSettings = { push(Screen.Settings) },
                            onStartQueue = { queue, index -> push(Screen.CharacterPractice(queue, index)) },
                            onStartHome = { resetToHome() }
                        )

                        Screen.Settings -> SettingsScreen(
                            settings = settings,
                            dataMessage = dataMessage,
                            onSettingsChange = { updated -> applySettings(updated) },
                            onBack = { pop() },
                            onOpenAttribution = { push(Screen.Attribution) },
                            onOpenCalibration = { push(Screen.Calibration) },
                            onResetLanguage = { resetLanguageProgress() },
                            onExport = { uri -> exportTo(uri) },
                            onImport = { uri -> importFrom(uri) }
                        )

                        Screen.Attribution -> AttributionScreen(
                            loadAttribution = { container.content.attribution() },
                            onBack = { pop() }
                        )

                        Screen.Calibration -> {
                            val initial = Calibration(
                                offsetX = settings.calibrationOffsetX,
                                offsetY = settings.calibrationOffsetY,
                                scale = settings.calibrationScale
                            )
                            CalibrationScreen(
                                initial = initial,
                                onSave = { calibration ->
                                    applySettings(
                                        settings.copy(
                                            calibrationOffsetX = calibration.offsetX,
                                            calibrationOffsetY = calibration.offsetY,
                                            calibrationScale = calibration.scale
                                        )
                                    )
                                    pop()
                                },
                                onBack = { pop() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingScreen(onBack: () -> Unit) {
    LaunchedEffect(Unit) { onBack() }
}

@Composable
private fun rememberSystemAnimatorDisabled(context: Context): Boolean {
    var disabled by remember { mutableStateOf(readAnimatorDisabled(context)) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                disabled = readAnimatorDisabled(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }
    return disabled
}

private fun readAnimatorDisabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f
}.getOrDefault(false)
