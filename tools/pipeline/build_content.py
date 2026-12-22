"""Builds the shipped Ink Master content bundles from curated source lists.

Usage (from the repository root):

    python3 tools/pipeline/build_content.py

Outputs:
    app/src/main/assets/content/zh.json
    app/src/main/assets/content/ja.json
    app/src/main/assets/content/ko.json
    app/src/main/assets/ATTRIBUTION.txt

Hanzi stroke medians are downloaded from hanzi-writer-data@2.0.1 (Make Me a Hanzi,
Arphic Public License) and cached under tools/pipeline/data/raw/hanzi/. Kana and
Hangul preview strokes are original approximations in manual_data.py and are
labelled as such in the attribution file.
"""

from __future__ import annotations

import argparse
import json
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any, Callable, Sequence

sys.path.insert(0, str(Path(__file__).resolve().parent))

from manual_data import JAMO, KANA, compose_cv  # noqa: E402
from normalize import PipelineError, normalize_hanzi_medians, validate_bundle  # noqa: E402

HANZI_WRITER_DATA_VERSION = "2.0.1"
HANZI_URL = "https://cdn.jsdelivr.net/npm/hanzi-writer-data@{version}/{char}.json"
DEFAULT_CACHE = Path(__file__).resolve().parent / "data" / "raw" / "hanzi"
ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUT = ROOT / "app" / "src" / "main" / "assets"

ATTRIBUTION = """\
Ink Master — Content Attribution
================================

Chinese character stroke medians
------------------------------
Source: hanzi-writer-data {version} (https://github.com/chanind/hanzi-writer-data),
derived from Make Me a Hanzi (https://github.com/skishore/makemeahanzi).
License: Arphic Public License. The full license text ships in the app assets as
ARPHICPL.TXT, and a copy is kept upstream at
https://github.com/skishore/makemeahanzi/blob/master/APL/english/ARPHICPL.TXT.
Used for: Mandarin character stroke order and shape, and for the shared Hanzi
glyphs in the Japanese JLPT N5 preview level.

Japanese kana and Korean Hangul strokes
---------------------------------------
The hiragana, katakana, jamo and composed syllable strokes in the Japanese and
Korean preview packs were hand-authored for this project as simplified practice
approximations. They are not copied from a third-party dataset and are not
claimed to be calligraphic reference data.

Vocabulary, sentences and stories
---------------------------------
The starter vocabulary, example sentences and the Mandarin story "小明上山"
were written for this project as preview content. The story has NOT yet been
reviewed by a native speaker; the app displays a pending-review note for it.
This is a starter preview pack, not the full HSK / JLPT / TOPIK curriculum.
"""

# ---------------------------------------------------------------------------
# Mandarin (zh)
# ---------------------------------------------------------------------------

ZH_HSK1 = [
    ("yi", "一", "yī", "one"),
    ("er", "二", "èr", "two"),
    ("san", "三", "sān", "three"),
    ("si", "四", "sì", "four"),
    ("wu", "五", "wǔ", "five"),
    ("liu", "六", "liù", "six"),
    ("qi", "七", "qī", "seven"),
    ("ba", "八", "bā", "eight"),
    ("jiu", "九", "jiǔ", "nine"),
    ("shi", "十", "shí", "ten"),
    ("ren", "人", "rén", "person"),
    ("da", "大", "dà", "big"),
    ("xiao", "小", "xiǎo", "small"),
    ("shan", "山", "shān", "mountain"),
    ("kou", "口", "kǒu", "mouth"),
    ("ri", "日", "rì", "sun, day"),
    ("yue", "月", "yuè", "moon, month"),
    ("shui", "水", "shuǐ", "water"),
]

ZH_HSK2 = [
    ("huo", "火", "huǒ", "fire"),
    ("mu", "木", "mù", "wood, tree"),
    ("zhong", "中", "zhōng", "middle"),
    ("shang", "上", "shàng", "up, on"),
    ("xia", "下", "xià", "down, under"),
    ("tian", "天", "tiān", "sky, day"),
    ("wo", "我", "wǒ", "I, me"),
    ("ni", "你", "nǐ", "you"),
    ("hao", "好", "hǎo", "good"),
    ("shi", "是", "shì", "to be"),
    ("de", "的", "de", "possessive particle"),
    ("le", "了", "le", "completed action particle"),
]

ZH_HSK3 = [
    ("kan", "看", "kàn", "to look, to read"),
    ("chu", "出", "chū", "to go out"),
    ("you", "有", "yǒu", "to have"),
    ("ming", "明", "míng", "bright"),
    ("guo", "国", "guó", "country"),
    ("shu", "书", "shū", "book"),
    ("jin", "今", "jīn", "now, today"),
]

ZH_WORDS = [
    ("zh-w-riyue", "zh-hsk1", "日月", "rì yuè", "sun and moon"),
    ("zh-w-shanshui", "zh-hsk1", "山水", "shān shuǐ", "landscape (mountains and water)"),
    ("zh-w-daren", "zh-hsk1", "大人", "dà rén", "adult"),
    ("zh-w-daxiao", "zh-hsk1", "大小", "dà xiǎo", "size"),
    ("zh-w-shankou", "zh-hsk1", "山口", "shān kǒu", "mountain pass"),
    ("zh-w-renkou", "zh-hsk1", "人口", "rén kǒu", "population"),
    ("zh-w-jintian", "zh-hsk2", "今天", "jīn tiān", "today"),
    ("zh-w-tianshang", "zh-hsk2", "天上", "tiān shàng", "in the sky"),
    ("zh-w-shanxia", "zh-hsk2", "山下", "shān xià", "at the foot of the mountain"),
    ("zh-w-dahuo", "zh-hsk2", "大火", "dà huǒ", "big fire"),
    ("zh-w-haoren", "zh-hsk2", "好人", "hǎo rén", "good person"),
    ("zh-w-wode", "zh-hsk2", "我的", "wǒ de", "my, mine"),
    ("zh-w-haole", "zh-hsk2", "好了", "hǎo le", "done, all right"),
    ("zh-w-shangxia", "zh-hsk2", "上下", "shàng xià", "up and down"),
    ("zh-w-zhongguo", "zh-hsk3", "中国", "Zhōngguó", "China"),
    ("zh-w-kanshu", "zh-hsk3", "看书", "kàn shū", "to read a book"),
    ("zh-w-richu", "zh-hsk3", "日出", "rì chū", "sunrise"),
    ("zh-w-mingtian", "zh-hsk3", "明天", "míng tiān", "tomorrow"),
    ("zh-w-chuguo", "zh-hsk3", "出国", "chū guó", "to go abroad"),
    ("zh-w-kanchu", "zh-hsk3", "看出", "kàn chū", "to see, to make out"),
]

ZH_SENTENCES = [
    ("zh-s-riyue", "zh-hsk1", "日月山水。", "rì yuè shān shuǐ.", "Sun, moon, mountains, water."),
    ("zh-s-shanren", "zh-hsk1", "一人，二人，三人。", "yī rén, èr rén, sān rén.", "One person, two people, three people."),
    ("zh-s-haoren", "zh-hsk2", "你是好人。", "nǐ shì hǎo rén.", "You are a good person."),
    ("zh-s-shangshan", "zh-hsk2", "上山，下山。", "shàng shān, xià shān.", "Up the mountain, down the mountain."),
    ("zh-s-jintianhao", "zh-hsk2", "我今天好。", "wǒ jīn tiān hǎo.", "I am well today."),
    ("zh-s-kanshu", "zh-hsk3", "我今天看书。", "wǒ jīn tiān kàn shū.", "I read a book today."),
    ("zh-s-zhongguo", "zh-hsk3", "中国有山有水。", "zhōng guó yǒu shān yǒu shuǐ.", "China has mountains and water."),
    ("zh-s-xiaoming", "zh-hsk3", "小明上山看日出。", "xiǎo míng shàng shān kàn rì chū.", "Xiao Ming goes up the mountain to watch the sunrise."),
]

ZH_STORIES = [
    {
        "id": "zh-st-xiaoming",
        "levelId": "zh-hsk3",
        "title": "小明上山",
        "titleReading": "Xiǎo Míng shàng shān",
        "paragraphs": [
            {
                "text": "小明今天上山。",
                "reading": "xiǎo míng jīn tiān shàng shān.",
                "translation": "Xiao Ming goes up the mountain today.",
            },
            {
                "text": "山上有日，山下有水。",
                "reading": "shān shàng yǒu rì, shān xià yǒu shuǐ.",
                "translation": "Above the mountain is the sun; at the foot of the mountain is water.",
            },
            {
                "text": "小明看日出，看山，看水。",
                "reading": "xiǎo míng kàn rì chū, kàn shān, kàn shuǐ.",
                "translation": "Xiao Ming watches the sunrise, looks at the mountains, and looks at the water.",
            },
        ],
        "reviewedBy": None,
        "reviewedOn": None,
    }
]

# ---------------------------------------------------------------------------
# Japanese (ja) preview
# ---------------------------------------------------------------------------

JA_KANA = [
    ("a-h", "あ", "a", "hiragana a"),
    ("i-h", "い", "i", "hiragana i"),
    ("u-h", "う", "u", "hiragana u"),
    ("e-h", "え", "e", "hiragana e"),
    ("o-h", "お", "o", "hiragana o"),
    ("a-k", "ア", "a", "katakana a"),
    ("i-k", "イ", "i", "katakana i"),
    ("u-k", "ウ", "u", "katakana u"),
    ("e-k", "エ", "e", "katakana e"),
    ("o-k", "オ", "o", "katakana o"),
]

JA_N5 = [
    ("ichi", "一", "いち · ichi", "one"),
    ("ni", "二", "に · ni", "two"),
    ("san", "三", "さん · san", "three"),
    ("nichi", "日", "にち · nichi", "sun, day"),
    ("tsuki", "月", "つき · tsuki", "moon"),
    ("yama", "山", "やま · yama", "mountain"),
    ("kawa", "川", "かわ · kawa", "river"),
    ("kuchi", "口", "くち · kuchi", "mouth"),
    ("hito", "人", "ひと · hito", "person"),
    ("dai", "大", "だい · dai", "big"),
]

JA_WORDS = [
    ("ja-w-ichinichi", "ja-n5", "一日", "いちにち · ichinichi", "one day"),
    ("ja-w-otona", "ja-n5", "大人", "おとな · otona", "adult"),
    ("ja-w-yamakawa", "ja-n5", "山川", "やまかわ · yamakawa", "mountains and rivers"),
    ("ja-w-sannin", "ja-n5", "三人", "さんにん · sannin", "three people"),
]

JA_SENTENCES = [
    ("ja-s-people", "ja-n5", "一人、二人、三人。", "ひとり、ふたり、さんにん。 · hitori, futari, sannin.", "One person, two people, three people."),
    ("ja-s-nature", "ja-n5", "山、川、口、人。", "やま、かわ、くち、ひと。 · yama, kawa, kuchi, hito.", "Mountain, river, mouth, person."),
]

# ---------------------------------------------------------------------------
# Korean (ko) preview
# ---------------------------------------------------------------------------

KO_HANGUL = [
    ("giyeok", "ㄱ", "g/k", "giyeok consonant"),
    ("nieun", "ㄴ", "n", "nieun consonant"),
    ("digeut", "ㄷ", "d/t", "digeut consonant"),
    ("rieul", "ㄹ", "r/l", "rieul consonant"),
    ("mieum", "ㅁ", "m", "mieum consonant"),
    ("ieung", "ㅇ", "ng / silent", "ieung consonant"),
    ("ga", "가", "ga", "ga syllable"),
    ("na", "나", "na", "na syllable"),
    ("da", "다", "da", "da syllable"),
    ("ra", "라", "ra", "ra syllable"),
    ("ma", "마", "ma", "ma syllable"),
    ("a", "아", "a", "a syllable"),
]

KO_TOPIK1 = [
    ("ba", "바", "ba", "ba syllable"),
    ("sa", "사", "sa", "sa syllable"),
    ("ja", "자", "ja", "ja syllable"),
    ("ha", "하", "ha", "ha syllable"),
    ("gi", "기", "gi", "gi syllable"),
    ("i", "이", "i", "i syllable"),
]

KO_WORDS = [
    ("ko-w-nara", "ko-hangul", "나라", "nara", "country"),
    ("ko-w-ama", "ko-hangul", "아마", "ama", "maybe"),
    ("ko-w-gana", "ko-hangul", "가나", "gana", "Ghana"),
    ("ko-w-bada", "ko-topik1", "바다", "bada", "sea"),
    ("ko-w-saja", "ko-topik1", "사자", "saja", "lion"),
    ("ko-w-agi", "ko-topik1", "아기", "agi", "baby"),
]

KO_SENTENCES = [
    ("ko-s-nara", "ko-hangul", "나라。", "nara.", "Country."),
    ("ko-s-ama", "ko-hangul", "아마.", "ama.", "Maybe."),
    ("ko-s-gana", "ko-hangul", "가나.", "gana.", "Ghana."),
    ("ko-s-bada", "ko-topik1", "바다。", "bada.", "Sea."),
    ("ko-s-saja", "ko-topik1", "사자。", "saja.", "Lion."),
    ("ko-s-agi", "ko-topik1", "아기。", "agi.", "Baby."),
]

# Syllables whose strokes are composed from jamo templates.
KO_COMPOSED = {
    "가": ("ㄱ", "ㅏ"),
    "나": ("ㄴ", "ㅏ"),
    "다": ("ㄷ", "ㅏ"),
    "라": ("ㄹ", "ㅏ"),
    "마": ("ㅁ", "ㅏ"),
    "아": ("ㅇ", "ㅏ"),
    "바": ("ㅂ", "ㅏ"),
    "사": ("ㅅ", "ㅏ"),
    "자": ("ㅈ", "ㅏ"),
    "하": ("ㅎ", "ㅏ"),
    "기": ("ㄱ", "ㅣ"),
    "이": ("ㅇ", "ㅣ"),
}


# ---------------------------------------------------------------------------
# Sourcing & assembly
# ---------------------------------------------------------------------------

def fetch_hanzi_medians(glyph: str, cache_dir: Path, *, retries: int = 3) -> list[list[list[float]]]:
    """Return Make Me a Hanzi median strokes for one glyph, using the local cache."""
    cache_dir.mkdir(parents=True, exist_ok=True)
    safe = urllib.parse.quote(glyph)
    path = cache_dir / f"{safe}.json"
    if path.exists():
        data = json.loads(path.read_text(encoding="utf-8"))
    else:
        url = HANZI_URL.format(version=HANZI_WRITER_DATA_VERSION, char=safe)
        last_error: Exception | None = None
        data = None
        for attempt in range(retries):
            try:
                req = urllib.request.Request(url, headers={"User-Agent": "ink-master-content-pipeline/1.0"})
                with urllib.request.urlopen(req, timeout=30) as resp:
                    raw = resp.read().decode("utf-8")
                data = json.loads(raw)
                path.write_text(raw, encoding="utf-8")
                last_error = None
                break
            except Exception as exc:  # network hiccups or 404
                last_error = exc
                time.sleep(0.4 * (attempt + 1))
        if last_error is not None or data is None:
            raise PipelineError(f"could not fetch hanzi data for {glyph!r} from {url}: {last_error}") from last_error
    medians = data.get("medians")
    if not isinstance(medians, list) or not medians:
        raise PipelineError(f"hanzi data for {glyph!r} has no medians")
    return medians


def _stroke(index: int, points: Sequence[Sequence[float]]) -> dict[str, Any]:
    return {"index": index, "points": [[float(p[0]), float(p[1])] for p in points]}


def _strokes_json(strokes: Sequence[Sequence[Sequence[float]]]) -> list[dict[str, Any]]:
    return [_stroke(i, pts) for i, pts in enumerate(strokes)]


def _refs_for_text(text: str, glyph_to_id: dict[str, str], known_chars: set[str], what: str) -> list[str]:
    refs: list[str] = []
    for ch in text:
        cid = glyph_to_id.get(ch)
        if cid is None:
            if ch in known_chars:
                continue  # duplicate glyph in the same text
            if ch.isspace() or ch in "，。、！？,.!?":
                continue
            raise PipelineError(f"{what}: character {ch!r} in {text!r} has no packaged stroke data")
        if cid not in refs:
            refs.append(cid)
    if not refs:
        raise PipelineError(f"{what}: text {text!r} references no packaged characters")
    return refs


def build_bundle(
    language: str,
    *,
    fetch: Callable[[str], list[list[list[float]]]] | None = None,
) -> dict[str, Any]:
    """Build one language bundle. `fetch` defaults to the cached network source."""
    if language == "zh":
        if fetch is None:
            raise PipelineError("a hanzi median source is required for Mandarin")
        return _build_zh(fetch)
    if language == "ja":
        if fetch is None:
            raise PipelineError("a hanzi median source is required for Japanese kanji")
        return _build_ja(fetch)
    if language == "ko":
        return _build_ko()
    raise PipelineError(f"unknown language {language!r}")


def _hanzi_strokes(glyph: str, fetch: Callable[[str], list[list[list[float]]]], what: str) -> list[dict[str, Any]]:
    medians = fetch(glyph)
    try:
        strokes = normalize_hanzi_medians(medians, glyph=glyph)
    except PipelineError as exc:
        raise PipelineError(f"{what} ({glyph}): {exc}") from exc
    return _strokes_json(strokes)


def _check_strokes(strokes: dict[str, list[list[list[float]]]], label: str) -> None:
    for glyph, item_strokes in strokes.items():
        if not item_strokes:
            raise PipelineError(f"{label} {glyph!r} has zero strokes")
        for i, pts in enumerate(item_strokes):
            if len(pts) < 2:
                raise PipelineError(f"{label} {glyph!r} stroke {i} needs at least two points")
            for p in pts:
                if len(p) != 2 or not all(0.0 <= v <= 1.0 for v in p):
                    raise PipelineError(f"{label} {glyph!r} stroke {i} has point outside unit box: {p!r}")


def _build_zh(fetch: Callable[[str], list[list[list[float]]]]) -> dict[str, Any]:
    levels = [
        {"id": "zh-hsk1", "language": "zh", "name": "HSK 1 starter", "order": 0, "isAdvanced": False},
        {"id": "zh-hsk2", "language": "zh", "name": "HSK 2 starter", "order": 1, "isAdvanced": False},
        {"id": "zh-hsk3", "language": "zh", "name": "HSK 3 starter", "order": 2, "isAdvanced": True},
    ]
    groups = [("zh-hsk1", ZH_HSK1), ("zh-hsk2", ZH_HSK2), ("zh-hsk3", ZH_HSK3)]
    characters: list[dict[str, Any]] = []
    for level_id, rows in groups:
        for key, glyph, reading, meaning in rows:
            characters.append({
                "id": f"{level_id}-{key}",
                "levelId": level_id,
                "glyph": glyph,
                "reading": reading,
                "meaning": meaning,
                "tags": ["hsk"],
                "strokes": _hanzi_strokes(glyph, fetch, f"zh character {key}"),
            })

    bundle: dict[str, Any] = {
        "schemaVersion": 1,
        "language": "zh",
        "levels": levels,
        "characters": characters,
        "words": [],
        "sentences": [],
        "stories": [],
    }
    glyph_to_id = {c["glyph"]: c["id"] for c in characters}
    for wid, level_id, text, reading, meaning in ZH_WORDS:
        bundle["words"].append({
            "id": wid, "levelId": level_id, "text": text, "reading": reading, "meaning": meaning,
            "characterIds": _refs_for_text(text, glyph_to_id, set(glyph_to_id), f"word {wid}"),
        })
    for sid, level_id, text, reading, translation in ZH_SENTENCES:
        bundle["sentences"].append({
            "id": sid, "levelId": level_id, "text": text, "reading": reading, "translation": translation,
            "characterIds": _refs_for_text(text, glyph_to_id, set(glyph_to_id), f"sentence {sid}"),
        })
    for story in ZH_STORIES:
        paras = story["paragraphs"]
        all_text = "".join(p["text"] for p in paras)
        bundle["stories"].append({
            "id": story["id"],
            "levelId": story["levelId"],
            "title": story["title"],
            "titleReading": story["titleReading"],
            "paragraphs": [dict(p) for p in paras],
            "characterIds": _refs_for_text(all_text, glyph_to_id, set(glyph_to_id), f"story {story['id']}"),
            "reviewedBy": story["reviewedBy"],
            "reviewedOn": story["reviewedOn"],
        })
    return bundle


def _build_ja(fetch: Callable[[str], list[list[list[float]]]]) -> dict[str, Any]:
    _check_strokes(KANA, "kana")
    levels = [
        {"id": "ja-kana", "language": "ja", "name": "Hiragana & Katakana", "order": 0, "isAdvanced": False},
        {"id": "ja-n5", "language": "ja", "name": "JLPT N5 starter", "order": 1, "isAdvanced": False},
    ]
    characters: list[dict[str, Any]] = []
    for key, glyph, reading, meaning in JA_KANA:
        characters.append({
            "id": f"ja-c-kana-{key}",
            "levelId": "ja-kana",
            "glyph": glyph,
            "reading": reading,
            "meaning": meaning,
            "tags": ["kana"],
            "strokes": _strokes_json(KANA[glyph]),
        })
    for key, glyph, reading, meaning in JA_N5:
        characters.append({
            "id": f"ja-c-n5-{key}",
            "levelId": "ja-n5",
            "glyph": glyph,
            "reading": reading,
            "meaning": meaning,
            "tags": ["n5"],
            "strokes": _hanzi_strokes(glyph, fetch, f"ja kanji {key}"),
        })

    bundle: dict[str, Any] = {
        "schemaVersion": 1,
        "language": "ja",
        "levels": levels,
        "characters": characters,
        "words": [],
        "sentences": [],
        "stories": [],
    }
    glyph_to_id = {c["glyph"]: c["id"] for c in characters}
    for wid, level_id, text, reading, meaning in JA_WORDS:
        bundle["words"].append({
            "id": wid, "levelId": level_id, "text": text, "reading": reading, "meaning": meaning,
            "characterIds": _refs_for_text(text, glyph_to_id, set(glyph_to_id), f"word {wid}"),
        })
    for sid, level_id, text, reading, translation in JA_SENTENCES:
        bundle["sentences"].append({
            "id": sid, "levelId": level_id, "text": text, "reading": reading, "translation": translation,
            "characterIds": _refs_for_text(text, glyph_to_id, set(glyph_to_id), f"sentence {sid}"),
        })
    return bundle


def _build_ko() -> dict[str, Any]:
    kana_free_strokes: dict[str, list[list[list[float]]]] = {}
    for glyph, jamo_strokes in JAMO.items():
        kana_free_strokes[glyph] = [[list(p) for p in s] for s in jamo_strokes]
    for glyph, (consonant, vowel) in KO_COMPOSED.items():
        strokes = compose_cv(consonant, vowel)
        kana_free_strokes[glyph] = [[list(p) for p in s] for s in strokes]
    _check_strokes(kana_free_strokes, "hangul")

    levels = [
        {"id": "ko-hangul", "language": "ko", "name": "Hangul basics", "order": 0, "isAdvanced": False},
        {"id": "ko-topik1", "language": "ko", "name": "TOPIK 1 starter", "order": 1, "isAdvanced": False},
    ]
    characters: list[dict[str, Any]] = []
    for level_id, rows in (("ko-hangul", KO_HANGUL), ("ko-topik1", KO_TOPIK1)):
        for key, glyph, reading, meaning in rows:
            if glyph not in kana_free_strokes:
                raise PipelineError(f"missing Hangul strokes for {glyph!r}")
            tags = ["hangul"] if level_id == "ko-hangul" else ["topik1"]
            characters.append({
                "id": f"ko-c-{key}",
                "levelId": level_id,
                "glyph": glyph,
                "reading": reading,
                "meaning": meaning,
                "tags": tags,
                "strokes": _strokes_json(kana_free_strokes[glyph]),
            })

    bundle: dict[str, Any] = {
        "schemaVersion": 1,
        "language": "ko",
        "levels": levels,
        "characters": characters,
        "words": [],
        "sentences": [],
        "stories": [],
    }
    glyph_to_id = {c["glyph"]: c["id"] for c in characters}
    for wid, level_id, text, reading, meaning in KO_WORDS:
        bundle["words"].append({
            "id": wid, "levelId": level_id, "text": text, "reading": reading, "meaning": meaning,
            "characterIds": _refs_for_text(text, glyph_to_id, set(glyph_to_id), f"word {wid}"),
        })
    for sid, level_id, text, reading, translation in KO_SENTENCES:
        bundle["sentences"].append({
            "id": sid, "levelId": level_id, "text": text, "reading": reading, "translation": translation,
            "characterIds": _refs_for_text(text, glyph_to_id, set(glyph_to_id), f"sentence {sid}"),
        })
    return bundle


def build_all(
    *,
    cache_dir: Path = DEFAULT_CACHE,
    out_dir: Path = DEFAULT_OUT,
    offline: bool = False,
) -> dict[str, dict[str, Any]]:
    """Fetch/cache Hanzi data, build all three bundles, validate and write assets."""
    cache = Path(cache_dir)
    out = Path(out_dir)
    content_dir = out / "content"
    content_dir.mkdir(parents=True, exist_ok=True)

    def fetch(glyph: str) -> list[list[list[float]]]:
        if offline and not (cache / f"{urllib.parse.quote(glyph)}.json").exists():
            raise PipelineError(f"offline mode: {glyph!r} is not cached in {cache}")
        return fetch_hanzi_medians(glyph, cache)

    bundles: dict[str, dict[str, Any]] = {}
    for language in ("zh", "ja", "ko"):
        bundle = build_bundle(language, fetch=fetch)
        errors = validate_bundle(bundle, language=language)
        if errors:
            raise PipelineError(f"{language} bundle failed validation:\n  - " + "\n  - ".join(errors))
        bundles[language] = bundle

    for language, bundle in bundles.items():
        path = content_dir / f"{language}.json"
        path.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    (out / "ATTRIBUTION.txt").write_text(
        ATTRIBUTION.format(version=HANZI_WRITER_DATA_VERSION), encoding="utf-8"
    )
    return bundles


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build Ink Master content bundles.")
    parser.add_argument("--cache-dir", type=Path, default=DEFAULT_CACHE)
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--offline", action="store_true", help="fail instead of fetching uncached Hanzi data")
    args = parser.parse_args(argv)
    try:
        bundles = build_all(cache_dir=args.cache_dir, out_dir=args.out_dir, offline=args.offline)
    except PipelineError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1
    for language, bundle in bundles.items():
        print(
            f"{language}: {len(bundle['levels'])} levels, {len(bundle['characters'])} characters, "
            f"{len(bundle['words'])} words, {len(bundle['sentences'])} sentences, {len(bundle['stories'])} stories"
        )
    print(f"wrote bundles to {args.out_dir / 'content'} and attribution to {args.out_dir / 'ATTRIBUTION.txt'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
