# Phase Plan — Ink Master

> **For plan review (Plannotator):** this document is the phase-level contract. Each phase has a single outcome, an exit gate that can be verified without opinion, and a list of things that can go wrong. Approve or annotate before implementation starts. Task-level execution detail lives in [`docs/superpowers/plans/2026-12-20-handwriting-core.md`](superpowers/plans/2026-12-20-handwriting-core.md).

**Status:** awaiting approval
**Scope:** full trilingual app per PRD §13, delivered as a Mandarin MVP first
**Estimate unit:** one focused agent/human session (2–4 hours). Estimates are ranges, not promises.

---

## 1. Milestones

| Milestone | Contains | Proof |
|---|---|---|
| **M0 — Decisions** | P0 | All D1–D10 answered; repo + toolchain ready |
| **M1 — Walking skeleton** | P1, P2 | App launches to themed Home on emulator; CI green |
| **M2 — Data + engine** | P3, P4, P5, P6, P7 | A real HSK character renders, accepts/rejects strokes, and scores |
| **M3 — Mandarin MVP** | P8–P13 | Full loop from level list to review queue, offline, backup works |
| **M4 — Trilingual** | P14, P15 | Japanese and Korean levels pass the same gates |
| **M5 — Release candidate** | P16 | All quality gates green; signed APK installs on a clean device |

```text
P0 ─ P1 ─ P2 ─ P3 ─ P4 ─ P5 ─ P6 ─ P7 ─ P8 ─ P9 ─ P10 ─ P11 ─ P12 ─ P13 ─ P14 ─ P15 ─ P16
                    │         │    │    │
                    │         │    └────┴─ scoring calibration feeds practice
                    │         └─ content pipeline feeds ghost renderer
                    └─ LanguagePack must exist before any content table
```

P9/P10/P11 can run in parallel once P8 is stable. P14 and P15 are independent of each other but both depend on P13's settings/attribution work.

---

## 2. Phase contracts

### P0 — Decisions, environment, and repo

**Outcome:** every irreversible choice is made, and the machine can build an Android app.

**Scope**
- Answer D1–D10 in `00-foundation-analysis.md`; record final answers in `docs/DECISIONS.md`.
- Install Android SDK (platform 35/36, build-tools, platform-tools), pin JDK 21, accept licenses.
- Make this folder its own git repo; add `.gitignore` for `.gradle/`, `build/`, `local.properties`, `*.keystore`, generated DBs.
- Create `ATTRIBUTIONS.md` skeleton with every planned source + license status.
- Define content ID scheme and DB split (D2/D3) before any schema work.

**Exit gate**
- `./gradlew --version` runs on JDK 21.
- A hello-world Compose app builds and installs on an API 26 emulator.
- `DECISIONS.md` has no open items.
- `git status` is clean.

**Risks:** network restrictions on SDK download; AGP/JDK mismatch; silent license acceptance issues.
**Estimate:** 1 session.

---

### P1 — Project skeleton and CI

**Outcome:** the architectural shell exists and is testable.

**Scope**
- Single-activity Compose app, Material 3, Navigation Compose, Hilt, Room, DataStore, kotlinx.serialization.
- Packages: `ui`, `domain`, `data`, `di`, `util`; `domain` has **no Android imports**.
- Version catalog (`libs.versions.toml`), convention plugins if needed.
- Unit test + instrumented test source sets; detekt/ktlint; GitHub Actions or a local `verify.sh`.
- Baseline: minSdk 26, target latest stable, `INTERNET` permission absent, `android:allowBackup` decided.

**Exit gate**
- App launches to an empty Home screen.
- `./gradlew test` and `assembleDebug` pass from a clean checkout.
- `domain` module's dependency graph contains no Android artifacts.
- Merged manifest has no `INTERNET` permission (asserted by a test).

**Risks:** Hilt/KSP version drift; Compose compiler plugin alignment; over-scaffolding.
**Estimate:** 2 sessions.

---

### P2 — Design system and base theme

**Outcome:** every screen can be built from tokens instead of ad-hoc colors.

**Scope**
- Implement `docs/05-design-system.md`: color scheme (light/dark), typography, spacing, radius, elevation, motion, icon set (Lucide-style vectors, no emoji).
- Compose `Theme.kt`, `Color.kt`, `Type.kt`, `Dimens.kt`, `Motion.kt`.
- Core components: `InkScaffold`, `InkTopBar`, `LevelCard`, `ProgressRing`, `PrimaryButton`, `GhostGrid`, `LanguageChip`, `EmptyState`, `ScoreSheet`.
- First-run onboarding shell (language + goal + calibration entry).
- Theme/preview screenshots in `design/`.

**Exit gate**
- A component gallery screen renders all states in both themes.
- Contrast checker passes 4.5:1 for all text pairs.
- No hard-coded colors outside the theme package (lint rule or grep check).
- 48dp minimum targets verified on the gallery.

**Risks:** CJK font loading; dark-mode contrast; designing screens before content exists.
**Estimate:** 1–2 sessions.

---

### P3 — Language core (LanguagePack, schema, switcher)

**Outcome:** nothing in the app is hard-coded to Mandarin.

**Scope**
- `LanguagePack` interface: id, display name, script type, reading system, level scheme, font asset, stroke loader, content queries, tolerance defaults, accent color.
- Room entities per PRD §13.5 + `Language`; add `languageId` everywhere; stable IDs; separate progress DB.
- `currentLanguage` in DataStore exposed as `Flow<LanguageId>`; all repositories take it explicitly (no global singleton state).
- Language switcher in Home top bar and Settings; per-language accent; progress isolation.
- Seed one fake language pack with 3 characters to prove the seam before real data.

**Exit gate**
- Switching zh → ja → ko changes content, font, accent, and progress without restart.
- A test proves no query can return rows from another language.
- `LanguagePack` has no Room/Compose imports; implementations live in `data`.
- Fake pack renders through the real canvas.

**Risks:** schema churn; leaking language into ViewModels; font swap flicker.
**Estimate:** 2 sessions.

---

### P4 — Content pipeline v1 (Mandarin)

**Outcome:** a reproducible, licensed, size-budgeted `zh.db` built from source data, with a coverage report.

**Scope**
- Python (or Kotlin JVM) build tool in `tools/pipeline/`: download/vendor sources, verify checksums, normalize paths to a 1024 box, quantize, compress, emit SQLite.
- Make Me a Hanzi ingest: glyph, pinyin, meaning, stroke count, frequency rank, median paths.
- HSK lists: levels, words, word→character links, sentences.
- Tatoeba: filter by level vocabulary and license; attach translations.
- Stories: reviewed batch (D5) with level-vocabulary validation.
- Coverage report: token and type coverage vs pinned corpus; fail build below 80%.
- License audit output: every source, URL, license, attribution text.
- Font subsetting to used codepoints.
- Integrity report: counts, FK orphans, characters with zero strokes, duplicate IDs, DB size.

**Exit gate**
- `make db` produces `zh.db` from a clean checkout with pinned versions.
- ≥ 1,000 characters, every level has words + sentences; HSK 5/6 have stories.
- 100% of target characters have parseable stroke paths; 0 orphans.
- DB ≤ size budget; APK impact measured.
- Coverage report ≥ 80% token coverage; printed to CI log.
- Every source has a license decision recorded.

**Risks:** license surprises (R1–R4), bad pinyin, missing translations, size blowup, source URL rot.
**Estimate:** 4–6 sessions. **This is the phase most likely to overrun.**

---

### P5 — Drawing canvas

**Outcome:** a fast, predictable ink surface that feels like paper.

**Scope**
- Compose Canvas + `pointerInput`; collect points with timestamps; coalesced historical points where available.
- Path smoothing (quadratic/cubic), variable width optional; eraser not needed.
- Undo/clear; stroke list as state, not bitmap.
- Device calibration (offset/scale) screen; persist in DataStore.
- Grid overlay (米/田/off); left-hand toolbar option.
- Palm rejection heuristic; stylus support.
- Performance harness: frame timing, point-loss count.

**Exit gate**
- 60 fps on a mid-range API 26 device while drawing; no dropped points on a 2-second fast swipe.
- Calibration corrects a deliberately offset canvas.
- Undo/clear are deterministic and unit-tested at the state level.
- Canvas coordinates map exactly to the 1024 normalization box at 3 aspect ratios.

**Risks:** input latency, Compose recomposition storms, touch slop, cutout insets.
**Estimate:** 2–3 sessions.

---

### P6 — Ghost renderer and hint animation

**Outcome:** the character under practice is visible, faint, and explainable.

**Scope**
- Parse normalized stroke paths → Compose `Path`; render in correct order, filled/stroked per source.
- Ghost styles: full (12% ink), outline (stroke only), hidden.
- Animate next stroke (path measure, 300–600 ms, speed setting); replay all; long-press for full.
- Stroke numbers overlay (P2 toggle).
- Cache parsed paths; preload next/previous item.
- Reduce-motion support.

**Exit gate**
- Test set of 50 characters renders identical bounding boxes to source (golden images).
- Hint animation completes without jank and can be interrupted.
- Hidden mode still renders grid alignment.
- No path parsing on the main thread.

**Risks:** path direction/fill rules, animation jank, font vs path mismatch.
**Estimate:** 2–3 sessions.

---

### P7 — Scoring engine and calibration

**Outcome:** a pure-Kotlin engine that grades a stroke the way a careful teacher would.

**Scope**
- Resample to 32 points; compute start, end, direction, turn-angle profile, DTW/Fréchet distance, mean position error.
- Weighted score 0–100 per stroke; character score; thresholds per strictness.
- Order enforcement and recovery messaging.
- Golden fixture suite: ≥ 20 characters × correct/offset/reversed/wrong-start/wrong-shape variants; recorded touch traces.
- Calibration harness to tune weights against fixtures; export thresholds to a config file.
- Sub-score breakdown for the UI.
- Fuzz/property tests (empty stroke, single point, huge stroke, NaN).

**Exit gate**
- ≥ 95% correct classification on fixtures; false-accept ≤ 5%; false-reject ≤ 10%.
- Deterministic across runs and devices.
- Single stroke scored in ≤ 5 ms.
- All thresholds live in one file, documented.
- Engine has zero Android imports.

**Risks:** over-fitting to synthetic fixtures; disagreement about "good enough"; tolerance UX.
**Estimate:** 3–4 sessions. **Do not start P8 until this gate passes.**

---

### P8 — Character practice loop

**Outcome:** the core loop works end to end.

**Scope**
- Practice screen: hero canvas, ghost, toolbar (undo, clear, hint, grid, strictness), score sheet, next/prev.
- Draw → verdict → next stroke; wrong stroke clears with reason; completion summary.
- Persist attempt + stroke results; update mastery; enqueue review.
- Session model (start/end, item count, time) and session summary.
- Recall ladder applied by mastery.
- Learn mode (watch → trace → recall).
- Edge cases: leave mid-character, rotate, process death, back stack.

**Exit gate**
- A 10-character session completes without dead ends.
- Wrong-order and wrong-direction strokes are caught and explained.
- Progress survives process death and restart.
- Score sheet shows sub-scores; mastery updates exactly per rule.
- Back navigation never loses an in-progress character silently.

**Risks:** state machine complexity, scoring latency in UI, double-submit.
**Estimate:** 2–3 sessions.

---

### P9 — Levels, Home, and character browsing

**Outcome:** the user always knows what to practice next.

**Scope**
- Home: language switcher, continue card, level list with progress, daily goal, review due count.
- Level detail: characters/words/sentences/stories tabs, completion %, "practice weak" entry.
- Character/word browser with offline search; reading-aid toggle.
- Empty states and first-run guidance.
- Per-level progress queries kept off the main thread.

**Exit gate**
- Every level opens and lists content.
- Progress percentages match stored data.
- Search returns results in < 100 ms on the target set.
- Home remains usable at 200% text scale.

**Risks:** N+1 queries, slow lists, ambiguous progress math.
**Estimate:** 2 sessions.

---

### P10 — Sentence practice

**Outcome:** sentences can be written character by character, in order.

**Scope**
- Sentence screen: pinyin/furigana/romanization + English toggle, per-character progress chips.
- Character-by-character canvas; auto-advance on pass; back preserves attempts.
- Sentence score = mean of character scores; store per-character results.
- Long sentences: horizontal scroll or paged characters.
- "Translate" reveal for sentence meaning.

**Exit gate**
- A 12-character sentence completes and scores correctly.
- Back/undo semantics match the spec.
- Reading aid and translation toggles persist per language.
- No character is silently skipped on failure.

**Risks:** cramped layout on small phones, order enforcement UX.
**Estimate:** 2 sessions.

---

### P11 — Stories

**Outcome:** advanced levels have a reader, writer, and translation mode in one place.

**Scope**
- Story list per level; reader with furigana/pinyin ruby rendering, tap-to-lookup, translation reveal.
- Writer mode reuses sentence engine; progress per story; resume.
- Vocabulary guard: only current/earlier level words (enforced at build, displayed as "level check").
- Story completion state and review eligibility.

**Exit gate**
- 3 stories per advanced level render with correct ruby spans.
- Writer mode resumes mid-story.
- Translation blur is per paragraph and resets on leave.
- No story contains out-of-level characters (pipeline check).

**Risks:** ruby layout, long-text performance, content quality (R23).
**Estimate:** 2–3 sessions.

---

### P12 — Review, SRS, and progress dashboard

**Outcome:** practice turns into retention, and progress is visible.

**Scope**
- FSRS-style scheduler: stability/difficulty/retrievability, grades derived from accuracy; due queue.
- Review session mixing item types; cap by daily goal; end early.
- Mastery badge + decay rules.
- Dashboard: accuracy trend, calendar heatmap, mastery donut, weak strokes.
- Favorites/custom list (P2 if time).
- Streak with timezone-safe day boundary.

**Exit gate**
- Due items appear at the right time in a simulated 60-day clock test.
- A lapse shortens the interval; repeated success lengthens it.
- Dashboard is correct for empty, partial, and dense data.
- Streak survives timezone and DST changes.

**Risks:** scheduler bugs (hard to see), stats queries slow, misleading charts.
**Estimate:** 2–3 sessions.

---

### P13 — Settings, accessibility, data safety, attribution

**Outcome:** the app is trustworthy and usable by more than one kind of hand.

**Scope**
- Settings: language, theme, strictness, reading aid, motion, haptics, text size, assist mode, reset.
- Export/import JSON (SAF), merge vs replace, schema version, checksum.
- Auto snapshot before DB upgrade; restore path.
- TalkBack pass; content descriptions; canvas alternative; focus order.
- Reduce motion, high contrast, 200% text, left-hand mode.
- Attribution screen with licenses; About/privacy.
- No-network audit script.

**Exit gate**
- Export → wipe → import restores identical progress (byte-for-byte semantic compare).
- TalkBack can complete a character in assist mode.
- All screens pass 200% text and both themes.
- Attribution lists every source; manifest has no network permission.
- Reset only affects current language.

**Risks:** SAF edge cases, backup size, accessibility regressions late.
**Estimate:** 2–3 sessions.

---

### P14 — Japanese pack

**Outcome:** Japanese has identical features with its own data and conventions.

**Scope**
- KanjiVG ingest → normalized paths; kana + kanji coverage.
- Level 0 hiragana/katakana; JLPT N5–N1 kanji, vocab, sentences.
- Furigana spans generated at build time (pinned dictionary); romaji option.
- Noto Sans JP subset; ja accent; per-language tolerances.
- Stroke data kept separate from Chinese even for shared codepoints.
- Stories per level with review.
- Attribution for KanjiVG (CC BY-SA) and JLPT source.

**Exit gate**
- All 92 kana + N5–N1 target kanji render and score.
- Furigana matches base text with no orphan spans.
- A character shared with Chinese can have a different stroke count and still score correctly.
- Language switch mid-practice loses nothing.
- Japanese sample stories pass human spot-check.

**Risks:** KanjiVG license, furigana tokenization, data volume, font size.
**Estimate:** 4–6 sessions.

---

### P15 — Korean pack

**Outcome:** Hangul is taught as letters, then blocks, then words and sentences.

**Scope**
- Author 40 jamo paths (consonants, vowels, doubled, compound) with stroke order; human review every one.
- Syllable composition using standard block layouts; score jamo order + placement.
- Level 0 jamo → syllable blocks; TOPIK 1–6 vocab/sentences.
- Revised Romanization; Noto Sans KR; ko accent; looser direction tolerance.
- Stories per level.
- Attribution for TOPIK/list sources.

**Exit gate**
- All 40 jamo reviewed and signed off.
- 100 random syllables compose with correct layout and score.
- Block scoring penalizes wrong jamo placement, not just wrong order.
- TOPIK levels have words + sentences + stories at advanced levels.
- Language switch and progress isolation verified.

**Risks:** **highest** — no dataset, manual authoring, layout rules, review fatigue.
**Estimate:** 6–8 sessions. Consider shipping Mandarin + Japanese first if this slips.

---

### P16 — Hardening, QA, release

**Outcome:** a signed APK that passes every gate on a clean device.

**Scope**
- Full regression matrix: 3 languages × (new/weak/mastered) × (light/dark) × (phone/tablet).
- Performance pass against budgets; DB open, list scroll, canvas fps, cold start.
- Offline audit in airplane mode; manifest permission audit.
- Data migration rehearsal: install v1, create progress, install v2 content.
- Manual device test on real hardware; stylus and finger.
- Content spot-check per level (human).
- Release build, R8 rules, signing, versionCode strategy.
- Final README + `ATTRIBUTIONS.md` + known limitations.

**Exit gate**
- All gates G0–G9 in `04-quality-gates.md` green.
- Clean install → practice → export → reinstall → import works.
- No crash in a 30-minute randomized session.
- APK within size budget; cold start within budget.
- A human has spot-checked every level's content.

**Risks:** late accessibility work, R8 stripping serialization, signing loss.
**Estimate:** 3–4 sessions.

---

## 3. Review checkpoints (Plannotator)

Annotate these documents at each checkpoint; do not approve a phase by verbal agreement only.

| Checkpoint | After | Review artifact | Question to answer |
|---|---|---|---|
| C0 | P0 | `DECISIONS.md` | Are D1–D10 right? |
| C1 | P3 | schema + `LanguagePack` interface | Will this survive three scripts? |
| C2 | P4 | coverage + license report | Is the content trustworthy and legal? |
| C3 | P7 | scoring fixture report | Does the engine grade like a teacher? |
| C4 | P13 | backup round-trip + a11y report | Would I trust it with a year of progress? |
| C5 | P15 | trilingual matrix | Is any language a second-class citizen? |

---

## 4. Sequencing rules

1. **No content work before `LanguagePack`.** Otherwise every table hard-codes `zh`.
2. **No practice screen before the scoring gate.** A pretty screen on a bad engine teaches wrong habits.
3. **No stories before sentences.** Stories reuse the sentence engine.
4. **No Japanese before Mandarin passes its DoD.** The abstraction is proven on one language first.
5. **No Korean before Japanese ships**, unless P15 is explicitly de-risked by a jamo authoring spike.
6. **Accessibility and backup are not "phase 11 polish".** Their schema hooks land in P1/P3; the UI lands in P13.

---

## 5. What could kill the schedule

| Risk | Early warning | Mitigation |
|---|---|---|
| Hangul authoring takes far longer than expected | P15 spike shows > 2 sessions for 10 jamo | Ship zh+ja, gate ko behind a flag; or reduce ko to jamo + top 500 words |
| Content licenses block a list | P4 audit finds no usable license | Use official syllabus facts + self-authored examples; drop the list |
| Scoring feels unfair on real fingers | Fixture pass but manual test fails | Calibration UI + strictness presets + assist mode; never hide the sub-scores |
| DB/APK too large | P4 size report > budget | Split per language, subset fonts, drop unused stroke data |
| Scope creep from competitors | New feature not in `01-feature-spec.md` | Park in `docs/BACKLOG.md`; v1 scope is frozen at C0 |

---

## 6. Approval block

- [ ] D1–D10 accepted
- [ ] Phase order accepted
- [ ] MVP cut line accepted (Mandarin first, Korean last)
- [ ] Estimates treated as ranges
- [ ] Quality gates accepted as release blockers
