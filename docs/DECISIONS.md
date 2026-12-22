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

## Open items that are not decisions

| Item | Blocks | State |
|---|---|---|
| Content licenses (Make Me a Hanzi, KanjiVG, HSK/JLPT/TOPIK lists, Tatoeba) | Full-scale content | Partially resolved: Make Me a Hanzi (Arphic) verified and attributed in `app/src/main/assets/ATTRIBUTION.txt`. Others not used yet. |
| Story authorship per level | ja/ko stories, zh story review | Stories exist only as a zh preview with a pending-review note; ja/ko have none. |
| Furigana / ruby data format | P11 polish | Readings stored as plain strings in the schema; ruby-style tokens deferred. |
| Device/emulator for instrumented tests | G5, on-device evidence | Still none — only API 34/36 platforms installed, no AVD; no physical device. |
