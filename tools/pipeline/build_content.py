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
import zh_sources  # noqa: E402

HANZI_WRITER_DATA_VERSION = "2.0.1"
HANZI_URL = "https://cdn.jsdelivr.net/npm/hanzi-writer-data@{version}/{char}.json"
DEFAULT_CACHE = Path(__file__).resolve().parent / "data" / "raw" / "hanzi"
ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUT = ROOT / "app" / "src" / "main" / "assets"

ZH_LEVELS = (
    ("zh-hsk1", 1, "HSK 1", 0, False),
    ("zh-hsk2", 2, "HSK 2", 1, False),
    ("zh-hsk3", 3, "HSK 3", 2, True),
    ("zh-hsk4", 4, "HSK 4", 3, True),
)
MEANING_LIMIT = 120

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

Mandarin vocabulary (HSK 1-4) and character references
-------------------------------------------------------
Vocabulary: the HSK 2.0 word lists (old exclusive levels 1-4) from
drkameleon/complete-hsk-vocabulary at commit {hsk_commit}
(https://github.com/drkameleon/complete-hsk-vocabulary), released under the MIT
License and carrying the HSK word lists from clem109/hsk-vocabulary. Word pinyin
and English glosses in that dataset are derived from CC-CEDICT
(https://cc-cedict.org/, Creative Commons Attribution-ShareAlike 4.0
International). The full CC BY-SA 4.0 license text ships as CC-BY-SA-4.0.txt.
Glosses longer than {meaning_limit} characters are truncated in the app assets.
Single-character readings and glosses for characters without a hand-written entry
come from the Unicode Unihan database, version {unihan_version}
(https://www.unicode.org/Public/{unihan_version}/ucd/Unihan.zip), used under the
Unicode License v3; the full license text ships as UNICODE-LICENSE.txt. Where
Unihan lists several readings, the first (most common) is used. The 37 characters
in the original starter levels keep their hand-written readings and meanings.

Japanese kana and Korean Hangul strokes
---------------------------------------
The hiragana, katakana, jamo and composed syllable strokes in the Japanese and
Korean preview packs were hand-authored for this project as simplified practice
approximations. They are not copied from a third-party dataset and are not
claimed to be calligraphic reference data.

Sentences and stories
---------------------
The Mandarin example sentences and the stories "小明上山" and "周末去公园" were
written for this project as practice content. The stories have NOT yet been
reviewed by a native speaker; the app displays a pending-review note for them.
The Mandarin levels cover the full old HSK 1-4 character and word lists, while
the sentences and stories are curated samples rather than a complete curriculum.
The Japanese and Korean packs remain starter previews (no stories yet).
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
    ("zh-s-nihaoma", "zh-hsk1", "你好吗？", "nǐ hǎo ma?", "How are you?"),
    ("zh-s-henhao", "zh-hsk1", "我很好，谢谢。", "wǒ hěn hǎo, xiè xie.", "I am very well, thank you."),
    ("zh-s-tianqi", "zh-hsk1", "今天天气很好。", "jīn tiān tiān qì hěn hǎo.", "The weather is very good today."),
    ("zh-s-haoren", "zh-hsk2", "你是好人。", "nǐ shì hǎo rén.", "You are a good person."),
    ("zh-s-shangshan", "zh-hsk2", "上山，下山。", "shàng shān, xià shān.", "Up the mountain, down the mountain."),
    ("zh-s-jintianhao", "zh-hsk2", "我今天很好。", "wǒ jīn tiān hěn hǎo.", "I am very well today."),
    ("zh-s-pengyou", "zh-hsk2", "他是我朋友。", "tā shì wǒ péng you.", "He is my friend."),
    ("zh-s-yiqichifan", "zh-hsk2", "我们一起吃饭吧。", "wǒ men yī qǐ chī fàn ba.", "Let's eat together."),
    ("zh-s-yisishu", "zh-hsk2", "这本书很有意思。", "zhè běn shū hěn yǒu yì si.", "This book is very interesting."),
    ("zh-s-kanshu", "zh-hsk3", "我今天看书。", "wǒ jīn tiān kàn shū.", "I read a book today."),
    ("zh-s-zhongguo", "zh-hsk3", "中国有山有水。", "zhōng guó yǒu shān yǒu shuǐ.", "China has mountains and water."),
    ("zh-s-xiaoming", "zh-hsk3", "小明上山看日出。", "xiǎo míng shàng shān kàn rì chū.", "Xiao Ming goes up the mountain to watch the sunrise."),
    ("zh-s-beijing", "zh-hsk3", "明天我要去北京。", "míng tiān wǒ yào qù běi jīng.", "Tomorrow I am going to Beijing."),
    ("zh-s-yinyue", "zh-hsk3", "他喜欢听音乐。", "tā xǐ huan tīng yīn yuè.", "He likes listening to music."),
    ("zh-s-xiayu", "zh-hsk3", "外面下雨了，请带伞。", "wài miàn xià yǔ le, qǐng dài sǎn.", "It is raining outside; please take an umbrella."),
    ("zh-s-hanyu", "zh-hsk4", "我正在学习汉语。", "wǒ zhèng zài xué xí hàn yǔ.", "I am learning Chinese."),
    ("zh-s-suiran", "zh-hsk4", "虽然天气很冷，但是我还是去跑步了。", "suī rán tiān qì hěn lěng, dàn shì wǒ hái shì qù pǎo bù le.", "Although the weather was cold, I still went running."),
    ("zh-s-chuanghu", "zh-hsk4", "请把窗户打开。", "qǐng bǎ chuāng hu dǎ kāi.", "Please open the window."),
    ("zh-s-dianying", "zh-hsk4", "这个周末我打算和朋友去看电影。", "zhè ge zhōu mò wǒ dǎ suàn hé péng you qù kàn diàn yǐng.", "This weekend I plan to go to the movies with friends."),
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
    },
    {
        "id": "zh-st-park",
        "levelId": "zh-hsk4",
        "title": "周末去公园",
        "titleReading": "Zhōumò qù gōngyuán",
        "paragraphs": [
            {
                "text": "这个周末，我和朋友去公园。",
                "reading": "zhè ge zhōu mò, wǒ hé péng you qù gōng yuán.",
                "translation": "This weekend, I go to the park with a friend.",
            },
            {
                "text": "公园里有很多花和树，天气也很暖和。",
                "reading": "gōng yuán lǐ yǒu hěn duō huā hé shù, tiān qì yě hěn nuǎn huo.",
                "translation": "There are many flowers and trees in the park, and the weather is warm.",
            },
            {
                "text": "我们一边走，一边聊天，非常开心。",
                "reading": "wǒ men yī biān zǒu, yī biān liáo tiān, fēi cháng kāi xīn.",
                "translation": "We walk and chat at the same time, very happy.",
            },
            {
                "text": "下午，我们还在公园里看了很多花。",
                "reading": "xià wǔ, wǒ men hái zài gōng yuán lǐ kàn le hěn duō huā.",
                "translation": "In the afternoon, we also looked at many flowers in the park.",
            },
        ],
        "reviewedBy": None,
        "reviewedOn": None,
    },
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
    hsk_words: Sequence[dict[str, Any]] | None = None,
    unihan: dict[str, dict[str, str]] | None = None,
    offline: bool = False,
) -> dict[str, Any]:
    """Build one language bundle. `fetch` defaults to the cached network source."""
    if language == "zh":
        if fetch is None:
            raise PipelineError("a hanzi median source is required for Mandarin")
        return _build_zh(fetch, hsk_words=hsk_words, unihan=unihan, offline=offline)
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


def _is_hanzi(ch: str) -> bool:
    return "\u4e00" <= ch <= "\u9fff"


def _truncate(text: str, limit: int = MEANING_LIMIT) -> str:
    text = " ".join(text.split())
    if len(text) <= limit:
        return text
    cut = text[: limit - 1].rstrip()
    if " " in cut:
        cut = cut.rsplit(" ", 1)[0]
    return cut.rstrip(",;: ") + "…"


def _word_id(text: str) -> str:
    return "zh-w-" + "-".join(f"{ord(ch):04x}" for ch in text)


def _build_zh(
    fetch: Callable[[str], list[list[list[float]]]],
    *,
    hsk_words: Sequence[dict[str, Any]] | None = None,
    unihan: dict[str, dict[str, str]] | None = None,
    offline: bool = False,
) -> dict[str, Any]:
    words_source = list(hsk_words) if hsk_words is not None else zh_sources.load_hsk_words(offline=offline)
    unihan_source = unihan if unihan is not None else zh_sources.load_unihan(offline=offline)

    levels = [
        {"id": level_id, "language": "zh", "name": name, "order": order, "isAdvanced": advanced}
        for level_id, _num, name, order, advanced in ZH_LEVELS
    ]
    curated_groups = [("zh-hsk1", ZH_HSK1), ("zh-hsk2", ZH_HSK2), ("zh-hsk3", ZH_HSK3)]
    characters: list[dict[str, Any]] = []
    by_glyph: dict[str, dict[str, Any]] = {}
    for level_id, rows in curated_groups:
        for key, glyph, reading, meaning in rows:
            character = {
                "id": f"{level_id}-{key}",
                "levelId": level_id,
                "glyph": glyph,
                "reading": reading,
                "meaning": meaning,
                "tags": ["hsk"],
                "strokes": _hanzi_strokes(glyph, fetch, f"zh character {key}"),
            }
            characters.append(character)
            by_glyph[glyph] = character

    words_by_level: dict[int, list[dict[str, Any]]] = {num: [] for _lid, num, _n, _o, _a in ZH_LEVELS}
    for entry in words_source:
        level = int(entry["level"])
        if level not in words_by_level:
            raise PipelineError(f"HSK word {entry['simplified']!r} has unsupported level {level!r}")
        words_by_level[level].append(entry)
    for rows in words_by_level.values():
        rows.sort(key=lambda w: (int(w.get("frequency", 1_000_000)), str(w["simplified"])))

    # Add every Hanzi used by HSK 1-4 words to the lowest level whose word list uses it.
    # Existing curated characters keep their original IDs, levels and readings.
    for _level_id, num, _name, _order, _advanced in ZH_LEVELS:
        for entry in words_by_level[num]:
            for ch in str(entry["simplified"]):
                if not _is_hanzi(ch):
                    raise PipelineError(f"HSK word {entry['simplified']!r} contains non-Hanzi {ch!r}")
                if ch in by_glyph:
                    continue
                meta = unihan_source.get(ch)
                if not meta or not meta.get("reading") or not meta.get("meaning"):
                    raise PipelineError(
                        f"no Unihan reading/gloss for {ch!r} (HSK level {num} word {entry['simplified']!r})"
                    )
                character = {
                    "id": f"zh-hsk{num}-u{ord(ch):04x}",
                    "levelId": f"zh-hsk{num}",
                    "glyph": ch,
                    "reading": meta["reading"],
                    "meaning": _truncate(meta["meaning"]),
                    "tags": ["hsk"],
                    "strokes": _hanzi_strokes(ch, fetch, f"zh character {ch}"),
                }
                characters.append(character)
                by_glyph[ch] = character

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
    known_glyphs = set(glyph_to_id)

    # HSK words resolve to their HSK level; curated words that are not HSK words keep
    # their original level. Curated IDs, readings and meanings are preserved.
    hsk_level_by_text: dict[str, int] = {}
    for entry in words_source:
        text = str(entry["simplified"])
        if text in hsk_level_by_text:
            raise PipelineError(f"duplicate HSK word across levels: {text!r}")
        hsk_level_by_text[text] = int(entry["level"])

    curated_texts: set[str] = set()
    curated_by_level: dict[str, list[tuple[str, str, str, str]]] = {}
    for wid, level_id, text, reading, meaning in ZH_WORDS:
        curated_texts.add(text)
        hsk_level = hsk_level_by_text.get(text)
        resolved_level = f"zh-hsk{hsk_level}" if hsk_level is not None else level_id
        curated_by_level.setdefault(resolved_level, []).append((wid, text, reading, meaning))

    for level_id, num, _name, _order, _advanced in ZH_LEVELS:
        for wid, text, reading, meaning in curated_by_level.get(level_id, []):
            bundle["words"].append({
                "id": wid,
                "levelId": level_id,
                "text": text,
                "reading": reading,
                "meaning": meaning,
                "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"word {wid}"),
            })
        for entry in words_by_level[num]:
            text = str(entry["simplified"])
            if text in curated_texts:
                continue
            wid = _word_id(text)
            bundle["words"].append({
                "id": wid,
                "levelId": level_id,
                "text": text,
                "reading": str(entry["pinyin"]),
                "meaning": _truncate(str(entry["meaning"])),
                "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"word {wid}"),
            })

    for sid, level_id, text, reading, translation in ZH_SENTENCES:
        bundle["sentences"].append({
            "id": sid, "levelId": level_id, "text": text, "reading": reading, "translation": translation,
            "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"sentence {sid}"),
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
            "characterIds": _refs_for_text(all_text, glyph_to_id, known_glyphs, f"story {story['id']}"),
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


def _prefetch_hanzi(
    glyphs: Sequence[str],
    cache: Path,
    fetch: Callable[[str], list[list[list[float]]]],
) -> None:
    """Warm the Hanzi cache in parallel for glyphs not cached yet."""
    from concurrent.futures import ThreadPoolExecutor

    missing = sorted({g for g in glyphs if not (cache / f"{urllib.parse.quote(g)}.json").exists()})
    if not missing:
        return
    failures: list[tuple[str, Exception]] = []

    def work(glyph: str) -> None:
        try:
            fetch(glyph)
        except Exception as exc:  # surfaced below with the glyph name
            failures.append((glyph, exc))

    with ThreadPoolExecutor(max_workers=8) as pool:
        list(pool.map(work, missing))
    if failures:
        glyph, exc = failures[0]
        raise PipelineError(f"could not fetch Hanzi data for {glyph!r}: {exc}") from exc


def build_all(
    *,
    cache_dir: Path = DEFAULT_CACHE,
    out_dir: Path = DEFAULT_OUT,
    raw_dir: Path = zh_sources.DEFAULT_RAW,
    offline: bool = False,
) -> dict[str, dict[str, Any]]:
    """Fetch/cache Hanzi data, build all three bundles, validate and write assets."""
    cache = Path(cache_dir)
    out = Path(out_dir)
    content_dir = out / "content"
    content_dir.mkdir(parents=True, exist_ok=True)

    hsk_words = zh_sources.load_hsk_words(raw_dir=raw_dir, offline=offline)
    unihan = zh_sources.load_unihan(raw_dir=raw_dir, offline=offline)

    def fetch(glyph: str) -> list[list[list[float]]]:
        if offline and not (cache / f"{urllib.parse.quote(glyph)}.json").exists():
            raise PipelineError(f"offline mode: {glyph!r} is not cached in {cache}")
        return fetch_hanzi_medians(glyph, cache)

    if not offline:
        needed: set[str] = {glyph for _key, glyph, _reading, _meaning in JA_N5}
        needed.update(glyph for _level_id, rows in (("zh-hsk1", ZH_HSK1), ("zh-hsk2", ZH_HSK2), ("zh-hsk3", ZH_HSK3)) for _k, glyph, _r, _m in rows)
        for word in hsk_words:
            needed.update(ch for ch in str(word["simplified"]) if _is_hanzi(ch))
        _prefetch_hanzi(sorted(needed), cache, fetch)

    bundles: dict[str, dict[str, Any]] = {}
    for language in ("zh", "ja", "ko"):
        if language == "zh":
            bundle = build_bundle(language, fetch=fetch, hsk_words=hsk_words, unihan=unihan, offline=offline)
        else:
            bundle = build_bundle(language, fetch=fetch)
        errors = validate_bundle(bundle, language=language)
        if errors:
            raise PipelineError(f"{language} bundle failed validation:\n  - " + "\n  - ".join(errors))
        bundles[language] = bundle

    for language, bundle in bundles.items():
        path = content_dir / f"{language}.json"
        path.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    (out / "ATTRIBUTION.txt").write_text(
        ATTRIBUTION.format(
            version=HANZI_WRITER_DATA_VERSION,
            hsk_commit=zh_sources.HSK_COMMIT,
            unihan_version=zh_sources.UNIHAN_VERSION,
            meaning_limit=MEANING_LIMIT,
        ),
        encoding="utf-8",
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
