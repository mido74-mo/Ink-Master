# Foundation Analysis — Multi-Language Handwriting App

**Date:** 2026-12-20
**Input:** [`Chinese Handwriting App - PRD.md`](../Chinese%20Handwriting%20App%20-%20PRD.md) (201 lines)
**Method:** read the full PRD, inspected the workspace and toolchain, compared the PRD against four competitor categories (Chinese, Japanese, Korean, general SRS), and reviewed data-source licenses.

---

## 1. What exists today

| Item | State |
|---|---|
| PRD | Complete, detailed, internally consistent, 13 sections |
| Source code | **None** — no Gradle project, no Kotlin files, no resources |
| Android toolchain | **Portable SDK present** at `android-tools-portable/android-sdk` (platform 34, build-tools 34.0.0, platform-tools, cmdline-tools); no `gradle` on PATH, but Gradle 8.13 + AGP 8.13.0 are in `~/.gradle` caches and the network is reachable |
| JDK | System OpenJDK 25.0.5 is too new for AGP 8.x; portable **Temurin JDK 21.0.6** is present at `android-tools-portable/jdk-21.0.6+7` |
| Design assets | None |
| Tests / CI | None |
| Git | Folder sits inside the home-directory git repo; the app is not its own repo |
| Reference skills | Agent-Reach, Superpowers, Plannotator, UI UX Pro Max (all local checkouts) |

**Conclusion:** this is a greenfield project with an unusually good specification. Nothing is at risk of being overwritten. The work is sequencing and decision-making, not archaeology.

### Toolchain gaps that must close before Phase 1

> Verified 2026-12-20: the workspace already contains a portable SDK (`android-tools-portable/android-sdk`, API 34 + build-tools 34.0.0) and a portable JDK 21 (`android-tools-portable/jdk-21.0.6+7`). `~/.gradle` holds Gradle 8.13 and AGP 8.13.0, and `dl.google.com` is reachable. The build is therefore not blocked on downloads; the remaining gaps are configuration and device access.

1. **JDK 25 is ahead of the Android Gradle Plugin.** Point `org.gradle.java.home` (or `JAVA_HOME`) at the portable JDK 21 and set `jvmToolchain(21)`. Using the system JDK 25 will produce obscure AGP/Kotlin failures.
2. **SDK is API 34, not 35/36.** Either target/compile against 34 (consistent with the installed platform and build-tools 34.0.0) or install platform 35 + build-tools 35 through the bundled `sdkmanager`. Accept licenses once via `android-tools-portable/android-sdk/cmdline-tools/latest/bin/sdkmanager --licenses`.
3. **No emulator/device.** Phase 1 needs at least one API 26 emulator and one API 34+ emulator; canvas and scoring need a real device eventually (finger latency and touch sampling cannot be judged in an emulator). Instrumented tests (`connectedDebugAndroidTest`) stay red until then.
4. **Nested git.** Either make this folder its own repository or accept the home-repo history. Recommendation: own repo, because the data pipeline, generated DB, and fonts need `.gitignore`/LFS rules that should not leak into the home repo. Also exclude `android-tools-portable/`, `android-tools/`, and the skill checkouts.

---

## 2. What the PRD gets right

- **Sharp scope.** Personal, offline, Android-only, no accounts, no monetization. This removes 60% of typical app complexity.
- **Correct core loop.** Ghost outline → finger stroke → per-stroke verdict → accuracy → spaced review. This is the loop every serious competitor uses (Skritter, Ringotan, Kanji Study, Write It! Korean).
- **Language-pack abstraction called out early** (Section 13.4), which prevents hard-coding Mandarin.
- **Scoring as pure Kotlin in the domain layer**, unit-testable without Android. This is the single most important architectural decision in the document.
- **Prebuilt Room DB** instead of runtime ingestion. Correct for offline determinism and cold start.
- **Stroke order and direction are graded, not just final shape.** This is the actual differentiator between a tracing toy and a learning tool.

---

## 3. Gaps, ambiguities, and risks

Severity: **C**ritical (blocks a phase), **H**igh (likely rework), **M**edium (quality), **L**ow (polish).

### 3.1 Data and licensing

| # | Issue | Severity | Why it matters | Recommendation |
|---|---|---|---|---|
| R1 | **KanjiVG is CC BY-SA 3.0.** The PRD only mentions a credit line. ShareAlike can be read as reaching derivative stroke data shipped in the APK. | H | Legal ambiguity in a personal app is survivable, but distribution of derived data still carries terms. | Keep KanjiVG data in a separate, clearly attributed asset; ship the attribution screen; do not claim ownership; keep the conversion script and its output separable. Get a human read before any public release. |
| R2 | **Make Me a Hanzi license is not stated** in the PRD. It is derived from Arphic fonts and has its own terms. | H | Same as above, plus font-derived outlines. | Verify the actual license and attribution text in Phase 4; record it in `ATTRIBUTIONS.md`. |
| R3 | **HSK / JLPT / TOPIK word-list licenses are unverified.** "Official list" does not mean freely redistributable. | H | A bundled commercial list is the most common legal mistake in language apps. | Audit each list before ingestion. Prefer official syllabus PDFs (facts, not creative works) and open lists with explicit licenses. Record source URL, date, license, and transformation. |
| R4 | **Tatoeba is CC BY 2.0** and sentences have individual attributions. | M | Attribution per sentence is impractical; a blanket credit may not satisfy the license. | Use only CC BY sentences, store `sentenceId` + author, and show a data-source screen. Consider generating sentences instead if attribution becomes heavy. |
| R5 | **Furigana generation** with MeCab/Kuromoji is named but not specified. A single reading string cannot represent ruby spans, okurigana boundaries, or multiple readings. | H | Reader UI will be wrong or impossible to build. | Store furigana as token spans `[{base, ruby, start, end}]` JSON, generated at build time with a pinned dictionary version. Never generate at runtime. |
| R6 | **Hangul stroke data does not exist as a dataset.** The PRD says "author or extract from a font" but a font gives outlines, not stroke order or stroke segmentation. | C | Korean is the riskiest language; the plan must not pretend this is a download. | Treat Hangul as a **content-authoring sub-project**: define 40 jamo paths by hand (or semi-automated extraction + manual segmentation), review each, then compose syllables from standard layouts. Budget real time. |
| R7 | **80% coverage target is unmeasured.** "Everyday text" has no corpus, and coverage differs by token vs type. | M | The DoD cannot be verified as written. | Define: ≥ 80% **token** coverage on a pinned frequency corpus (e.g., SUBTLEX-CH / BCC / Wikipedia dump), report both token and type coverage per level. Print in the pipeline. |
| R8 | **Database size.** 9,000 characters × stroke JSON + 3 languages + 3 fonts can exceed 200 MB. | H | APK size and first-run copy time become UX problems. | Quantize coordinates to 2 bytes, delta-encode, gzip per character, store only the target set (not all 9,000), subset fonts to used codepoints, and split the DB per language if needed. Set an explicit budget (see §6). |

### 3.2 Scoring engine

| # | Issue | Severity | Why it matters | Recommendation |
|---|---|---|---|---|
| R9 | **The algorithm under-specifies shape.** Start, end, direction, average distance can all pass while a stroke takes the wrong path (e.g., a curve drawn as a sharp V). | C | This is the product. A scorer that accepts bad strokes destroys trust. | Add **DTW or Fréchet distance** on the resampled path plus a turning-angle profile. Keep the PRD's four checks as sub-scores and combine with weights. |
| R10 | **"Wrong order counts wrong" with no recovery UX.** If the user draws stroke 5 first, what happens to strokes 1–4? | H | Confusing retries are the top complaint in competitor reviews. | Define: wrong stroke flashes red, clears, and shows a one-line reason ("start top-left", "stroke 2 comes next"). Offer "show me" after two failures. |
| R11 | **Tolerances are global**, but screens, hands, and scripts differ. | H | A strict setting tuned on a tablet fails on a small phone. | Normalize to the 1024-unit box, then scale tolerances by canvas size and stroke length. Per-language defaults (Hangul looser) as PRD says. |
| R12 | **No calibration.** Ghost and ink can be offset by insets, display cutouts, or letterboxing. | H | Everything scores wrong on one device, and it looks like a bug in the engine. | Phase 5 includes a calibration screen: draw over a known cross, compute offset/scale, persist per device. |
| R13 | **Accuracy % has no meaning without a rubric.** Is 85% two bad strokes out of ten, or one slightly-off curve? | M | Mastery thresholds depend on it. | Define stroke score 0–100, character score = weighted mean, and show sub-scores in a details sheet. Store raw per-stroke results for debugging. |
| R14 | **Korean scoring "letter by letter, then combined"** is underspecified for syllable blocks. | H | Composition order and spatial layout are part of Hangul correctness. | Score jamo order, then jamo placement within the block (relative bounding boxes), then combine. Document the exact formula. |

### 3.3 Architecture and product

| # | Issue | Severity | Why it matters | Recommendation |
|---|---|---|---|---|
| R15 | **No backup/export.** All progress is local; a reinstall or device loss erases months of work. | C | For a personal app used daily, this is the highest-impact missing feature. | Add JSON export/import via Storage Access Framework + auto local snapshot. No network. Phase 13, but schema must support it from day one. |
| R16 | **No DB migration story.** A prebuilt DB is replaced on upgrade; the Progress table must survive. | H | A content update wipes progress. | Keep content DB read-only and versioned; keep progress in a separate DB (or separate file/table with `fallbackToDestructiveMigration` forbidden). Merge on upgrade by stable content IDs. |
| R17 | **Stable IDs are assumed but not defined.** `Character.id` must be stable across content rebuilds or progress detaches. | H | Silent progress corruption. | Use deterministic IDs: `language + codepoint` for characters, `language + normalized text` for words/sentences/stories. Never autoincrement for content. |
| R18 | **Language switching mid-practice** is required but untested by design. | M | State leaks (canvas strokes, ViewModel caches, fonts) are likely. | Make language part of every repository key and every screen's state; a switch recreates the practice session with a confirmation. Add a dedicated test phase. |
| R19 | **No time tracking / session model.** Progress has attempts and lastPracticed, nothing else. | M | Stats and "daily goal" become impossible later without a session table. | Add `PracticeSession` (startedAt, endedAt, languageId, itemType, itemId, strokeResults). Cheap now, valuable later. |
| R20 | **Accessibility is only "48dp targets".** Handwriting-only excludes users with tremor, dysgraphia, or injury. | M | PRD's own audience is one person; still, a fallback makes the app usable on bad days. | Add an **assist mode**: self-assessment after tracing, larger tolerances, stabilize/smooth input, left-hand layout, and TalkBack-friendly alternatives. |
| R21 | **No undo/redo semantics** for sentence/story mode across characters. | L | Frustration. | Undo clears the current character's last stroke; "back" moves to the previous character, preserving its best attempt. |
| R22 | **"No network permission at all" conflicts with optional TTS/voice.** | L | Scope creep. | Ship no TTS in v1. If added later, use on-device TTS and document that voice data may download outside the app, or keep it out. |
| R23 | **Stories are "generated with AI before build"** with no pipeline or QA record. | M | Low-quality Chinese/pinyin/translation is the most visible failure. | Treat stories as authored content with a review spreadsheet: source level, allowed vocabulary check, pinyin check, translation check, reviewer initials. Pipeline rejects stories containing out-of-level characters. |
| R24 | **UI UX Pro Max is named as the design reference but no design system exists.** | M | Screens will drift; colors and type will be ad hoc. | Adopt `docs/05-design-system.md` as the single source of tokens; Compose theme mirrors it 1:1. |

---

## 4. Competitive baseline (what "good" looks like)

Researched: Skritter, Pleco, Laoshi, HelloChinese, Anki (Chinese); Ringotan, Kanji Study, Kana Conbini, Renshuu (Japanese); Write It! Korean, HangulOne, ScriptPad, Chaptio (Korean). Sources are listed in `01-feature-spec.md`.

Patterns that separate the best from the rest:

1. **Grading, not just animating.** The top apps check order *and direction* per stroke. Tracing-only apps are considered toys.
2. **A ladder from tracing to recall.** Trace → hint fades → write from memory. Skritter's "raw squigs" and Ringotan's fading hints are the reference.
3. **Spaced repetition is table stakes.** Every serious app schedules reviews; FSRS is now the modern default over SM-2.
4. **Hints on demand, not always on.** One tap for the next stroke, double-tap/long-press for the whole character.
5. **Error specificity.** "Start at the top-left" beats a red X. Competitor reviews consistently praise precise feedback and criticize mystery failures.
6. **Session-sized practice.** 10–20 minutes, visible progress, a clear end.
7. **Offline is a feature**, especially for commuters; cloud apps are penalized for it.

**Where this app can beat all of them:** one codebase and one progress model across Mandarin, Japanese, and Korean; strict order+direction scoring offline; per-language isolation with instant switching; and honest, explainable scoring. No competitor does all four.

---

## 5. Decisions required before code (sign-off list)

| ID | Decision | Recommended answer |
|---|---|---|
| D1 | Scoring algorithm | Resample 32 points + DTW + direction/turn-angle + endpoint/position sub-scores; weighted mean. |
| D2 | Content DB split | One DB per language from day one (`zh.db`, `ja.db`, `ko.db`), progress DB separate. |
| D3 | Progress storage | Separate `progress.db`, stable deterministic content IDs, export/import JSON. |
| D4 | Hangul source | Manual authoring of 40 jamo + composition rules; no dependency on a nonexistent dataset. |
| D5 | Story pipeline | Human-reviewed batch; automated level-vocabulary check; store reviewer + date. |
| D6 | Font strategy | One bundled Noto Sans per language, subset to used codepoints at build time; UI Latin from the same file. |
| D7 | Recall mode in v1 | Yes — three-stage ghost (full / faint / hidden) is core, not a stretch goal. |
| D8 | Backup in v1 | Yes — export/import before any public-ish use. |
| D9 | Android baseline | minSdk 26, target 35/36, JDK 21 toolchain, AGP 8.x, Kotlin 2.x, Compose BOM current stable. |
| D10 | Project repo | Make this folder its own git repository before Phase 1. |

---

## 6. Budgets (non-negotiable, measured in QA)

| Budget | Target |
|---|---|
| Cold start to Home (mid-range device) | ≤ 1.5 s |
| Canvas input-to-ink latency | ≤ 50 ms perceived; 60 fps while drawing |
| Character load (DB + paths) | ≤ 100 ms, cached next/previous |
| APK, one language | ≤ 60 MB |
| APK, all three languages | ≤ 140 MB |
| Stroke scoring (single stroke) | ≤ 5 ms on main-thread-free coroutine |
| Progress write | ≤ 20 ms, transactional |
| Accessibility | 4.5:1 text contrast, 48dp targets, TalkBack complete, reduced motion honored |
| Offline | Full feature pass in airplane mode; no `INTERNET` permission in merged manifest |

---

## 7. Readiness verdict

**Specification: ready.** The PRD is buildable and unusually clear.
**Environment: nearly ready.** Portable SDK 34, JDK 21, Gradle 8.13/AGP 8.13.0 cache, and network are present; still missing a device/emulator and the project's own git repo, and the build must be pinned to JDK 21.
**Data: not ready.** Licenses unverified, Hangul paths unauthored, furigana format undefined.
**Design: not ready.** No tokens or screen specs (this package fixes that).
**Plan: ready for approval.** See `02-phase-plan.md`.

The project should not start with Kotlin. It should start with **P0 decisions**, then a **walking skeleton**, then the **content pipeline and scoring engine**, because those two carry every risk that cannot be fixed later.
