# Ink Master — Project Package

An offline Android app for learning to handwrite Mandarin, Japanese, and Korean. The authoritative product spec is [`Chinese Handwriting App - PRD.md`](Chinese%20Handwriting%20App%20-%20PRD.md). **The current runnable build is v0.2.0** — see "Implementation status" below.

---

## Status at a glance

| Layer | State | Evidence |
|---|---|---|
| Product spec | Ready | PRD, 13 sections |
| Feature research | Done | `docs/01-feature-spec.md` — 55 features + 10 cross-cutting, 13 competitors |
| Project management | Done | `docs/02-phase-plan.md` — P0–P16, milestones M0–M5 |
| Task-level plan | Done for core | `docs/superpowers/plans/2026-12-20-handwriting-core.md` — Tasks 0–19 |
| Quality / expectations audit | Live | `docs/04-quality-gates.md` — G0–G9 with current evidence |
| Design system | Done + implemented | `docs/05-design-system.md`, `app/src/main/kotlin/app/inkmaster/ui/theme/` |
| Visual mockups | Done | [`design/mockups.html`](design/mockups.html) + light/dark PNGs |
| Decisions | **Accepted 2026-12-21** | `docs/DECISIONS.md` — D1–D10 with as-built deviations |
| Implementation | v0.2.0 build green | `./gradlew :app:assembleDebug` → APK; app + domain + 38 pipeline tests green (full target content for zh/ja/ko) |

---

## Implementation status (v0.2.0, updated 2026-12-23)

What runs today, all offline, no network permission:

- **Core loop**: drawing canvas with ghost character (full/faint/hidden), grid, hint replay, per-stroke DTW scoring (shape, direction, start, end, position, turn), order enforcement, explainable verdicts, haptic + visual feedback.
- **Content**: full target level ladders now ship for all three languages, with starter character/word/sentence IDs preserved.
  - **Mandarin (zh)**: old HSK 1–6 — 6 levels, 2,632 characters, 5,007 words, 56 sentences, 12 stories (3 each at `zh-hsk3`–`zh-hsk6`, pending human review).
  - **Japanese (ja)**: kana plus JLPT N5–N1 — 6 levels, 2,775 characters (all 185 KanjiVG kana + JLPT kanji), 7,704 words, 9,604 sentences (including 9,000+ Tatoeba examples with furigana), 9 stories (3 each at `ja-n3`–`ja-n1`, pending human review).
  - **Korean (ko)**: Hangul basics plus TOPIK 1–6 — 4 levels, 1,127 characters (40 modern jamo + Hangul syllables with authored stroke paths), 5,544 words, 5,784 sentences, 6 stories (3 each at `ko-topik34`/`ko-topik56`, pending human review).
  - **Sources**: Hanzi stroke medians from Make Me a Hanzi / hanzi-writer-data (Arphic license); HSK word lists from `drkameleon/complete-hsk-vocabulary` (MIT, CC-CEDICT-derived definitions under CC BY-SA 4.0); Unihan 16.0.0 readings/glosses (Unicode License v3); Japanese vocabulary/kanji/sentences from OpenJLPT (CC BY-SA 4.0, including Tatoeba CC BY 2.0 FR examples) and strokes from KanjiVG (CC BY-SA 3.0); Korean vocabulary/examples from PZDA/NIKL (KOGL Type 1) with hand-authored jamo/syllable strokes and algorithmic romanisation. License texts and notices ship in app assets.
- **Screens**: Onboarding (with touch calibration), Home, Level detail (characters/words/sentences/stories; lazy lists for hundreds of rows), Character practice, Sentence practice, Story reader + writer, Progress (goal, streak, accuracy chart, heatmap, weakest characters), Settings (language, tolerance, hints, reading aids, theme, text scale, reduce motion, left-handed, assist mode, calibration, export/import, reset), Attribution.
- **Assist mode** (accessibility): larger tolerances, smoothed input, explicit Accept tool; assisted traces count as practice but never grant mastery.
- **Data**: per-language SQLite progress + attempt history, SharedPreferences settings, JSON export/import that never rolls progress back.

Known gaps, honestly stated: the scoring golden corpus exists (20 characters × 5 synthetic variants; 98.25% accuracy, 2.19% false accepts, 0% false rejects) but is simulated from stroke medians, not recorded human traces, and on-device latency is unmeasured (G3 yellow); all 27 stories are flagged unreviewed until a human teacher signs off, and no pinned-corpus token-coverage report exists yet (G2 yellow); no device/emulator so nothing is verified on real hardware (G4/G5 on-device items); fonts use the system Noto fallback rather than bundled subsets (D6 deferred). Japanese and Korean first-pass readings are generated aids (furigana converted from OpenJLPT markup; Korean algorithmic Revised Romanization without pronunciation-change rules) rather than hand-checked pronunciation.

Build & test (portable JDK 21 + Android SDK are already configured via `gradle.properties`/`local.properties`):

```bash
./gradlew :app:assembleDebug          # APK at app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest :domain:test
python3 -m unittest discover -s tools/pipeline/tests
```

---

## How this package was produced

The requested chain was followed in order, with two documented substitutions because the named inputs were unavailable:

1. **Agent-Reach — feature research.** `Agent-Reach-main/` is present and works via `uv run agent-reach …` (`channels`, `web search`, `web read`). Feature research combined its web channel with direct web search across Skritter, Pleco, Laoshi, HelloChinese, Anki, Ringotan, Kanji Study, Kana Conbini, Renshuu, Write It! Korean, HangulOne, ScriptPad, and Chaptio. Findings are distilled into `docs/01-feature-spec.md` and the competitive baseline in `docs/00-foundation-analysis.md`.
2. **Superpowers — project management.** `superpowers-main/` supplied the planning and verification discipline. The task-level plan in `docs/superpowers/plans/` follows its checkbox/TDD format and its `verification-before-completion` rule: no phase is "done" without a shown command or artifact.
3. **Plannotator — phase-by-phase planning.** `plannotator-main/` is a plan-review UI, not an installable CLI in this environment. Its review-checkpoint concept is preserved as review gates C0–C5 in `docs/02-phase-plan.md` and an approval block at the end of that file, so the plan is reviewed as a Markdown contract.
4. **"immpecaple" — expectations check (substituted).** No `immpecaple-main` skill exists in the workspace, the project folder, or the skill index. The check was performed with Superpowers' `verification-before-completion` plus the PRD's Definition of Done. Result: `docs/04-quality-gates.md`, with every gate honestly marked red/yellow at this stage.
5. **UI UX Pro Max — design.** `ui-ux-pro-max-skill-main/` was queried via its `search.py` CLI (design system, styles, colors, typography, UX guidelines). The generated "claymorphism / kids" direction was **rejected** because it conflicts with the PRD's calm, minimal, adult brief. Adopted instead: the "Notes & Writing App" warm ink + amber palette, Minimalism/Swiss structure, and Noto CJK typography. Output: `docs/05-design-system.md` and `design/mockups.html`.

---

## Deliverables

| File | What it is | Read it when |
|---|---|---|
| [`docs/00-foundation-analysis.md`](docs/00-foundation-analysis.md) | PRD audit, 24 risks (R1–R24), competitor baseline, D1–D10, budgets, readiness verdict | You want the "why" behind the plan |
| [`docs/01-feature-spec.md`](docs/01-feature-spec.md) | Prioritized feature catalogue (F-01–F-55, X-01–X-10), MVP cut line, PRD traceability | You want to know what is in and out |
| [`docs/02-phase-plan.md`](docs/02-phase-plan.md) | 17 phases P0–P16, milestones M0–M5, exit gates, review checkpoints C0–C5, estimates | You are sequencing work or approving a phase |
| [`docs/superpowers/plans/2026-12-20-handwriting-core.md`](docs/superpowers/plans/2026-12-20-handwriting-core.md) | Executable TDD plan for the core (skeleton, language seam, schema, canvas, ghost paths, scoring, progress, calibration) | You are starting P0–P7 |
| [`docs/04-quality-gates.md`](docs/04-quality-gates.md) | G0–G9 definitions, current audit against the PRD Definition of Done, test strategy, content QA, a11y and release checklists | You need evidence that something is done |
| [`docs/05-design-system.md`](docs/05-design-system.md) | Design principles, color tokens (light/dark), language accents, typography, motion, components, screen layouts, Compose mapping, QA checklist | You are building any UI |
| [`docs/DECISIONS.md`](docs/DECISIONS.md) | D1–D10 with accept/change boxes, open items, sign-off block | You are ready to unblock implementation |
| [`design/mockups.html`](design/mockups.html) | Interactive static mockups: Home, Practice, Sentence, Story, Progress; light/dark toggle; inline SVG icons; no emoji | You want to see the intended feel |
| [`design/mockups-light.png`](design/mockups-light.png) · [`design/mockups-dark.png`](design/mockups-dark.png) | Rendered captures of the mockups (2010×1090) | You want a quick look without a browser |

### Viewing the mockups

Open `design/mockups.html` in any browser. The moon/sun button toggles light and dark themes; the five 360×780 dp frames scroll horizontally. It is a self-contained file with no network requests.

---

## The plan in one screen

```text
M0 Foundations   P0  decisions + env + repo        ← awaiting your sign-off
                 P1  skeleton + CI (no-network test)
                 P2  design tokens + theme
M1 Core          P3  LanguagePack + content/progress schema
                 P4  Mandarin content pipeline v1
                 P5  drawing canvas
                 P6  ghost renderer + hints
                 P7  scoring engine + calibration   ← the product; G3 gates everything
M2 MVP           P8  character practice loop
                 P9  levels, Home, character browser
                 P10 sentence practice
                 P11 stories
                 P12 review/SRS + progress dashboard
M3 Complete v1   P13 settings, accessibility, export/import, attribution
M4 Trilingual     P14 Japanese pack
                 P15 Korean pack
M5 Release        P16 hardening, QA, release
```

**MVP cut line** (see `docs/01-feature-spec.md` §3): character practice, levels, sentences, three-stage ghost, per-stroke scoring, progress persistence, Mandarin first. Stories, SRS dashboard polish, and Japanese/Korean follow in v1.

---

## Non-negotiables (from the PRD and the quality audit)

- Android, Kotlin, Jetpack Compose; **offline only** — no `INTERNET` permission in the merged manifest, proven by test.
- Personal app: no accounts, monetization, analytics, or ads.
- Per-stroke scoring grades shape, direction, start/end, position, and turn angle; wrong order never advances.
- Every rejection explains itself; no shaming copy, no streak guilt.
- Progress survives restart, upgrade, and language switch; export/import in v1.
- Trilingual from the start of the data model, even if Mandarin ships first.
- 4.5:1 text contrast, 48 dp targets, TalkBack, 200% text scale, reduce-motion.

---

## Environment facts (verified 2026-12-20)

| Item | State |
|---|---|
| System JDK | OpenJDK 25.0.5 — too new for AGP 8.x |
| Portable JDK 21 | `android-tools-portable/jdk-21.0.6+7` (Temurin 21.0.6) |
| Android SDK | `android-tools-portable/android-sdk` — platform 34, build-tools 34.0.0, platform-tools, cmdline-tools; licenses accepted |
| Gradle / AGP | Gradle 8.13 + AGP 8.13.0 in `~/.gradle` caches; no `gradle` on PATH (use a wrapper) |
| Network | Reachable (`dl.google.com` returns 200), so Compose/Room/Hilt dependencies can be fetched |
| Device / emulator | None — instrumented tests cannot run yet |
| Git | This folder is not its own repository; parent home repo only |

**Implication:** the build is no longer blocked on tooling. To start P0: pin JDK 21 and the portable SDK, `git init`, accept D1–D10, and run Task 0 of the core plan.

---

## Open decisions before code (see `docs/DECISIONS.md`)

1. D1–D10 sign-off (scoring, DB split, progress storage, Hangul authoring, story QA, fonts, recall mode, export, Android baseline, own repo).
2. Phase plan and MVP cut line approval.
3. Content licensing verification (Make Me a Hanzi, KanjiVG, HSK/JLPT/TOPIK lists, Tatoeba).
4. A physical Android device or emulator for canvas latency and instrumented tests.

---

## Honest audit summary

- **Only the planning layer is complete.** No gate G1–G9 is green; `docs/04-quality-gates.md` records exactly what evidence each needs.
- **`immpecaple-main` was not available**; its role was filled by `verification-before-completion` + the PRD Definition of Done, and this substitution is stated in both the quality doc and this index.
- **Plannotator's UI was not run**; its review-checkpoint model is encoded in the phase plan instead.
- **Agent-Reach's CLI works through `uv run`** inside `Agent-Reach-main/`; research did not depend on any single backend.
