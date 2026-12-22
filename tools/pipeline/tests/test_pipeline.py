import json
import sys
import unittest
from pathlib import Path

PIPELINE_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PIPELINE_DIR))

import build_content  # noqa: E402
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


def fixture_zh_sources():
    """Small offline HSK/Unihan stand-ins that cover every shipped sentence glyph."""
    curated = {
        glyph
        for rows in (build_content.ZH_HSK1, build_content.ZH_HSK2, build_content.ZH_HSK3)
        for _key, glyph, _reading, _meaning in rows
    }
    texts = [text for _sid, _lid, text, _reading, _translation in build_content.ZH_SENTENCES]
    for story in build_content.ZH_STORIES:
        texts.append(story["title"])
        texts.extend(para["text"] for para in story["paragraphs"])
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
    ]
    for i, ch in enumerate(needed):
        if ch in "学习":
            continue
        words.append({
            "level": 1 + (i % 4),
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
    return unique, unihan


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


class BundleTests(unittest.TestCase):
    def _bundle(self, language: str):
        if language == "ko":
            return build_content.build_bundle(language)
        if language == "zh":
            words, unihan = fixture_zh_sources()
            return build_content.build_bundle(
                language, fetch=fake_hanzi, hsk_words=words, unihan=unihan
            )
        return build_content.build_bundle(language, fetch=fake_hanzi)

    def test_zh_bundle_shape_and_validation(self):
        bundle = self._bundle("zh")
        self.assertEqual(normalize.validate_bundle(bundle, language="zh"), [])
        self.assertEqual(
            [lv["id"] for lv in bundle["levels"]],
            ["zh-hsk1", "zh-hsk2", "zh-hsk3", "zh-hsk4"],
        )
        self.assertEqual([lv["name"] for lv in bundle["levels"]], ["HSK 1", "HSK 2", "HSK 3", "HSK 4"])
        self.assertEqual(
            [lv["isAdvanced"] for lv in bundle["levels"]], [False, False, True, True]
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
        self.assertEqual({s["levelId"] for s in stories}, {"zh-hsk3", "zh-hsk4"})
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
        # Curated word outside HSK keeps its original level.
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

    def test_zh_rejects_unpackaged_sentence_character(self):
        # Guard against silently referencing a glyph with no stroke data.
        glyph_to_id = {"一": "zh-c-yi", "日": "zh-c-ri"}
        self.assertEqual(
            build_content._refs_for_text("一日。", glyph_to_id, set(glyph_to_id), "x"),
            ["zh-c-yi", "zh-c-ri"],
        )
        with self.assertRaises(normalize.PipelineError):
            build_content._refs_for_text("你好", glyph_to_id, set(glyph_to_id), "x")

    def test_ja_bundle_has_separate_kana_and_n5_ids(self):
        bundle = self._bundle("ja")
        self.assertEqual(normalize.validate_bundle(bundle, language="ja"), [])
        self.assertEqual(len(bundle["characters"]), 20)
        ids = {c["id"] for c in bundle["characters"]}
        self.assertEqual(sum(1 for i in ids if i.startswith("ja-c-kana-")), 10)
        self.assertEqual(sum(1 for i in ids if i.startswith("ja-c-n5-")), 10)
        # No Japanese character ID collides with a Mandarin-style ID.
        self.assertFalse(any(i.startswith("zh-") for i in ids))
        self.assertEqual(bundle["stories"], [])

    def test_ko_bundle_manual_strokes(self):
        bundle = self._bundle("ko")
        self.assertEqual(normalize.validate_bundle(bundle, language="ko"), [])
        self.assertEqual(len(bundle["characters"]), 18)
        for c in bundle["characters"]:
            self.assertGreaterEqual(len(c["strokes"]), 1)
        # Cross-level word reference (바다 uses 다 from Hangul basics) is valid.
        bada = next(w for w in bundle["words"] if w["id"] == "ko-w-bada")
        self.assertEqual(len(bada["characterIds"]), 2)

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
        bundle = self._bundle("ko")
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

    def test_cached_sources_load_offline_and_report_missing_cache(self):
        import io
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

    def test_assets_exist_and_parse(self):
        for language in ("zh", "ja", "ko"):
            path = self.assets / "content" / f"{language}.json"
            self.assertTrue(path.exists(), f"run tools/pipeline/build_content.py to create {path}")
            bundle = json.loads(path.read_text(encoding="utf-8"))
            self.assertEqual(normalize.validate_bundle(bundle, language=language), [])

    def test_shipped_zh_meets_hsk_scale_and_preserves_starter_ids(self):
        bundle = json.loads((self.assets / "content" / "zh.json").read_text(encoding="utf-8"))
        self.assertEqual(
            [lv["id"] for lv in bundle["levels"]],
            ["zh-hsk1", "zh-hsk2", "zh-hsk3", "zh-hsk4"],
        )
        self.assertGreaterEqual(len(bundle["characters"]), 1000)
        self.assertGreaterEqual(len(bundle["words"]), 1100)
        for level in bundle["levels"]:
            lid = level["id"]
            self.assertTrue(any(c["levelId"] == lid for c in bundle["characters"]), lid)
            self.assertTrue(any(w["levelId"] == lid for w in bundle["words"]), lid)
            self.assertTrue(any(s["levelId"] == lid for s in bundle["sentences"]), lid)
            if level["isAdvanced"]:
                self.assertTrue(any(st["levelId"] == lid for st in bundle["stories"]), lid)
        ids = {c["id"] for c in bundle["characters"]}
        for starter in ("zh-hsk1-yi", "zh-hsk2-huo", "zh-hsk3-ming"):
            self.assertIn(starter, ids)
        words = {w["id"]: w for w in bundle["words"]}
        self.assertEqual(words["zh-w-jintian"]["levelId"], "zh-hsk1")
        self.assertEqual(words["zh-w-zhongguo"]["levelId"], "zh-hsk1")
        # All curated readings survived the expansion; new characters carry readings too.
        self.assertTrue(all(c["reading"].strip() and c["meaning"].strip() for c in bundle["characters"]))
        self.assertTrue(all(len(w["meaning"]) <= build_content.MEANING_LIMIT for w in bundle["words"]))

    def test_attribution_mentions_licenses(self):
        path = self.assets / "ATTRIBUTION.txt"
        self.assertTrue(path.exists())
        text = path.read_text(encoding="utf-8")
        self.assertIn("Arphic Public License", text)
        self.assertIn("hanzi-writer-data", text)
        self.assertIn("complete-hsk-vocabulary", text)
        self.assertIn(zh_sources.HSK_COMMIT, text)
        self.assertIn("CC-CEDICT", text)
        self.assertIn("CC BY-SA 4.0", text)
        self.assertIn("Unihan", text)
        self.assertIn("Unicode License v3", text)
        for name in ("ARPHICPL.TXT", "CC-BY-SA-4.0.txt", "UNICODE-LICENSE.txt"):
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
