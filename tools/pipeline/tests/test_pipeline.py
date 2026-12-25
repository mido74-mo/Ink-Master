import copy
import gzip
import json
import re
import sys
import unittest
from pathlib import Path

PIPELINE_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PIPELINE_DIR))

import build_content  # noqa: E402
import ja_sources  # noqa: E402
import ko_sources  # noqa: E402
import manual_data  # noqa: E402
import normalize  # noqa: E402
import zh_sources  # noqa: E402


def fake_hanzi(glyph: str):
    """Deterministic two-stroke Y-up medians in the 1024 box for offline tests."""
    code = ord(glyph)
    return [
        [[100, 900 - (code % 50)], [512, 512], [900, 200 + (code % 40)]],
        [[200, 200], [500, 500 + (code % 30)], [850, 850]],
    ]


def _tiny_story(story_id: str, level_id: str, text: str, reading: str, title: str, title_reading: str):
    return {
        "id": story_id,
        "levelId": level_id,
        "title": title,
        "titleReading": title_reading,
        "paragraphs": [{"text": text, "reading": reading, "translation": "Test story."}],
        "reviewedBy": None,
        "reviewedOn": None,
    }


def fixture_zh_stories():
    stories = []
    for level_id in ("zh-hsk3", "zh-hsk4", "zh-hsk5", "zh-hsk6"):
        for i in range(3):
            stories.append(
                _tiny_story(
                    f"zh-st-fx-{level_id}-{i}", level_id, "一日。", "yī rì.", "一日", "yī rì"
                )
            )
    return stories


def fixture_zh_sources():
    """Small offline HSK/Unihan stand-ins that cover every shipped sentence glyph."""
    curated = {
        glyph
        for rows in (build_content.ZH_HSK1, build_content.ZH_HSK2, build_content.ZH_HSK3)
        for _key, glyph, _reading, _meaning in rows
    }
    texts = [text for _sid, _lid, text, _reading, _translation in build_content.ZH_SENTENCES]
    needed = sorted(
        {
            ch
            for text in texts
            for ch in text
            if "\u4e00" <= ch <= "\u9fff" and ch not in curated
        }
    )
    words = [
        # Curated word that is also an HSK word: keeps its ID but resolves to HSK 1.
        {"level": 1, "simplified": "今天", "pinyin": "jīn tiān", "meaning": "today", "frequency": 1},
        # New HSK word whose characters are not in the curated starter set.
        {"level": 2, "simplified": "学习", "pinyin": "xué xí", "meaning": "to study", "frequency": 2},
        # One extra character word in each remaining level keeps every level non-empty.
        {"level": 3, "simplified": "甲", "pinyin": "jiǎ", "meaning": "first", "frequency": 3},
        {"level": 4, "simplified": "乙", "pinyin": "yǐ", "meaning": "second", "frequency": 4},
        {"level": 5, "simplified": "丙", "pinyin": "bǐng", "meaning": "third", "frequency": 5},
        {"level": 6, "simplified": "丁", "pinyin": "dīng", "meaning": "fourth", "frequency": 6},
    ]
    for i, ch in enumerate(needed):
        if ch in "学习甲乙丙丁":
            continue
        words.append({
            "level": 1 + (i % 6),
            "simplified": ch,
            "pinyin": "x",
            "meaning": "test gloss",
            "frequency": 10 + i,
        })
    seen: set[str] = set()
    unique: list[dict] = []
    for word in words:
        if word["simplified"] in seen:
            continue
        seen.add(word["simplified"])
        unique.append(word)
    unihan = {ch: {"reading": "x", "meaning": "test gloss"} for ch in needed}
    unihan["学"] = {"reading": "xué", "meaning": "study"}
    unihan["习"] = {"reading": "xí", "meaning": "practice"}
    unihan["甲"] = {"reading": "jiǎ", "meaning": "first"}
    unihan["乙"] = {"reading": "yǐ", "meaning": "second"}
    unihan["丙"] = {"reading": "bǐng", "meaning": "third"}
    unihan["丁"] = {"reading": "dīng", "meaning": "fourth"}
    return unique, unihan


def _fake_stroke():
    return [[0.2, 0.2], [0.8, 0.8]]


def fixture_ja_sources():
    """Tiny Japanese vocab/kanji/story stand-ins with fake strokes for all kana."""
    vocab = [
        {
            "id": "t000000001", "word": "一", "reading": "いち", "romaji": "ichi",
            "meanings": ["one"], "level": "n5",
            "examples": [{
                "ja": "一です。", "furigana": "{一|いち}です。", "en": "It is one.",
                "tatoeba_id": "fx-1",
            }],
        },
        {
            "id": "t000000002", "word": "犬", "reading": "いぬ", "romaji": "inu",
            "meanings": ["dog"], "level": "n4",
            "examples": [{
                "ja": "犬がいます。", "furigana": "{犬|いぬ}がいます。", "en": "There is a dog.",
                "tatoeba_id": "fx-2",
            }],
        },
        {
            "id": "t000000003", "word": "猫", "reading": "ねこ", "romaji": "neko",
            "meanings": ["cat"], "level": "n3",
            "examples": [{
                "ja": "猫がねます。", "furigana": "{猫|ねこ}がねます。", "en": "The cat sleeps.",
                "tatoeba_id": "fx-3",
            }],
        },
        {
            "id": "t000000004", "word": "鳥", "reading": "とり", "romaji": "tori",
            "meanings": ["bird"], "level": "n2",
            "examples": [{
                "ja": "鳥がとびます。", "furigana": "{鳥|とり}がとびます。", "en": "The bird flies.",
                "tatoeba_id": "fx-4",
            }],
        },
        {
            "id": "t000000005", "word": "魚", "reading": "さかな", "romaji": "sakana",
            "meanings": ["fish"], "level": "n1",
            "examples": [{
                "ja": "魚をたべます。", "furigana": "{魚|さかな}をたべます。", "en": "I eat fish.",
                "tatoeba_id": "fx-5",
            }],
        },
        # A word without an `examples` key exercises the optional-examples path.
        {
            "id": "t000000006", "word": "いぬ", "reading": "いぬ", "romaji": "inu",
            "meanings": ["dog (kana)"], "level": "n5",
        },
        # An example without complete furigana is skipped for sentences.
        {
            "id": "t000000007", "word": "ねこ", "reading": "ねこ", "romaji": "neko",
            "meanings": ["cat (kana)"], "level": "n4",
            "examples": [{
                "ja": "ねこです。", "furigana": "", "en": "It is a cat.", "tatoeba_id": "fx-7",
            }],
        },
    ]
    kanji = [
        {
            "character": "一", "level": "n5", "strokeCount": 1,
            "onyomi": ["イチ"], "kunyomi": ["ひと"], "meanings": ["one"],
        },
        {
            "character": "犬", "level": "n4",
            "onyomi": ["ケン"], "kunyomi": ["いぬ"], "meanings": ["dog"],
        },
        {
            "character": "猫", "level": "n3",
            "onyomi": ["ビョウ"], "kunyomi": ["ねこ"], "meanings": ["cat"],
        },
        {
            "character": "鳥", "level": "n2",
            "onyomi": ["チョウ"], "kunyomi": ["とり"], "meanings": ["bird"],
        },
        {
            "character": "魚", "level": "n1",
            "onyomi": ["ギョ"], "kunyomi": ["さかな", "うお"], "meanings": ["fish"],
        },
        # Curated v0.1.0 N5 words and sentences reference these glyphs.
        *[
            {
                "character": glyph, "level": "n5",
                "onyomi": ["カ"], "kunyomi": ["かな"], "meanings": ["fixture gloss"],
            }
            for glyph in ("日", "大", "人", "山", "川", "三", "口", "二")
        ],
    ]
    strokes = {glyph: [_fake_stroke()] for glyph in ja_sources.KANA_GLYPHS}
    for entry in kanji:
        strokes[entry["character"]] = [_fake_stroke()]
    stories = []
    for level_id in ("ja-n3", "ja-n2", "ja-n1"):
        for i in range(3):
            stories.append(
                _tiny_story(
                    f"ja-st-fx-{level_id}-{i}", level_id, "いち。", "いち。", "いち", "いち"
                )
            )
    return vocab, kanji, strokes, stories


def fixture_ko_sources():
    entries = [
        {
            "id": "v9001", "ko": "사과", "en": "apple", "defKo": "사과",
            "ex": "사과를 먹어요.", "exEn": "I eat an apple.",
            "course": "12", "levelId": "ko-topik12", "topik": "TOPIK 1-2",
        },
        {
            "id": "v9002", "ko": "하나", "en": "one", "defKo": "하나",
            "ex": "하나만 주세요.", "exEn": "Please give me one.",
            "course": "34", "levelId": "ko-topik34", "topik": "TOPIK 3-4",
        },
        {
            "id": "v9003", "ko": "우리", "en": "we", "defKo": "우리",
            "ex": "우리는 친구예요.", "exEn": "We are friends.",
            "course": "56", "levelId": "ko-topik56", "topik": "TOPIK 5-6",
        },
    ]
    stories = []
    for level_id in ("ko-topik34", "ko-topik56"):
        for i in range(3):
            stories.append(
                _tiny_story(
                    f"ko-st-fx-{level_id}-{i}", level_id, "가나.", "gana.", "가나", "gana"
                )
            )
    return entries, stories


class NormalizeTests(unittest.TestCase):
    def test_hanzi_y_flip_and_clamp(self):
        points = [[0, 1024], [512, 1060], [1024, 0], [1024, 1100]]
        out = normalize.normalize_points(points, source_size=1024, flip_y=True)
        self.assertEqual(out[0], [0.0, 0.0])
        self.assertEqual(out[1], [0.5, 0.0])  # y=1060 clamps
        self.assertEqual(out[2], [1.0, 1.0])
        self.assertEqual(out[3], [1.0, 0.0])  # y=1100 clamps to 0 after flip

    def test_dedupes_consecutive_duplicates(self):
        out = normalize.normalize_points([[10, 10], [10, 10], [20, 20], [20, 20]])
        self.assertEqual(out, [[0.0098, 0.0098], [0.0195, 0.0195]])

    def test_rejects_nan_and_empty(self):
        with self.assertRaises(normalize.PipelineError):
            normalize.normalize_points([[float("nan"), 1]])
        with self.assertRaises(normalize.PipelineError):
            normalize.normalize_points([])

    def test_normalize_hanzi_medians_requires_strokes(self):
        with self.assertRaises(normalize.PipelineError):
            normalize.normalize_hanzi_medians([])
        strokes = normalize.normalize_hanzi_medians([[[100, 100], [900, 900]]], glyph="一")
        self.assertEqual(len(strokes), 1)
        self.assertEqual(strokes[0][0], [0.0977, 0.9023])
        self.assertEqual(strokes[0][1], [0.8789, 0.1211])

    def test_polyline_length(self):
        self.assertAlmostEqual(normalize.polyline_length([[0, 0], [0.3, 0.4], [0.3, 1.0]]), 1.1)


class ManualDataTests(unittest.TestCase):
    def test_all_kana_are_defined_and_valid(self):
        for glyph in "あいうえおアイウエオ":
            self.assertIn(glyph, manual_data.KANA)
            for stroke in manual_data.KANA[glyph]:
                self.assertGreaterEqual(len(stroke), 2)
                for x, y in stroke:
                    self.assertTrue(0.0 <= x <= 1.0 and 0.0 <= y <= 1.0, (glyph, x, y))

    def test_all_composed_syllables_have_jamo(self):
        for glyph, (c, v) in build_content.KO_COMPOSED.items():
            self.assertIn(c, manual_data.JAMO, glyph)
            self.assertIn(v, manual_data.JAMO, glyph)
            strokes = manual_data.compose_cv(c, v)
            self.assertGreaterEqual(len(strokes), 2)
            for stroke in strokes:
                for x, y in stroke:
                    self.assertTrue(0.0 <= x <= 1.0 and 0.0 <= y <= 1.0, (glyph, x, y))

    def test_circle_is_closed(self):
        circle = manual_data.JAMO["ㅇ"][0]
        self.assertEqual(circle[0], circle[-1])

    def test_forty_modern_jamo_have_valid_templates(self):
        self.assertEqual(len(manual_data.JAMO), 40)
        self.assertEqual(len(manual_data.HANGUL_CONSONANTS), 19)
        self.assertEqual(len(manual_data.HANGUL_VOWELS), 21)
        for glyph in manual_data.HANGUL_CONSONANTS + manual_data.HANGUL_VOWELS:
            self.assertIn(glyph, manual_data.JAMO)
            self.assertGreaterEqual(len(manual_data.JAMO[glyph]), 1)
            for stroke in manual_data.JAMO[glyph]:
                self.assertGreaterEqual(len(stroke), 2)
                for x, y in stroke:
                    self.assertTrue(0.0 <= x <= 1.0 and 0.0 <= y <= 1.0, (glyph, x, y))

    def test_compose_syllable_all_modern_syllables(self):
        # Every modern Hangul syllable composes to valid unit-box strokes.
        for code in range(0xAC00, 0xD7A4):
            glyph = chr(code)
            strokes = manual_data.compose_syllable(glyph)
            self.assertGreaterEqual(len(strokes), 2, glyph)
            for stroke in strokes:
                self.assertGreaterEqual(len(stroke), 2, glyph)
                for x, y in stroke:
                    self.assertTrue(0.0 <= x <= 1.0 and 0.0 <= y <= 1.0, (glyph, x, y))
        with self.assertRaises(ValueError):
            manual_data.compose_syllable("가나")
        with self.assertRaises(ValueError):
            manual_data.compose_syllable("A")

    def test_romanize_hangul_matches_curated_readings(self):
        self.assertEqual(manual_data.romanize_hangul("나라"), "nara")
        self.assertEqual(manual_data.romanize_hangul("아마"), "ama")
        self.assertEqual(manual_data.romanize_hangul("가나"), "gana")
        self.assertEqual(manual_data.romanize_hangul("바다"), "bada")
        self.assertEqual(manual_data.romanize_hangul("사자"), "saja")
        self.assertEqual(manual_data.romanize_hangul("아기"), "agi")
        # Non-Hangul text (punctuation, spaces) is left untouched.
        self.assertEqual(manual_data.romanize_hangul("사과."), "sagwa.")

    def test_romanize_hangul_revised_romanization_required_examples(self):
        # Required Phase 2 examples: ㅆ liaison, nasalization, ㄹ assimilation,
        # palatalization and ㅎ deletion.
        self.assertEqual(manual_data.romanize_hangul("왔어요"), "wasseoyo")
        self.assertEqual(manual_data.romanize_hangul("습니다"), "seumnida")
        self.assertEqual(manual_data.romanize_hangul("한국말"), "hangungmal")
        self.assertEqual(manual_data.romanize_hangul("학년"), "hangnyeon")
        self.assertEqual(manual_data.romanize_hangul("신라"), "silla")
        self.assertEqual(manual_data.romanize_hangul("같이"), "gachi")
        self.assertEqual(manual_data.romanize_hangul("좋아"), "joa")

    def test_romanize_hangul_ss_before_vowel_and_liaison(self):
        self.assertEqual(manual_data.romanize_hangul("있어요"), "isseoyo")
        self.assertEqual(manual_data.romanize_hangul("했어요"), "haesseoyo")
        self.assertEqual(manual_data.romanize_hangul("꽃이"), "kkochi")
        self.assertEqual(manual_data.romanize_hangul("옷이"), "osi")
        self.assertEqual(manual_data.romanize_hangul("없어"), "eopseo")
        self.assertEqual(manual_data.romanize_hangul("앉아"), "anja")
        self.assertEqual(manual_data.romanize_hangul("읽어"), "ilgeo")
        self.assertEqual(manual_data.romanize_hangul("물이"), "muri")
        self.assertEqual(manual_data.romanize_hangul("값"), "gap")
        self.assertEqual(manual_data.romanize_hangul("닭"), "dak")

    def test_romanize_hangul_nasalization_and_rieul_assimilation(self):
        self.assertEqual(manual_data.romanize_hangul("국민"), "gungmin")
        self.assertEqual(manual_data.romanize_hangul("입니다"), "imnida")
        self.assertEqual(manual_data.romanize_hangul("독립"), "dongnip")
        self.assertEqual(manual_data.romanize_hangul("협력"), "hyeomnyeok")
        self.assertEqual(manual_data.romanize_hangul("칼날"), "kallal")
        self.assertEqual(manual_data.romanize_hangul("물리"), "mulli")

    def test_romanize_hangul_palatalization(self):
        self.assertEqual(manual_data.romanize_hangul("굳이"), "guji")
        self.assertEqual(manual_data.romanize_hangul("해돋이"), "haedoji")
        self.assertEqual(manual_data.romanize_hangul("밭이"), "bachi")
        self.assertEqual(manual_data.romanize_hangul("굳히다"), "guchida")
        self.assertEqual(manual_data.romanize_hangul("앉히다"), "anchida")

    def test_romanize_hangul_h_changes(self):
        self.assertEqual(manual_data.romanize_hangul("좋다"), "jota")
        self.assertEqual(manual_data.romanize_hangul("놓고"), "noko")
        self.assertEqual(manual_data.romanize_hangul("놓지"), "nochi")
        self.assertEqual(manual_data.romanize_hangul("많다"), "manta")
        self.assertEqual(manual_data.romanize_hangul("많아"), "mana")
        self.assertEqual(manual_data.romanize_hangul("싫다"), "silta")
        self.assertEqual(manual_data.romanize_hangul("싫어"), "sireo")
        self.assertEqual(manual_data.romanize_hangul("축하"), "chuka")
        self.assertEqual(manual_data.romanize_hangul("전화"), "jeonhwa")
        self.assertEqual(manual_data.romanize_hangul("좋아요!"), "joayo!")

    # --- Stroke count, order, and direction for the basic jamo --------------

    def test_jamo_stroke_counts(self):
        expected = {
            "ㄱ": 1, "ㄴ": 1, "ㄷ": 2, "ㄹ": 3, "ㅁ": 3, "ㅂ": 4,
            "ㅅ": 2, "ㅇ": 1, "ㅈ": 3, "ㅎ": 3, "ㅏ": 2, "ㅣ": 1,
            "ㄲ": 2, "ㄸ": 4, "ㅃ": 8, "ㅆ": 4, "ㅉ": 6,
            "ㅋ": 2, "ㅌ": 3, "ㅍ": 4, "ㅊ": 4,
        }
        for jamo, count in expected.items():
            self.assertEqual(len(manual_data.JAMO[jamo]), count, f"stroke count for {jamo}")

    def test_jamo_strokes_in_unit_box(self):
        for jamo in manual_data.HANGUL_CONSONANTS + manual_data.HANGUL_VOWELS:
            for stroke in manual_data.JAMO[jamo]:
                self.assertGreaterEqual(len(stroke), 2, jamo)
                for x, y in stroke:
                    self.assertTrue(0.0 <= x <= 1.0 and 0.0 <= y <= 1.0, (jamo, x, y))

    def test_digeut_down_left_side_not_right(self):
        # ㄷ stroke 2 must start on the left (x near 0.2) and go right along the bottom.
        strokes = manual_data.JAMO["ㄷ"]
        self.assertEqual(len(strokes), 2)
        s2 = strokes[1]
        self.assertLess(s2[0][0], 0.4, f"ㄷ stroke 2 should start on the left, got x={s2[0][0]}")
        self.assertGreater(s2[-1][0], 0.6, f"ㄷ stroke 2 should end on the right, got x={s2[-1][0]}")
        # Bottom runs left-to-right: last point should be bottom-right.
        self.assertGreater(s2[-1][1], 0.6, f"ㄷ stroke 2 should end at the bottom, got y={s2[-1][1]}")

    def test_tieut_top_then_middle_then_bottom_left(self):
        # ㅌ: (1) top horizontal; (2) middle horizontal; (3) down left + right along bottom.
        strokes = manual_data.JAMO["ㅌ"]
        self.assertEqual(len(strokes), 3)
        # Stroke 1: top horizontal (y near 0.24, x increasing)
        s1 = strokes[0]
        self.assertLess(s1[0][1], 0.3, f"ㅌ stroke 1 should be at the top, got y={s1[0][1]}")
        self.assertGreater(s1[-1][0] - s1[0][0], 0.4, f"ㅌ stroke 1 should span horizontally")
        # Stroke 2: middle horizontal (y near 0.52)
        s2 = strokes[1]
        self.assertTrue(0.45 < s2[0][1] < 0.6, f"ㅌ stroke 2 should be in the middle, got y={s2[0][1]}")
        # Stroke 3: starts on the left side (down left, right along bottom)
        s3 = strokes[2]
        self.assertLess(s3[0][0], 0.4, f"ㅌ stroke 3 should start on the left, got x={s3[0][0]}")
        self.assertGreater(s3[-1][0], 0.6, f"ㅌ stroke 3 should end on the right, got x={s3[-1][0]}")

    def test_bieup_open_top(self):
        # ㅂ: (1) left vertical; (2) right vertical; (3) middle horizontal; (4) bottom horizontal.
        # The top stays OPEN — no stroke connects top-left to top-right.
        strokes = manual_data.JAMO["ㅂ"]
        self.assertEqual(len(strokes), 4)
        # Stroke 1: left vertical (x near 0.24, top to bottom)
        s1 = strokes[0]
        self.assertLess(s1[0][0], 0.3, f"ㅂ stroke 1 should be left vertical, got x={s1[0][0]}")
        self.assertLess(s1[0][1], s1[-1][1], f"ㅂ stroke 1 should go top to bottom")
        # Stroke 2: right vertical (x near 0.78, top to bottom)
        s2 = strokes[1]
        self.assertGreater(s2[0][0], 0.6, f"ㅂ stroke 2 should be right vertical, got x={s2[0][0]}")
        self.assertLess(s2[0][1], s2[-1][1], f"ㅂ stroke 2 should go top to bottom")
        # No top horizontal: max y of strokes 1 and 2 start points should be the top (~0.22),
        # but no stroke should connect x=0.24 to x=0.78 at y~0.22.
        top_y = 0.22
        for stroke in strokes:
            for i in range(len(stroke) - 1):
                x1, y1 = stroke[i]
                x2, y2 = stroke[i + 1]
                if abs(y1 - top_y) < 0.05 and abs(y2 - top_y) < 0.05:
                    # A horizontal segment at the top level connecting left to right would close the top.
                    self.assertFalse(min(x1, x2) < 0.4 and max(x1, x2) > 0.6,
                                     f"ㅂ top should stay OPEN, found segment {stroke[i]}->{stroke[i+1]}")

    def test_pieup_top_then_left_then_right_then_bottom(self):
        # ㅍ: (1) top horizontal; (2) left vertical; (3) right vertical; (4) bottom horizontal.
        strokes = manual_data.JAMO["ㅍ"]
        self.assertEqual(len(strokes), 4)
        # Stroke 1: top horizontal
        s1 = strokes[0]
        self.assertLess(s1[0][1], 0.3, f"ㅍ stroke 1 should be at the top, got y={s1[0][1]}")
        # Stroke 2: left vertical (x near 0.32)
        s2 = strokes[1]
        self.assertLess(s2[0][0], 0.4, f"ㅍ stroke 2 should be left vertical, got x={s2[0][0]}")
        # Stroke 3: right vertical (x near 0.68)
        s3 = strokes[2]
        self.assertGreater(s3[0][0], 0.5, f"ㅍ stroke 3 should be right vertical, got x={s3[0][0]}")
        # Stroke 4: bottom horizontal
        s4 = strokes[3]
        self.assertGreater(s4[0][1], 0.6, f"ㅍ stroke 4 should be at the bottom, got y={s4[0][1]}")

    def test_derived_double_and_compound_jamo_use_fixed_bases(self):
        # ㄸ is two ㄷ templates side by side; its second ㄷ copy must keep the
        # fixed left-side descent and left-to-right bottom.
        ttu = manual_data.JAMO["ㄸ"]
        self.assertEqual(len(ttu), len(manual_data.JAMO["ㄷ"]) * 2)
        right_copy = ttu[len(ttu) // 2:]
        self.assertLess(right_copy[1][0][0], right_copy[1][-1][0],
                        "ㄸ second ㄷ copy should go left-to-right along the bottom")
        # ㅃ is two open-top ㅂ templates side by side (8 strokes, no top bar).
        ppu = manual_data.JAMO["ㅃ"]
        self.assertEqual(len(ppu), 8)
        # ㅄ, ㄼ, ㄾ, ㄿ compose from the fixed ㅂ/ㅌ/ㅍ templates in that order.
        self.assertEqual(manual_data.FINAL_COMPONENTS["ㅄ"], ("ㅂ", "ㅅ"))
        self.assertEqual(manual_data.FINAL_COMPONENTS["ㄼ"], ("ㄹ", "ㅂ"))
        self.assertEqual(manual_data.FINAL_COMPONENTS["ㄾ"], ("ㄹ", "ㅌ"))
        self.assertEqual(manual_data.FINAL_COMPONENTS["ㄿ"], ("ㄹ", "ㅍ"))

    def test_ieung_circle_is_counterclockwise_from_top(self):
        # ㅇ starts at the top and moves left first (counterclockwise on screen).
        circle = manual_data.JAMO["ㅇ"][0]
        top = circle[0]
        self.assertAlmostEqual(top[0], 0.5, places=1)
        self.assertLess(top[1], 0.35)
        left = circle[len(circle) // 4]
        self.assertLess(left[0], 0.35, "ㅇ should move left from the top (counterclockwise)")

    def test_rieul_top_down_right_then_middle_then_bottom_left(self):
        # ㄹ: (1) top horizontal then down on the right; (2) middle horizontal L->R;
        #     (3) down the left, then right along the bottom.
        strokes = manual_data.JAMO["ㄹ"]
        self.assertEqual(len(strokes), 3)
        # Stroke 1: starts at top-left, ends going down the right side
        s1 = strokes[0]
        self.assertLess(s1[0][0], 0.4, f"ㄹ stroke 1 should start at top-left, got x={s1[0][0]}")
        self.assertGreater(s1[-1][0], 0.7, f"ㄹ stroke 1 should end down on the right, got x={s1[-1][0]}")
        # Stroke 2: middle horizontal, left to right
        s2 = strokes[1]
        self.assertTrue(0.45 < s2[0][1] < 0.6, f"ㄹ stroke 2 should be in the middle, got y={s2[0][1]}")
        self.assertLess(s2[0][0], s2[-1][0], f"ㄹ stroke 2 should go left to right")
        # Stroke 3: starts on left side, ends at bottom-right
        s3 = strokes[2]
        self.assertLess(s3[0][0], 0.4, f"ㄹ stroke 3 should start on the left, got x={s3[0][0]}")
        self.assertGreater(s3[-1][0], 0.7, f"ㄹ stroke 3 should end at bottom-right, got x={s3[-1][0]}")


class SourceLoaderTests(unittest.TestCase):
    def test_ja_sources_kana_helpers(self):
        self.assertEqual(len(ja_sources.KANA_GLYPHS), 185)
        self.assertTrue(ja_sources.is_kana_glyph("あ"))
        self.assertTrue(ja_sources.is_kana_glyph("ア"))
        self.assertTrue(ja_sources.is_kana_glyph("々"))
        self.assertFalse(ja_sources.is_kana_glyph("一"))
        self.assertFalse(ja_sources.is_kana_glyph("A"))
        self.assertTrue(ja_sources.is_cjk_kanji("一"))
        self.assertTrue(ja_sources.is_cjk_kanji("々"))
        self.assertFalse(ja_sources.is_cjk_kanji("あ"))
        self.assertTrue(ja_sources.is_practice_char("あ"))
        self.assertTrue(ja_sources.is_practice_char("一"))
        self.assertFalse(ja_sources.is_practice_char("。"))
        self.assertFalse(ja_sources.is_practice_char("1"))
        self.assertEqual(ja_sources.kana_metadata("あ"), ("あ", "hiragana a"))
        self.assertEqual(ja_sources.kana_metadata("ア"), ("ア", "katakana a"))
        self.assertEqual(ja_sources.kana_metadata("ゃ")[0], "ゃ")
        self.assertEqual(ja_sources.kana_metadata("々"), ("々", "kanji repetition mark"))
        for glyph in ja_sources.KANA_GLYPHS:
            reading, meaning = ja_sources.kana_metadata(glyph)
            self.assertTrue(reading and meaning, glyph)

    def test_ja_sources_romaji_to_kana(self):
        self.assertEqual(ja_sources.romaji_to_kana("SHUTSU"), "しゅつ")
        self.assertEqual(ja_sources.romaji_to_kana("YASU.MU"), "やす.む")
        self.assertEqual(ja_sources.romaji_to_kana("-DERU"), "-でる")
        self.assertEqual(ja_sources.romaji_to_kana("GAKKOU"), "がっこう")
        self.assertEqual(ja_sources.romaji_to_kana("NIPPON"), "にっぽん")
        self.assertEqual(ja_sources.romaji_to_kana("TOU"), "とう")
        self.assertEqual(ja_sources.romaji_to_kana(""), "")
        # Already-kana input passes through unchanged.
        self.assertEqual(ja_sources.romaji_to_kana("あいう"), "あいう")
        with self.assertRaises(normalize.PipelineError):
            ja_sources.romaji_to_kana("QZX")  # not convertible

    def test_ja_sources_furigana_to_kana(self):
        self.assertEqual(ja_sources.furigana_to_kana("{私|わたし}は{学生|がくせい}です。"), "わたしはがくせいです。")
        self.assertEqual(ja_sources.furigana_to_kana("カタカナ。"), "カタカナ。")
        with self.assertRaises(normalize.PipelineError):
            ja_sources.furigana_to_kana("{壊れた")
        with self.assertRaises(normalize.PipelineError):
            ja_sources.furigana_to_kana(None)

    def test_ja_sources_svg_path_and_kanjivg(self):
        points = ja_sources.parse_svg_path("M 10 20 C 10 20 30 40 50 60", curve_segments=2)
        self.assertEqual(points[0], [10.0, 20.0])
        self.assertEqual(points[-1], [50.0, 60.0])
        self.assertEqual(len(points), 3)
        self.assertEqual(ja_sources.parse_svg_path("M 10 10 L 20 20 L 30 30")[-1], [30.0, 30.0])
        self.assertEqual(ja_sources.parse_svg_path("M 10 10 l 10 10")[-1], [20.0, 20.0])
        self.assertEqual(ja_sources.parse_svg_path("M 10 10 H 20 V 30 z")[-1], [10.0, 10.0])
        with self.assertRaises(normalize.PipelineError):
            ja_sources.parse_svg_path("")
        with self.assertRaises(normalize.PipelineError):
            ja_sources.parse_svg_path("M 10 10 C 1 2")

        xml = (
            '<kanji id="kvg:kanji_04e00">'
            '<g><path d="M 10 10 C 10 10 50 50 100 100"/></g>'
            "</kanji>"
        )
        parsed = ja_sources.parse_kanjivg(gzip.compress(xml.encode("utf-8")))
        self.assertEqual(list(parsed), ["一"])
        self.assertEqual(len(parsed["一"]), 1)
        for x, y in parsed["一"][0]:
            self.assertTrue(0.0 <= x <= 1.0 and 0.0 <= y <= 1.0)
        # Filtering keeps only requested glyphs; malformed XML is rejected.
        self.assertEqual(ja_sources.parse_kanjivg(xml.encode("utf-8"), glyphs=["二"]), {})
        with self.assertRaises(normalize.PipelineError):
            ja_sources.parse_kanjivg(b"not xml")

    def test_ko_sources_pzda_parsing(self):
        module = 'const vocabulary = [{"id":"v1","ko":"사과"}];\nexport default vocabulary;\n'
        self.assertEqual(ko_sources.parse_pzda_module(module), [{"id": "v1", "ko": "사과"}])
        with self.assertRaises(normalize.PipelineError):
            ko_sources.parse_pzda_module("const vocabulary = [];")
        with self.assertRaises(normalize.PipelineError):
            ko_sources.parse_pzda_module("nothing here")
        parsed = ko_sources.parse_pzda_entries("12", [{
            "id": "v1", "ko": "사과", "en": "apple", "defKo": "사과",
            "ex": "사과를 먹어요.", "exEn": "I eat an apple.",
        }])
        self.assertEqual(parsed[0]["levelId"], "ko-topik12")
        self.assertEqual(parsed[0]["topik"], "TOPIK 1-2")
        self.assertEqual(parsed[0]["course"], "12")
        with self.assertRaises(normalize.PipelineError):
            ko_sources.parse_pzda_entries("99", [])
        bad = [{"id": "v1", "ko": "사과", "en": "", "defKo": "사과", "ex": "x", "exEn": "y"}]
        with self.assertRaises(normalize.PipelineError):
            ko_sources.parse_pzda_entries("12", bad)


class BundleTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        words, unihan = fixture_zh_sources()
        cls._bundles = {
            "zh": build_content.build_bundle(
                "zh",
                fetch=fake_hanzi,
                hsk_words=words,
                unihan=unihan,
                stories=fixture_zh_stories(),
            ),
        }
        vocab, kanji, strokes, stories = fixture_ja_sources()
        cls._bundles["ja"] = build_content.build_bundle(
            "ja",
            ja_vocab=vocab,
            ja_kanji=kanji,
            ja_unihan={},
            kanjivg_strokes=strokes,
            stories=stories,
        )
        entries, stories = fixture_ko_sources()
        cls._bundles["ko"] = build_content.build_bundle(
            "ko", pzda_entries=entries, stories=stories
        )

    def _bundle(self, language: str):
        return self._bundles[language]

    def test_zh_bundle_shape_and_validation(self):
        bundle = self._bundle("zh")
        self.assertEqual(normalize.validate_bundle(bundle, language="zh"), [])
        self.assertEqual(
            [lv["id"] for lv in bundle["levels"]],
            ["zh-hsk1", "zh-hsk2", "zh-hsk3", "zh-hsk4", "zh-hsk5", "zh-hsk6"],
        )
        self.assertEqual(
            [lv["name"] for lv in bundle["levels"]],
            ["HSK 1", "HSK 2", "HSK 3", "HSK 4", "HSK 5", "HSK 6"],
        )
        self.assertEqual(
            [lv["isAdvanced"] for lv in bundle["levels"]],
            [False, False, True, True, True, True],
        )
        ids = {c["id"] for c in bundle["characters"]}
        self.assertEqual(len(ids), len(bundle["characters"]))
        # Curated starter characters keep their original IDs, levels and glyphs.
        by_id = {c["id"]: c for c in bundle["characters"]}
        self.assertEqual(by_id["zh-hsk1-yi"]["glyph"], "一")
        self.assertEqual(by_id["zh-hsk2-huo"]["levelId"], "zh-hsk2")
        self.assertEqual(by_id["zh-hsk3-ming"]["levelId"], "zh-hsk3")
        # New HSK characters use codepoint IDs at the lowest level that uses them.
        self.assertEqual(by_id["zh-hsk2-u5b66"]["glyph"], "学")
        self.assertEqual(by_id["zh-hsk2-u5b66"]["reading"], "xué")
        for c in bundle["characters"]:
            self.assertEqual([s["index"] for s in c["strokes"]], list(range(len(c["strokes"]))))
            for s in c["strokes"]:
                self.assertGreaterEqual(len(s["points"]), 1)
        stories = bundle["stories"]
        self.assertEqual(
            {s["levelId"] for s in stories},
            {"zh-hsk3", "zh-hsk4", "zh-hsk5", "zh-hsk6"},
        )
        for story in stories:
            self.assertIsNone(story["reviewedBy"])
            self.assertIsNone(story["reviewedOn"])
            self.assertTrue(story["characterIds"])
        # Every word/sentence/story reference points at a real character.
        for key in ("words", "sentences", "stories"):
            for item in bundle[key]:
                for ref in item["characterIds"]:
                    self.assertIn(ref, ids)
        # Curated word that is also HSK 1 keeps its ID and text but resolves to HSK 1.
        words = {w["id"]: w for w in bundle["words"]}
        self.assertEqual(words["zh-w-jintian"]["levelId"], "zh-hsk1")
        self.assertEqual(words["zh-w-jintian"]["text"], "今天")
        # Curated word outside the fixture HSK list keeps its original level.
        self.assertEqual(words["zh-w-zhongguo"]["levelId"], "zh-hsk3")
        # New HSK words get codepoint IDs and HSK level.
        study = words["zh-w-5b66-4e60"]
        self.assertEqual(study["text"], "学习")
        self.assertEqual(study["levelId"], "zh-hsk2")
        self.assertEqual(len(study["characterIds"]), 2)

    def test_zh_meaning_truncation_and_word_id(self):
        self.assertEqual(build_content._word_id("学习"), "zh-w-5b66-4e60")
        long_text = "word " * 40
        truncated = build_content._truncate(long_text)
        self.assertLessEqual(len(truncated), build_content.MEANING_LIMIT)
        self.assertTrue(truncated.endswith("…"))
        self.assertEqual(build_content._truncate("  short   gloss  "), "short gloss")

    def test_refs_for_text_is_language_aware(self):
        glyph_to_id = {"一": "zh-c-yi", "日": "zh-c-ri"}
        self.assertEqual(
            build_content._refs_for_text("一日。", glyph_to_id, set(glyph_to_id), "x"),
            ["zh-c-yi", "zh-c-ri"],
        )
        with self.assertRaises(normalize.PipelineError):
            build_content._refs_for_text("你好", glyph_to_id, set(glyph_to_id), "x")
        ja_ids = {"あ": "ja-a", "一": "ja-ichi", "ア": "ja-a-k"}
        self.assertEqual(
            build_content._refs_for_text("あ、一。ABC 123 ア", ja_ids, set(ja_ids), "x", language="ja"),
            ["ja-a", "ja-ichi", "ja-a-k"],
        )
        ko_ids = {"가": "ko-ga", "나": "ko-na"}
        self.assertEqual(
            build_content._refs_for_text("가나. 123", ko_ids, set(ko_ids), "x", language="ko"),
            ["ko-ga", "ko-na"],
        )
        with self.assertRaises(normalize.PipelineError):
            build_content._refs_for_text("...", ko_ids, set(ko_ids), "x", language="ko")
        with self.assertRaises(normalize.PipelineError):
            build_content._refs_for_text("x", glyph_to_id, set(glyph_to_id), "x", language="xx")

    def test_zh_rejects_story_rules_violations(self):
        words, unihan = fixture_zh_sources()
        good = fixture_zh_stories()
        # Story in a non-advanced level is rejected.
        bad_level = [_tiny_story("zh-st-fx-bad", "zh-hsk1", "一日。", "yī rì.", "一日", "yī rì")]
        with self.assertRaises(normalize.PipelineError) as ctx:
            build_content.build_bundle(
                "zh", fetch=fake_hanzi, hsk_words=words, unihan=unihan, stories=bad_level
            )
        self.assertIn("non-advanced", str(ctx.exception))
        # Fewer than three stories in an advanced level is rejected.
        with self.assertRaises(normalize.PipelineError) as ctx:
            build_content.build_bundle(
                "zh", fetch=fake_hanzi, hsk_words=words, unihan=unihan, stories=good[:-1]
            )
        self.assertIn("at least 3 required", str(ctx.exception))
        # A story may not use a character introduced at a later level.
        later = list(good)
        later[0] = _tiny_story("zh-st-fx-later", "zh-hsk3", "丁。", "dīng.", "丁", "dīng")
        with self.assertRaises(normalize.PipelineError) as ctx:
            build_content.build_bundle(
                "zh", fetch=fake_hanzi, hsk_words=words, unihan=unihan, stories=later
            )
        self.assertIn("later level", str(ctx.exception))

    def test_ja_bundle_has_kana_kanji_sources_and_tatoeba_ids(self):
        bundle = self._bundle("ja")
        self.assertEqual(normalize.validate_bundle(bundle, language="ja"), [])
        self.assertEqual(
            [lv["id"] for lv in bundle["levels"]],
            ["ja-kana", "ja-n5", "ja-n4", "ja-n3", "ja-n2", "ja-n1"],
        )
        self.assertEqual(
            [lv["isAdvanced"] for lv in bundle["levels"]],
            [False, False, False, True, True, True],
        )
        curated_kana_ids = {f"ja-c-kana-{key}" for key, _g, _r, _m in build_content.JA_KANA}
        # All KanjiVG kana + 13 fixture kanji.
        self.assertEqual(len(bundle["characters"]), len(ja_sources.KANA_GLYPHS) + 13)
        ids = {c["id"] for c in bundle["characters"]}
        glyphs = {c["glyph"] for c in bundle["characters"]}
        curated_kana_ids = {f"ja-c-kana-{key}" for key, _g, _r, _m in build_content.JA_KANA}
        self.assertTrue(set(ja_sources.KANA_GLYPHS) <= glyphs)
        self.assertTrue({"一", "日", "犬", "猫", "鳥", "魚"} <= glyphs)
        self.assertEqual(sum(1 for i in ids if i in curated_kana_ids), 10)
        self.assertIn("ja-c-n5-ichi", ids)
        by_id = {c["id"]: c for c in bundle["characters"]}
        self.assertEqual(by_id["ja-c-n5-ichi"]["reading"], "いち")
        self.assertEqual(by_id["ja-c-n4-u72ac"]["levelId"], "ja-n4")
        self.assertIn("on:", by_id["ja-c-n4-u72ac"]["reading"])
        self.assertIn("kun:", by_id["ja-c-n4-u72ac"]["reading"])
        # No Japanese character ID collides with a Mandarin-style ID.
        self.assertFalse(any(i.startswith("zh-") for i in ids))
        # Every kana and kanji has packaged strokes.
        for char in bundle["characters"]:
            self.assertTrue(char["strokes"], char["id"])
        # Curated kana words and curated N5 words survive alongside OpenJLPT words.
        words = {w["id"]: w for w in bundle["words"]}
        self.assertIn("ja-w-kana-asa", words)
        self.assertIn("ja-w-yamakawa", words)
        self.assertIn("ja-w-t000000001", words)
        self.assertEqual(words["ja-w-t000000005"]["levelId"], "ja-n1")
        # Furigana markup is converted into plain kana readings.
        sentences = {s["id"]: s for s in bundle["sentences"]}
        example = sentences["ja-s-tfx-1"]
        self.assertEqual(example["reading"], "いちです。")
        self.assertNotIn("{", example["reading"])
        self.assertEqual(example["levelId"], "ja-n5")
        self.assertNotIn("ja-s-tfx-7", sentences)  # empty furigana skipped
        for sentence in bundle["sentences"]:
            self.assertTrue(sentence["characterIds"])
            for ref in sentence["characterIds"]:
                self.assertIn(ref, ids)
        # Stories live only in advanced levels, 3 each, all unreviewed.
        stories = bundle["stories"]
        self.assertEqual(len(stories), 9)
        self.assertEqual({s["levelId"] for s in stories}, {"ja-n3", "ja-n2", "ja-n1"})
        for story in stories:
            self.assertIsNone(story["reviewedBy"])
            self.assertIsNone(story["reviewedOn"])
            self.assertTrue(story["characterIds"])
            for ref in story["characterIds"]:
                self.assertIn(ref, ids)

    def test_ja_story_rules_reject_kanji_readings_and_non_advanced(self):
        vocab, kanji, strokes, stories = fixture_ja_sources()
        bad_reading = [dict(s) for s in stories]
        bad_reading[0] = _tiny_story(
            "ja-st-fx-bad", "ja-n3", "いち。", "一。", "いち", "いち"
        )
        with self.assertRaises(normalize.PipelineError) as ctx:
            build_content.build_bundle(
                "ja", ja_vocab=vocab, ja_kanji=kanji, ja_unihan={},
                kanjivg_strokes=strokes, stories=bad_reading,
            )
        self.assertIn("reading contains kanji", str(ctx.exception))
        empty_reading = [dict(s) for s in stories]
        empty_reading[0] = _tiny_story(
            "ja-st-fx-empty", "ja-n3", "いち。", "", "いち", "いち"
        )
        with self.assertRaises(normalize.PipelineError) as ctx:
            build_content.build_bundle(
                "ja", ja_vocab=vocab, ja_kanji=kanji, ja_unihan={},
                kanjivg_strokes=strokes, stories=empty_reading,
            )
        self.assertIn("no reading aid", str(ctx.exception))
        # A later-level kanji in an earlier story is rejected.
        later = [dict(s) for s in stories]
        later[0] = _tiny_story("ja-st-fx-later", "ja-n3", "魚。", "さかな。", "魚", "さかな")
        with self.assertRaises(normalize.PipelineError) as ctx:
            build_content.build_bundle(
                "ja", ja_vocab=vocab, ja_kanji=kanji, ja_unihan={},
                kanjivg_strokes=strokes, stories=later,
            )
        self.assertIn("later level", str(ctx.exception))

    def test_ko_bundle_jamo_and_syllable_strokes(self):
        bundle = self._bundle("ko")
        self.assertEqual(normalize.validate_bundle(bundle, language="ko"), [])
        self.assertEqual(
            [lv["id"] for lv in bundle["levels"]],
            ["ko-hangul", "ko-topik12", "ko-topik34", "ko-topik56"],
        )
        self.assertEqual(
            [lv["isAdvanced"] for lv in bundle["levels"]],
            [False, False, True, True],
        )
        # 40 jamo + 12 curated syllables + 14 fixture syllables.
        self.assertEqual(len(bundle["characters"]), 66)
        by_glyph = {c["glyph"]: c for c in bundle["characters"]}
        self.assertEqual(by_glyph["ㄱ"]["id"], "ko-c-giyeok")
        self.assertEqual(by_glyph["가"]["id"], "ko-c-ga")
        self.assertEqual(by_glyph["가"]["levelId"], "ko-hangul")
        self.assertEqual(by_glyph["과"]["levelId"], "ko-topik12")
        self.assertEqual(by_glyph["만"]["levelId"], "ko-topik34")
        self.assertEqual(by_glyph["우"]["levelId"], "ko-topik56")
        self.assertEqual(by_glyph["우"]["reading"], "u")
        for c in bundle["characters"]:
            self.assertGreaterEqual(len(c["strokes"]), 1)
        # Curated words keep their IDs; 바다 resolves to TOPIK 1-2.
        words = {w["id"]: w for w in bundle["words"]}
        self.assertEqual(words["ko-w-bada"]["levelId"], "ko-topik12")
        self.assertEqual(words["ko-w-nara"]["levelId"], "ko-hangul")
        self.assertEqual(words["ko-w-v9001"]["text"], "사과")
        self.assertEqual(words["ko-w-v9001"]["reading"], "sagwa")
        self.assertEqual(words["ko-w-v9001"]["levelId"], "ko-topik12")
        self.assertEqual(words["ko-w-v9003"]["reading"], "uri")
        # Cross-level word reference (바다 uses 다 from Hangul basics) is valid.
        bada = words["ko-w-bada"]
        self.assertEqual(len(bada["characterIds"]), 2)
        ids = {c["id"] for c in bundle["characters"]}
        for sentence in bundle["sentences"]:
            self.assertTrue(sentence["reading"])
            for ref in sentence["characterIds"]:
                self.assertIn(ref, ids)
        self.assertEqual(len(bundle["sentences"]), 9)  # 6 curated + 3 PZDA examples
        # Stories only in TOPIK 3-4 and 5-6, 3 each, all unreviewed.
        stories = bundle["stories"]
        self.assertEqual(len(stories), 6)
        self.assertEqual({s["levelId"] for s in stories}, {"ko-topik34", "ko-topik56"})
        for story in stories:
            self.assertIsNone(story["reviewedBy"])
            self.assertIsNone(story["reviewedOn"])
            self.assertEqual(story["titleReading"], "gana")
            self.assertTrue(story["characterIds"])

    def test_ko_story_rules_reject_later_syllables(self):
        entries, stories = fixture_ko_sources()
        later = [dict(s) for s in stories]
        # 우리 is already packaged at TOPIK 5-6 by the PZDA entry, so a TOPIK 3-4
        # story using it introduces the syllable too late.
        later[0] = _tiny_story("ko-st-fx-later", "ko-topik34", "우리.", "uri.", "우리", "uri")
        with self.assertRaises(normalize.PipelineError) as ctx:
            build_content.build_bundle("ko", pzda_entries=entries, stories=later)
        self.assertIn("later level", str(ctx.exception))

    def test_validate_bundle_reports_problems(self):
        bad = {
            "schemaVersion": 2,
            "language": "xx",
            "levels": [{"id": "l", "name": "L", "order": 0}],
            "characters": [{
                "id": "c", "levelId": "missing", "glyph": "x", "reading": "", "meaning": "",
                "strokes": [{"index": 1, "points": [[1.5, -1]]}],
            }],
            "words": [{"id": "w", "levelId": "missing", "text": "x", "reading": "", "meaning": "", "characterIds": ["nope"]}],
        }
        errors = normalize.validate_bundle(bad)
        joined = "\n".join(errors)
        self.assertIn("schemaVersion", joined)
        self.assertIn("unknown language", joined)
        self.assertIn("references unknown level", joined)
        self.assertIn("stroke 0 has index 1", joined)
        self.assertIn("invalid point", joined)
        self.assertIn("references unknown character", joined)
        self.assertIn("no reading aid", joined)

    def test_duplicate_ids_are_reported(self):
        bundle = copy.deepcopy(self._bundle("ko"))
        bundle["characters"].append(dict(bundle["characters"][0]))
        errors = normalize.validate_bundle(bundle)
        self.assertTrue(any("duplicate character id" in e for e in errors))


class ZhSourcesTests(unittest.TestCase):
    def test_parse_hsk_entries_normalises_and_rejects_incomplete(self):
        raw = [{
            "simplified": "学习",
            "frequency": 42,
            "forms": [{
                "transcriptions": {"pinyin": "xué xí"},
                "meanings": ["to study", "to learn"],
            }],
        }]
        parsed = zh_sources.parse_hsk_entries(2, raw)
        self.assertEqual(parsed, [{
            "level": 2,
            "simplified": "学习",
            "pinyin": "xué xí",
            "meaning": "to study",
            "frequency": 42,
        }])
        missing = [{"simplified": "好", "frequency": 1, "forms": [{"transcriptions": {"pinyin": "hǎo"}}]}]
        with self.assertRaises(normalize.PipelineError):
            zh_sources.parse_hsk_entries(1, missing)
        no_freq = [{
            "simplified": "好",
            "forms": [{"transcriptions": {"pinyin": "hǎo"}, "meanings": ["good"]}],
        }]
        self.assertEqual(zh_sources.parse_hsk_entries(1, no_freq)[0]["frequency"], 1_000_000)

    def test_parse_hsk_entries_skips_surname_variant_and_bound_forms(self):
        raw = [
            {
                "simplified": "都",
                "forms": [
                    {"transcriptions": {"pinyin": "Dū"}, "meanings": ["surname Du"]},
                    {"transcriptions": {"pinyin": "dōu"}, "meanings": ["all; both; entirely", "already"]},
                    {"transcriptions": {"pinyin": "dū"}, "meanings": ["capital city"]},
                ],
            },
            {
                "simplified": "还",
                "forms": [
                    {"transcriptions": {"pinyin": "Huán"}, "meanings": ["surname Huan"]},
                    {"transcriptions": {"pinyin": "hái"}, "meanings": ["still; yet", "also"]},
                ],
            },
            {
                "simplified": "冷",
                "forms": [
                    {"transcriptions": {"pinyin": "Lěng"}, "meanings": ["surname Leng"]},
                    {"transcriptions": {"pinyin": "lěng"}, "meanings": ["cold"]},
                ],
            },
            {
                "simplified": "干",
                "forms": [
                    {"transcriptions": {"pinyin": "gān"}, "meanings": ["old variant of 干"]},
                    {"transcriptions": {"pinyin": "gàn"}, "meanings": ["to do; to work"]},
                ],
            },
            {
                "simplified": "成功",
                "forms": [
                    {"transcriptions": {"pinyin": "Chéng gōng"}, "meanings": ["Chenggong town"]},
                    {"transcriptions": {"pinyin": "chéng gōng"}, "meanings": ["success"]},
                ],
            },
        ]
        parsed = {row["simplified"]: (row["pinyin"], row["meaning"]) for row in zh_sources.parse_hsk_entries(1, raw)}
        self.assertEqual(parsed["都"], ("dōu", "all; both; entirely"))
        self.assertEqual(parsed["还"], ("hái", "still; yet; also"))
        self.assertEqual(parsed["冷"], ("lěng", "cold"))
        self.assertEqual(parsed["干"], ("gàn", "to do; to work; to manage"))
        self.assertEqual(parsed["成功"], ("chéng gōng", "success"))

    def test_parse_hsk_entries_uses_unihan_reading_for_single_characters(self):
        raw = [{
            "simplified": "读",
            "forms": [
                {"transcriptions": {"pinyin": "dòu"}, "meanings": ["comma"]},
                {"transcriptions": {"pinyin": "dú"}, "meanings": ["to read out; to read aloud"]},
            ],
        }]
        without = zh_sources.parse_hsk_entries(1, raw)[0]
        self.assertEqual((without["pinyin"], without["meaning"]), ("dòu", "comma"))
        unihan = {"读": {"reading": "dú", "meaning": "read"}}
        with_unihan = zh_sources.parse_hsk_entries(1, raw, unihan=unihan)[0]
        self.assertEqual((with_unihan["pinyin"], with_unihan["meaning"]), ("dú", "to read out; to read aloud"))

    def test_parse_hsk_entries_respects_curated_overrides(self):
        raw = [
            {
                "simplified": "着",
                "forms": [
                    {"transcriptions": {"pinyin": "zhāo"}, "meanings": ["(chess) move"]},
                    {"transcriptions": {"pinyin": "zhe"}, "meanings": ["aspect particle"]},
                ],
            },
            {
                "simplified": "长",
                "forms": [
                    {"transcriptions": {"pinyin": "zhǎng"}, "meanings": ["chief"]},
                    {"transcriptions": {"pinyin": "cháng"}, "meanings": ["length"]},
                ],
            },
            {
                "simplified": "超市",
                "forms": [
                    {"transcriptions": {"pinyin": "chāo shì"}, "meanings": ["supermarket (abbr. for 超级市场)"]},
                ],
            },
            {
                "simplified": "老板",
                "forms": [
                    {"transcriptions": {"pinyin": "lǎo bǎn"}, "meanings": ["variant of 老板"]},
                ],
            },
            {
                "simplified": "丑",
                "forms": [
                    {"transcriptions": {"pinyin": "Chǒu"}, "meanings": ["surname Chou"]},
                    {"transcriptions": {"pinyin": "chǒu"}, "meanings": ["clown"]},
                ],
            },
        ]
        parsed = {row["simplified"]: (row["pinyin"], row["meaning"]) for row in zh_sources.parse_hsk_entries(1, raw)}
        self.assertEqual(parsed["着"], ("zhe", "aspect particle indicating action in progress or ongoing state"))
        self.assertEqual(parsed["长"], ("cháng", "long; length"))
        self.assertEqual(parsed["超市"], ("chāo shì", "supermarket"))
        self.assertEqual(parsed["老板"], ("lǎo bǎn", "boss; business proprietor"))
        self.assertEqual(parsed["丑"], ("chǒu", "shameful; ugly; disgraceful"))

    def test_parse_hsk_entries_falls_back_when_every_form_is_suspicious(self):
        raw = [{
            "simplified": "某",
            "forms": [
                {"transcriptions": {"pinyin": "mǒu"}, "meanings": ["surname Mou"]},
                {"transcriptions": {"pinyin": "mǒu"}, "meanings": ["abbr. for something"]},
            ],
        }]
        parsed = zh_sources.parse_hsk_entries(1, raw)[0]
        self.assertEqual((parsed["pinyin"], parsed["meaning"]), ("mǒu", "surname Mou"))

    def test_clean_character_gloss_removes_dictionary_noise(self):
        self.assertEqual(
            zh_sources.clean_character_gloss("fish; surname; Kangxi radical 195"),
            "fish",
        )
        self.assertEqual(
            zh_sources.clean_character_gloss(
                "woman, girl; feminine; Kangxi radical 38; 10th lunar mansion, "
                "determinative star ε Aquarii (Albali)"
            ),
            "woman, girl; feminine",
        )
        self.assertEqual(
            zh_sources.clean_character_gloss("to compare, liken; comparison; than; hexagram ䷇"),
            "to compare, liken; comparison; than",
        )
        self.assertEqual(
            zh_sources.clean_character_gloss("prefix for people's names; used in transliteration"),
            "prefix for people's names",
        )
        self.assertEqual(zh_sources.clean_character_gloss("surname"), "surname")

    def test_parse_unihan_uses_first_reading_and_requires_gloss(self):
        text = "\n".join([
            "# comment",
            "U+5B66\tkMandarin\txué",
            "U+5B66\tkDefinition\tstudy, learn",
            "U+90FD\tkMandarin\tdōu dū",
            "U+90FD\tkDefinition\tall, both",
            "U+597D\tkMandarin\thǎo",
        ])
        parsed = zh_sources.parse_unihan_readings(text)
        self.assertEqual(parsed["学"], {"reading": "xué", "meaning": "study, learn"})
        self.assertEqual(parsed["都"], {"reading": "dōu", "meaning": "all, both"})
        self.assertNotIn("好", parsed)  # no definition, so skipped

    def test_parse_unihan_japanese_readings_and_gloss(self):
        text = "\n".join([
            "U+51FA\tkJapaneseOn\tSHUTSU",
            "U+51FA\tkJapaneseKun\tDERU DASU",
            "U+51FA\tkDefinition\tcome out",
            "U+597D\tkJapaneseOn\tKOU",
        ])
        parsed = zh_sources.parse_unihan_japanese(text)
        self.assertEqual(parsed["出"], {
            "onyomi": ["SHUTSU"], "kunyomi": ["DERU", "DASU"], "meaning": "come out",
        })
        self.assertNotIn("好", parsed)  # no gloss, so skipped

    def test_cached_sources_load_offline_and_report_missing_cache(self):
        import tempfile
        import zipfile

        with tempfile.TemporaryDirectory() as tmp:
            raw_dir = Path(tmp)
            hsk_dir = raw_dir / "hsk"
            hsk_dir.mkdir()
            (hsk_dir / "old-1.json").write_text(
                json.dumps([{
                    "simplified": "学习",
                    "frequency": 3,
                    "forms": [{
                        "transcriptions": {"pinyin": "xué xí"},
                        "meanings": ["to study"],
                    }],
                }], ensure_ascii=False),
                encoding="utf-8",
            )
            words = zh_sources.load_hsk_words(levels=(1,), raw_dir=raw_dir, offline=True)
            self.assertEqual(words[0]["simplified"], "学习")
            with self.assertRaises(normalize.PipelineError):
                zh_sources.load_hsk_words(levels=(2,), raw_dir=raw_dir, offline=True)

            unihan_dir = raw_dir / "unihan"
            unihan_dir.mkdir()
            readings = "U+5B66\tkMandarin\txué\nU+5B66\tkDefinition\tstudy, learn\n"
            with zipfile.ZipFile(unihan_dir / "Unihan.zip", "w") as archive:
                archive.writestr("Unihan_Readings.txt", readings)
            unihan = zh_sources.load_unihan(raw_dir=raw_dir, offline=True)
            self.assertEqual(unihan["学"], {"reading": "xué", "meaning": "study, learn"})
        with tempfile.TemporaryDirectory() as empty:
            with self.assertRaises(normalize.PipelineError):
                zh_sources.load_unihan(raw_dir=Path(empty), offline=True)


class ShippedAssetsTests(unittest.TestCase):
    assets = build_content.DEFAULT_OUT

    @classmethod
    def setUpClass(cls):
        cls.bundles = {}
        for language in ("zh", "ja", "ko"):
            path = cls.assets / "content" / f"{language}.json"
            cls.bundles[language] = json.loads(path.read_text(encoding="utf-8")) if path.exists() else None

    def test_assets_exist_and_parse(self):
        for language in ("zh", "ja", "ko"):
            self.assertIsNotNone(self.bundles[language], f"run tools/pipeline/build_content.py to create {language}.json")
            bundle = self.bundles[language]
            self.assertEqual(normalize.validate_bundle(bundle, language=language), [])

    def test_shipped_content_meets_g2_scale_and_level_rules(self):
        expected_levels = {
            "zh": ["zh-hsk1", "zh-hsk2", "zh-hsk3", "zh-hsk4", "zh-hsk5", "zh-hsk6"],
            "ja": ["ja-kana", "ja-n5", "ja-n4", "ja-n3", "ja-n2", "ja-n1"],
            "ko": ["ko-hangul", "ko-topik12", "ko-topik34", "ko-topik56"],
        }
        minimums = {
            "zh": (2500, 4900, 50, 12),
            "ja": (2700, 7600, 9500, 9),
            "ko": (1100, 5500, 5700, 6),
        }
        for language, level_ids in expected_levels.items():
            bundle = self.bundles[language]
            self.assertEqual([lv["id"] for lv in bundle["levels"]], level_ids, language)
            min_chars, min_words, min_sentences, min_stories = minimums[language]
            self.assertGreaterEqual(len(bundle["characters"]), min_chars, language)
            self.assertGreaterEqual(len(bundle["words"]), min_words, language)
            self.assertGreaterEqual(len(bundle["sentences"]), min_sentences, language)
            self.assertGreaterEqual(len(bundle["stories"]), min_stories, language)
            ids = {c["id"] for c in bundle["characters"]}
            for level in bundle["levels"]:
                lid = level["id"]
                self.assertTrue(any(c["levelId"] == lid for c in bundle["characters"]), (language, lid))
                self.assertTrue(any(w["levelId"] == lid for w in bundle["words"]), (language, lid))
                self.assertTrue(any(s["levelId"] == lid for s in bundle["sentences"]), (language, lid))
                level_stories = [st for st in bundle["stories"] if st["levelId"] == lid]
                if level["isAdvanced"]:
                    self.assertGreaterEqual(len(level_stories), 3, (language, lid))
                else:
                    self.assertEqual(level_stories, [], (language, lid))
            for key in ("words", "sentences", "stories"):
                for item in bundle[key]:
                    self.assertTrue(item["characterIds"], (language, key, item["id"]))
                    for ref in item["characterIds"]:
                        self.assertIn(ref, ids, (language, key, item["id"]))

    def test_all_shipped_stories_are_flagged_unreviewed(self):
        for language, bundle in self.bundles.items():
            for story in bundle["stories"]:
                self.assertIsNone(story["reviewedBy"], (language, story["id"]))
                self.assertIsNone(story["reviewedOn"], (language, story["id"]))
                self.assertTrue(story["titleReading"].strip(), (language, story["id"]))
                for para in story["paragraphs"]:
                    self.assertTrue(para["text"].strip())
                    self.assertTrue(para["reading"].strip())
                    self.assertTrue(para["translation"].strip())

    def test_shipped_zh_preserves_starter_ids_and_curated_readings(self):
        bundle = self.bundles["zh"]
        char_ids = {c["id"] for c in bundle["characters"]}
        for starter in ("zh-hsk1-yi", "zh-hsk2-huo", "zh-hsk3-ming"):
            self.assertIn(starter, char_ids)
        words = {w["id"]: w for w in bundle["words"]}
        self.assertEqual(words["zh-w-jintian"]["levelId"], "zh-hsk1")
        self.assertEqual(words["zh-w-zhongguo"]["levelId"], "zh-hsk1")
        self.assertTrue(all(c["reading"].strip() and c["meaning"].strip() for c in bundle["characters"]))
        self.assertTrue(all(len(w["meaning"]) <= build_content.MEANING_LIMIT for w in bundle["words"]))

    def test_shipped_zh_has_no_surname_or_variant_glosses(self):
        bundle = self.bundles["zh"]
        for word in bundle["words"]:
            self.assertFalse(
                zh_sources.is_suspicious_gloss(word["meaning"]),
                (word["text"], word["meaning"]),
            )
        char_noise = re.compile(
            r"(?i)\bsurname\b|kangxi|\bradical\b|\blunar mansion\b|\bhexagram\b|"
            r"\bused in\b|\babbr\."
        )
        for character in bundle["characters"]:
            self.assertIsNone(char_noise.search(character["meaning"]), (character["glyph"], character["meaning"]))

    def test_shipped_zh_common_single_character_readings_and_glosses(self):
        bundle = self.bundles["zh"]
        chars = {c["glyph"]: c for c in bundle["characters"]}
        words = {w["text"]: w for w in bundle["words"]}
        char_expectations = {
            "还": "hái",
            "都": "dōu",
            "长": "cháng / zhǎng",
            "得": "dé / de / děi",
            "着": "zhe",
            "和": "hé",
            "要": "yào",
            "能": "néng",
            "干": "gān / gàn",
        }
        for glyph, reading in char_expectations.items():
            self.assertEqual(chars[glyph]["reading"], reading, glyph)
        word_expectations = {
            "还": ("hái", "still; yet; also"),
            "都": ("dōu", "all; both; entirely"),
            "长": ("cháng", "long; length"),
            "得": ("dé", "to obtain; to get"),
            "着": ("zhe", "aspect particle indicating action in progress or ongoing state"),
            "和": ("hé", "and; together with"),
            "要": ("yào", "to want; to need; to ask for"),
            "能": ("néng", "can; to be able to"),
            "东西": ("dōng xi", "thing; stuff"),
            "多少": ("duō shao", "how much; how many"),
            "大夫": ("dài fu", "doctor; physician"),
            "地方": ("dì fang", "place; area; room"),
            "故事": ("gù shi", "story; tale"),
            "便宜": ("pián yi", "cheap; inexpensive"),
            "告诉": ("gào su", "to tell; to inform"),
            "老板": ("lǎo bǎn", "boss; business proprietor"),
            "丑": ("chǒu", "shameful; ugly; disgraceful"),
            "底": ("dǐ", "bottom; base; background"),
            "节": ("jié", "joint; node; section; festival"),
        }
        for text, (reading, meaning) in word_expectations.items():
            self.assertEqual((words[text]["reading"], words[text]["meaning"]), (reading, meaning), text)

    def test_shipped_zh_derived_characters_use_first_unihan_reading(self):
        cache = zh_sources.DEFAULT_RAW / "unihan" / "Unihan.zip"
        if not cache.exists():
            self.skipTest("Unihan cache not present")
        unihan = zh_sources.load_unihan(offline=True)
        bundle = self.bundles["zh"]
        checked = 0
        for character in bundle["characters"]:
            if "-u" not in character["id"]:
                continue  # hand-written starter character
            glyph = character["glyph"]
            expected = zh_sources.CHAR_READING_OVERRIDES.get(glyph, unihan[glyph]["reading"])
            self.assertEqual(character["reading"], expected, glyph)
            if glyph in zh_sources.CHAR_MEANING_OVERRIDES:
                expected_meaning = zh_sources.CHAR_MEANING_OVERRIDES[glyph]
            else:
                expected_meaning = zh_sources.clean_character_gloss(unihan[glyph]["meaning"])
            self.assertEqual(
                character["meaning"],
                build_content._truncate(expected_meaning),
                glyph,
            )
            checked += 1
        self.assertGreater(checked, 2500)

    def test_shipped_ja_has_kana_kanji_and_no_shared_zh_data(self):
        bundle = self.bundles["ja"]
        zh_ids = {c["id"] for c in self.bundles["zh"]["characters"]}
        ids = {c["id"] for c in bundle["characters"]}
        self.assertFalse(ids & zh_ids)
        glyphs = {c["glyph"] for c in bundle["characters"]}
        curated_kana_ids = {f"ja-c-kana-{key}" for key, _g, _r, _m in build_content.JA_KANA}
        self.assertTrue(set(ja_sources.KANA_GLYPHS) <= glyphs)
        self.assertEqual(sum(1 for i in ids if i in curated_kana_ids), 10)
        self.assertGreaterEqual(sum(1 for i in ids if i.startswith("ja-c-n5-")), 10)
        self.assertIn("ja-c-n5-ichi", ids)
        self.assertIn("ja-w-yamakawa", {w["id"] for w in bundle["words"]})
        sentences = {s["id"]: s for s in bundle["sentences"]}
        self.assertIn("ja-s-kana-ohayou", sentences)
        tatoeba = [s for s in bundle["sentences"] if s["id"].startswith("ja-s-t")]
        self.assertGreaterEqual(len(tatoeba), 9000)
        for sentence in tatoeba[:50]:
            self.assertNotIn("{", sentence["reading"])
            self.assertTrue(sentence["reading"].strip())
        self.assertTrue(all(w["reading"].strip() for w in bundle["words"]))
        self.assertTrue(all(len(w["meaning"]) <= build_content.MEANING_LIMIT for w in bundle["words"]))

    def test_shipped_ko_has_jamo_and_syllables(self):
        bundle = self.bundles["ko"]
        chars = {c["glyph"]: c for c in bundle["characters"]}
        self.assertEqual(sum(1 for c in bundle["characters"] if c["glyph"] in manual_data.JAMO), 40)
        for glyph in ("ㄱ", "ㅏ", "ㄲ", "ㅢ", "ㅙ"):
            self.assertIn(glyph, chars)
        self.assertEqual(chars["가"]["id"], "ko-c-ga")
        self.assertEqual(chars["가"]["levelId"], "ko-hangul")
        self.assertEqual(chars["바"]["levelId"], "ko-topik12")
        self.assertGreaterEqual(len(bundle["characters"]), 1100)
        words = {w["id"]: w for w in bundle["words"]}
        self.assertEqual(words["ko-w-bada"]["levelId"], "ko-topik12")
        self.assertEqual(words["ko-w-agi"]["levelId"], "ko-topik12")
        self.assertTrue(all(w["reading"].strip() for w in bundle["words"]))
        for sentence in bundle["sentences"]:
            self.assertTrue(sentence["reading"].strip())

    def test_shipped_ja_readings_are_kana_only(self):
        bundle = self.bundles["ja"]
        for char in bundle["characters"]:
            reading = char["reading"]
            # The intentional "on:"/"kun:" labels are ASCII, but the readings
            # themselves must be kana (no romaji left over).
            body = reading.replace("on:", "").replace("kun:", "")
            self.assertFalse(re.search(r"[A-Za-z]", body), f"{char['id']}: {reading!r}")
        # Curated kana characters are their own reading aid.
        by_id = {c["id"]: c for c in bundle["characters"]}
        self.assertEqual(by_id["ja-c-kana-a-h"]["reading"], "あ")
        self.assertEqual(by_id["ja-c-kana-a-k"]["reading"], "ア")

    def test_shipped_ko_syllable_meanings_not_placeholders(self):
        bundle = self.bundles["ko"]
        chars = {c["glyph"]: c for c in bundle["characters"]}
        # No syllable keeps the degraded "X syllable" placeholder.
        for glyph, char in chars.items():
            if 0xAC00 <= ord(glyph) <= 0xD7A3:
                self.assertNotEqual(char["meaning"], f"{char['reading']} syllable")
                self.assertNotIn(" syllable", char["meaning"])
        # Jamo keep their jamo names.
        self.assertEqual(chars["ㄱ"]["meaning"], "giyeok consonant")
        self.assertEqual(chars["ㅏ"]["meaning"], "a vowel")
        # Curated starters get context/decomposition meanings now.
        self.assertNotEqual(chars["가"]["meaning"], "ga syllable")
        self.assertNotEqual(chars["바"]["meaning"], "ba syllable")

    def test_shipped_every_character_has_covering_word(self):
        for lang in ("ja", "ko"):
            bundle = self.bundles[lang]
            used = {ch for w in bundle["words"] for ch in w["text"]}
            uncovered = [
                c
                for c in bundle["characters"]
                if (
                    (lang == "ja" and ja_sources.is_practice_char(c["glyph"]))
                    or (lang == "ko" and build_content._is_hangul_practice(c["glyph"]))
                )
                and c["glyph"] not in used
            ]
            self.assertEqual(
                uncovered,
                [],
                f"{lang}: {len(uncovered)} characters have no covering word",
            )
            # Fallback words use the deterministic ja-w-c-u<hex> / ko-w-c-u<hex> ids.
            prefix = "ja-w-c-u" if lang == "ja" else "ko-w-c-u"
            for char in bundle["characters"]:
                glyph = char["glyph"]
                is_practice = (
                    ja_sources.is_practice_char(glyph)
                    if lang == "ja"
                    else build_content._is_hangul_practice(glyph)
                )
                if is_practice and glyph not in used:
                    self.assertIn(f"{prefix}{ord(glyph):04x}", {w["id"] for w in bundle["words"]})

    def test_attribution_mentions_all_licenses(self):
        path = self.assets / "ATTRIBUTION.txt"
        self.assertTrue(path.exists())
        text = path.read_text(encoding="utf-8")
        for needle in (
            "Arphic Public License",
            "hanzi-writer-data",
            "Make Me a Hanzi",
            "complete-hsk-vocabulary",
            zh_sources.HSK_COMMIT,
            "CC-CEDICT",
            "CC BY-SA 4.0",
            "Unihan",
            "Unicode License v3",
            "OpenJLPT",
            ja_sources.OPENJLPT_COMMIT,
            "KanjiVG",
            ja_sources.KANJIVG_VERSION,
            "CC BY-SA 3.0",
            "Tatoeba",
            "CC BY 2.0 FR",
            "JMdict",
            "KANJIDIC2",
            "EDRDG",
            "PZDA",
            ko_sources.PZDA_COMMIT,
            "NIKL",
            "KOGL",
            "TOPIK",
            "Revised Romanization",
        ):
            self.assertIn(needle, text, needle)
        # Mandarin section must point at the HSK source, not the Japanese source.
        mandarin = text.split("Mandarin vocabulary", 1)[1].split("Japanese (ja)", 1)[0]
        self.assertIn("complete-hsk-vocabulary", mandarin)
        self.assertNotIn("OpenJLPT", mandarin)
        for name in (
            "ARPHICPL.TXT",
            "CC-BY-SA-4.0.txt",
            "CC-BY-SA-3.0.txt",
            "UNICODE-LICENSE.txt",
            "OPENJLPT-NOTICE.txt",
            "PZDA-LICENSE.txt",
            "PZDA-CREDITS.md",
        ):
            self.assertTrue((self.assets / name).exists(), name)


class GoldenFixturesTests(unittest.TestCase):
    fixtures = Path(__file__).resolve().parents[2] / "fixtures"
    characters = fixtures / "characters"

    @classmethod
    def setUpClass(cls):
        import importlib.util

        spec = importlib.util.spec_from_file_location("generate_golden", cls.fixtures / "generate_golden.py")
        cls.generator = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(cls.generator)
        bundle = json.loads((build_content.DEFAULT_OUT / "content" / "zh.json").read_text(encoding="utf-8"))
        cls.by_id = {c["id"]: c for c in bundle["characters"]}

    def test_committed_fixtures_are_current(self):
        self.assertEqual(self.generator.main(["--check"]), 0)

    def test_fixture_schema_and_variants(self):
        files = sorted(self.characters.glob("*.json"))
        self.assertEqual(len(files), 20)
        for path in files:
            data = json.loads(path.read_text(encoding="utf-8"))
            self.assertEqual(data["schemaVersion"], 1)
            self.assertIn("not a recorded trace", data["note"])
            character = self.by_id[data["characterId"]]
            self.assertEqual(data["glyph"], character["glyph"])
            expected = [[[round(float(x), 5), round(float(y), 5)] for x, y in s["points"]] for s in character["strokes"]]
            self.assertEqual(data["expected"], expected)
            kinds = [v["kind"] for v in data["variants"]]
            self.assertEqual(kinds, ["correct", "reversed", "offset", "wrong_start", "wrong_shape"])
            for variant in data["variants"]:
                self.assertEqual(len(variant["strokes"]), len(expected))
                for stroke in variant["strokes"]:
                    self.assertGreaterEqual(len(stroke), 2)
                    for x, y in stroke:
                        self.assertGreaterEqual(x, 0.0)
                        self.assertLessEqual(x, 1.0)
                        self.assertGreaterEqual(y, 0.0)
                        self.assertLessEqual(y, 1.0)


if __name__ == "__main__":
    unittest.main()
