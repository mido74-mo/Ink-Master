# Handoff — Ink Master v0.3.0 work

Last updated: Phase 2 complete (awaiting next instruction: Phase 3 or other phases).

## Current state
- Base commit: `5f61b48` (v0.2.0 release).
- Working tree has **uncommitted Phase 1–2 changes** (do not commit until user asks):
  - `tools/pipeline/manual_data.py` — fixed Korean jamo templates + Revised Romanization engine with pronunciation-change rules.
  - `tools/pipeline/tests/test_pipeline.py` — added jamo/derived/circle and Phase 2 romanization tests (52 pipeline tests total).
  - `tools/pipeline/build_content.py`, `tools/pipeline/authored_ko.py` — updated attribution wording for RR rules.
  - `app/src/main/assets/content/ko.json`, `app/src/main/assets/ATTRIBUTION.txt` — regenerated from source.
  - `docs/04-quality-gates.md`, `docs/06-content-coverage.md`, `docs/DECISIONS.md`, `PROJECT.md` — updated Korean romanisation wording.
  - `tools/pipeline/render_korean.py` — new renderer for visual checks (untracked).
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

## Left — Phases 3–6 (not started)
- Phase 3: Chinese readings/meanings (common words, ~171 surname/variant glosses, single-char readings).
- Phase 4: IO loading for ContentRepository + signed release build with R8 (never commit keystore/passwords; warn reinstall wipes data, allowBackup=false).
- Phase 5: content gaps (zh sentences, missing words, Korean syllable meanings, ja kana readings, unreviewed story labels).
- Phase 6: features (audio, search, reminders, listen-and-write) — ask user before each.
- Also from v0.3.0 request: add "Mohamed yahia" as developer at bottom of Settings page (not done yet).

## Failed / known gaps
- No device/emulator for on-device checks.
- Story human review still outstanding (do not self-mark reviewed).
- Font subsets deferred; no pinned everyday-text corpus.
