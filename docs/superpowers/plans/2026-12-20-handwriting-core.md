# Handwriting Core Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** build the verifiable core of the app — project skeleton, language seam, content schema, canvas coordinate system, ghost paths, scoring engine, and progress persistence — before any screen polish.

**Architecture:** single-activity Compose app, MVVM, `domain` is pure Kotlin, `data` owns Room/DataStore/files, `ui` owns Compose. Content is read-only and shipped prebuilt; progress is a separate writable database keyed by stable content IDs. Scoring is a pure function `(userStroke, expectedStroke, config) -> StrokeScore`.

**Tech Stack:** Kotlin 2.x, JDK 21 toolchain, Gradle Kotlin DSL, AGP 8.x, Compose BOM, Material 3, Navigation Compose, Hilt, Room, DataStore, kotlinx.serialization, JUnit 5 + AssertJ/Turbine, Robolectric where useful, Compose UI test, Python 3.11 for the content pipeline.

**Design source of truth:** `docs/05-design-system.md`
**Phase contract:** `docs/02-phase-plan.md`
**Scope of this plan:** P0–P7 plus the persistence seam from P8/P13. Later phases get their own plans after C3.

---

## File structure (locked before tasks)

```text
settings.gradle.kts
build.gradle.kts
gradle/libs.versions.toml
app/
  build.gradle.kts
  src/main/AndroidManifest.xml
  src/main/kotlin/app/inkmaster/
    InkApp.kt
    MainActivity.kt
    di/AppModule.kt
    ui/theme/{Color,Type,Dimens,Motion,Theme}.kt
    ui/components/{InkScaffold,LanguageChip,ProgressRing,ScoreSheet}.kt
    ui/home/HomeScreen.kt
    ui/practice/{PracticeScreen,PracticeViewModel,PracticeUiState}.kt
    ui/calibration/CalibrationScreen.kt
    domain/
      language/{LanguageId,LanguagePack,ReadingSystem,ScriptType}.kt
      stroke/{Point,Stroke,StrokePath,ExpectedStroke}.kt
      scoring/{ScoringConfig,StrokeScore,CharacterScore,StrokeClassifier,Resampler,Dtw}.kt
      model/{Character,Word,Sentence,Story,Level,Progress,Attempt}.kt
      progress/{MasteryPolicy,ReviewScheduler,ProgressRepository}.kt
      usecase/{ScoreStroke,StartSession,CompleteCharacter}.kt
    data/
      db/{AppDatabase,ContentDatabase,ProgressDatabase}.kt
      db/entity/*.kt
      db/dao/*.kt
      repo/{ContentRepository,ProgressRepositoryImpl,LanguageRepository}.kt
      settings/SettingsRepository.kt
    util/{Clock,IdGen}.kt
  src/test/kotlin/...        # pure JVM tests: scoring, mastery, scheduler, ids
  src/androidTest/kotlin/... # Room, manifest, Compose
  src/main/assets/fonts/{NotoSansSC-subset.otf,...}
  src/main/assets/db/{zh.db,...}   # generated, git-ignored
tools/pipeline/
  build_zh.py
  normalize.py
  coverage.py
  integrity.py
  requirements.txt
  tests/
docs/
  DECISIONS.md
  ATTRIBUTIONS.md
```

Rules:
- `domain` has zero `android.*`/`androidx.*` imports. Enforced by a test that scans class files or by a Gradle module boundary (preferred: separate `:domain` module).
- One file per public type in `domain/scoring`.
- No composable touches a DAO directly.

---

## Task 0: Environment and repository

**Files:** `.gitignore`, `local.properties` (ignored), `docs/DECISIONS.md`

- [ ] **Step 1:** Use the portable JDK 21 (`android-tools-portable/jdk-21.0.6+7`); set `org.gradle.java.home` in `gradle.properties` or `JAVA_HOME`.
- [ ] **Step 2:** Use the portable SDK (`android-tools-portable/android-sdk`, API 34 + build-tools 34.0.0); write `sdk.dir` into `local.properties`, or install platform 35 via the bundled `sdkmanager`. Accept licenses once.
- [ ] **Step 3:** `git init` in this folder (do not commit the skill checkouts or generated DBs).
- [ ] **Step 4:** Add `.gitignore`:

```gitignore
.gradle/
build/
local.properties
*.keystore
*.jks
app/src/main/assets/db/*.db
tools/pipeline/.venv/
tools/pipeline/data/raw/
.idea/
```

- [ ] **Step 5:** Write `docs/DECISIONS.md` with D1–D10 answers from `00-foundation-analysis.md`.
- [ ] **Step 6:** Commit: `chore: initialize handwriting app repository`

---

## Task 1: Gradle skeleton that refuses to leak Android into domain

**Files:** `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `domain/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`

- [ ] **Step 1:** Create a `:domain` pure-Kotlin JVM module and an `:app` Android module.
- [ ] **Step 2:** Write a failing test in `domain/src/test/kotlin/app/inkmaster/ArchitectureTest.kt`:

```kotlin
class ArchitectureTest {
    @Test fun `domain sources do not import android`() {
        val offenders = File("src/main/kotlin").walkTopDown()
            .filter { it.extension == "kt" }
            .filter { file -> file.readLines().any { it.trimStart().startsWith("import android") } }
            .toList()
        assertThat(offenders).isEmpty()
    }
}
```

- [ ] **Step 3:** Run `./gradlew :domain:test`; expect failure only if violations exist, otherwise pass with an empty domain.
- [ ] **Step 4:** Add a trivial `LanguageId` enum to give the test something to scan.
- [ ] **Step 5:** Run `./gradlew :domain:test :app:assembleDebug`; expect success.
- [ ] **Step 6:** Commit: `build: add domain and app modules`

---

## Task 2: Manifest promises no network

**Files:** `app/src/androidTest/kotlin/app/inkmaster/ManifestTest.kt`, `app/src/main/AndroidManifest.xml`

- [ ] **Step 1:** Write the failing instrumented test:

```kotlin
@RunWith(AndroidJUnit4::class)
class ManifestTest {
    @Test fun noInternetPermission() {
        val info = InstrumentationRegistry.getInstrumentation()
            .targetContext.packageManager
            .getPackageInfo(InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                PackageManager.GET_PERMISSIONS)
        assertThat(info.requestedPermissions ?: emptyArray()).doesNotContain(Manifest.permission.INTERNET)
    }
}
```

- [ ] **Step 2:** Run it; expect failure if any dependency merges `INTERNET` in.
- [ ] **Step 3:** Add `<uses-permission android:name="android.permission.INTERNET" tools:node="remove"/>` only if a library forces it; prefer removing the library.
- [ ] **Step 4:** Re-run; expect pass. Also run `./gradlew :app:processDebugMainManifest` and inspect the merged manifest.
- [ ] **Step 5:** Commit: `test: assert no network permission`

---

## Task 3: Design tokens with contrast proof

**Files:** `app/src/main/kotlin/app/inkmaster/ui/theme/{Color,Type,Dimens,Motion,Theme}.kt`, `app/src/test/kotlin/app/inkmaster/theme/ContrastTest.kt`

- [ ] **Step 1:** Copy tokens from `docs/05-design-system.md` into `Color.kt` (light + dark schemes).
- [ ] **Step 2:** Write `ContrastTest` computing WCAG ratio for every foreground/background pair used for text; fail if < 4.5.
- [ ] **Step 3:** Run `./gradlew :app:testDebugUnitTest --tests '*ContrastTest'`; expect failure for any placeholder color.
- [ ] **Step 4:** Fix colors until green.
- [ ] **Step 5:** Add `Type.kt` with the three CJK families loaded from assets; provide a `LocalAppFont` CompositionLocal set by the language pack.
- [ ] **Step 6:** Commit: `feat: add ink and paper design tokens`

---

## Task 4: LanguagePack seam with a fake language

**Files:** `domain/.../language/LanguagePack.kt`, `domain/.../model/Level.kt`, `app/.../data/language/FakeLanguagePack.kt`, test

Interface (lock this):

```kotlin
interface LanguagePack {
    val id: LanguageId
    val displayName: String
    val scriptType: ScriptType
    val readingSystem: ReadingSystem
    val accent: AccentToken
    fun levels(): List<Level>
    fun readingFor(text: String): Reading
    val defaultTolerance: Tolerance
}
```

- [ ] **Step 1:** Write a failing test that loads `FakeLanguagePack`, asserts 1 level, 3 characters, and that `readingFor("永")` returns non-empty.
- [ ] **Step 2:** Run; expect failure (unresolved).
- [ ] **Step 3:** Implement the interface + fake pack with 3 hard-coded characters and simple 4-point paths.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Add a test asserting `LanguagePack` implementations live only in `data` (scan imports).
- [ ] **Step 6:** Commit: `feat: add language pack seam`

---

## Task 5: Content schema and progress isolation

**Files:** `app/.../data/db/entity/*.kt`, `ContentDatabase.kt`, `ProgressDatabase.kt`, `app/src/androidTest/.../LanguageIsolationTest.kt`

- [ ] **Step 1:** Define entities exactly as PRD §13.5 with stable string IDs. Add `PracticeSession` and `StrokeResult` per R19.
- [ ] **Step 2:** Write the failing test: insert zh and ja characters with the same glyph, query through `ContentRepository.observeCharacters(LanguageId.ZH)`, assert only zh rows.
- [ ] **Step 3:** Run; expect failure (DAO missing or unfiltered).
- [ ] **Step 4:** Implement DAOs with `WHERE languageId = :languageId` on every content query; make the repository require a language argument.
- [ ] **Step 5:** Add a test that the Progress DB opens independently of the content DB and survives closing the content DB.
- [ ] **Step 6:** Run both; expect pass.
- [ ] **Step 7:** Commit: `feat: add language-scoped content and progress databases`

---

## Task 6: Stroke normalization contract

**Files:** `domain/.../stroke/Point.kt`, `StrokePath.kt`, test fixtures

- [ ] **Step 1:** Write tests: a path in a 1024 box maps to 0..1; a path in a 109 box maps to 0..1; out-of-range points are clamped and flagged.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement `StrokePath.normalized(sourceSize: Float)` and `ExpectedStroke`.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: normalize stroke paths to a unit box`

---

## Task 7: Resampler

**Files:** `domain/.../scoring/Resampler.kt`, test

- [ ] **Step 1:** Write failing tests: 2 points → 32 evenly spaced; duplicate points do not divide by zero; single point returns 32 copies of it; arc-length spacing is within 1e-3.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement cumulative arc-length resampling.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: add arc-length stroke resampler`

---

## Task 8: Distance and direction metrics

**Files:** `domain/.../scoring/Dtw.kt`, `Metrics.kt`, tests

- [ ] **Step 1:** Write failing tests: identical paths → 0; reversed path → high; parallel offset → proportional; NaN input → rejected.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement DTW with a Sakoe-Chiba band (window = 4) and normalized distance.
- [ ] **Step 4:** Implement endpoint error, mean position error, direction error (start→end angle), turn-angle profile difference.
- [ ] **Step 5:** Run; expect pass.
- [ ] **Step 6:** Commit: `feat: add DTW and stroke metrics`

---

## Task 9: Stroke score and classifier

**Files:** `domain/.../scoring/ScoringConfig.kt`, `StrokeClassifier.kt`, test

- [ ] **Step 1:** Write failing tests for the config:

```kotlin
val normal = ScoringConfig.normal() // weights sum to 1.0, thresholds in 0..1
```

and for classification: exact path → correct; reversed → wrong; shifted 15% → wrong; slightly wobbly → correct.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement weighted score:

```text
score = 0.30 * shape(DTW^-1)
      + 0.20 * direction
      + 0.15 * startPoint
      + 0.15 * endPoint
      + 0.10 * meanPosition
      + 0.10 * turnAngle
```

Clamp to 0..100; `correct` when score ≥ threshold (Normal 72).
- [ ] **Step 4:** Return a `StrokeScore` with all sub-scores and a `FailureReason` enum (`WRONG_START`, `WRONG_DIRECTION`, `WRONG_SHAPE`, `WRONG_POSITION`, `OUT_OF_ORDER`).
- [ ] **Step 5:** Run; expect pass.
- [ ] **Step 6:** Commit: `feat: add weighted stroke classifier`

---

## Task 10: Golden fixture corpus

**Files:** `tools/fixtures/characters/*.json`, `app/src/test/.../ScoringGoldenTest.kt`

- [ ] **Step 1:** Author fixtures for 20 characters × 5 variants (correct, reversed, offset, wrong-start, wrong-shape) using recorded or hand-drawn traces in the 1024 box.
- [ ] **Step 2:** Write the failing aggregate test: accuracy ≥ 95%, false-accept ≤ 5%, false-reject ≤ 10%.
- [ ] **Step 3:** Run; expect failure or low accuracy.
- [ ] **Step 4:** Tune only weights/thresholds in `ScoringConfig`, never the fixtures.
- [ ] **Step 5:** Run until green; print the confusion matrix.
- [ ] **Step 6:** Commit: `test: add scoring golden corpus and thresholds`

---

## Task 11: Order enforcement and recovery messages

**Files:** `domain/.../usecase/ScoreStroke.kt`, test

- [ ] **Step 1:** Write failing tests: stroke 2 drawn first → `OUT_OF_ORDER`, no progress; correct next stroke advances; wrong stroke does not advance.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement `ScoreStroke(expected: List<ExpectedStroke>, index: Int, user: Stroke)` returning `StrokeVerdict(score, nextIndex, reason, hint)`.
- [ ] **Step 4:** Assert every rejection carries a non-null `reason` and a short human string.
- [ ] **Step 5:** Commit: `feat: enforce stroke order with explainable verdicts`

---

## Task 12: Character score and mastery

**Files:** `domain/.../scoring/CharacterScore.kt`, `domain/.../progress/MasteryPolicy.kt`, test

- [ ] **Step 1:** Write failing tests: 3 strokes 100/80/60 → 80; mastery after 3 consecutive ≥ 85; a 70 resets the streak; mastery decays only via scheduler, not time alone.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement mean score (equal weights) and `MasteryPolicy`.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: add character scoring and mastery policy`

---

## Task 13: Canvas coordinate mapping

**Files:** `app/.../ui/practice/CanvasTransform.kt`, test

- [ ] **Step 1:** Write failing tests: square canvas centered; letterboxed canvas maps touches only inside the square; a 1024 point maps to the same relative position at 3 aspect ratios; calibration offset applies exactly once.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement `CanvasTransform(size, insets, calibration)` with `toUnit(offset)` and `toPx(point)`.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: map canvas touches into the unit box`

---

## Task 14: Ghost path rendering and hint

**Files:** `app/.../ui/practice/GhostLayer.kt`, `StrokeAnimator.kt`, Compose test

- [ ] **Step 1:** Write a failing Compose test: given 2 strokes, ghost renders 2 paths; hint animates only stroke 0; reduce-motion shows the stroke immediately.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement path building from `ExpectedStroke`, opacity per ghost stage, and `PathMeasure`-driven animation.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: render ghost strokes and hint animation`

---

## Task 15: Practice state machine

**Files:** `app/.../ui/practice/PracticeViewModel.kt`, `PracticeUiState.kt`, test

- [ ] **Step 1:** Write failing tests with a fake scorer: idle → drawing → verdict(correct) → next stroke; verdict(wrong) clears ink and keeps index; last stroke → completed with score; process-death restore returns to the same index.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement a sealed `PracticeEvent` + reducer; expose `StateFlow<PracticeUiState>`.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: add practice state machine`

---

## Task 16: Attempt persistence and export round-trip

**Files:** `app/.../data/repo/ProgressRepositoryImpl.kt`, `domain/.../progress/ProgressRepository.kt`, test

- [ ] **Step 1:** Write failing tests: save attempt updates best accuracy, attempts count, lastPracticed; export produces versioned JSON; import restores identical state; import rejects a bad schema version.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement transaction + `ProgressExportV1` serializer.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: persist attempts and export progress`

---

## Task 17: Pipeline normalization and integrity report

**Files:** `tools/pipeline/normalize.py`, `integrity.py`, `tests/test_normalize.py`

- [ ] **Step 1:** Write failing pytest: Make Me a Hanzi path in 1024 stays; KanjiVG 109 scales to 1024; malformed path raises with character id; duplicate ids fail; zero-stroke character fails.
- [ ] **Step 2:** Run `pytest`; expect failure.
- [ ] **Step 3:** Implement parsing, scaling, quantization, and a JSON integrity report.
- [ ] **Step 4:** Run; expect pass on fixtures.
- [ ] **Step 5:** Commit: `feat: add stroke normalization pipeline`

---

## Task 18: Mandarin DB build

**Files:** `tools/pipeline/build_zh.py`, `coverage.py`, `Makefile`

- [ ] **Step 1:** Write a failing integration test against a 20-character sample: expected tables, expected row counts, expected indices.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement ingest → SQLite with FTS or indexed columns for search.
- [ ] **Step 4:** Add coverage report (token/type) and fail under 80%.
- [ ] **Step 5:** Run on the full set; record counts, size, coverage in `tools/pipeline/report.md`.
- [ ] **Step 6:** Commit: `feat: build prebuilt Mandarin content database`

---

## Task 19: Calibration screen

**Files:** `app/.../ui/calibration/CalibrationScreen.kt`, ViewModel, test

- [ ] **Step 1:** Write a failing test: tapping the crosshair at 3 synthetic offsets produces the correct calibration; reset returns to identity.
- [ ] **Step 2:** Run; expect failure.
- [ ] **Step 3:** Implement 5-point calibration, persist via DataStore, expose `Flow<Calibration>`.
- [ ] **Step 4:** Run; expect pass.
- [ ] **Step 5:** Commit: `feat: add per-device canvas calibration`

---

## Verification gate for this plan

Run all of it before starting P8:

```bash
./gradlew :domain:test :app:testDebugUnitTest :app:connectedDebugAndroidTest
./gradlew :app:assembleDebug
python3 -m pytest tools/pipeline/tests -q
python3 tools/pipeline/integrity.py --db app/src/main/assets/db/zh.db
```

Expected: every suite green; scoring fixture report ≥ 95%; integrity report 0 errors; merged manifest has no internet permission; APK under the Phase 4 budget.

If any check fails, do not proceed to UI polish. Fix the core.
