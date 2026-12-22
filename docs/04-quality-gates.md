# Expectations & Quality Gates

**Note on method:** there is no `immpecaple-main` skill in this workspace (checked `~/.claude/skills`, the project folder, and the skill index). The closest available discipline is Superpowers' `verification-before-completion` plus the PRD's own Definition of Done. This document applies both: every expectation has evidence, and no phase is called done on opinion.

**Rule:** a gate is green only when its command or artifact is shown. "Looks fine" is not evidence.

---

## 1. What "impeccable" means here

1. **It grades like a teacher, not a rubber stamp.** Wrong order and wrong direction are caught; right strokes are not punished for being human.
2. **Every rejection explains itself.** A red flash without a reason is a bug.
3. **It teaches recall, not tracing.** The ghost fades; the learner eventually writes from nothing.
4. **It remembers.** Progress survives restarts, upgrades, reinstalls (via export), and language switches.
5. **It never phones home.** No internet permission, proven by test.
6. **It respects every hand.** Left-handed, stylus, tremor, large text, TalkBack, reduced motion.
7. **It is fast enough to feel like ink.** 60 fps canvas, no scoring hitch, no cold-start wait.
8. **It is honest about content.** Licenses listed, sources cited, stories reviewed by a human.
9. **It is calm.** No streak guilt, no red alarms, no gamified noise.
10. **It can be rebuilt.** One command produces the database; one command runs the tests.

---

## 2. Gate definitions

### G0 — Plan and decisions (before code)

| Evidence | Command / artifact |
|---|---|
| D1–D10 answered | `docs/DECISIONS.md`, no open items |
| Phase plan approved | `docs/02-phase-plan.md` approval block checked |
| Environment proven | `./gradlew --version` on JDK 21 (portable Temurin 21 at `android-tools-portable/jdk-21.0.6+7`); hello-world installs |
| Scope frozen | `docs/01-feature-spec.md` MVP cut line agreed |

**Status now: GREEN** — decisions D1–D10 accepted (see `docs/DECISIONS.md`, including recorded deviations), repo initialized (commits `959c52f`, `3b19a0f`, app milestone), environment proven: `./gradlew :app:assembleDebug` succeeds on the portable JDK 21.

---

### G1 — Build and architecture integrity

| Check | Pass condition | How |
|---|---|---|
| Clean build | `assembleDebug` from clean checkout | Verified: `./gradlew :app:assembleDebug` → BUILD SUCCESSFUL (APK ~12 MB) |
| Domain purity | no `android.*` imports in `:domain` | `ArchitectureTest` (green, 75 app tests total) |
| No network | `INTERNET` absent from merged manifest | `ArchitectureTest` + merged manifest inspected: only the tool-generated `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, no `INTERNET`/`ACCESS_NETWORK_STATE` |
| No hard-coded colors | zero color literals outside `ui/theme` | `ArchitectureTest.raw colors are defined only in Palette kt` (green) |
| Reproducible content | pipeline succeeds with pinned inputs | `python3 -m unittest discover -s tools/pipeline/tests` → 23 tests OK (includes golden-fixture freshness/schema) |

**Status now: GREEN** — all checks above shown green on 2026-12-22.

---

### G2 — Content integrity

| Check | Pass condition |
|---|---|
| Character count | ≥ 1,000 Mandarin; full target sets for ja/ko |
| Level coverage | every level has characters + words + sentences; advanced levels have ≥ 3 stories |
| Stroke data | 100% of shipped target characters have ≥ 1 parseable stroke; 0 zero-stroke rows |
| Referential integrity | 0 orphans in `WordCharacter`, sentence/story level FKs |
| Coverage | ≥ 80% token coverage vs pinned corpus, both reported |
| Size | DB and APK within budgets (60 MB / 140 MB) |
| Licenses | every source has URL, license, attribution text, decision |
| Story QA | vocabulary-level check passes 100%; human spot-check sample per level signed |
| Reading aids | pinyin/furigana/romanization present for 100% of sentences and stories |

**Status now: YELLOW** — pipeline, schema, and integrity tests exist, and the Mandarin pack now covers the **old HSK 1–4 character and word lists**: 4 levels (`HSK 1`–`HSK 4`), **1,072 characters** (the 37 starter characters with their original IDs plus 1,035 new characters), **1,210 words**, **21 sentences**, and **2 stories** (one each at `zh-hsk3` and `zh-hsk4`, both marked pending review). Every Mandarin level has characters, words, and sentences; `zh-hsk3`/`zh-hsk4` are advanced and each has one story (the gate asks for ≥3). Japanese remains 20 characters (10 kana + 10 N5) and Korean 18 characters; both have words/sentences but no stories. Reading aids are present on all shipped characters, sentences, and stories. `zh.json` is ~4.9 MB and the debug APK ~12 MB, within budget. Attribution for what ships — Make Me a Hanzi / Arphic (stroke medians), `drkameleon/complete-hsk-vocabulary` at pinned commit `7ac65bf1a6387d35f1ade478906172a19311c7f9` with CC-CEDICT-derived definitions (CC BY-SA 4.0), Unihan 16.0.0 (Unicode License v3), and hand-authored kana/jamo — is in `app/src/main/assets/ATTRIBUTION.txt`, shown in-app, with license texts (`ARPHICPL.TXT`, `CC-BY-SA-4.0.txt`, `UNICODE-LICENSE.txt`) shipped. Still **not met**: HSK 5–6 (old HSK 1–6 is 4,991 words / 2,632 characters), full JLPT/TOPIK sets, curated sentence/story coverage across every level, the ≥3-stories-per-advanced-level target, human story spot-checks, a pinned-corpus 80% token-coverage report, and ja/ko stories.

---

### G3 — Scoring quality

| Check | Pass condition |
|---|---|
| Golden corpus | ≥ 20 characters × 5 variants |
| Accuracy | ≥ 95% correct classification |
| False accepts | ≤ 5% (bad stroke scored correct) |
| False rejects | ≤ 10% (good stroke scored wrong) |
| Determinism | identical inputs → identical scores across 100 runs |
| Latency | ≤ 5 ms per stroke, off the main thread |
| Explainability | 100% of rejections carry a reason + hint |
| Calibration | offset device corrected; scores match calibrated baseline |
| Order | wrong-order stroke never advances the index |
| Character score | equals weighted mean; matches manual calculation on 20 cases |

**Status now: YELLOW** — the engine is implemented and unit-tested (`PracticeEngineTest`, `StrokeClassifierTest`, `DtwTest`, `CharacterScorerTest`, `ScoreStrokeTest`, `PathGeometryTest`): deterministic DTW scoring, order enforcement (wrong order never advances), and every rejection carries a reason + hint. **Task 10 golden corpus is in place** (`tools/fixtures/characters/`, 20 characters × 5 variants = 400 stroke comparisons, generated deterministically by `tools/fixtures/generate_golden.py`; `ScoringGoldenTest` is the gate):

| Variant | Accepted | Rejected |
|---|---|---|
| correct | 80 | 0 |
| reversed | 0 | 80 |
| offset | 0 | 80 |
| wrong_start | 2 | 78 |
| wrong_shape | 5 | 75 |

Accuracy **0.9825** (≥ 0.95), false-accept **0.0219** (≤ 0.05), false-reject **0.0000** (≤ 0.10); all rejections carry a reason and hint (reasons: wrong-direction 80, wrong-position 148, wrong-start 70, wrong-shape 15); deterministic across 100 repeated runs. Tuning was limited to `ScoringConfig`: NORMAL `shapeSigma` 0.10 → 0.05, `endpointSigma`/`positionSigma` 0.12 → 0.07, `turnSigma` 0.6 → 0.45, `passThreshold` stays 72; FORGIVING/STRICT presets still bracket NORMAL. **Caveats:** the corpus is *synthetic* (simulated human-like perturbations of the shipped medians; no device existed to record real traces) — it is a regression baseline, not a substitute for recorded handwriting. Per-stroke latency on device (≤ 5 ms budget) and device-level calibration remain unmeasured.

**This gate is the product.** Real recorded traces should be added as extra variants (never replacing the synthetic baseline) as soon as a device is available.

---

### G4 — UX and accessibility

| Check | Pass condition |
|---|---|
| Contrast | ≥ 4.5:1 for all text pairs, both themes (automated) |
| Touch targets | ≥ 48dp, ≥ 8dp gaps |
| Text scale | all screens usable at 200%, no clipping/overlap |
| TalkBack | every control labeled; assist mode completes a character |
| Reduce motion | hints/transitions disabled; no information lost |
| Color independence | correct/wrong also conveyed by icon/haptic/text |
| Focus order | logical, visible ring on every control (keyboard/switch) |
| Canvas | works with stylus and finger; left-hand layout available |
| Empty/loading/error | every screen has all three; no dead ends |
| Navigation | back never loses work silently; mid-session switch is explicit |

**Status now: YELLOW** — full UI implemented to the design system: contrast proven by `ContrastTest` (4.5:1 on every palette pair, both themes), 48dp-min interactive controls, TalkBack labels on all icon buttons/canvas/charts, reduce-motion honored in-app and via system animator-scale observation, 100–200% text scale setting, left-handed toolbar mirror, assist mode with explicit Accept action (never auto-passes), haptic + visual (not color-only) stroke feedback. **None of this is verified on a real device with TalkBack enabled** — no device/emulator exists here.

---

### G5 — Performance

| Metric | Budget | Method |
|---|---|---|
| Cold start to Home | ≤ 1.5 s | Macrobenchmark, mid device |
| Canvas frame time | ≤ 16.6 ms (60 fps) | Frame timing while drawing |
| Character load | ≤ 100 ms | Trace/benchmark |
| Stroke score | ≤ 5 ms | JMH or measured loop |
| List scroll | no jank > 1% frames | Macrobenchmark |
| DB open | ≤ 300 ms | Trace |
| APK | ≤ 60 MB one language / ≤ 140 MB all | Build output |
| Memory | no growth after 30-min session | Profiler |

**Status now: RED** — no device or emulator available, so none of the budgets (cold start, frame time, DB open) have been measured. APK size is 12 MB, far under the 60 MB budget.

---

### G6 — Offline and privacy

| Check | Pass condition |
|---|---|
| Airplane mode | full flow: level → practice → score → review → export |
| Manifest | no `INTERNET`, no analytics SDK, no ad SDK |
| Network calls | zero (grep + proxy capture) |
| Permissions | only what is needed; storage via SAF, no broad storage permission |
| Data leaving device | none |

**Status now: YELLOW (static evidence only)** — merged manifest contains no `INTERNET`/`ACCESS_NETWORK_STATE`/analytics permission; `ArchitectureTest` forbids `java.net.*`, OkHttp, Retrofit, `HttpURLConnection`, and `WebView` in all app sources; storage access uses SAF (`CreateDocument`/`OpenDocument`) with no storage permission. The **airplane-mode end-to-end recording still requires a device**.

---

### G7 — Data safety

| Check | Pass condition |
|---|---|
| Restart | progress identical after force-stop |
| Process death | returns to same character/index or safely to level |
| Upgrade | content DB replace preserves progress by stable IDs |
| Export/import | round-trip semantic equality; bad schema rejected with message |
| Reset | current language only; two-step confirm |
| Snapshot | auto snapshot before migration; restore works |
| Corruption | invalid progress DB → recover to empty without crash, offer snapshot |

**Status now: YELLOW** — schema implemented (`SQLiteOpenHelper` + `SharedPreferences`), tested via `ProgressTransferTest`: export/import round-trip semantic equality, older archives never roll back progress, bad JSON rejected with a message, reset scoped to one language with confirm dialog. **Force-stop/process-death/upgrade rehearsals require a device.**

---

### G8 — Trilingual parity

| Check | zh | ja | ko |
|---|---|---|---|
| Level 0 / script basics | n/a | kana 46+46 | jamo 40 |
| Levels complete | HSK | JLPT | TOPIK |
| Stroke data distinct | ✓ | ✓ (KanjiVG) | authored |
| Reading aid | pinyin | furigana + romaji | RR |
| Stories per advanced level | ✓ | ✓ | ✓ |
| Font bundled + subset | Noto SC | Noto JP | Noto KR |
| Accent + isolation | ✓ | ✓ | ✓ |
| Same gates G1–G7 | ✓ | ✓ | ✓ |

**Status now: YELLOW** — the data model, scoring, persistence, settings, and UI are trilingual with per-language accents and isolated progress (zh/ja/ko each have levels, words, sentences; zh now has HSK 1–4 with 1,072 characters). Stroke data is distinct per language (zh medians; ja kana hand-authored + shared kanji with separate IDs; ko authored jamo). Reading aids present for all shipped content. **Missing:** full HSK 5–6, JLPT/TOPIK sets, ja/ko stories, bundled per-language fonts (system Noto fallback is used), and the same depth of content as Mandarin.

---

### G9 — Release readiness

- [ ] All G0–G8 green, with artifacts attached.
- [ ] Clean install on a physical API 26 device and a modern device.
- [ ] 30-minute randomized session: no crash, no ANR, no lost progress.
- [ ] Content spot-check signed per level per language.
- [ ] `ATTRIBUTIONS.md` complete and shown in-app.
- [ ] Version code/name strategy documented; signing key backed up.
- [ ] Known limitations written down (not hidden).

---

## 3. Current audit against the PRD Definition of Done

| PRD DoD clause | Evidence required | Current status |
|---|---|---|
| All target characters render and score correctly | G2 + G3 reports | **Partially met** — all 1,072 shipped Mandarin characters render and score via a tested engine; the synthetic golden corpus meets the accuracy/false-accept/false-reject targets; HSK 5–6 and full JLPT/TOPIK sets are not shipped and recorded human traces are still absent |
| Works in airplane mode with no internet permission | G6 | **Met statically** — manifest + code grep evidence; on-device recording pending |
| Progress survives close/reopen | G7 | **Met by design + unit tests**; on-device rehearsal pending |
| Each level has characters, words, sentences | G2 | **Met for Mandarin HSK 1–4** (and every shipped ja/ko level except the kana basics level, which has no words/sentences by design) |
| Advanced levels have stories | G2 | **Partially met** — `zh-hsk3` and `zh-hsk4` each have 1 story (both pending review; gate asks for ≥3); ja/ko have no advanced levels yet |
| Stories pass human spot-check | signed QA sheet | **Not met** — both stories are labeled pending review in-app |
| Same checks for Japanese and Korean | G8 | **Partially met** — same code paths, starter preview content only |

As of 2026-12-22 the runnable build (v0.1.0) has 75 app unit tests, 78 domain unit tests, 23 pipeline tests, all green; `assembleDebug` green. Task 10's synthetic golden corpus (20 characters × 5 variants) is in place and meets the accuracy / false-accept / false-reject targets (G3 corpus gates green, with synthetic-corpus and on-device caveats). The Mandarin pack now covers old HSK 1–4 (1,072 characters, 1,210 words, 21 sentences, 2 stories) with existing starter IDs preserved. The remaining gaps are HSK 5–6, full JLPT/TOPIK content and ja/ko stories, story human review, a pinned-corpus coverage report, recorded human traces and on-device scoring latency (G3), and every on-device check (G4/G5/G6/G7/G9) — blocked on content authoring/review and the absence of a device or emulator.

---

## 4. Test strategy

```text
        manual device / content review
      ───────────────────────────────
       instrumented: Room, manifest, Compose, SAF
     ───────────────────────────────────────────
      golden fixtures: scoring corpus, ghost images
    ──────────────────────────────────────────────
     JVM unit: resampler, DTW, classifier, mastery, SRS, ids
   ────────────────────────────────────────────────
    pipeline pytest: normalize, integrity, coverage, licenses
```

Rules:
- Every scoring change updates the fixture report in the PR/commit message.
- Every schema change ships a migration test.
- Every bug fix adds a regression test that fails before the fix.
- No snapshot tests of prose; only behavior and pixels that matter.
- Tests never touch a real device's progress DB; use temp files.

---

## 5. Content QA protocol

1. **Automated:** vocabulary-level guard, stroke parse, FK integrity, reading-aid presence, duplicate detection.
2. **Sampled human review:** 10 characters + 5 sentences + 1 story per level; native/advanced speaker marks pinyin, meaning, translation, naturalness.
3. **Record:** reviewer initials, date, level, sample IDs, issues found, resolution.
4. **Block release** on any meaning/translation error in the sample; on pinyin tone errors above 1%.
5. **Story guard:** reject any story using a character outside the cumulative level set.

---

## 6. Accessibility audit script (manual, per release)

1. Enable TalkBack; traverse Home → Level → Practice → Score → Settings. No unlabeled control; canvas announces "drawing area, double-tap for assist mode".
2. Set font scale 200%; check every screen for clipping, especially toolbars and score sheets.
3. Enable "Remove animations"; confirm hints appear instantly and no transition depends on motion.
4. Enable high contrast / bold text; confirm ghost vs ink vs grid remain distinct.
5. Use left-hand mode; confirm primary actions are reachable.
6. Use a stylus; confirm palm rejection does not eat intentional strokes.
7. Simulate tremor (assist mode + forgiving): confirm a character can be completed without auto-passing wrong strokes.

---

## 7. Release checklist (copy into the release PR)

```markdown
- [ ] G0 decisions signed
- [ ] G1 build + domain purity + no-network test green
- [ ] G2 integrity/coverage/license report attached
- [ ] G3 scoring matrix attached (accuracy/FA/FR)
- [ ] G4 contrast + TalkBack + 200% + reduce-motion evidence
- [ ] G5 perf numbers vs budgets
- [ ] G6 airplane-mode recording
- [ ] G7 export/import + upgrade rehearsal
- [ ] G8 trilingual matrix
- [ ] G9 clean-device install + 30-min session
- [ ] ATTRIBUTIONS.md in app
- [ ] Known limitations documented
```

---

## 8. Definition of "impeccable" for this project

Not "no bugs". It is: **the evidence exists for every claim, the failures are explained to the user, and the data can be rebuilt and backed up.** If a future change cannot produce evidence, it is not done.
