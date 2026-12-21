# Decisions Log

**Status:** proposed — awaiting user sign-off
**Date:** 2026-12-20
**Source:** `docs/00-foundation-analysis.md` §5

Each decision below is the recommended answer from the foundation analysis. Mark one box per row (`[x]` accept, `[~]` change) before Phase 0 starts. Changing a decision means updating the linked docs before code is written.

| ID | Decision | Recommended answer | Status |
|---|---|---|---|
| D1 | Scoring algorithm | 32-point arc-length resample + DTW (Sakoe–Chiba window 4) + direction / turn-angle / start / end / mean-position sub-scores, weighted mean; Normal threshold 72. | [ ] accept · [ ] change |
| D2 | Content DB split | One read-only prebuilt DB per language from day one (`zh.db`, `ja.db`, `ko.db`). | [ ] accept · [ ] change |
| D3 | Progress storage | Separate writable `progress.db` keyed by stable deterministic content IDs; never joined by rowid. | [ ] accept · [ ] change |
| D4 | Hangul source | Manually author 40 jamo stroke paths + composition rules; do not depend on a nonexistent public dataset. | [ ] accept · [ ] change |
| D5 | Story pipeline | Human-reviewed batch; automated cumulative-vocabulary check; store reviewer initials + date per story. | [ ] accept · [ ] change |
| D6 | Font strategy | One bundled Noto Sans per language (SC/JP/KR), subset to used codepoints at build time; Latin from the same file. | [ ] accept · [ ] change |
| D7 | Recall mode in v1 | Yes — three-stage ghost (full / faint / hidden) is core, not a stretch goal. | [ ] accept · [ ] change |
| D8 | Backup in v1 | Yes — versioned JSON export/import (SAF) before any real use. | [ ] accept · [ ] change |
| D9 | Android baseline | minSdk 26, target/compile 34 (installed SDK) or 35 if installed, JDK 21 toolchain, AGP 8.x, Kotlin 2.x, current stable Compose BOM. | [ ] accept · [ ] change |
| D10 | Project repo | Make this folder its own git repository before Phase 1; ignore skill checkouts, toolchain folders, generated DBs, keys. | [ ] accept · [ ] change |

## Open items that are not decisions

These block specific phases, not the whole plan; each has an owner action in `docs/02-phase-plan.md`.

| Item | Blocks | Resolution path |
|---|---|---|
| Content licenses (Make Me a Hanzi, KanjiVG, HSK/JLPT/TOPIK lists, Tatoeba) | P9–P12 | Verify each license, record URL + attribution in `docs/ATTRIBUTIONS.md`; drop any source that cannot be verified. |
| Story authorship per level | P11–P12 | Write or commission short original stories; run vocabulary guard; human review per D5. |
| Furigana / ruby data format | P6, P11 | Store readings as structured tokens (base + reading) in the content schema; confirm with a 20-sentence prototype before P11. |
| Device/emulator for instrumented tests | G1, G3, G5 | Use a physical API 26+ device or create AVDs via the portable SDK's `avdmanager`. |

## Sign-off

- [ ] Decisions D1–D10 accepted (or amended above)
- [ ] Phase plan `docs/02-phase-plan.md` approved
- [ ] MVP cut line in `docs/01-feature-spec.md` agreed

Signed: ______________________  Date: ____________
