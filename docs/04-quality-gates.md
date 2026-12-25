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
| Clean build | `assembleDebug` from clean checkout | Verified: `./gradlew :app:assembleDebug :app:assembleRelease` → BUILD SUCCESSFUL (debug APK 17 MB; unsigned release APK 5.7 MB with R8 + resource shrinking) |
| Domain purity | no `android.*` imports in `:domain` | `ArchitectureTest` (green; 99 app + 85 domain = 184 JVM tests total; pure-file guards include `SpeechContent.kt` and `ReminderTime.kt`) |
| No network | `INTERNET` absent from merged manifest | `ArchitectureTest` exact allowlist + APK `aapt` inspection: only `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` (plus AndroidX's signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`); no `INTERNET`/`ACCESS_NETWORK_STATE`/analytics |
| No hard-coded colors | zero color literals outside `ui/theme` | `ArchitectureTest.raw colors are defined only in Palette kt` (green) |
| Reproducible content | pipeline succeeds with pinned inputs | `python3 -m unittest discover -s tools/pipeline/tests` → 64 tests OK (includes golden-fixture freshness/schema) |

**Status now: GREEN** — all checks above shown green on 2026-12-25; version `versionCode 3` / `versionName "0.3.0"` (APK badging verified).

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

**Status now: YELLOW** — pipeline, schema, and integrity tests exist; 64 pipeline tests + all shipped-asset checks are green (`docs/06-content-coverage.md` auto-generated). The v0.3.0 content build is complete:

| Language | Levels | Characters | Words | Sentences | Stories |
|---|---|---:|---:|---:|---:|
| Mandarin (zh) | HSK 1–6 | 2,632 | 5,007 | 106 | 12 |
| Japanese (ja) | kana + JLPT N5–N1 | 2,775 | 8,336 | 9,604 | 9 |
| Korean (ko) | Hangul + TOPIK 1–6 | 1,127 | 5,699 | 5,784 | 6 |

Every level has characters, words, and sentences; advanced levels each have exactly 3 stories (12 zh / 9 ja / 6 ko), all flagged unreviewed (`reviewedBy`/`reviewedOn` null), with the in-app “Unreviewed” badge and story-reader warning. Every packaged practice character appears in at least one packaged word (100% word coverage in all three languages). Reading aids are present on 100% of sentences and stories: pinyin (zh), kana (ja — Unihan romaji converted to kana at build time, no romaji remains), algorithmic Revised Romanization with pronunciation-change rules (ko; not a hand-checked dictionary). Every Korean syllable has a context-derived or jamo-decomposition meaning; no placeholder meanings remain. Stroke data is distinct per language (zh medians; ja KanjiVG; ko authored jamo/syllable composer). Content assets total ~19 MB; the debug APK is 17 MB and the unsigned release APK is 5.7 MB — within the 60 MB / 140 MB budget. Attribution covers all sources and describes the kana conversion and Korean syllable-meaning derivation (Make Me a Hanzi/Arphic; `drkameleon/complete-hsk-vocabulary` pinned `7ac65bf1a6387d35f1ade478906172a19311c7f9` with CC-CEDICT-derived definitions under CC BY-SA 4.0; Unihan 16.0.0 under Unicode License v3; OpenJLPT at `0d1d3410bec90bd4098a7c72de820543cb4f707c` under CC BY-SA 4.0 with EDRDG/Tatoeba notices; KanjiVG `r20260714` under CC BY-SA 3.0; PZDA at `261e8ae808b743c64a29f43ec91d586ea655a4c6` under MIT/NIKL-KOGL Type 1). License texts ship in app assets; no new third-party sources were added in Phases 5–6.

Still **not met**: human story spot-check (all 27 stories unreviewed — a human teacher must sign off); a pinned everyday-text corpus for the ~80% everyday-text coverage target is not bundled (reported honestly in `docs/06-content-coverage.md`); on-device checks (G4/G5/G7) require a device/emulator which is not available; bundled font subsets are deferred (system Noto CJK fallback).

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

**Status now: YELLOW** — full UI implemented to the design system: contrast proven by `ContrastTest` (4.5:1 on every palette pair, both themes), 48dp-min interactive controls, TalkBack labels on all icon buttons/canvas/charts, reduce-motion honored in-app and via system animator-scale observation, 100–200% text scale setting, left-handed toolbar mirror, assist mode with explicit Accept action (never auto-passes), haptic + visual (not color-only) stroke feedback. Loading/error/retry screens exist for content and attribution. v0.3.0 adds: search screen with results/empty states, speech buttons with content descriptions (practice, sentence, level detail, story, search), listen-and-write mode that hides the target glyph/reading/meaning until completion and omits the glyph from the TalkBack canvas description, and reminder controls with a foreground permission notice. **None of this is verified on a real device with TalkBack enabled** — no device/emulator exists here.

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

**Status now: YELLOW** — no device or emulator available, so cold start, frame time, and DB open are unmeasured. APK size is **17 MB** debug / **5.7 MB** unsigned release, far under the 60 MB budget; total content assets are 19 MB, within the 140 MB all-languages budget. **Offline search latency** is measured on the JVM against the shipped Japanese bundle in `ContentSearchLatencyTest`: 20,724 rows indexed, warm queries over glyph, reading, word, sentence, story title, story paragraph and meaning complete in 3–4 ms (worst 4 ms), well under the 100 ms F-23 budget. This is a JVM measurement, not a low-end-device frame trace.

**JMH/on-device metrics still pending** — cold start, canvas frame time, list scroll and memory require a device/emulator.

---

### G6 — Offline and privacy

| Check | Pass condition |
|---|---|
| Airplane mode | full flow: level → practice → score → review → export |
| Manifest | no `INTERNET`, no analytics SDK, no ad SDK |
| Network calls | zero (grep + proxy capture) |
| Permissions | only what is needed; storage via SAF, no broad storage permission |
| Data leaving device | none |

**Status now: YELLOW (static evidence only)** — source manifest requests only `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` (both for optional local practice reminders; `ArchitectureTest` enforces the exact allowlist), and APK inspection confirms no `INTERNET`/`ACCESS_NETWORK_STATE`/analytics permission; `ArchitectureTest` forbids `java.net.*`, OkHttp, Retrofit, `HttpURLConnection`, and `WebView` in all app sources; storage access uses SAF (`CreateDocument`/`OpenDocument`) with no storage permission. TTS uses the platform `TextToSpeech` engine, preferring installed offline voices (`!Voice.isNetworkConnectionRequired`), and the app itself has no network permission; Settings states honestly that audio depends on the device's TTS engine if no offline voice is installed. Reminder alarms/notifications are fully local. The **airplane-mode end-to-end recording still requires a device**.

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

**Status now: YELLOW** — schema implemented (`SQLiteOpenHelper` + `SharedPreferences`), tested via `ProgressTransferTest`/`ProgressCodecTest`: export/import round-trip semantic equality at `appVersion "0.3.0"`, older archives never roll back progress, newer records replace older ones, bad JSON rejected with a message, content IDs/order preserved across Phase 5 regeneration, reset scoped to one language with confirm dialog, reminder settings persisted locally. **Force-stop/process-death/upgrade rehearsals require a device.**

---

### G8 — Trilingual parity

| Check | zh | ja | ko |
|---|---|---|---|
| Level 0 / script basics | n/a | kana 46+46 | jamo 40 |
| Levels complete | HSK | JLPT | TOPIK |
| Stroke data distinct | ✓ | ✓ (KanjiVG) | authored |
| Reading aid | pinyin | kana (no romaji) | RR (rules-based) |
| Stories per advanced level | ✓ | ✓ | ✓ |
| Search / read-aloud / reminders / listen-and-write | ✓ | ✓ | ✓ |
| Font bundled + subset | Noto SC | Noto JP | Noto KR |
| Accent + isolation | ✓ | ✓ | ✓ |
| Same gates G1–G7 | ✓ | ✓ | ✓ |

**Status now: YELLOW** — full trilingual data model with per-language accents and isolated progress. All three languages ship complete level ladders: zh HSK 1–6 (2,632 chars / 5,007 words / 106 sentences / 12 stories), ja kana + JLPT N5–N1 (2,775 chars / 8,336 words / 9,604 sentences / 9 stories), ko Hangul + TOPIK 1–6 (1,127 chars / 5,699 words / 5,784 sentences / 6 stories). Stroke data is distinct per language. Reading aids present for all shipped content (zh pinyin; ja kana for every character, sentence and story; ko algorithmic Revised Romanization for words, sentences and stories). Search, TTS read-aloud, local reminders and listen-and-write practice work across all three languages through shared code. **Missing:** human story review (all 27 unreviewed), bundled per-language fonts (system Noto CJK fallback), Korean TOPIK levels are NIKL-grade estimates not official TOPIK, Korean romanisation is an algorithmic engine with pronunciation-change rules (not a hand-checked pronunciation dictionary; tensification is not written and lexical exceptions are not covered), and no audio/TTS behavior has been exercised on a device.

---

### G9 — Release readiness

- [ ] All G0–G8 green, with artifacts attached.
- [ ] Clean install on a physical API 26 device and a modern device.
- [ ] 30-minute randomized session: no crash, no ANR, no lost progress.
- [ ] Content spot-check signed per level per language.
- [ ] `ATTRIBUTIONS.md` complete and shown in-app.
- [ ] Version code/name strategy documented; signing key backed up.
- [ ] Known limitations written down (not hidden).

**Status now: YELLOW** — v0.3.0 code, `versionCode 3`/`versionName "0.3.0"`, export `appVersion "0.3.0"`, Settings version/TTS note/“Developed by Mohamed yahia” credit, and release R8/signing flow are in place and covered by tests; debug and unsigned release APKs build and inspect cleanly. All checklist items requiring a physical device, human content sign-off, or off-repo signing-key backup remain open.

---

## 3. Current audit against the PRD Definition of Done

| PRD DoD clause | Evidence required | Current status |
|---|---|---|
| All target characters render and score correctly | G2 + G3 reports | **Met for shipped content** — 2,632 zh / 2,775 ja / 1,127 ko characters render and score via the tested engine; the synthetic golden corpus meets accuracy/false-accept/false-reject targets; full HSK 5–6 / JLPT / TOPIK sets are now shipped. Recorded human traces remain absent (synthetic corpus only). |
| Works in airplane mode with no internet permission | G6 | **Met statically** — manifest + code grep evidence; on-device recording pending |
| Progress survives close/reopen | G7 | **Met by design + unit tests**; on-device rehearsal pending |
| Each level has characters, words, sentences | G2 | **Met** for all levels in all three languages (every zh/ja/ko level has non-empty characters, words, sentences) |
| Advanced levels have stories | G2 | **Met** — 12 zh (HSK 3–6), 9 ja (N3–N1), 6 ko (TOPIK 3–4/5–6), ≥3 per advanced level |
| Stories pass human spot-check | signed QA sheet | **Not met** — all 27 stories keep `reviewedBy`/`reviewedOn` null; pending human teacher sign-off |
| Same checks for Japanese and Korean | G8 | **Met** — same code paths, full content for all three languages |

As of 2026-12-25 the v0.3.0 build has **99 app unit tests + 85 domain unit tests = 184 JVM tests**, plus **64 pipeline tests**, all green; 20 golden fixtures current; `assembleDebug` and `assembleRelease` green (debug APK 17 MB, unsigned release APK 5.7 MB; `aapt` confirms `versionCode 3`/`versionName 0.3.0`, `allowBackup=false`, permissions limited to `POST_NOTIFICATIONS` + `RECEIVE_BOOT_COMPLETED` and no network permission). Task 10's synthetic golden corpus (20 characters × 5 variants) meets accuracy / false-accept / false-reject targets (G3 corpus gates green, with synthetic-corpus and on-device caveats). Phase 5 content is shipped for all three languages (zh HSK 1–6, ja kana + JLPT N5–N1, ko Hangul + TOPIK 1–6; zh 106 sentences, ja 8,336 words, ko 5,699 words; 100% word coverage and 100% reading aids). Phase 6 features are implemented and unit-tested: offline search (JVM latency 3–4 ms over 20,724 shipped ja rows), on-device TTS read-aloud (offline-voice preference, no network permission), local review reminders (settings, inexact alarm, notification receiver, boot receiver, runtime notification permission), and listen-and-write mode. The remaining gaps are human story spot-check (all 27 stories unreviewed), a pinned everyday-text corpus for the ~80% everyday-text target, recorded human traces and on-device scoring latency (G3), bundled font subsets (D6 deferred), and every on-device check (G4/G5/G6/G7/G9: TTS/notification runtime behavior, airplane-mode flow, force-stop/upgrade rehearsal, clean install) — blocked on content review and the absence of a device or emulator.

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
