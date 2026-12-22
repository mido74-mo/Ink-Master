# Design System — Ink Master

**Concept:** *Ink on paper.* A quiet practice desk: warm paper, dark ink, one seal-red accent, and a grid that disappears when you stop needing it. The writing canvas is the hero; every other element steps back.

**Reference:** UI UX Pro Max (`colors.csv` → "Notes & Writing App"; `styles.csv` → Minimalism & Swiss; `typography.csv` → Noto CJK; `ux-guidelines.csv` → touch/focus/loading). The generated claymorphism recommendation was rejected because it conflicts with the PRD's "clean, calm, minimal" brief and with an adult personal practice app.

**Platform:** Android, Jetpack Compose, Material 3. Tokens below are the source of truth; Compose theme mirrors them 1:1.

---

## 1. Design principles

1. **The character is the interface.** At least 55% of the practice screen is canvas. Chrome never competes with ink.
2. **Calm, not cute.** No mascots, badges, confetti, or exclamation marks. Progress is shown, not celebrated loudly.
3. **Explain, don't scold.** A wrong stroke says what to do next. Red is information, not punishment.
4. **One accent per language.** The user always knows which script they are in without reading a label.
5. **Disappear the scaffolding.** Grid, ghost, and hints fade as mastery rises. The goal is an empty page.
6. **Accessible by construction.** 48dp targets, 4.5:1 text, non-color feedback, reduce-motion from day one.

---

## 2. Color

### 2.1 Core palette — light ("Paper")

| Token | Hex | Use | Contrast on paper |
|---|---|---|---|
| `paper` | `#FAF7F0` | App background | — |
| `surface` | `#FFFFFF` | Cards, sheets, canvas | — |
| `surfaceSunken` | `#F2EDE3` | Inputs, inset areas | — |
| `ink` | `#1C1917` | Primary text, user stroke | 16.4:1 |
| `inkSecondary` | `#57534E` | Secondary text | 7.3:1 |
| `inkMuted` | `#6B655D` | Captions, metadata | 5.2:1 |
| `border` | `#E4DDD0` | Hairlines, card edges | — |
| `borderStrong` | `#CFC6B6` | Focused/selected edges | — |
| `accent` | `#B45309` | Primary action, progress | 5.1:1 |
| `accentSoft` | `#FBEBD7` | Accent-tinted surfaces | — |
| `success` | `#15803D` | Correct stroke, mastery | 4.9:1 |
| `successSoft` | `#E7F3EA` | Success surface | — |
| `danger` | `#B91C1C` | Wrong stroke, destructive | 6.2:1 |
| `dangerSoft` | `#FBE9E9` | Error surface | — |
| `focus` | `#1D4ED8` | Focus ring | 7.2:1 |

Canvas-specific:
| Token | Value | Use |
|---|---|---|
| `ghostFull` | `ink` @ 12% | Full ghost stage |
| `ghostFaint` | `ink` @ 7% | Faint stage |
| `gridLine` | `#D8D0C1` @ 55% | 米/田 grid |
| `gridCenter` | `#C9BFAE` @ 45% | Center cross |
| `userInk` | `#1C1917` | Finger/stylus stroke |
| `strokeCorrect` | `#15803D` | Passed stroke (holds 400 ms) |
| `strokeWrong` | `#B91C1C` | Failed stroke (flash 350 ms, then clear) |
| `hint` | `#B45309` @ 70% | Animated next stroke |

### 2.2 Core palette — dark ("Night desk")

| Token | Hex | Use | Contrast on night |
|---|---|---|---|
| `paper` | `#12100E` | Background | — |
| `surface` | `#1C1917` | Cards, canvas | — |
| `surfaceSunken` | `#26221E` | Inputs | — |
| `ink` | `#F5F1E8` | Primary text, user stroke | 15.1:1 |
| `inkSecondary` | `#C4BDB2` | Secondary text | 9.8:1 |
| `inkMuted` | `#A8A29E` | Captions | 7.0:1 |
| `border` | `#332E28` | Hairlines | — |
| `borderStrong` | `#4A443C` | Selected edges | — |
| `accent` | `#FBBF24` | Primary action | 10.9:1 |
| `accentSoft` | `#3A2A12` | Accent surface | — |
| `success` | `#4ADE80` | Correct | 10.4:1 |
| `successSoft` | `#12291A` | Success surface | — |
| `danger` | `#F87171` | Wrong | 6.6:1 |
| `dangerSoft` | `#331616` | Error surface | — |
| `focus` | `#93C5FD` | Focus ring | 10.2:1 |

Ghost/grid in dark: ghost `#F5F1E8` @ 12% / 7%; grid `#8A8175` @ 35%. Never pure `#000` or `#FFF`.

### 2.3 Language accents

Used for: 3dp underline in the top bar, language chip, level progress fill, small icons. **Never** for body text or large backgrounds.

| Language | Light accent | Dark accent | Note |
|---|---|---|---|
| Mandarin 中文 | `#B45309` (seal amber) | `#FBBF24` | The reference color; also the app's primary accent |
| Japanese 日本語 | `#4338CA` (indigo) | `#A5B4FC` | Cool contrast to Mandarin |
| Korean 한국어 | `#0F766E` (celadon) | `#5EEAD4` | Green-teal, distinct from success green by hue and role |

Accent is redundant with the language label and font — never the only signal.

### 2.4 Semantic rules

- Correct: green + check icon + single haptic tick.
- Wrong: red + reason text + double haptic. Red never fills a whole screen.
- Mastery: success color + filled seal icon; no gold/star economy.
- Destructive: danger color, text button, two-step confirmation.

---

## 3. Typography

### 3.1 Families

| Role | Family | Why |
|---|---|---|
| UI + content (per language) | **Noto Sans SC / JP / KR**, subset to used codepoints | PRD requirement; complete CJK coverage; open license |
| Character model / story display (optional) | Same family, weight 500 | One font per language keeps APK small and rendering predictable |
| Numerals / scores | Tabular figures from the same family | Stable alignment in stats |

Do **not** ship a separate Latin font; Noto Sans CJK includes Latin and keeps the UI coherent. Fallback chain: language font → `sans-serif` → system.

### 3.2 Scale (sp, line-height)

| Token | Size / line | Weight | Use |
|---|---|---|---|
| `displayCharacter` | 96 / 104 | 500 | Single character focus (optional) |
| `h1` | 28 / 34 | 600 | Screen titles |
| `h2` | 22 / 28 | 600 | Section titles |
| `title` | 18 / 24 | 600 | Card titles |
| `body` | 16 / 24 | 400 | Default text; never smaller on mobile |
| `bodyStrong` | 16 / 24 | 600 | Emphasis, readings |
| `label` | 14 / 20 | 500 | Buttons, tabs |
| `caption` | 12 / 16 | 400 | Metadata only |
| `reading` | 15 / 22 | 400 | Pinyin/furigana/romanization |
| `characterLarge` | 64 / 72 | 400 | Ghost/example character |

Rules: body line length ≤ 38 CJK characters or 65 Latin characters; paragraph spacing 12dp; never justify CJK text; readings sit 2dp under the base text in `inkMuted`.

### 3.3 Furigana / ruby layout

Ruby is rendered as a two-line token: reading at `caption` size above the base with 1dp gap, base at `body` size. Tokens keep their own width; no fixed-height rows that clip. When the reading aid is off, the row collapses without reflow jumps (reserve space with `AnimatedContent` + stable min height).

---

## 4. Space, shape, elevation

**Spacing scale (dp):** 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64.
- Screen horizontal padding: 20dp (compact), 32dp (tablet).
- Section gap: 24dp. Card padding: 16dp. List row: 12dp vertical.
- Minimum gap between touch targets: 8dp.

**Radii:** `xs 6`, `sm 10`, `md 14`, `lg 20`, `xl 28`, `full 999`.
- Cards and sheets: `lg`/`xl`. Buttons: `full` for primary, `md` for secondary. Canvas: `md`.

**Elevation:** prefer borders over shadows.
- Level 0: flat. Level 1: `surface` + 1dp `border`. Level 2: bottom sheet with a top hairline and a soft 8dp ambient shadow. No drop shadows on buttons.

**Z-scale:** canvas 0 · grid 1 · ghost 2 · ink 3 · floating toolbar 10 · bottom sheet 20 · dialog 30 · snackbar 40.

---

## 5. Motion

| Token | Duration | Easing | Use |
|---|---|---|---|
| `press` | 120 ms | standard | Button press, ripple |
| `state` | 180 ms | standard | Toggles, chips, color changes |
| `page` | 240 ms | emphasized decelerate | Navigation |
| `sheet` | 280 ms | emphasized | Bottom sheet |
| `strokeHint` | 500 ms per stroke (setting: 0.5×/1×/1.5×) | linear | Next-stroke animation |
| `replay` | 400 ms per stroke | linear | Full-character replay |
| `verdict` | 350 ms flash + 400 ms hold | decelerate | Wrong/correct feedback |

Only `transform` and `opacity`. No layout-shifting hover/scale. With `prefers-reduced-motion` / Android "Remove animations", durations collapse to 0 and hints render instantly; no information is lost.

Haptics: correct = `TextHandleMove`-style light tick; wrong = double `LongPress`-style; hint = none. Respect system and in-app toggles.

---

## 6. Iconography

- 24×24 viewBox, 1.75dp stroke, round caps/joins, currentColor.
- Set: undo, clear/eraser, lightbulb (hint), replay, grid, settings, chevron, check, close, volume-off, download, upload, trash, moon/sun, text-size, accessibility, info, book, pen, chart, clock, target.
- No emoji, no mixed icon families, no filled+outlined mix in one row.
- Icon-only buttons always carry `contentDescription`.

---

## 7. Layout

### 7.1 Practice screen (hero)

```text
┌──────────────────────────────────────┐
│ ←  永 yǒng · forever        ⋮        │ 56dp top bar, language underline
├──────────────────────────────────────┤
│  HSK 1 · Character 3 of 12    82%    │ 48dp context strip (optional)
├──────────────────────────────────────┤
│                                      │
│         ┌────────────────┐           │
│         │   米  grid      │           │
│         │   ghost 永      │           │  canvas: square,
│         │    ink stroke   │           │  width = min(width-40, 420dp)
│         │                │           │  centered, 55–65% of height
│         └────────────────┘           │
│                                      │
│   Stroke 4 of 8 · tap hint for help  │ 24dp helper line
├──────────────────────────────────────┤
│  ↶    ⌫    💡(icon)   ▦    Aa        │ 64dp toolbar, 48dp targets
└──────────────────────────────────────┘
```

- Canvas background `surface`, 1dp border, radius `md`, optional paper texture at 3% (subtle noise, no image asset if possible).
- Ghost full stage: 12% ink. Faint: 7%. Hidden: grid only.
- User ink: 10dp wide (scaled by canvas), round caps, slight velocity-based taper; no shadow.
- Correct stroke: turns green for 400 ms, then becomes part of the ghost at 20% ink.
- Wrong: red flash 350 ms, clears, reason appears in the helper line, no modal.
- Hint: amber path draws in; a second tap stops it. Long-press hint = whole character.
- Score sheet: after last stroke, bottom sheet with overall %, per-stroke bars, weakest dimension, "Again" / "Next".

### 7.2 Home

```text
┌──────────────────────────────────────┐
│  Ink Master          [中文 ▾]   ⚙    │
│  今天 · 12 min · 8 reviews due       │
├──────────────────────────────────────┤
│  ┌────────────────────────────────┐  │
│  │ Continue · 永  HSK 1 · 62%     │  │
│  │ [ Continue ]                   │  │
│  └────────────────────────────────┘  │
│  Daily goal  ▓▓▓▓▓░░░  8/12         │
│                                      │
│  Levels                              │
│  ┌ HSK 1   ▓▓▓▓▓▓░░  64%   120字 ┐  │
│  ┌ HSK 2   ▓▓▓░░░░░  38%   150字 ┐  │
│  …                                   │
└──────────────────────────────────────┘
```

Level card: name, progress bar in language accent, character count, mastery count. Whole card is one 48dp+ target with `cursor` semantics not needed on Android, but ripple + state layer.

### 7.3 Level detail

Tabs: Characters · Words · Sentences · Stories. Sticky tab row, content list, per-item status dot (not started / learning / mastered). "Practice weakest 10" secondary button. Empty tab explains why (e.g., "Stories start at HSK 5").

### 7.4 Sentence practice

Canvas on top, sentence beneath as character chips. Current chip outlined in accent; completed chips filled success; failed retains a small dot. Translation toggle sits in the top bar (eye icon). On small screens the sentence scrolls horizontally with the current chip auto-centered. Back moves to previous character with a confirmation only if the current one has progress.

### 7.5 Story

Reader: title, level chip, body with ruby, paragraph spacing 16dp, translation toggle per paragraph (blur + tap to reveal). Writer: same canvas engine, story text above as chips, progress saved per paragraph. Translation mode: English paragraphs blurred by default; "show all" is session-only.

### 7.6 Progress

Top: daily goal ring + streak (no flames). Then accuracy trend (last 30 days, line), calendar heatmap (12 weeks), mastery donut, weakest strokes list. Empty state: "Your first session will fill this in." No fabricated data.

### 7.7 Settings

Sections: Language · Practice (strictness, hint speed, grid, ghost stage) · Reading aids · Appearance (theme, text size, motion, contrast) · Accessibility (left-hand, assist mode, haptics) · Data (export, import, snapshot, reset) · About (attribution, privacy, version). Rows 56dp, switches 48dp targets.

### 7.8 Onboarding

Three screens, skippable: (1) choose language, (2) set daily goal, (3) calibrate canvas by tracing a cross. No account, no permissions, no tour of every button.

---

## 8. Components

| Component | Spec |
|---|---|
| `PrimaryButton` | Filled `ink` (light) / `paper`-inverse (dark), label 16/600, height 52, radius full, disabled 38% opacity |
| `SecondaryButton` | 1dp `borderStrong`, transparent, same metrics |
| `TextButton` | Accent text, 48dp min height, no underline |
| `LanguageChip` | Pill, 36dp height, flag-free; label + 3dp accent dot; selected = accentSoft fill + accent border |
| `LevelCard` | Surface, 1dp border, radius lg, 16dp padding, title + progress + counts; pressed state layer 8% |
| `ProgressRing` | 6dp stroke, track `border`, fill accent; center label tabular |
| `ScoreSheet` | Bottom sheet, drag handle, overall % at h1, per-stroke rows with mini bars, one primary action |
| `VerdictPill` | Inline under canvas: icon + short reason, `dangerSoft`/`successSoft`, 40dp height |
| `GhostGrid` | Toggleable 米/田 grid, 1dp lines at 55% opacity, no touch interception |
| `EmptyState` | Icon 32dp muted, title, one sentence, one action |
| `Skeleton` | `surfaceSunken` block with 1.2s shimmer; only after 150 ms delay |

States required for every interactive component: default, pressed, focused, disabled, loading (where async), error (where input).

---

## 9. Content and voice

- Short, specific, calm. Second person. No exclamation marks.
- Correct: "Nice — that's the right order." (max once per session; otherwise just the tick)
- Wrong start: "Start at the top-left dot."
- Wrong direction: "This stroke goes left to right."
- Wrong shape: "Too curved — follow the guide more closely."
- Out of order: "Stroke 3 comes next."
- Hint: "Watch the next stroke. Tap again to stop."
- Mastered: "Mastered. It will return in 12 days."
- Empty progress: "Your first session will fill this in."
- Never: "Wrong!", "You failed", "Try harder", streak guilt, fake urgency.

---

## 10. Accessibility contract

| Requirement | Implementation |
|---|---|
| Contrast | All text ≥ 4.5:1; large text ≥ 3:1; verified by `ContrastTest` |
| Targets | ≥ 48×48dp, 8dp gaps; canvas toolbar 56dp |
| TalkBack | All controls labeled; canvas announces stroke count and index; assist mode allows completion |
| Text scale | 200% without clipping; toolbars wrap; canvas shrinks but stays ≥ 240dp |
| Motion | System + in-app reduce motion; hints instant; no parallax |
| Color | Verdicts use icon + text + haptic, not hue alone |
| Focus | Visible 2dp `focus` ring, 2dp offset; logical order |
| Input | Finger, stylus, left-hand layout, palm rejection; assist mode for tremor |
| Timeouts | None; no session expires; no auto-advance without a pass |

---

## 11. Compose mapping (as built)

The theme lives in `app/src/main/kotlin/app/inkmaster/ui/theme/`:

- **`Palette.kt`** — the only file allowed to contain raw hex (`Color(0x…)`); light "Paper" and dark "Night desk" palettes, language accents, and the `LIGHT_SUCCESS` token. Enforced by `ArchitectureTest`.
- **`Theme.kt`** — `InkTheme(settings, systemAnimatorDisabled)` reads `LocalAppSettings`, exposes `LocalInkColors` / `LocalReduceMotion` / `LocalInkType`, applies the text-scale multiplier, and maps design aliases (`h1`, `h2`, `title`, `body`, `bodyStrong`, `label`, `caption`, `reading`) onto Material slots.
- **`ui/components/Controls.kt`** — shared components (`InkCard`, `InkTopBar`, `PrimaryButton`, `SecondaryButton`, `SegmentedOptions`, `SwitchRow`, `ConfirmDialog`, `NoticeCard`, `ProgressRing`, `ProgressBar`, `LanguageChip`, …), all at 48dp-min targets.

- Use `Surface`/`MaterialTheme.colorScheme`, never raw hex in composables.
- `Modifier.semantics { contentDescription = ... }` on canvas and icon buttons.
- `Modifier.minimumInteractiveComponentSize()` on all custom controls.
- `LocalMotionDurationScale` wrapper for reduce-motion.
- Canvas uses a single `drawWithCache` layer for grid + ghost; ink is a separate layer.

---

## 12. Design QA checklist (per screen)

- [ ] One primary action, visually obvious.
- [ ] Canvas/screen title readable at 360dp width.
- [ ] Both themes checked; no invisible borders.
- [ ] All targets ≥ 48dp; 8dp gaps.
- [ ] Empty, loading, error states present.
- [ ] 200% text scale passes.
- [ ] TalkBack labels present; focus order sane.
- [ ] Correct/wrong not conveyed by color alone.
- [ ] No emoji icons; one icon family; 24dp grid.
- [ ] Motion ≤ 300ms except stroke animation; reduce-motion passes.
- [ ] Copy is specific and calm; no shaming.
- [ ] Reading aid toggle does not shift layout.
