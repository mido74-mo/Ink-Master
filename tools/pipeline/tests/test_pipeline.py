import json
import sys
import unittest
from pathlib import Path

PIPELINE_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PIPELINE_DIR))

import build_content  # noqa: E402
import manual_data  # noqa: E402
import normalize  # noqa: E402


def fake_hanzi(glyph: str):
    """Deterministic two-stroke Y-up medians in the 1024 box for offline tests."""
    code = ord(glyph)
    return [
        [[100, 900 - (code % 50)], [512, 512], [900, 200 + (code % 40)]],
        [[200, 200], [500, 500 + (code % 30)], [850, 850]],
    ]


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
        return build_content.build_bundle(language, fetch=fake_hanzi)

    def test_zh_bundle_shape_and_validation(self):
        bundle = self._bundle("zh")
        self.assertEqual(normalize.validate_bundle(bundle, language="zh"), [])
        self.assertEqual(len(bundle["characters"]), 37)
        self.assertEqual(len(bundle["levels"]), 3)
        ids = {c["id"] for c in bundle["characters"]}
        self.assertEqual(len(ids), len(bundle["characters"]))
        for c in bundle["characters"]:
            self.assertEqual([s["index"] for s in c["strokes"]], list(range(len(c["strokes"]))))
            for s in c["strokes"]:
                self.assertGreaterEqual(len(s["points"]), 1)
        story = bundle["stories"][0]
        self.assertIsNone(story["reviewedBy"])
        self.assertIsNone(story["reviewedOn"])
        self.assertTrue(story["characterIds"])
        # Every word/sentence/story reference points at a real character.
        for key in ("words", "sentences", "stories"):
            for item in bundle[key]:
                for ref in item["characterIds"]:
                    self.assertIn(ref, ids)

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


class ShippedAssetsTests(unittest.TestCase):
    assets = build_content.DEFAULT_OUT

    def test_assets_exist_and_parse(self):
        for language in ("zh", "ja", "ko"):
            path = self.assets / "content" / f"{language}.json"
            self.assertTrue(path.exists(), f"run tools/pipeline/build_content.py to create {path}")
            bundle = json.loads(path.read_text(encoding="utf-8"))
            self.assertEqual(normalize.validate_bundle(bundle, language=language), [])

    def test_attribution_mentions_licenses(self):
        path = self.assets / "ATTRIBUTION.txt"
        self.assertTrue(path.exists())
        text = path.read_text(encoding="utf-8")
        self.assertIn("Arphic Public License", text)
        self.assertIn("hanzi-writer-data", text)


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
