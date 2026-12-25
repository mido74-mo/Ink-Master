# Handoff — Ink Master v0.3.0 work

Last updated: Phases 3–6 complete; v0.3.0 built and verified on the JVM (awaiting commit and on-device checks).

## Current state
- Base commit: `ec171a5` (Phases 1–2 committed: Korean strokes + Revised Romanization).
- Working tree has **uncommitted Phase 3 + Phase 4 + Phase 5 + Phase 6 changes** (do not commit until user asks):
  - Phase 3: `tools/pipeline/zh_sources.py`, `tools/pipeline/build_content.py`, `tools/pipeline/tests/test_pipeline.py`, `app/src/main/assets/content/zh.json`, `app/src/main/assets/ATTRIBUTION.txt`.
  - Phase 4: `app/src/main/kotlin/app/inkmaster/data/ContentRepository.kt`, `InkApp.kt`, `ContentStateScreens.kt`, `AttributionScreen.kt`, `SettingsScreen.kt`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `.gitignore`, `ContentRepositoryTest.kt`, `ArchitectureTest.kt`.
  - Phase 5: `tools/pipeline/authored_zh.py`, `authored_ja.py`, `authored_ko.py`, `ja_sources.py`, `ko_sources.py`, `build_content.py`, `coverage_report.py`, `tests/test_pipeline.py`, `domain/.../progress/ProgressCodecTest.kt`, regenerated `zh/ja/ko.json`, `ATTRIBUTION.txt`, `docs/06-content-coverage.md`, unreviewed story warnings/badges (`StoryScreens.kt`, `LevelScreen.kt`).
  - Phase 6: `domain/src/main/kotlin/app/inkmaster/domain/search/`, `app/src/main/kotlin/app/inkmaster/speech/`, `app/src/main/kotlin/app/inkmaster/reminders/`, `ui/components/SpeechButton.kt`, `ui/screens/SearchScreen.kt`, `ui/screens/SettingsScreen.kt`, `InkApp.kt`, `AndroidManifest.xml`, `res/drawable/ic_stat_ink.xml`, `app/build.gradle.kts` (v0.3.0), tests below.
- All 289k deleted lines reported earlier were from compacting `zh.json` formatting in v0.2.0; no code was lost.

## Done — Phase 1: Korean stroke data
Fixed in `manual_data.py` (source of truth) and regenerated all 1,127 Korean syllables:
- `ㄷ`: stroke 2 now down the LEFT side, then right along the bottom.
- `ㅌ`: explicit template — top horizontal, middle horizontal, down left + bottom right.
- `ㅂ`: left vertical, right vertical, middle horizontal, bottom horizontal; top OPEN.
- `ㅍ`: top, left, right, bottom (bottom no longer second).
- `ㄹ`: top+down-right, middle left-to-right, down-left+bottom-right.
- `ㅇ` circle direction corrected to counterclockwise from the top (standard stroke order).
- Derived letters use fixed bases automatically: `ㄸ`, `ㅃ`, `ㅄ`, `ㄼ`, `ㄾ`, `ㄿ`.
- Reviewed all other basic jamo and compound vowels against standard stroke order — unchanged.
- Visual renders: `python3 tools/pipeline/render_korean.py` writes PNGs and `viewer.html` to `/tmp/opencode/korean_render/` (다, 도, 바, 타, 파, 라 + basic jamo).
- Tests added: stroke counts, unit-box bounds, order/direction per basic jamo, derived jamo, circle direction.

## Verification (Phase 1)
- `python3 tools/pipeline/build_content.py --offline` — same counts/IDs, `ko.json` regenerated.
- `python3 -m unittest discover -s tools/pipeline/tests` — 47 tests OK.
- `python3 tools/fixtures/generate_golden.py --check` — 20 fixtures current.
- `./gradlew :app:testDebugUnitTest :domain:test --rerun-tasks` — BUILD SUCCESSFUL.

## Done — Phase 2: Korean Revised Romanization
Replaced letter-by-letter transcription in `manual_data.py` with a syllable-based
Revised Romanization engine (`romanize_hangul`) applying:
- liaison (including ㅆ before a vowel: 왔어요 -> wasseoyo, 있어요 -> isseoyo) and cluster splitting (앉아 anja, 읽어 ilgeo, 없어 eopseo, 물이 muri);
- final-consonant neutralisation (값 gap, 닭 dak, 꽃이 kkochi);
- nasalisation (습니다 seumnida, 한국말 hangungmal, 학년 hangnyeon, 국민 gungmin, 입니다 imnida);
- ㄹ assimilation (신라 silla, 칼날 kallal, 물리 mulli, 독립 dongnip, 협력 hyeomnyeok);
- palatalisation (같이 gachi, 굳이 guji, 해돋이 haedoji, 밭이 bachi, 굳히다 guchida, 앉히다 anchida);
- ㅎ changes: deletion/aspiration (좋아 joa, 좋다 jota, 놓고 noko, 놓지 nochi, 많다 manta, 많아 mana, 싫다 silta, 싫어 sireo, 축하 chuka, 전화 jeonhwa, 맏형 mateong, 못하다 motada);
- tensification is not written (official RR behaviour); 밟- special-cased (밟다 bapda, 밟아 balba).
Applied to all Korean words, sentences and stories (5,538 generated words, 5,778 generated sentences, 6 stories; curated readings kept and checked). Regenerated `ko.json` (IDs/counts unchanged; 750 word, 4,257 sentence and 21 story readings changed vs old letter transcription) and `ATTRIBUTION.txt`. Attribution/docs updated to describe the RR rules honestly (still not a hand-checked dictionary; ㄴ-insertion exceptions not covered). Tests added: 7 required examples + liaison, nasalisation, ㄹ, palatalisation, ㅎ, non-Hangul boundary cases (52 pipeline tests total).

## Verification (Phase 2)
- `python3 -m unittest discover -s tools/pipeline/tests` — 52 tests OK.
- `python3 tools/fixtures/generate_golden.py --check` — 20 fixtures current.
- `./gradlew :app:testDebugUnitTest :domain:test --rerun-tasks` — BUILD SUCCESSFUL.
- Characters 1,127 / words 5,544 / sentences 5,784 / stories 6 unchanged in `ko.json`.

## Done — Phase 3: Chinese readings and meanings
Implemented in `zh_sources.py` / `build_content.py` (never hand-edit JSON):
- HSK word selection skips surname/variant/abbr./used-in/archaic glosses, prefers lowercase clean-first forms, and for single characters prefers the form matching the first Unihan `kMandarin` reading.
- Curated `HSK_WORD_OVERRIDES` fixes the 8 required common characters and ambiguous multi-form words:
  - 还 hái "still; yet; also", 都 dōu "all; both; entirely", 长 cháng "long; length", 得 dé "to obtain; to get", 着 zhe "aspect particle…", 和 hé "and; together with", 要 yào "to want; to need; to ask for", 能 néng "can; to be able to".
  - Plus quality picks: 干 差 钟 咸 项 台 里 便 切 倒 教 喂 熨 嗯 岁 铺 露 底 丑 号 钱 张 节, and multi-char 东西 多少 大夫 地方 故事 便宜 告诉 家伙 老板 超市 亚洲 欧洲 高考 纪录 大厦 啰唆 贤惠.
- Curated `CHAR_READING_OVERRIDES`: 长 "cháng / zhǎng", 得 "dé / de / děi", 干 "gān / gàn".
- `clean_character_gloss` removes surname/Kangxi radical/lunar mansion/hexagram/used-in/abbr. noise segments; `CHAR_MEANING_OVERRIDES` fixes 着 干 丑 范 涂 里 where Unihan's first definition misses the everyday sense.
- Regenerated `zh.json`: IDs/order/counts unchanged (2,632 chars / 5,007 words / 56 sentences / 12 stories); 278 word and 144 character records changed; zero suspicious word glosses and zero character dictionary-noise segments remain.
- Attribution updated to describe the selection/cleanup/overrides honestly (source licences unchanged).

## Verification (Phase 3)
- `python3 tools/pipeline/build_content.py --offline` — counts/IDs unchanged, `zh.json` + `ATTRIBUTION.txt` regenerated.
- `python3 -m unittest discover -s tools/pipeline/tests` — 60 tests OK.
- `python3 tools/fixtures/generate_golden.py --check` — 20 fixtures current.
- `./gradlew :app:testDebugUnitTest :domain:test --rerun-tasks` — BUILD SUCCESSFUL.

## Done — Phase 4: async content loading + release build
- `ContentRepository.kt`:
  - `suspend fun bundle(language)` and `suspend fun attribution()` read and decode assets on `Dispatchers.IO` (injectable `ioDispatcher`), never on the main thread.
  - Injectable `AssetReader` for JVM tests; `ContentLoadException` wraps read/decode/validation failures (cancellation is rethrown).
  - Rejects content whose declared language differs from the requested one; caches successful bundles per language and attribution text; never caches failures, so retry can succeed.
- UI:
  - `InkApp.kt` loads the bundle after onboarding through `ContentUiState.Loading/Error/Ready`; language changes reload asynchronously; retry increments a counter.
  - New `ContentStateScreens.kt`: `ContentLoadingScreen` (polite live region) and `ContentErrorScreen` with "Try again"; saved progress is not touched on error.
  - `AttributionScreen.kt` loads attribution asynchronously with its own loading/error/retry states.
- Release build:
  - `app/build.gradle.kts` enables R8 (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) with `proguard-android-optimize.txt` + `app/proguard-rules.pro` (keeps `MainActivity`, source file/line attributes; no reflection-based models).
  - Signing secrets come only from Gradle properties or env vars: `INKMASTER_RELEASE_STORE_FILE`, `INKMASTER_RELEASE_STORE_PASSWORD`, `INKMASTER_RELEASE_KEY_ALIAS`, `INKMASTER_RELEASE_KEY_PASSWORD`. All four are required together or none; partial config or a missing keystore fails the build. None set = unsigned release APK.
  - `.gitignore` ignores `keystore.properties` in addition to `*.keystore` and `*.jks`. No keystore or password is committed.
  - `AndroidManifest.xml` keeps `android:allowBackup="false"`; Settings Data card now warns that uninstall/reinstall erases saved progress and to export a backup first.
- Tests:
  - New `ContentRepositoryTest.kt` (6 tests: off-thread load + cache, attribution cache, read failure + retry, malformed content not cached, wrong-language rejection, attribution failure + retry).
  - `ArchitectureTest.kt` checks allowBackup=false, R8/resource shrinking/proguard file, external signing config and no hardcoded passwords, `.gitignore` entries, and the Settings reinstall warning.

## Verification (Phase 4)
- `./gradlew :app:testDebugUnitTest :domain:test --rerun-tasks` — BUILD SUCCESSFUL.
- `./gradlew :app:assembleRelease --rerun-tasks` — BUILD SUCCESSFUL; unsigned APK 5.77 MB (debug 18.6 MB), R8 emitted only non-fatal Kotlin-metadata version warnings.
- Release APK inspected with `aapt`/`apksigner` (build-tools 35.0.0): versionCode 2 / versionName 0.2.0, minSdk 26 / targetSdk 36, `allowBackup=false`, no INTERNET or network permission (only AndroidX's signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`), all content/attribution assets bundled, unsigned APK fails signature verification as expected.
- Signed release flow tested with a temporary keystore under `/tmp/opencode`: `./gradlew :app:assembleRelease` produced `app-release.apk`, `apksigner verify --print-certs` verified (APK Signature Scheme v2); partial signing config (only store file) failed the build with the expected missing-keys message. Temporary keystore and test-signed APK removed afterward; unsigned release rebuilt.
- `python3 -m unittest discover -s tools/pipeline/tests` — 60 tests OK (unchanged from Phase 3).
- `python3 tools/fixtures/generate_golden.py --check` — 20 fixtures current (unchanged from Phase 3).

## Done — Phase 5: content gaps
Implemented in the pipeline (never hand-edited JSON) and regenerated all three bundles with IDs/order preserved:
- **Mandarin:** authored 50 more sentences (HSK 1–6 totals now 18/18/19/19/17/15 = 106); content counts unchanged otherwise (2,632 characters / 5,007 words / 12 stories).
- **Japanese:** every character reading is kana (no romaji remains): kanji readings converted from Unihan Hepburn romaji to kana at build time (`JA_KANA` / `romaji_to_kana`), labels kept (`on:`/`kun:`); kana metadata added for all 185 KanjiVG kana; 632 fallback words `ja-w-c-u<hex>` so every packaged character is covered by a word. Totals: 2,775 characters / 8,336 words / 9,604 sentences / 9 stories.
- **Korean:** contextual meanings replace all 1,087 “X syllable” placeholders (lowest-level PZDA word/example gloss containing the syllable, else jamo-decomposition gloss); the 40 jamo keep their names. 155 fallback words `ko-w-c-u<hex>`. Totals: 1,127 characters / 5,699 words / 5,784 sentences / 6 stories.
- **Unreviewed story honesty:** Story reader shows “This story has not been reviewed by a teacher yet.” and Level story cards + StoryReader header show an “Unreviewed” badge; all 27 stories still have `reviewedBy`/`reviewedOn` null.
- Attribution/template updated to describe kana conversion, Korean syllable meanings, and the romanisation rules honestly; `docs/06-content-coverage.md` regenerated by `coverage_report.py` (now includes word coverage + reading-aid checks and full attribution sections).

## Verification (Phase 5)
- `python3 -m unittest discover -s tools/pipeline/tests` — 64 tests OK; `python3 tools/fixtures/generate_golden.py --check` — 20 fixtures current.
- `./gradlew :domain:test :app:testDebugUnitTest --rerun-tasks` — BUILD SUCCESSFUL (85 domain + 99 app tests).

## Done — Phase 6: v0.3.0 features
- **Offline search (F-23):** pure `ContentSearchIndex` in `:domain` (characters, words, sentences, stories including title/body/meaning/translation; folds diacritics, case and spaces for readings; ranked exact → prefix → contains; deterministic tie-breaks; `DEFAULT_LIMIT = 60`). `SearchScreen` with query field, empty/hint states, result kind badge, unreviewed badge for stories; lifts `ContentSearchIndex` lazily per bundle in `InkApp.kt`; tapping results navigates to character level queue/word queue/sentence/story. Search entry on Home.
- **On-device read-aloud (TTS):** `SpeechReader` wraps platform `TextToSpeech`, prefers installed offline voices (`!Voice.isNetworkConnectionRequired`) then falls back to `setLanguage`; `SpeechContent` pure text mapping (characters, words, sentences, story title + paragraphs). Speaker buttons on character/sentence practice, level detail (characters, words, stories), sentence practice, story reader, and search results; no network permission in the app. Settings explains offline voice preference honestly (audio depends on device TTS if no offline voice is installed).
- **Local review reminders:** `SettingsStore` defaults `remindersEnabled=false`, `reminderHour=19`, `reminderMinute=0`; pure `ReminderTime.nextTriggerMillis` (strictly next local occurrence, handles rollover/DST); `ReminderScheduler` schedules inexact one-shot `setAndAllowWhileIdle` alarm (request 4101, action `app.inkmaster.action.REMINDER`) and cancels with `FLAG_NO_CREATE`; `ReminderReceiver` posts channel `ink_reminders` notification id 1001 (checks `POST_NOTIFICATIONS` on API 33+) and reschedules from `now + 60_000L`; `BootReceiver` restores after `BOOT_COMPLETED`/`MY_PACKAGE_REPLACED`. Settings has a Reminders switch, four presets (8:00 AM, Noon, 7:00 PM, 9:00 PM), API 33+ permission launcher and denied/blocked notice. Only new permissions: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`.
- **Listen-and-write practice:** `Screen.ListenPractice(queue, startIndex)` reuses `CharacterPracticeScreen(listenMode = true)`; preview glyph/reading/meaning hidden until completion, ghost/start-dot/Hint tool hidden, Show me only on neutral state; auto-plays each character and retries; top-bar replay; TalkBack description omits the glyph; ScoreSheet reveals the glyph after completion. Reachable from Home/course surfaces.
- **Settings v0.3.0:** “Version 0.3.0”, TTS note (text-to-speech, offline/no-network), centered bottom “Developed by Mohamed yahia”.
- **Version:** `versionCode = 3`, `versionName = "0.3.0"`, export `appVersion = "0.3.0"`.

## Verification (Phase 6)
- Tests added/updated: `ContentSearchTest` (7), `SpeechContentTest` (5), `ReminderTimeTest` (6), `ContentSearchLatencyTest` (1; shipped ja bundle 20,724 rows, warm queries 3–4 ms worst < 100 ms), `ArchitectureTest` (10; exact permission allowlist, receiver declarations, no network/analytics, version 0.3.0/export/credit/TTS note, pure-file guards), `ProgressTransferTest`/`ProgressCodecTest` bumped to `"0.3.0"`.
- `./gradlew :domain:test :app:testDebugUnitTest --rerun-tasks` — BUILD SUCCESSFUL: **85 domain + 99 app = 184 JVM tests, 0 failures**.
- `python3 -m unittest discover -s tools/pipeline/tests` — 64 tests OK; 20 golden fixtures current.
- `./gradlew :app:assembleDebug :app:assembleRelease` — BUILD SUCCESSFUL; `app-debug.apk` 17 MB, `app-release-unsigned.apk` 5.7 MB (R8/resource shrinking; only non-fatal Kotlin-metadata warnings).
- APK inspected with build-tools 35.0.0 `aapt`: both APKs `versionCode=3`, `versionName=0.3.0`, minSdk 26, targetSdk 36, `allowBackup=false`; permissions `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` (+ AndroidX signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`); `ReminderReceiver` exported=false, `BootReceiver` exported=true with `BOOT_COMPLETED`/`MY_PACKAGE_REPLACED`; no `INTERNET`/`ACCESS_NETWORK_STATE`.

## Failed / known gaps
- No device/emulator: on-device checks remain unmeasured — G4/G5/G7/G9 (canvas/scoring frame timing, TalkBack, 200% text scale, signed APK install, notification/TTS runtime behavior, airplane-mode flow, restart/upgrade rehearsals).
- Story human review still outstanding (all 27 stories unreviewed; do not self-mark reviewed).
- Font subsets deferred; no pinned everyday-text corpus for ~80% everyday-text coverage; recorded human traces absent (synthetic golden corpus only).
- System TTS engine behavior is outside the app's permissions; app prefers offline voices when available and requests no network permission.
