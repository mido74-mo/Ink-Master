# Ink Master

**Learn to handwrite Mandarin, Japanese, and Korean — completely offline.**

Ink Master is a calm, offline Android app for practising handwritten Chinese characters, Japanese kana and kanji, and Korean Hangul and syllables. Trace each stroke on a guided canvas, get explainable per-stroke feedback on shape, direction, order, start, end, and position, and keep all of your progress on your own device. No accounts, no ads, no analytics, and no network permission.

**Developer:** Mohamed yahia

---

## Download

**Latest release: [v0.3.0 — `inkmaster-0.3.0.apk`](https://github.com/mido74-mo/Ink-Master/releases/download/v0.3.0/inkmaster-0.3.0.apk)** · 5.7 MB · signed release build

- **Landing page:** <https://mido74-mo.github.io/Ink-Master/> (mirror: <https://ink-master.netlify.app/>)
- Browse all releases: <https://github.com/mido74-mo/Ink-Master/releases>
- Package: `app.inkmaster`
- Requires: Android 8.0 (API 26) or newer
- Permissions requested: notifications (optional daily reminders) and boot-completed (restores your reminder after a restart). **No network permission of any kind.**

### Install on your phone

1. Download `inkmaster-0.3.0.apk` from the link above on your Android device (or transfer it to the device).
2. Open the file. If Android asks, allow your browser or file manager to **install unknown apps** for this one install.
3. Tap **Install**, then open **Ink Master**.

> The APK is signed with the release key (`C=US, O=Ink Master, CN=Ink Master`, SHA-256 `0e3d037842894e9560d8808827712e2e96aaa7ee181f78bd6e5a289b7a3a948a`). Because Android backup is disabled and progress is local, **export a backup before uninstalling or reinstalling** (Settings → Data → Export progress).

---

## How to use the app

### 1. First launch
- Choose your interface language and the language you want to study. Every language keeps its own progress, so you can switch freely later.
- Optional: complete the short touch calibration (Settings → Calibration → Touch calibration) by tracing a cross. It corrects small touch-offset and scale differences on your device.

### 2. Choose a level
Each language has a clear ladder from basics to advanced:

| Language | Levels |
|---|---|
| **Mandarin** | HSK 1–6 |
| **Japanese** | Kana, then JLPT N5–N1 |
| **Korean** | Hangul basics, then TOPIK 1–6 |

Open a level to browse its **characters, words, sentences, and stories**. Tap any item to listen to it (read-aloud), and tap a character to start practising it.

### 3. Practise characters
- Trace over the guided ghost character on the writing canvas.
- You can change the **ghost character** (Full / Faint / Hidden), **grid**, **stroke tolerance** (Forgiving / Normal / Strict), and **hint speed** in Settings.
- Ink Master scores every stroke for shape, direction, starting point, ending point, position, and turn. A wrong stroke order never advances the character.
- Every rejection comes with a reason; feedback is visual and tactile, never colour-only.
- **Show me** demonstrates the next stroke; **Hint** replays the stroke order.

### 4. Practise sentences and stories
- **Sentence practice** lets you write a full sentence character by character with the sentence shown for context and a reading aid when enabled.
- Advanced levels include **stories** (3 per advanced level). Each story has a **Reader** view (with paragraph translation reveal and read-aloud) and a **Writer** view where you trace every character and can reveal the story text. Stories carry an **Unreviewed** badge until a human teacher reviews them.

### 5. Listen & write
The **Listen & write** card on the Home screen plays a character's pronunciation and asks you to write it from sound alone. The target character, reading, and meaning stay hidden until you finish; the glyph is also omitted from the TalkBack canvas description.

### 6. Search everything offline
Tap the **search** icon on the Home or Level screen to search across characters, words, sentences, and stories (including readings and meanings) in the currently selected language. Results open directly into practice, the story reader, or the relevant level.

### 7. Track progress
The **Progress** screen shows your daily goal, streak, accuracy chart, practice heat-map, and weakest characters so you know what to review next. Anything that is due for review appears in **Continue practice** on the Home screen.

### 8. Review reminders (optional)
In **Settings → Reminders**, turn on the daily reminder and pick a time (8:00 AM, Noon, 7:00 PM, or 9:00 PM). Ink Master checks which characters are due and posts one quiet local notification per day. On Android 13+ you will be asked to allow notifications. Reminders are scheduled on-device only and may be delayed slightly by Android battery optimisation.

### 9. Settings you may want
- **Language:** switch between Mandarin, Japanese, and Korean; progress is kept separate per language.
- **Practice:** tolerance, hint speed, grid, ghost character.
- **Reading aids:** show or hide pinyin (Mandarin), kana (Japanese), or Romanisation (Korean).
- **Appearance:** Light / Dark / System theme and text size (including large sizes up to 200%).
- **Accessibility:** reduce motion, left-handed toolbar mirror, assist mode, haptic feedback.
- **Data:** export progress to a JSON file (SAF file picker), import a backup (newer records win; progress never rolls back), or reset progress for the current language only.

### 10. Read-aloud (text-to-speech)
Speaker buttons appear on practice screens, sentence practice, level detail, the story reader, and search results. Read-aloud uses your device's built-in text-to-speech engine and prefers installed **offline voices** for the language. Ink Master itself requests no network permission. If your device has no offline voice installed for that language, audio depends on the device's TTS engine and may be silent or unavailable.

---

## Features at a glance

- **Trilingual content built in:** Mandarin (HSK 1–6), Japanese (kana + JLPT N5–N1), Korean (Hangul + TOPIK 1–6).
- **Real handwriting practice:** guided canvas, per-stroke scoring with explanations, strict stroke-order enforcement, hint replay, and configurable ghost/grid/tolerance.
- **Listen & write mode:** dictation-style character practice that hides the answer until you finish.
- **Stories:** read-first and write-first story practice at advanced levels.
- **Offline search:** instant search across all shipped content and readings.
- **On-device read-aloud:** optional TTS with offline-voice preference and no network permission.
- **Local review reminders:** one quiet daily notification, scheduled entirely on-device.
- **Progress and review:** daily goal, streak, accuracy history, heat-map, weakest characters, due-review queue.
- **Accessibility:** 4.5:1 minimum text contrast in both themes, 48 dp touch targets, TalkBack labels, 200% text scale, reduced motion, left-handed layout, assist mode with an explicit Accept tool (assisted traces never count toward mastery).
- **Privacy by architecture:** no `INTERNET` permission, no analytics, no ads, no accounts, no cloud sync. Progress lives in a local SQLite database and SharedPreferences on your device.

---

## Content included (v0.3.0)

| Language | Levels | Characters | Words | Sentences | Stories |
|---|---:|---:|---:|---:|---:|
| Mandarin (zh) | 6 | 2,632 | 5,007 | 106 | 12 |
| Japanese (ja) | 6 | 2,775 | 8,336 | 9,604 | 9 |
| Korean (ko) | 4 | 1,127 | 5,699 | 5,784 | 6 |

- Every practice character appears in at least one word in all three languages (100% word coverage).
- Reading aids are present on 100% of sentences and stories: pinyin for Mandarin, kana for Japanese, and algorithmic Revised Romanisation for Korean.
- Stroke data is language-specific: Mandarin stroke medians, Japanese KanjiVG strokes, and authored Korean jamo/syllable strokes.
- Full counts and per-level breakdowns: [`docs/06-content-coverage.md`](docs/06-content-coverage.md).

---

## Offline and privacy promise

- The app declares **only** `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` (plus AndroidX's signature-level internal permission). It does **not** declare `INTERNET` or `ACCESS_NETWORK_STATE`.
- Automated guards (`ArchitectureTest`) enforce the permission allowlist and forbid networking APIs (OkHttp, Retrofit, `HttpURLConnection`, `java.net.*`, `WebView`) in app code.
- No accounts, advertising, analytics, telemetry, or crash upload.
- Export/import uses Android's Storage Access Framework; no storage permission is requested.
- Android cloud backup is disabled (`allowBackup=false`), so uninstalling clears local progress. Export a backup first.

---

## Build from source

### Requirements

- JDK 17+ (the project was built with JDK 21; `gradle.properties` points Gradle at the bundled portable JDK — adjust `org.gradle.java.home` to your own JDK if needed)
- Android SDK with platform 36 and build-tools 35.0.0
- Python 3 (only for regenerating content and running pipeline tests)

Create `local.properties` with your SDK location:

```properties
sdk.dir=/path/to/android-sdk
```

Then build and test from the repository root:

```bash
# Debug APK → app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleDebug

# Unit tests (domain + app JVM tests)
./gradlew :domain:test :app:testDebugUnitTest

# Content pipeline tests (64 tests) and golden-fixture freshness
python3 -m unittest discover -s tools/pipeline/tests
python3 tools/fixtures/generate_golden.py --check

# Unsigned release APK → app/build/outputs/apk/release/app-release-unsigned.apk
./gradlew :app:assembleRelease
```

### Signing a release build

Release signing secrets are never stored in the repository. Set all four values as environment variables or Gradle properties to produce a signed APK; omit all four for an unsigned build. Supplying only some of them fails the build.

```bash
export INKMASTER_RELEASE_STORE_FILE=/path/to/release.jks
export INKMASTER_RELEASE_STORE_PASSWORD='…'
export INKMASTER_RELEASE_KEY_ALIAS=inkmaster
export INKMASTER_RELEASE_KEY_PASSWORD='…'
./gradlew :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

Verify with Android build-tools:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
aapt dump badging app/build/outputs/apk/release/app-release.apk
```

> Use the same keystore for every future release. Losing it means you cannot update an installed copy in place.

---

## Project structure

```text
app/                    Android app module (Jetpack Compose UI, data, practice, speech, reminders)
  src/main/assets/      Shipped content bundles (zh, ja, ko) and attribution/licence texts
  src/main/kotlin/app/inkmaster/
    ui/                 Screens, components, theme, icons
    practice/           Canvas and practice UI logic
    data/               Content repository, settings, progress transfer
    speech/             On-device text-to-speech wrapper
    reminders/          Local reminder scheduling and receivers
  src/test/             JVM unit and architecture tests
domain/                 Pure Kotlin domain module (no Android imports)
  content, language, practice/scoring, progress, search
tools/
  pipeline/             Reproducible content build pipeline and tests
  fixtures/             Golden scoring fixtures (20 characters × 5 variants)
docs/                   Product, design, content coverage, quality gates, decisions
design/                 Static HTML/PNG mockups
```

---

## Documentation

| Document | Contents |
|---|---|
| [`Chinese Handwriting App - PRD.md`](Chinese%20Handwriting%20App%20-%20PRD.md) | Authoritative product requirements |
| [`docs/01-feature-spec.md`](docs/01-feature-spec.md) | Feature catalogue, priorities, and scope |
| [`docs/04-quality-gates.md`](docs/04-quality-gates.md) | Quality gates G0–G9, test strategy, current evidence |
| [`docs/05-design-system.md`](docs/05-design-system.md) | Colours, typography, motion, components, screen layouts |
| [`docs/06-content-coverage.md`](docs/06-content-coverage.md) | Auto-generated shipped content counts and coverage |
| [`docs/DECISIONS.md`](docs/DECISIONS.md) | Key product and technical decisions |
| [`HANDOFF.md`](HANDOFF.md) | Latest implementation and verification notes |
| [`PROJECT.md`](PROJECT.md) | Project package overview (background and planning history) |

---

## Credits and licences

Ink Master was created by **Mohamed yahia**. Content is built from open datasets, and every source, licence notice, and full licence text is available inside the app under **Settings → Attribution and licenses** and in [`app/src/main/assets/ATTRIBUTION.txt`](app/src/main/assets/ATTRIBUTION.txt). Key sources include:

- **Mandarin strokes:** hanzi-writer-data / Make Me a Hanzi (Arphic Public License).
- **Mandarin vocabulary and definitions:** `drkameleon/complete-hsk-vocabulary` (MIT; CC-CEDICT-derived glosses under CC BY-SA 4.0), and Unicode Unihan 16.0.0 (Unicode License v3).
- **Japanese kana, kanji, vocabulary, and sentences:** OpenJLPT (CC BY-SA 4.0, with Tatoeba examples under CC BY 2.0 FR) and KanjiVG (CC BY-SA 3.0).
- **Korean vocabulary and examples:** PZDA / NIKL (KOGL Type 1), with authored stroke data and algorithmic romanisation.
- **Sentences and stories** not drawn from the sources above were written for this project and remain flagged unreviewed until a human teacher signs off.

---

## Known limitations (v0.3.0)

Ink Master is an actively developed personal project. The following gaps are known and stated honestly:

- **Story review:** all 27 stories are flagged **Unreviewed** in the app; a human teacher has not yet signed them off.
- **Device testing:** on-device checks (real-device canvas latency, TalkBack, 200% text scale, notification and TTS runtime behaviour, airplane-mode flow, restart/upgrade rehearsals, signed-APK install) have not yet been recorded on physical hardware or an emulator.
- **Scoring validation:** the golden scoring corpus uses synthetic stroke variants simulated from stroke medians, not recorded human traces.
- **TTS dependency:** audio relies on the device's text-to-speech engine. Offline voices are preferred, but if none is installed the app may be silent or depend on the engine's own behaviour.
- **Korean romanisation:** algorithmic Revised Romanisation with pronunciation-change rules, not a hand-checked dictionary; tensification and lexical exceptions are not fully covered.
- **Korean levels:** TOPIK level placement is an estimate based on NIKL grades, not official TOPIK lists.
- **Fonts:** the app uses system Noto CJK fallback rather than bundled font subsets.
- **Everyday-text coverage:** no external everyday-text corpus report is bundled yet.

---

## Contributing and feedback

This is a personal learning project. Issues and suggestions are welcome via [GitHub Issues](https://github.com/mido74-mo/Ink-Master/issues). Because progress data is personal and local, please include steps to reproduce and app version (`Settings → About`) when reporting a problem.

© 2026 Mohamed yahia. Third-party content remains under its respective licences as listed in the app and `ATTRIBUTION.txt`.
