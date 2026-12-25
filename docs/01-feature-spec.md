# Feature Specification — Ink Master (working name)

**Purpose:** turn the PRD into a prioritized, testable feature set, grounded in what the best handwriting apps actually ship.
**Inputs:** PRD §1–13; competitor audit via Agent-Reach web channels and direct sources (Skritter, Pleco, Laoshi, HelloChinese, Anki, Ringotan, Kanji Study, Kana Conbini, Renshuu, Write It! Korean, HangulOne, ScriptPad, Chaptio).
**Priorities:** **P0** = required for the Mandarin MVP; **P1** = required for the trilingual definition of done; **P2** = valuable, can ship after v1; **X** = explicitly out of scope.

---

## 1. What competitors prove matters

| Evidence | Consequence for this app |
|---|---|
| Skritter grades every stroke live and offers stricter "raw squigs" modes. Reviewers treat grading as the dividing line between learning and tracing. | Per-stroke order + direction + shape checks, with a strictness setting, are **P0**, not polish. |
| Ringotan, Kana Conbini, and Moji all fade the guide until the learner writes from memory. | A three-stage ghost (full → faint → hidden) is **P0**. Tracing alone does not build recall. |
| Every serious app uses spaced repetition; FSRS now beats SM-2 in workload/retention studies. | An SRS queue is **P0**, even in a personal app. Mastery without scheduling decays. |
| Kanji Study snaps correct strokes into place; Skritter shows a hint when stuck. | Snap-to-path on success + next-stroke hint animation are **P0**. |
| Competitor complaints center on unexplained rejections and over-strict scoring. | Feedback must name the failure ("start top-left", "wrong direction") and tolerances must be adjustable. |
| Kanji Study and Pleco win Android users with offline dictionaries and self-paced study. | Offline is a shipped promise, and a character/word browser is **P1**. |
| Write It! Korean and HangulOne teach letters before blocks, then words. | Korean needs a jamo → syllable → word → sentence ladder, not just "Hangul levels". |
| Laoshi/Pleco offer printable worksheets; learners still use paper. | PDF worksheet export is a good **P2**, not core. |
| Apps with accounts and cloud sync lose trust on privacy; this app is personal. | No accounts, no analytics, no network. Export/import is the backup story. |

Sources: `laoshi.io/best-apps-to-learn-chinese-characters-2026`, `mojilearn.com/guides/best-kanji-writing-apps`, `kanaconbini.com/learn/ringotan-vs-kanji-study-vs-kana-conbini`, `languavibe.com/korean-writing-apps`, `play.google.com/store/apps/details?id=com.mindtwisted.kanjistudy`, `skritter.com`, `docs.ankiweb.net/faqs/what-spaced-repetition-algorithm`.

---

## 2. Feature catalogue

Each feature has an ID, a priority, the phase that delivers it, and an acceptance test. "Phase" refers to `02-phase-plan.md`.

### A. Writing canvas and feedback

| ID | Feature | P | Phase | Acceptance |
|---|---|---|---|---|
| F-01 | Ghost character rendered stroke-by-stroke from normalized paths | P0 | P5 | Every stroke of a test set renders in order inside the 1024 box at all screen sizes |
| F-02 | Finger/stylus drawing with pressure-agnostic smoothing | P0 | P4 | 60 fps on mid device; no dropped points at fast swipe; palm touches ignored |
| F-03 | Per-stroke grading: order, direction, shape (DTW), start/end, position | P0 | P6 | Golden fixture suite classifies ≥ 95% of known-good/bad strokes |
| F-04 | Instant verdict: correct snaps green; wrong flashes red and clears | P0 | P6 | Verdict within 100 ms of finger lift; no wrong stroke retained |
| F-05 | Specific failure reason ("start top-left", "direction", "stroke 3 next") | P0 | P6 | Every rejection has a human-readable reason; no generic "wrong" |
| F-06 | Hint: animate next stroke; long-press replays whole character | P0 | P5 | Hint works offline, respects speed setting, does not auto-solve |
| F-07 | Undo last stroke; clear canvas | P0 | P4 | Undo restores previous state exactly; clear asks once if >3 strokes |
| F-08 | Strictness: Forgiving / Normal / Strict, per language default | P0 | P6 | Setting changes thresholds, not the algorithm; Hangul default looser |
| F-09 | Accuracy summary per character with sub-scores | P0 | P6/P7 | Shows overall %, per-stroke list, and weakest dimension |
| F-10 | Recall ladder: full ghost → faint outline → hidden grid | P0 | P5/P7 | Toggle persists per item; hidden mode still scores |
| F-11 | Grid overlay: 米字格 / 田字格 / off | P1 | P5 | Toggle persists; grid never intercepts touches |
| F-12 | Canvas calibration (offset/scale) per device | P0 | P4 | Misaligned device can be corrected; calibration survives restart |
| F-13 | Stylus preference + left-handed layout | P1 | P13 | Setting affects toolbar side and palm rejection; stored in DataStore |
| F-14 | Haptics: light tick on correct, double on wrong; can disable | P1 | P6 | Respects system haptics and in-app toggle |
| F-15 | Mistake replay: overlay user's wrong stroke on the expected path | P1 | P6 | Visual diff shown once, then cleared; no shaming language |

### B. Practice modes and content

| ID | Feature | P | Phase | Acceptance |
|---|---|---|---|---|
| F-16 | Character practice loop: draw, score, feedback, next | P0 | P7 | 20-character session completes without leaving the screen; next/prev works |
| F-17 | Sentence practice, one character at a time, in order | P0 | P9 | Full sentence scored; per-character results retained; translation/pinyin toggle |
| F-18 | Story reader (text + reading aid + translation) | P0 | P10 | Tap a word for meaning; reading aid toggle; no network |
| F-19 | Story writer (character-by-character over story text) | P0 | P10 | Progress per story; resume where left off |
| F-20 | Story translation mode (reveal/blur English) | P1 | P10 | Blur per paragraph; "show all" resets on leave |
| F-21 | Levels: HSK 1–6+, JLPT N5–N1 + kana level, TOPIK 1–6 + Hangul level | P0 | P8/P14/P15 | Every level has characters, words, sentences; advanced have stories |
| F-22 | Word lists per level with pinyin/furigana/romanization + meaning | P0 | P8 | Word → characters link works; reading aid toggle |
| F-23 | Character browser/search by glyph, pinyin/romaji/romanization, meaning | P1 | P8 | Offline search < 100 ms for 1,500 rows |
| F-24 | Radical/component breakdown | P2 | P8 | Shows components for characters that have data; hidden otherwise |
| F-25 | Favorites / custom practice list | P2 | P12 | Add/remove; queue respects language |
| F-26 | "Learn" mode: watch animation → trace → recall | P1 | P7 | Three steps per new character; skippable |
| F-27 | Daily goal + streak (local, no notifications required) | P1 | P12 | Goal configurable; streak survives timezone change; no guilt copy |

### C. Memory, progress, and insight

| ID | Feature | P | Phase | Acceptance |
|---|---|---|---|---|
| F-28 | Progress per item: attempts, best accuracy, last practiced, mastery | P0 | P7/P12 | Survives restart and content DB upgrade |
| F-29 | Mastery rule: 3 consecutive ≥85% attempts | P0 | P12 | Exactly matches spec; visible as a badge, not a lock |
| F-30 | SRS review queue (FSRS-style scheduling) | P0 | P12 | Due items appear; intervals grow on success; lapses shrink |
| F-31 | Review session mixing characters/words/sentences | P1 | P12 | Queue capped by daily goal; can end early |
| F-32 | Progress dashboard: accuracy trend, calendar heatmap, mastery donut | P1 | P12 | Renders from local data; empty state is instructive |
| F-33 | Weak-stroke insight ("you miss 捺 and 横折") | P2 | P12 | Derived from stored stroke results; no invented data |
| F-34 | Session summary: items, time, accuracy, next review | P1 | P7 | Appears at session end; dismissible |
| F-35 | Practice history per item (last 10 attempts) | P2 | P12 | Scrollable; no PII |

### D. Language system

| ID | Feature | P | Phase | Acceptance |
|---|---|---|---|---|
| F-36 | Language switcher in Home top bar + Settings; instant, no restart | P0 | P3 | Switch mid-session returns to Home with progress intact in both languages |
| F-37 | Per-language accent color and font | P0 | P3/P13 | Accent used only as accent; contrast still passes |
| F-38 | Per-language progress, review queue, and content isolation | P0 | P3 | No query can cross `languageId`; tested |
| F-39 | Reading aid: pinyin / furigana / Revised Romanization, toggle | P0 | P8/P14/P15 | Toggle hides aids without breaking layout |
| F-40 | Japanese kana level 0 (hiragana + katakana), then JLPT kanji | P0 | P14 | 46 + 46 kana with stroke data, scored |
| F-41 | Korean jamo level 0, syllable composition, then TOPIK | P0 | P15 | 40 jamo authored and reviewed; blocks compose correctly |
| F-42 | Language-specific stroke data never shared across languages | P0 | P14/P15 | Same codepoint in zh/ja resolves to different stroke sets where they differ |
| F-43 | Attribution screen per language/data source | P0 | P13 | Lists Make Me a Hanzi, KanjiVG, Tatoeba, lists, fonts, with licenses |

### E. Personalization, accessibility, and trust

| ID | Feature | P | Phase | Acceptance |
|---|---|---|---|---|
| F-44 | Light / dark / system theme | P0 | P2 | Both themes pass contrast; no pure-black OLED requirement |
| F-45 | Reading aid and translation toggles persist | P0 | P13 | Restored after restart, per language |
| F-46 | Text scaling up to 200% without clipping | P1 | P13 | All screens usable at 200%; canvas reflows, toolbar wraps |
| F-47 | TalkBack: every control labeled, canvas has an alternative path | P1 | P13 | TalkBack can complete a trace via assist mode |
| F-48 | Reduce motion: disable stroke animations and transitions | P1 | P13 | Respects system setting + in-app override |
| F-49 | Assist mode: self-assessment, larger tolerances, input smoothing | P1 | P13 | Can mark a traced character as "done" without auto-passing wrong strokes |
| F-50 | High-contrast mode | P2 | P13 | Ghost, grid, and ink remain distinguishable |
| F-51 | Export progress to JSON (SAF), import with merge/replace | P0 | P13 | Round-trip preserves attempts, mastery, SRS state |
| F-52 | Reset progress for current language only | P1 | P13 | Two-step confirmation; other languages untouched |
| F-53 | First-run onboarding: pick language, set goal, calibrate | P1 | P2/P4 | Skippable; never blocks practice |
| F-54 | Data-safety: auto local snapshot before DB upgrade | P1 | P13 | Snapshot restorable; no silent wipe |
| F-55 | About/privacy: "no network, no tracking" statement | P1 | P13 | Matches merged manifest (no INTERNET permission) |

### F. Out of scope (explicit)

| ID | Feature | Why not |
|---|---|---|
| X-01 | Accounts, cloud sync, leaderboards, social | Personal app; adds network and privacy surface |
| X-02 | Ads, subscriptions, monetization | PRD §1 |
| X-03 | Free-form handwriting recognition (unseen characters) | Different ML product; scoring is against known paths |
| X-04 | Speech recognition / pronunciation scoring | Needs audio + models; PRD is writing-focused |
| X-05 | iOS / web / desktop clients | Android only |
| X-06 | Hanja for Korean | PRD §13.3 |
| X-07 | Traditional Chinese variant | HSK simplified only; could be P2 later |
| X-08 | Widgets / lock-screen study | Distraction from core loop |
| X-09 | TTS voice playback | Offline promise; on-device voices may download. Revisit after v1. **Overridden in Phase 6 (v0.3.0) at the user's explicit request:** implemented as optional on-device read-aloud using the platform TTS engine, preferring installed offline voices, with no network permission added; Settings tells users audio depends on the device's TTS engine when no offline voice is installed. |
| X-10 | Printable worksheets | Nice-to-have; P2 only if time remains |

---

## 3. MVP cut line

**Mandarin MVP (ship-ready):** F-01–F-12, F-16–F-18 (stories can be 1 per advanced level), F-21–F-22, F-28–F-30, F-34, F-36–F-39 (zh only), F-43–F-45, F-51, F-53.

**Trilingual DoD adds:** F-13–F-15, F-20, F-23, F-26–F-27, F-31–F-33, F-40–F-42, F-46–F-50, F-52, F-54–F-55.

If schedule pressure appears, cut in this order: F-33 → F-24 → F-25 → F-32 → F-20 → F-27. Never cut F-03/F-05 (grading quality), F-28/F-30 (memory), or F-51 (data safety).

---

## 4. Feature traceability to the PRD

| PRD section | Features |
|---|---|
| §3 Content scope | F-21, F-22, F-17, F-18, F-19 |
| §4 Data sources | F-40, F-41, F-42, F-43 |
| §5 Writing and scoring | F-01–F-09, F-15 |
| §6 Stack / §7 architecture | Non-feature constraints; see phase plan P1/P3 |
| §8 Database | F-28, F-36, F-38, F-51 (stable IDs, progress isolation) |
| §9 Design/UX | F-10–F-14, F-44–F-50; design system doc |
| §10 Scoring engine | F-03, F-08, F-09, F-12 |
| §11 Build phases | Mapped 1:1 in `02-phase-plan.md` |
| §12 Definition of Done | Quality gates G0–G9 in `04-quality-gates.md` |
| §13 Multi-language | F-36–F-42, F-46, F-52 |

---

## 5. Differentiators to protect

1. **Explainable grading.** A rejection always says why. No competitor does this consistently.
2. **Recall ladder by default.** Ghost fades as mastery rises, instead of a hidden setting.
3. **Three scripts, one mental model.** Same canvas, same feedback, same review queue shape; per-language accents make location obvious.
4. **No network, no accounts, no telemetry.** The manifest proves it.
5. **Backup without cloud.** Export/import is a first-class feature, not an afterthought.
