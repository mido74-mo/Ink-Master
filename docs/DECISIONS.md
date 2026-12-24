# Decisions Log

**Status:** accepted — the user approved the plan and instructed implementation to start ("start building", 2026-12-21). Deviations adopted during the build are recorded in the last column.

**Date:** accepted 2026-12-21 (proposed 2026-12-20)
**Source:** `docs/00-foundation-analysis.md` §5

| ID | Decision | Recommended answer | Status | As built |
|---|---|---|---|---|
| D1 | Scoring algorithm | 32-point arc-length resample + DTW (Sakoe–Chiba window 4) + direction / turn-angle / start / end / mean-position sub-scores, weighted mean; Normal threshold 72. | Accepted | As recommended (`domain/scoring/`, weights in `ScoringConfig`); verified by `StrokeClassifierTest`, `DtwTest`, `CharacterScorerTest`, `ScoreStrokeTest`. Task 10 tuning against the synthetic golden corpus (`tools/fixtures/characters/`, 20×5 variants): NORMAL `shapeSigma` 0.10 → 0.05, `endpointSigma`/`positionSigma` 0.12 → 0.07, `turnSigma` 0.6 → 0.45, weights and `passThreshold` 72 unchanged; FORGIVING/STRICT remain looser/tighter than NORMAL. Fixtures were never edited to pass the test. |
| D2 | Content DB split | One read-only prebuilt DB per language from day one (`zh.db`, `ja.db`, `ko.db`). | Accepted with change | Content ships as **JSON assets** (`app/src/main/assets/content/{zh,ja,ko}.json`) parsed by the pure `ContentJson` codec, not prebuilt SQLite DBs. The pipeline (`tools/pipeline/build_content.py`) still produces one artifact per language, so a DB swap later keeps the same seam. |
| D3 | Progress storage | Separate writable `progress.db` keyed by stable deterministic content IDs; never joined by rowid. | Accepted with change | Single writable SQLite DB via hand-rolled `SQLiteOpenHelper` (no Room), keyed by stable content IDs (`zh-c-yong` style). Same isolation guarantee, no ORM dependency. |
| D4 | Hangul source | Manually author 40 jamo stroke paths + composition rules; do not depend on a nonexistent public dataset. | Accepted | As recommended; hand-authored paths, attribution states they are simplified practice approximations. |
| D5 | Story pipeline | Human-reviewed batch; automated cumulative-vocabulary check; store reviewer initials + date per story. | Accepted | Schema stores `reviewedBy`/`reviewedOn`; shipped stories have **null** reviewer and the app shows a pending-review note. Human review is still outstanding. |
| D6 | Font strategy | One bundled Noto Sans per language (SC/JP/KR), subset to used codepoints at build time. | Accepted with change | **No fonts bundled in v0.1.0.** The theme uses the platform sans-serif family, which resolves to Noto CJK on device. Subsetting/bundling is deferred until content grows. |
| D7 | Recall mode in v1 | Yes — three-stage ghost (full / faint / hidden) is core. | Accepted | As recommended; `GhostStage` setting drives the canvas ghost. |
| D8 | Backup in v1 | Yes — versioned JSON export/import (SAF) before any real use. | Accepted | `ProgressTransfer` + `ProgressCodec` (`app.inkmaster.domain.json`); merge never rolls progress back; round-trip tested. SAF launchers in Settings. |
| D9 | Android baseline | minSdk 26, target/compile 34 (installed SDK) or 35 if installed, JDK 21 toolchain, AGP 8.x, Kotlin 2.x, current stable Compose BOM. | Accepted with change | minSdk 26, compile/target **36** (platform 36 installed), build-tools 35.0.0, JDK 21, AGP 8.13.0, Kotlin 2.3.21, Compose BOM 2025.09.01. |
| D10 | Project repo | Make this folder its own git repository before Phase 1; ignore skill checkouts, toolchain folders, generated DBs, keys. | Accepted | Own repo initialized; toolchain folders untracked. Commits: `959c52f` (plan + domain), `3b19a0f` (pipeline + assets), plus the app milestone. |

## Additional stack decisions taken during the build

These were not in D1–D10 but were chosen to honor the "no unnecessary dependencies" brief:

| Choice | Reason |
|---|---|
| No Hilt / Room / DataStore / Navigation-Compose | Manual DI (`AppContainer`), `SQLiteOpenHelper`, `SharedPreferences`, and a state-based screen stack keep the offline app auditable and small. `ArchitectureTest` guards the layering. |
| Handwritten JSON codec in `:domain` | Keeps `:domain` pure Kotlin (no kotlinx-serialization, no Android), enforced by `ArchitectureTest`. |
| Pinned dependency catalog | `gradle/libs.versions.toml` pins every version; no dependency is bumped without an AGP/compileSdk decision. |
| Zh stroke data from `hanzi-writer-data@2.0.1` | Make Me a Hanzi / Arphic Public License; medians normalized (y-flip, clamp to 0..1) by the stdlib-only pipeline. |
| Mandarin content expansion to old HSK 1–4 | Scope chosen on 2026-12-22: ship the full old HSK 2.0 levels 1–4 word lists (1,193 words / 1,071 unique Hanzi, meeting the PRD ≥1,000-character target) rather than stopping at the 37-character starter or jumping to all of HSK 1–6. Sources: `drkameleon/complete-hsk-vocabulary` pinned at `7ac65bf1a6387d35f1ade478906172a19311c7f9` (MIT; definitions derived from CC-CEDICT, CC BY-SA 4.0) for words and Unihan 16.0.0 (Unicode License v3) for single-character readings/glosses where no curated entry exists. Word glosses longer than 120 characters are truncated at a word boundary with `…`. |
| Stable content IDs across the expansion | Existing 37 curated character IDs (e.g. `zh-hsk1-yi`, `zh-hsk2-huo`) and curated word/sentence/story IDs are preserved. New characters use `zh-hsk{level}-u{codepoint}` at the lowest HSK level whose word list uses them; new words use `zh-w-` plus hyphen-joined 4-digit hex codepoints (e.g. `zh-w-660e-767d`). Curated words that also appear in an HSK list resolve to that HSK level while keeping their ID/text (今天, 中国, 明天 → `zh-hsk1`); other curated words keep their original levels. `木` is curated but outside HSK 1–4, so it remains. Golden fixtures and existing saved progress therefore stay valid. |
| Level naming and stories | Levels are renamed `HSK 1`–`HSK 4`; `zh-hsk3` and `zh-hsk4` are advanced and each carries one curated story (`小明上山`, `周末去公园`), both with null reviewer/date pending human review. Sentences and stories are curated samples, not a complete curriculum. HSK 5–6 and ja/ko expansion remain documented gaps. |

## v0.2.0 trilingual expansion (added 2026-12-23)

| Decision | What was decided | Status | As built |
|---|---|---|---|
| Japanese pack | Full JLPT N5–N1 content from pinned OpenJLPT (`0d1d3410bec90bd4098a7c72de820543cb4f707c`, CC BY-SA 4.0, with EDRDG/Tatoeba notices); strokes from pinned KanjiVG `r20260714` (CC BY-SA 3.0); kana Level 0 ships all 185 KanjiVG kana; furigana converted offline at build time; 9 stories at N3/N2/N1, all unreviewed. | Accepted | 6 levels, 2,775 characters (185 kana + 2,590 kanji), 7,704 words, 9,604 sentences (9,000+ Tatoeba examples), 9 stories; OpenJLPT NOTICE and KanjiVG COPYING ship as app assets. |
| Korean pack | Hangul basics + TOPIK 1–6 from pinned PZDA (`261e8ae808b743c64a29f43ec91d586ea655a4c6`, MIT/NIKL-KOGL Type 1); PZDA course labels 12/34/56 mapped to ko-topik12/ko-topik34/ko-topik56; TOPIK 1–2/3–4/5–6 names are **estimates** based on NIKL grade bands, documented honestly; 40 hand-authored modern jamo + syllable composer for all 11,172 modern syllables; algorithmic Revised Romanization applying liaison, final neutralisation, nasalisation, ㄹ assimilation, palatalisation and ㅎ changes (tensification not written), labelled as romanisation; 6 stories at TOPIK 3–4/5–6, all unreviewed. | Accepted | 4 levels, 1,127 characters (40 jamo + 1,087 syllables), 5,544 words, 5,784 sentences, 6 stories; PZDA LICENSE and CREDITS.md ship as app assets. |
| Attribution URL fix | The ATTRIBUTION.txt Mandarin section originally cited `evanclan/OpenJLPT` instead of `drkameleon/complete-hsk-vocabulary`. | Fixed | `build_content.py` corrected; `docs/06-content-coverage.md` and `ContentAssetsTest.kt` assert the Mandarin section points at `complete-hsk-vocabulary` and does not mention OpenJLPT. |
| Content JSON format | Compact JSON (`separators=(",", ":")`) with trailing newline; schemaVersion 1. | Accepted | `build_content.py` writes compact JSON; `validate_bundle` enforces schema. |
| v0.2.0 version bump | `versionCode 2`, `versionName "0.2.0"` across `app/build.gradle.kts`, `SettingsScreen.kt`, `InkApp.kt`, `ProgressTransferTest.kt`, `ProgressCodecTest.kt`. | Accepted | All version strings updated; grep confirms no remaining `0.1.0`. |

## Additional stack decisions taken during the build

These were not in D1–D10 but were chosen to honor the "no unnecessary dependencies" brief:

| Choice | Reason |
|---|---|
| No Hilt / Room / DataStore / Navigation-Compose | Manual DI (`AppContainer`), `SQLiteOpenHelper`, `SharedPreferences`, and a state-based screen stack keep the offline app auditable and small. `ArchitectureTest` guards the layering. |
| Handwritten JSON codec in `:domain` | Keeps `:domain` pure Kotlin (no kotlinx-serialization, no Android), enforced by `ArchitectureTest`. |
| Pinned dependency catalog | `gradle/libs.versions.toml` pins every version; no dependency is bumped without an AGP/compileSdk decision. |
| Zh stroke data from `hanzi-writer-data@2.0.1` | Make Me a Hanzi / Arphic Public License; medians normalized (y-flip, clamp to 0..1) by the stdlib-only pipeline. |

## Open items that are not decisions

| Item | Blocks | State |
|---|---|---|
| Story human spot-check | Release | **Outstanding** — all 27 stories (12 zh / 9 ja / 6 ko) keep `reviewedBy`/`reviewedOn` null; the app shows a pending-review note. A human teacher must sign off per level before release. |
| Pinned everyday-text corpus | G2 ~80% coverage target | Not bundled; reported honestly in `docs/06-content-coverage.md`. |
| Recorded human traces | G3 scoring baseline | Golden corpus is synthetic (20 zh × 5 variants from medians); real traces should be added as extra variants when a device is available. |
| Bundled font subsets | D6 font strategy | Deferred — system Noto CJK fallback used; `fontTools` not installed to subset. |
| Device / emulator | G4/G5/G7 on-device evidence | None — SDK platforms 34/36 only, no AVD, no physical device. |
| Korean TOPIK level honesty | G8 trilingual parity | Documented as NIKL-grade estimates, not official TOPIK. |
| Korean romanisation honesty | G8 reading aids | Documented as algorithmic Revised Romanization with standard pronunciation-change rules; tensification not written; not a hand-checked dictionary. |
