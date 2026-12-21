# Multi-Language Handwriting Practice App (Mandarin, Japanese, Korean) - PRD

This document is a full build specification for an AI coding agent. Build exactly what is described here, step by step, in the order given.

## 1. Product Overview

An Android app for practicing handwriting in Mandarin Chinese, Japanese, and Korean. The user draws characters with a finger on top of a faint ghost outline of the correct character, like tracing paper. The app scores the drawing. Content is organized into levels. Each level has characters, vocabulary, example sentences, and in advanced levels short stories the user can write, read, and translate. The user can switch between the three languages at any time from inside the app, and every language has the same features. Sections 1 to 12 describe the app using Mandarin as the reference language. Section 13 describes how the same app supports Japanese and Korean, and where it conflicts with an earlier section, Section 13 wins.

This is a personal practice app. It will not be published. Keep it simple and solid, no monetization, no accounts, no analytics.

## 2. Core Requirements

- Platform: Android only.
- Language: Kotlin.
- UI: Jetpack Compose.
- Fully offline. No network permission at all.
- All data stored on the device. Content ships inside the app on first install.
- User progress is saved locally and survives app restarts.

## 3. Content Scope

- Characters: cover at least 80% of everyday Chinese text. About 1000 to 1500 of the most frequent characters reach this. Target the full HSK character lists, ordered by frequency.
- Levels: follow the HSK levels. Each level has its own characters, words, and sentences.
- Sentences: Chinese sentences with English translation and pinyin. The user can write full sentences, character by character.
- Stories: in the advanced levels only. Short stories using only vocabulary the user has already learned. Each story has Chinese text, pinyin, and translation. The user can read them, write them, and translate them, all in the same place.

## 4. Data Sources

- Stroke data: Make Me a Hanzi (open source). It has stroke paths and stroke order for about 9000 characters. This drives the ghost outline and the scoring.
- Vocabulary and levels: official HSK word lists.
- Sentences: Tatoeba Chinese sentences with English translations.
- Stories: generated with AI before the build, in one batch. Each level gets several stories using only words from that level and earlier levels. Every story includes pinyin and an English translation. A human spot-check of a sample from each level is required before shipping.

## 5. Writing and Scoring Behavior

- The ghost character is drawn faintly in the background, stroke by stroke, using the Make Me a Hanzi paths.
- The user draws with a finger, one stroke at a time.
- After each stroke, the app compares it to the expected stroke path and checks direction, shape, and position.
- Each stroke is marked correct or wrong right away. A wrong stroke is cleared and the user tries again.
- After the full character, the app shows an overall accuracy percentage.
- A hint button shows the next stroke animated.
- Sentence mode: the user writes the sentence one character at a time, in order.

## 6. Technology Stack

- Language: Kotlin only.
- UI: Jetpack Compose with Material 3.
- Architecture: MVVM with a single-activity app. One ViewModel per screen, state exposed as StateFlow.
- Navigation: Navigation Compose.
- Database: Room (SQLite), pre-populated from a bundled database file in assets.
- Dependency injection: Hilt.
- Async: Kotlin Coroutines and Flow.
- Drawing: Compose Canvas with pointer input for finger strokes.
- Stroke data parsing: kotlinx.serialization for the Make Me a Hanzi JSON files.
- Settings and small flags: Jetpack DataStore.
- Minimum SDK: 26. Target SDK: latest stable.
- No network libraries, no internet permission, no Firebase, no ads.

## 7. App Architecture

- Layers: UI (Compose screens), domain (use cases such as ScoreStroke and PickNextCharacter), data (Room DAOs and repositories).
- Packages: ui, domain, data, di, util.
- Screens: Home (levels), Level detail, Character practice, Sentence practice, Story reader and writer, Progress, Settings.
- Scoring engine lives in the domain layer as pure Kotlin so it can be unit tested without Android.

## 8. Database Design

Room entities:

- Level: id, name (HSK 1 to HSK 6 and beyond), order.
- Character: id, glyph, pinyin, meaning, strokeCount, frequencyRank, levelId, strokeDataJson.
- Word: id, chinese, pinyin, meaning, levelId.
- WordCharacter: wordId, characterId, position.
- Sentence: id, chinese, pinyin, english, levelId.
- Story: id, title, levelId, chinese, pinyin, english.
- Progress: itemType (character, sentence, story), itemId, bestAccuracy, attempts, lastPracticed, masteryLevel.

The database is built once at development time from the source datasets and shipped inside the APK as a prebuilt file. The app never writes content, it only writes the Progress table.

## 9. Design and UX

Use the UI UX Pro Max skill (ui-ux-pro-max-skill from GitHub) as the design reference for all screens. Follow its guidance on layout, color, typography, spacing, and accessibility.

- Style: clean, calm, minimal. Light and dark themes.
- The writing canvas is the hero of the app. It takes most of the screen on the practice screen.
- The ghost character is light gray at low opacity. The user’s stroke is a clear dark color. A correct stroke turns green, a wrong stroke flashes red then clears.
- Large touch targets, at least 48dp.
- Chinese text uses a font with proper stroke shapes, bundled with the app (Noto Sans SC or similar, open license).
- Show pinyin and the English meaning under each character, with a toggle to hide them.
- Right-to-left support for the Arabic or Arabic-script UI is not needed. The UI is in English.

## 10. Scoring Engine Details

1. Load the median path of each stroke from the Make Me a Hanzi data. Normalize the canvas to the same 1024 by 1024 coordinate space.
2. When the user lifts the finger, resample both the user stroke and the expected stroke to 32 evenly spaced points.
3. Compare start point, end point, overall direction, and average point distance. Each has a tolerance that can be tuned in settings (strict, normal, forgiving).
4. Stroke is correct only if it matches the expected stroke in order. Wrong order counts as wrong.
5. Character accuracy = average of the stroke scores, shown as a percentage.
6. Mastery: a character is mastered after three attempts in a row above 85% accuracy. Mastered characters come back later by spaced repetition.

## 11. Build Phases

Build in this exact order. Finish and test each phase before the next.

1. Project setup: Kotlin, Compose, Hilt, Room, Navigation, base theme.
2. Data pipeline: a script that merges Make Me a Hanzi, HSK lists, and Tatoeba into one prebuilt Room database file. Verify the character count and level coverage.
3. Drawing canvas: finger drawing with Compose Canvas, undo and clear.
4. Ghost character: render stroke paths in the background, with a hint animation.
5. Scoring engine: implement the algorithm above, with unit tests.
6. Character practice screen: full loop of draw, score, feedback, next character.
7. Levels and home screen: level list, per-level progress.
8. Sentence practice: write sentences character by character, with translation and pinyin.
9. Stories: reader, writer, and translation modes for the advanced levels.
10. Progress and spaced repetition: store results, review queue.
11. Settings, themes, polish, accessibility.
12. Testing: unit tests for scoring, instrumented tests for the database, manual test on a real device.

## 12. Definition of Done

- All characters in the target set render and score correctly.
- The app works in airplane mode with no internet permission.
- Progress survives closing and reopening the app.
- Each level has characters, words, and sentences. Advanced levels also have stories.
- Stories pass a human spot-check for correct Chinese and translation.
- The same checks pass for Japanese and Korean (see Section 13).

## 13. Multi-Language Support (Mandarin, Japanese, Korean)

### 13.1 Goal

The app supports three languages with identical features: character writing on a ghost outline, scoring, levels, vocabulary, sentences, and stories. The user can switch language at any time without losing progress in the others. The app interface stays in English.

### 13.2 Language Switching

- A language switcher sits in the top bar of the Home screen and in Settings. It shows Mandarin, Japanese, and Korean.
- Switching is instant, with no restart. The app opens in the last language used.
- Each language has its own levels, content, review queue, and progress. Nothing is mixed between languages.
- Each language can have its own accent color so the user always knows where they are.

### 13.3 Content per Language

Mandarin (reference language, as in Sections 1 to 12):

- Script: Hanzi. Reading aid: pinyin.
- Levels: HSK.
- Stroke data: Make Me a Hanzi.

Japanese:

- Scripts: hiragana, katakana, and kanji. Reading aid: furigana, with romaji as an option.
- Levels: Level 0 is hiragana and katakana, then JLPT N5 up to N1 for kanji, vocabulary, and sentences.
- Stroke data: KanjiVG, which covers kanji, hiragana, and katakana with stroke order. Check its license (Creative Commons Attribution-ShareAlike) and add the required credit inside the app.
- Vocabulary: open JLPT word lists. Verify the license of the list before bundling it.
- Sentences: Tatoeba Japanese sentences with English translations. Furigana is generated at build time with an offline morphological analyzer such as MeCab or Kuromoji, then stored in the database.

Korean:

- Script: Hangul. Reading aid: Revised Romanization.
- Levels: Level 0 is the Hangul letters (basic consonants and vowels, doubled consonants, compound vowels), then TOPIK 1 to 6 for vocabulary and sentences.
- Writing unit: the user first writes the individual letters (jamo), then full syllable blocks, then words and sentences.
- Stroke data: there is no large open stroke dataset for Hangul syllables. Build one by authoring or extracting the stroke paths of the Hangul letters from an open-license font, then compose syllable blocks automatically using the standard block layouts. Review every letter by hand, since there are only a few dozen.
- Vocabulary: TOPIK word lists or the Korean learner dictionary from the National Institute of Korean Language. Verify the license before bundling.
- Sentences: Tatoeba Korean sentences with English translations.
- Hanja (Chinese characters used in Korean) is out of scope.

All three languages:

- Coverage target: the writing set for each language should cover at least 80% of everyday text, measured against a frequency list for that language. Verify this in the data pipeline and print the result.
- Stories: generated with AI before the build, one batch per language, using only vocabulary from the current and earlier levels. Each story has the text, the reading aid, and an English translation. A spot-check of a sample from every level is required, ideally by a native or advanced speaker of that language.

### 13.4 Architecture Changes

- Define a LanguagePack interface in the domain layer. Each language implements it with: how to load stroke data, the level scheme, the reading system, and the font. The rest of the app talks only to this interface.
- The scoring engine stays language independent. Each stroke data source is converted at build time into one common format, normalized to the same coordinate space (Make Me a Hanzi uses 1024 by 1024, KanjiVG uses 109 by 109).
- Bundle three fonts with proper stroke shapes: Noto Sans SC, Noto Sans JP, and Noto Sans KR (open license).
- Add a currentLanguage value in DataStore, exposed as a Flow. All screens read from it.

### 13.5 Database Changes

- New entity Language: id (zh, ja, ko), name, scriptType, readingSystem.
- Add languageId to Level, Character, Word, Sentence, Story, and Progress.
- Character gets a type field: hanzi, kanji, hiragana, katakana, jamo, or syllable.
- Sentence and Story reading text: pinyin for Mandarin, furigana for Japanese, Revised Romanization for Korean, stored in one reading column plus the language that tells how to display it.
- One prebuilt database file with all three languages. Check the app size. If it is too large, split into one file per language and let the user keep all three bundled.

### 13.6 Build Order Changes

Replace the build order in Section 11 with this one:

1. Project setup, then the LanguagePack abstraction and the language switcher, built first so nothing is hard coded to Mandarin.
2. Build the full app for Mandarin, phases 2 to 12 from Section 11, until it passes its definition of done.
3. Add Japanese: data pipeline for KanjiVG, JLPT lists, and Tatoeba, then kana levels, then kanji levels, then sentences and stories. Reuse the existing canvas, scoring, and screens.
4. Add Korean: author and review the Hangul letter strokes, compose syllable blocks, then add TOPIK levels, sentences, and stories.
5. Test language switching: switch back and forth in the middle of practice, and check that progress, review queues, and fonts stay correct for each language.
6. Final polish, accessibility, and the attributions screen listing every data source and license.

### 13.7 Scoring Notes per Language

- Use the language’s own stroke order and stroke data. Mandarin and Japanese sometimes write the same character with different stroke counts or order, so never share data between them.
- Hangul letters are few and mostly simple shapes, so allow a slightly larger tolerance on direction for Hangul, and keep it adjustable in settings.
- Korean syllable blocks are scored letter by letter, in order, then combined into one accuracy.
