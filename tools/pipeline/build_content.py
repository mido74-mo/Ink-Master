"""Builds the shipped Ink Master content bundles from curated source lists.

Usage (from the repository root):

    python3 tools/pipeline/build_content.py

Outputs (compact JSON):
    app/src/main/assets/content/zh.json
    app/src/main/assets/content/ja.json
    app/src/main/assets/content/ko.json
    app/src/main/assets/ATTRIBUTION.txt

Mandarin Hanzi stroke medians come from hanzi-writer-data@2.0.1 (Make Me a Hanzi,
Arphic Public License) and are cached under tools/pipeline/data/raw/hanzi/.
Mandarin vocabulary/readings come from the pinned old HSK 1-6 lists and Unihan.
Japanese vocabulary, kanji metadata and example sentences come from pinned
OpenJLPT data, and all Japanese strokes come from the pinned KanjiVG release.
Korean vocabulary and examples come from the pinned PZDA source (NIKL list under
KOGL Type 1), with hand-authored jamo/syllable strokes and algorithmic
romanisation from manual_data.py. Every source cache lives under
tools/pipeline/data/raw/ so the build runs offline once the cache is warm.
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

import authored_ja  # noqa: E402
import authored_ko  # noqa: E402
import authored_zh  # noqa: E402
import ja_sources  # noqa: E402
import ko_sources  # noqa: E402
from manual_data import (  # noqa: E402
    HANGUL_CONSONANTS,
    HANGUL_VOWELS,
    JAMO,
    KANA,
    _decompose_hangul,
    compose_cv,
    compose_syllable,
    romanize_hangul,
)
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
    ("zh-hsk5", 5, "HSK 5", 4, True),
    ("zh-hsk6", 6, "HSK 6", 5, True),
)
MEANING_LIMIT = 120

JA_LEVELS = (
    ("ja-kana", "Hiragana & Katakana", 0, False),
    ("ja-n5", "JLPT N5", 1, False),
    ("ja-n4", "JLPT N4", 2, False),
    ("ja-n3", "JLPT N3", 3, True),
    ("ja-n2", "JLPT N2", 4, True),
    ("ja-n1", "JLPT N1", 5, True),
)
JLPT_TO_LEVEL = {level: f"ja-{level}" for level in ja_sources.JLPT_LEVELS}

KO_LEVELS = (
    ("ko-hangul", "Hangul basics", 0, False),
    ("ko-topik12", "TOPIK 1-2", 1, False),
    ("ko-topik34", "TOPIK 3-4", 2, True),
    ("ko-topik56", "TOPIK 5-6", 3, True),
)
KO_LEVEL_IDS = tuple(level_id for level_id, _name, _order, _advanced in KO_LEVELS)
KO_ORDER = {level_id: order for level_id, _name, order, _advanced in KO_LEVELS}

ATTRIBUTION = """\
Ink Master — Content Attribution
================================

Mandarin (zh) character stroke medians
--------------------------------------
Source: hanzi-writer-data {version} (https://github.com/chanind/hanzi-writer-data),
derived from Make Me a Hanzi (https://github.com/skishore/makemeahanzi).
License: Arphic Public License. The full license text ships in the app assets as
ARPHICPL.TXT, and a copy is kept upstream at
https://github.com/skishore/makemeahanzi/blob/master/APL/english/ARPHICPL.TXT.
Used for: Mandarin character stroke order and shape only. Japanese and Korean
packs do not reuse Mandarin stroke data.

Mandarin vocabulary (HSK 1-6) and character references
------------------------------------------------------
Vocabulary: the HSK word lists (old exclusive levels 1-6) from
drkameleon/complete-hsk-vocabulary at commit {hsk_commit}
(https://github.com/drkameleon/complete-hsk-vocabulary), released under the MIT License and carrying
word lists from clem109/hsk-vocabulary. Word pinyin and English glosses in that
dataset are derived from CC-CEDICT (https://cc-cedict.org/, Creative Commons
Attribution-ShareAlike 4.0 International). The full CC BY-SA 4.0 license text ships
as CC-BY-SA-4.0.txt. Glosses longer than {meaning_limit} characters are truncated
in the app assets. Single-character readings and glosses for characters without a
hand-written entry come from the Unicode Unihan database, version {unihan_version}
(https://www.unicode.org/Public/{unihan_version}/ucd/Unihan.zip), used under the
Unicode License v3; the full license text ships as UNICODE-LICENSE.txt. Where
Unihan lists several readings, the first (most common) is used, with a small
curated override list for characters whose everyday readings differ (长, 得, 干).
Multi-form HSK words use a curated selection that skips surname, variant,
abbreviation and bound-form glosses and prefers the form matching the first
Unihan reading for single characters, with a small curated override list for
ambiguous common words. Unihan character glosses have dictionary-noise segments
(surnames, Kangxi radicals, lunar mansions, hexagrams) removed, with a small
curated gloss override list for characters whose Unihan gloss misses the
everyday sense. The original
starter characters keep their hand-written readings and meanings. Mandarin
sentences and advanced-level stories were written for this project as practice
content; stories are flagged unreviewed until a human teacher signs off.

Japanese (ja) kana, kanji, vocabulary and sentences
---------------------------------------------------
Vocabulary, kanji metadata and example sentences: OpenJLPT
(https://github.com/evanclan/OpenJLPT) at commit {openjlpt_commit}, released under
CC BY-SA 4.0. OpenJLPT incorporates Jonathan Waller's JLPT lists (CC BY),
JMdict/KANJIDIC2 (Electronic Dictionary Research and Development Group, CC BY-SA
4.0) and Tatoeba example sentences (CC BY 2.0 FR; each sentence keeps its
tatoeba_id, viewable at https://tatoeba.org/sentences/show/<tatoeba_id>). JLPT
levels are unofficial community lists, not official JLPT classifications. The full
CC BY-SA 4.0 license text ships as CC-BY-SA-4.0.txt and the upstream notice ships
as OPENJLPT-NOTICE.txt. Example furigana readings are converted from OpenJLPT
furigana markup into kana offline at build time.
Strokes: KanjiVG release {kanjivg_version} (https://github.com/KanjiVG/kanjivg),
CC BY-SA 3.0 (Copyright Ulrich Apel and contributors); the full license text ships
as CC-BY-SA-3.0.txt. All Japanese kana and kanji, including the original starter
characters, use KanjiVG strokes. Kanji that appear in OpenJLPT vocabulary or
examples but are not on the JLPT kanji lists take their readings and glosses from
Unihan {unihan_version}; those Unihan readings are converted from Hepburn romaji
into kana at build time and shown as lowercase kana on/kun aids. All Japanese
character reading aids are kana (no romaji).
The kana-level words and sentences and the nine advanced-level stories were written
for this project as practice content. Stories use only kana and kanji introduced
at the current or earlier levels and are flagged unreviewed until a human teacher
signs off.

Korean (ko) Hangul and TOPIK content
------------------------------------
Vocabulary and example sentences: PZDA (https://github.com/munhkuu/pzda) at commit
{pzda_commit}. PZDA's code and own writing are released under the MIT License
(Copyright (c) 2026 Undarmaa Munkhtulkhuur); its vocabulary list derives from the
National Institute of Korean Language (NIKL) "한국어 학습용 어휘 목록" (2003)
under the Korea Open Government License (KOGL) Type 1. PZDA's LICENSE ships as
PZDA-LICENSE.txt and its CREDITS.md as PZDA-CREDITS.md. PZDA course labels 12/34/56
are mapped here to ko-topik12/ko-topik34/ko-topik56; the TOPIK 1-2/3-4/5-6 names
are estimates based on the NIKL grade bands, not official TOPIK classifications.
Hangul strokes: the 40 modern jamo templates and every composed syllable stroke in
this pack were hand-authored for this project in tools/pipeline/manual_data.py as
simplified practice approximations. They are not copied from a third-party
dataset and are not calligraphic reference data. Readings are generated by an
algorithmic Revised Romanization engine that applies standard pronunciation-change
rules (liaison, final neutralisation, nasalisation, ㄹ assimilation,
palatalisation and ㅎ changes; tensification is not written). They are a
pronunciation-based reading aid, not a hand-checked pronunciation dictionary.
Character meanings for Hangul syllables are the English gloss of the lowest-level
PZDA word or example sentence containing the syllable, with a jamo-decomposition
gloss fallback for syllables not covered by that vocabulary; no placeholder
meanings remain.
The kana-level sentence starters and the six advanced-level Korean stories were
written for this project; stories are flagged unreviewed until a human teacher
signs off.

Licence texts shipped with the app
----------------------------------
ARPHICPL.TXT (Arphic Public License), CC-BY-SA-4.0.txt (CC BY-SA 4.0),
CC-BY-SA-3.0.txt (CC BY-SA 3.0), UNICODE-LICENSE.txt (Unicode License v3),
OPENJLPT-NOTICE.txt (OpenJLPT/MIT/EDRDG/Tatoeba notice), PZDA-LICENSE.txt (MIT) and
PZDA-CREDITS.md (NIKL/KOGL Type 1 credit statement).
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

ZH_SENTENCES_BASE = [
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

ZH_STORIES_BASE = [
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

ZH_SENTENCES = [*ZH_SENTENCES_BASE, *authored_zh.NEW_ZH_SENTENCES]
ZH_STORIES = [*ZH_STORIES_BASE, *authored_zh.NEW_ZH_STORIES]

# ---------------------------------------------------------------------------
# Japanese (ja) and Korean (ko) curated content (see authored_*.py)
# ---------------------------------------------------------------------------

JA_KANA = authored_ja.JA_KANA
JA_KANA_WORDS = authored_ja.JA_KANA_WORDS
JA_WORDS = authored_ja.JA_WORDS
JA_KANA_SENTENCES = authored_ja.JA_KANA_SENTENCES
JA_SENTENCES = authored_ja.JA_SENTENCES
JA_N5 = authored_ja.JA_N5
JA_STORIES = authored_ja.JA_STORIES

KO_HANGUL = authored_ko.KO_HANGUL
KO_TOPIK12 = authored_ko.KO_TOPIK12
KO_WORDS = authored_ko.KO_WORDS
KO_SENTENCES = authored_ko.KO_SENTENCES
KO_STORIES = authored_ko.KO_STORIES
JAMO_METADATA = authored_ko.JAMO_METADATA

# Kept for backwards compatibility with earlier starter tests: the twelve
# hand-composed starter syllables and their consonant/vowel pairs.
KO_COMPOSED = {
    glyph: (consonant, vowel)
    for glyph, (consonant, vowel) in {
        "가": ("ㄱ", "ㅏ"), "나": ("ㄴ", "ㅏ"), "다": ("ㄷ", "ㅏ"),
        "라": ("ㄹ", "ㅏ"), "마": ("ㅁ", "ㅏ"), "아": ("ㅇ", "ㅏ"),
        "바": ("ㅂ", "ㅏ"), "사": ("ㅅ", "ㅏ"), "자": ("ㅈ", "ㅏ"),
        "하": ("ㅎ", "ㅏ"), "기": ("ㄱ", "ㅣ"), "이": ("ㅇ", "ㅣ"),
    }.items()
}


# ---------------------------------------------------------------------------
# Sourcing & assembly helpers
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
                req = urllib.request.Request(url, headers={"User-Agent": "ink-master-content-pipeline/2.0"})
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


def _is_hanzi(ch: str) -> bool:
    return "\u4e00" <= ch <= "\u9fff"


def _is_hangul_syllable(ch: str) -> bool:
    return 0xAC00 <= ord(ch) <= 0xD7A3


def _is_hangul_practice(ch: str) -> bool:
    code = ord(ch)
    return (
        0xAC00 <= code <= 0xD7A3
        or 0x1100 <= code <= 0x11FF
        or 0x3130 <= code <= 0x318F
        or 0xA960 <= code <= 0xA97F
        or 0xD7B0 <= code <= 0xD7FF
    )


def _practice_predicate(language: str) -> Callable[[str], bool]:
    if language == "zh":
        return _is_hanzi
    if language == "ja":
        return ja_sources.is_practice_char
    if language == "ko":
        return _is_hangul_practice
    raise PipelineError(f"unknown language {language!r}")


def _refs_for_text(
    text: str,
    glyph_to_id: dict[str, str],
    known_chars: set[str] | None,
    what: str,
    *,
    language: str = "zh",
) -> list[str]:
    """Return packaged character IDs referenced by `text` in a language-aware way.

    Only practice characters (Hanzi for zh, kana/kanji for ja, Hangul for ko)
    require packaged stroke data; punctuation, whitespace, digits and other
    symbols are ignored. The default stays Hanzi for backwards compatibility.
    """
    predicate = _practice_predicate(language)
    refs: list[str] = []
    for ch in text:
        if not predicate(ch):
            continue
        cid = glyph_to_id.get(ch)
        if cid is None:
            raise PipelineError(f"{what}: character {ch!r} in {text!r} has no packaged stroke data")
        if cid not in refs:
            refs.append(cid)
    if not refs:
        raise PipelineError(f"{what}: text {text!r} references no packaged characters")
    return refs


def _truncate(text: str, limit: int = MEANING_LIMIT) -> str:
    text = " ".join(str(text).split())
    if len(text) <= limit:
        return text
    cut = text[: limit - 1].rstrip()
    if " " in cut:
        cut = cut.rsplit(" ", 1)[0]
    return cut.rstrip(",;: ") + "…"


def _word_id(text: str) -> str:
    return "zh-w-" + "-".join(f"{ord(ch):04x}" for ch in text)


def _join_meanings(value: Any) -> str:
    if isinstance(value, str):
        return value.strip()
    if isinstance(value, (list, tuple)):
        return "; ".join(str(v).strip() for v in value if str(v).strip())
    return str(value).strip()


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


def _hanzi_strokes(glyph: str, fetch: Callable[[str], list[list[list[float]]]], what: str) -> list[dict[str, Any]]:
    medians = fetch(glyph)
    try:
        strokes = normalize_hanzi_medians(medians, glyph=glyph)
    except PipelineError as exc:
        raise PipelineError(f"{what} ({glyph}): {exc}") from exc
    return _strokes_json(strokes)


def _enforce_level_content(bundle: dict[str, Any]) -> None:
    """G2: every level has characters, words and sentences."""
    lang = bundle["language"]
    for level in bundle["levels"]:
        lid = level["id"]
        for key in ("characters", "words", "sentences"):
            if not any(item["levelId"] == lid for item in bundle[key]):
                raise PipelineError(f"{lang} level {lid} has no {key}")


def _enforce_ja_story_reading(story: dict[str, Any], packaged_kana: set[str]) -> None:
    readings = [("titleReading", story.get("titleReading", ""))]
    readings += [(f"paragraph {i}", para.get("reading", "")) for i, para in enumerate(story["paragraphs"])]
    for label, reading in readings:
        if not str(reading).strip():
            raise PipelineError(f"story {story['id']} {label} has no reading aid")
        for ch in reading:
            if ja_sources.is_cjk_kanji(ch) and not ja_sources.is_kana_glyph(ch):
                raise PipelineError(f"story {story['id']} {label} reading contains kanji {ch!r}")
            if ja_sources.is_kana_glyph(ch) and ch not in packaged_kana:
                raise PipelineError(
                    f"story {story['id']} {label} reading contains unpackaged kana {ch!r}"
                )


def _enforce_story_rules(bundle: dict[str, Any]) -> None:
    """Stories live only in advanced levels (>=3 each) and stay within cumulative scope."""
    lang = bundle["language"]
    predicate = _practice_predicate(lang)
    level_order = {lv["id"]: lv["order"] for lv in bundle["levels"]}
    char_order: dict[str, int] = {}
    for char in bundle["characters"]:
        glyph = char["glyph"]
        order = level_order[char["levelId"]]
        if glyph in char_order:
            raise PipelineError(f"{lang} duplicate packaged glyph {glyph!r}")
        char_order[glyph] = order
    packaged_kana = {c["glyph"] for c in bundle["characters"] if ja_sources.is_kana_glyph(c["glyph"])} if lang == "ja" else set()

    stories_by_level: dict[str, list[dict[str, Any]]] = {}
    for story in bundle["stories"]:
        lid = story["levelId"]
        if lid not in level_order:
            raise PipelineError(f"story {story['id']} references unknown level {lid!r}")
        stories_by_level.setdefault(lid, []).append(story)
    for level in bundle["levels"]:
        lid = level["id"]
        count = len(stories_by_level.get(lid, []))
        if level["isAdvanced"]:
            if count < 3:
                raise PipelineError(f"{lang} advanced level {lid} has {count} stories; at least 3 required")
        elif count:
            raise PipelineError(f"{lang} non-advanced level {lid} has {count} stories; stories belong only in advanced levels")

    for story in bundle["stories"]:
        lid = story["levelId"]
        limit = level_order[lid]
        if not str(story.get("titleReading", "")).strip():
            raise PipelineError(f"story {story['id']} has no titleReading")
        texts = [story.get("title", "")] + [para.get("text", "") for para in story["paragraphs"]]
        for text in texts:
            if not str(text).strip():
                raise PipelineError(f"story {story['id']} has empty title or paragraph text")
            for ch in text:
                if not predicate(ch):
                    continue
                glyph_order = char_order.get(ch)
                if glyph_order is None:
                    raise PipelineError(
                        f"story {story['id']}: character {ch!r} in {text!r} has no packaged stroke data"
                    )
                if glyph_order > limit:
                    raise PipelineError(
                        f"story {story['id']} ({lid}) uses {ch!r} introduced at a later level"
                    )
        if lang == "ja":
            _enforce_ja_story_reading(story, packaged_kana)


# ---------------------------------------------------------------------------
# Mandarin
# ---------------------------------------------------------------------------

def _build_zh(
    fetch: Callable[[str], list[list[list[float]]]],
    *,
    hsk_words: Sequence[dict[str, Any]] | None = None,
    unihan: dict[str, dict[str, str]] | None = None,
    stories: Sequence[dict[str, Any]] | None = None,
    offline: bool = False,
) -> dict[str, Any]:
    unihan_source = unihan if unihan is not None else zh_sources.load_unihan(offline=offline)
    words_source = (
        list(hsk_words)
        if hsk_words is not None
        else zh_sources.load_hsk_words(offline=offline, unihan=unihan_source)
    )
    story_source = list(stories) if stories is not None else ZH_STORIES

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

    # Add every Hanzi used by HSK 1-6 words at the lowest level whose word list uses it.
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
                    "reading": zh_sources.CHAR_READING_OVERRIDES.get(ch, meta["reading"]),
                    "meaning": _truncate(
                        zh_sources.CHAR_MEANING_OVERRIDES.get(
                            ch, zh_sources.clean_character_gloss(meta["meaning"])
                        )
                    ),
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
    for story in story_source:
        paras = story["paragraphs"]
        all_text = "".join(p["text"] for p in paras)
        bundle["stories"].append({
            "id": story["id"],
            "levelId": story["levelId"],
            "title": story["title"],
            "titleReading": story["titleReading"],
            "paragraphs": [dict(p) for p in paras],
            "characterIds": _refs_for_text(all_text, glyph_to_id, known_glyphs, f"story {story['id']}"),
            "reviewedBy": story.get("reviewedBy"),
            "reviewedOn": story.get("reviewedOn"),
        })
    return bundle


# ---------------------------------------------------------------------------
# Japanese
# ---------------------------------------------------------------------------

def _ja_level(entry: dict[str, Any]) -> str:
    raw = entry.get("jlpt", entry.get("level"))
    level = str(raw or "").strip().lower()
    if level not in ja_sources.JLPT_LEVELS:
        raise PipelineError(f"Japanese entry has unsupported JLPT level {raw!r}")
    return level


def _ja_extra_kanji(
    vocab: Sequence[dict[str, Any]],
    kanji: Sequence[dict[str, Any]],
) -> dict[str, list[str]]:
    """Assign non-JLPT kanji used by vocabulary/examples to their lowest level."""
    kana = set(ja_sources.KANA_GLYPHS)
    jlpt_kanji = {str(entry["character"]) for entry in kanji}
    extra: dict[str, list[str]] = {level: [] for level in ja_sources.JLPT_LEVELS}
    assigned: set[str] = set()
    vocab_by_level: dict[str, list[dict[str, Any]]] = {level: [] for level in ja_sources.JLPT_LEVELS}
    for entry in vocab:
        vocab_by_level[_ja_level(entry)].append(entry)
    for level in ja_sources.JLPT_LEVELS:
        for entry in vocab_by_level[level]:
            texts = [str(entry.get("word", ""))]
            texts.extend(str(ex.get("ja", "")) for ex in entry.get("examples", []) or [])
            for text in texts:
                for ch in text:
                    if ch in kana or ch in jlpt_kanji or ch in assigned:
                        continue
                    if ja_sources.is_cjk_kanji(ch):
                        extra[level].append(ch)
                        assigned.add(ch)
    return extra


def _ja_format_readings(onyomi: Any, kunyomi: Any, *, romanized: bool = False) -> str:
    on = [str(v).strip() for v in (onyomi or []) if str(v).strip()]
    kun = [str(v).strip() for v in (kunyomi or []) if str(v).strip()]
    if not on and not kun:
        raise PipelineError("Japanese kanji has neither on nor kun readings")
    sep = "、"
    if romanized:
        # Unihan stores kJapaneseOn/kJapaneseKun as uppercase romanised readings;
        # convert them to kana for display as reading aids.
        on = [ja_sources.romaji_to_kana(v) for v in on]
        kun = [ja_sources.romaji_to_kana(v) for v in kun]
    parts: list[str] = []
    if on:
        parts.append("on: " + sep.join(on))
    if kun:
        parts.append("kun: " + sep.join(kun))
    return " / ".join(parts)


def _ja_required_glyphs(
    vocab: Sequence[dict[str, Any]],
    kanji: Sequence[dict[str, Any]],
) -> set[str]:
    glyphs = set(ja_sources.KANA_GLYPHS)
    glyphs.update(str(entry["character"]) for entry in kanji)
    for chars in _ja_extra_kanji(vocab, kanji).values():
        glyphs.update(chars)
    return glyphs


def _build_ja(
    *,
    ja_vocab: Sequence[dict[str, Any]] | None = None,
    ja_kanji: Sequence[dict[str, Any]] | None = None,
    ja_unihan: dict[str, dict[str, Any]] | None = None,
    kanjivg_strokes: dict[str, list[list[list[float]]]] | None = None,
    stories: Sequence[dict[str, Any]] | None = None,
    offline: bool = False,
) -> dict[str, Any]:
    vocab_source = list(ja_vocab) if ja_vocab is not None else ja_sources.load_openjlpt_vocab(offline=offline)
    kanji_source = list(ja_kanji) if ja_kanji is not None else ja_sources.load_openjlpt_kanji(offline=offline)
    unihan_source = ja_unihan if ja_unihan is not None else ja_sources.load_unihan_japanese(offline=offline)
    story_source = list(stories) if stories is not None else JA_STORIES

    extra_by_level = _ja_extra_kanji(vocab_source, kanji_source)
    required = _ja_required_glyphs(vocab_source, kanji_source)
    strokes_source = kanjivg_strokes if kanjivg_strokes is not None else ja_sources.load_kanjivg_strokes(
        glyphs=required, offline=offline
    )
    missing = sorted(g for g in required if g not in strokes_source)
    if missing:
        raise PipelineError(
            "KanjiVG is missing stroke data for: " + "、".join(missing[:20])
        )
    used_strokes = {glyph: strokes_source[glyph] for glyph in required}
    _check_strokes(used_strokes, "Japanese glyph")

    levels = [
        {"id": "ja-kana", "language": "ja", "name": "Hiragana & Katakana", "order": 0, "isAdvanced": False},
        *[
            {"id": JLPT_TO_LEVEL[level], "language": "ja", "name": f"JLPT {level.upper()}", "order": idx + 1,
             "isAdvanced": level in ("n3", "n2", "n1")}
            for idx, level in enumerate(ja_sources.JLPT_LEVELS)
        ],
    ]
    characters: list[dict[str, Any]] = []
    by_glyph: dict[str, dict[str, Any]] = {}

    curated_kana = {glyph: (key, reading, meaning) for key, glyph, reading, meaning in JA_KANA}
    kana_order = [glyph for _key, glyph, _reading, _meaning in JA_KANA]
    kana_order += [glyph for glyph in sorted(ja_sources.KANA_GLYPHS) if glyph not in curated_kana]
    for glyph in kana_order:
        curated = curated_kana.get(glyph)
        if curated is not None:
            key, reading, meaning = curated
            cid = f"ja-c-kana-{key}"
        else:
            reading, meaning = ja_sources.kana_metadata(glyph)
            cid = f"ja-c-kana-u{ord(glyph):04x}"
        characters.append({
            "id": cid,
            "levelId": "ja-kana",
            "glyph": glyph,
            "reading": reading,
            "meaning": meaning,
            "tags": ["kana"],
            "strokes": _strokes_json(used_strokes[glyph]),
        })
        by_glyph[glyph] = characters[-1]

    curated_n5 = {glyph: (key, reading, meaning) for key, glyph, reading, meaning in JA_N5}
    kanji_by_level: dict[str, list[dict[str, Any]]] = {level: [] for level in ja_sources.JLPT_LEVELS}
    seen_kanji: set[str] = set()
    for entry in kanji_source:
        glyph = str(entry.get("character", ""))
        if not glyph:
            raise PipelineError("OpenJLPT kanji entry has empty character")
        if glyph in by_glyph or glyph in seen_kanji:
            raise PipelineError(f"duplicate Japanese kanji glyph {glyph!r}")
        seen_kanji.add(glyph)
        kanji_by_level[_ja_level(entry)].append(entry)

    for level in ja_sources.JLPT_LEVELS:
        level_id = JLPT_TO_LEVEL[level]
        entries = sorted(kanji_by_level[level], key=lambda e: ord(str(e["character"])))
        for entry in entries:
            glyph = str(entry["character"])
            curated = curated_n5.get(glyph) if level == "n5" else None
            if curated is not None:
                key, reading, meaning = curated
                cid = f"ja-c-n5-{key}"
            else:
                reading = _ja_format_readings(entry.get("onyomi"), entry.get("kunyomi"))
                meaning = _join_meanings(entry.get("meanings"))
                if not meaning:
                    raise PipelineError(f"Japanese kanji {glyph!r} has no meaning")
                cid = f"ja-c-{level}-u{ord(glyph):04x}"
            characters.append({
                "id": cid,
                "levelId": level_id,
                "glyph": glyph,
                "reading": reading,
                "meaning": _truncate(meaning),
                "tags": [level],
                "strokes": _strokes_json(used_strokes[glyph]),
            })
            by_glyph[glyph] = characters[-1]

        for glyph in extra_by_level[level]:
            meta = unihan_source.get(glyph)
            if not meta or not meta.get("meaning") or not (meta.get("onyomi") or meta.get("kunyomi")):
                raise PipelineError(f"no Unihan Japanese readings/gloss for extra kanji {glyph!r}")
            characters.append({
                "id": f"ja-c-{level}-u{ord(glyph):04x}",
                "levelId": level_id,
                "glyph": glyph,
                "reading": _ja_format_readings(meta.get("onyomi"), meta.get("kunyomi"), romanized=True),
                "meaning": _truncate(str(meta["meaning"])),
                "tags": [level],
                "strokes": _strokes_json(used_strokes[glyph]),
            })
            by_glyph[glyph] = characters[-1]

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
    known_glyphs = set(glyph_to_id)

    # Curated kana-level words, then curated N5 words, then OpenJLPT words deduped
    # by text keeping the lowest JLPT level.
    for key, level_id, text, reading, meaning in JA_KANA_WORDS:
        wid = f"ja-w-kana-{key}"
        bundle["words"].append({
            "id": wid, "levelId": level_id, "text": text, "reading": reading, "meaning": meaning,
            "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"word {wid}", language="ja"),
        })
    curated_word_texts = {text for _key, _lvl, text, _r, _m in JA_KANA_WORDS}
    for wid, level_id, text, reading, meaning in JA_WORDS:
        curated_word_texts.add(text)
        bundle["words"].append({
            "id": wid, "levelId": level_id, "text": text, "reading": reading, "meaning": meaning,
            "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"word {wid}", language="ja"),
        })

    seen_word_texts = set(curated_word_texts)
    seen_word_ids: set[str] = set()
    vocab_by_level: dict[str, list[dict[str, Any]]] = {level: [] for level in ja_sources.JLPT_LEVELS}
    for entry in vocab_source:
        vocab_by_level[_ja_level(entry)].append(entry)
    for level in ja_sources.JLPT_LEVELS:
        level_id = JLPT_TO_LEVEL[level]
        for entry in vocab_by_level[level]:
            text = str(entry.get("word", ""))
            if not text:
                raise PipelineError("OpenJLPT vocabulary entry has empty word")
            if text in seen_word_texts:
                continue
            seen_word_texts.add(text)
            wid = f"ja-w-{entry['id']}"
            if wid in seen_word_ids:
                raise PipelineError(f"duplicate Japanese word id {wid!r}")
            seen_word_ids.add(wid)
            reading = str(entry.get("reading", "")).strip()
            if not reading:
                raise PipelineError(f"Japanese word {text!r} has no reading")
            meaning = _join_meanings(entry.get("meanings"))
            if not meaning:
                raise PipelineError(f"Japanese word {text!r} has no meaning")
            bundle["words"].append({
                "id": wid,
                "levelId": level_id,
                "text": text,
                "reading": reading,
                "meaning": _truncate(meaning),
                "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"word {wid}", language="ja"),
            })

    for sid, level_id, text, reading, translation in JA_KANA_SENTENCES:
        bundle["sentences"].append({
            "id": sid, "levelId": level_id, "text": text, "reading": reading, "translation": translation,
            "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"sentence {sid}", language="ja"),
        })
    for sid, level_id, text, reading, translation in JA_SENTENCES:
        bundle["sentences"].append({
            "id": sid, "levelId": level_id, "text": text, "reading": reading, "translation": translation,
            "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"sentence {sid}", language="ja"),
        })

    seen_tatoeba: set[Any] = set()
    for level in ja_sources.JLPT_LEVELS:
        level_id = JLPT_TO_LEVEL[level]
        for entry in vocab_by_level[level]:
            for ex in entry.get("examples", []) or []:
                furigana = str(ex.get("furigana", "") or "")
                if not furigana:
                    continue
                tatoeba_id = ex.get("tatoeba_id")
                if tatoeba_id is None:
                    raise PipelineError(f"OpenJLPT example without tatoeba_id in word {entry.get('word')!r}")
                if tatoeba_id in seen_tatoeba:
                    continue
                seen_tatoeba.add(tatoeba_id)
                text = str(ex.get("ja", ""))
                translation = str(ex.get("en", ""))
                if not text or not translation:
                    raise PipelineError(f"OpenJLPT example {tatoeba_id!r} is missing ja/en text")
                sid = f"ja-s-t{tatoeba_id}"
                try:
                    reading = ja_sources.furigana_to_kana(furigana)
                except PipelineError as exc:
                    raise PipelineError(f"example {tatoeba_id!r}: {exc}") from exc
                bundle["sentences"].append({
                    "id": sid,
                    "levelId": level_id,
                    "text": text,
                    "reading": reading,
                    "translation": translation,
                    "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"sentence {sid}", language="ja"),
                })

    # --- Fallback words: one per packaged Japanese character not covered by any
    # word text, so every character is reachable through at least one word.
    ja_covered = {ch for w in bundle["words"] for ch in w["text"] if ja_sources.is_practice_char(ch)}
    for char in characters:
        glyph = char["glyph"]
        if not ja_sources.is_practice_char(glyph) or glyph in ja_covered:
            continue
        bundle["words"].append({
            "id": f"ja-w-c-u{ord(glyph):04x}",
            "levelId": char["levelId"],
            "text": glyph,
            "reading": char["reading"],
            "meaning": char["meaning"],
            "characterIds": [char["id"]],
        })

    for story in story_source:
        paras = [dict(p) for p in story["paragraphs"]]
        all_text = "".join(p["text"] for p in paras)
        bundle["stories"].append({
            "id": story["id"],
            "levelId": story["levelId"],
            "title": story["title"],
            "titleReading": story["titleReading"],
            "paragraphs": paras,
            "characterIds": _refs_for_text(all_text, glyph_to_id, known_glyphs, f"story {story['id']}", language="ja"),
            "reviewedBy": story.get("reviewedBy"),
            "reviewedOn": story.get("reviewedOn"),
        })
    return bundle


# ---------------------------------------------------------------------------
# Korean
# ---------------------------------------------------------------------------

def _build_ko(
    *,
    pzda_entries: Sequence[dict[str, Any]] | None = None,
    stories: Sequence[dict[str, Any]] | None = None,
    offline: bool = False,
) -> dict[str, Any]:
    entries = list(pzda_entries) if pzda_entries is not None else ko_sources.load_pzda_entries(offline=offline)
    story_source = list(stories) if stories is not None else KO_STORIES

    levels = [
        {"id": level_id, "language": "ko", "name": name, "order": order, "isAdvanced": advanced}
        for level_id, name, order, advanced in KO_LEVELS
    ]
    entries_by_level: dict[str, list[dict[str, Any]]] = {lid: [] for lid in KO_LEVEL_IDS}
    for entry in entries:
        lid = entry.get("levelId")
        if lid not in entries_by_level:
            raise PipelineError(f"PZDA entry {entry.get('id')!r} has unsupported level {lid!r}")
        entries_by_level[lid].append(entry)

    # --- Characters: 40 jamo, curated starter syllables, then generated syllables.
    characters: list[dict[str, Any]] = []
    by_glyph: dict[str, dict[str, Any]] = {}
    raw_strokes: dict[str, list[list[list[float]]]] = {}

    curated_jamo_rows = {
        glyph: (key, reading, meaning)
        for key, glyph, reading, meaning in KO_HANGUL
        if glyph in JAMO
    }
    jamo_order: list[str] = []
    for key, glyph, _reading, _meaning in KO_HANGUL:
        if glyph in JAMO and glyph not in jamo_order:
            jamo_order.append(glyph)
    for glyph in HANGUL_CONSONANTS + HANGUL_VOWELS:
        if glyph not in jamo_order:
            jamo_order.append(glyph)
    if len(jamo_order) != 40 or set(jamo_order) != set(JAMO_METADATA) or set(jamo_order) != set(JAMO):
        raise PipelineError("Hangul jamo metadata/templates must cover all 40 modern jamo")
    for glyph in jamo_order:
        if glyph not in JAMO:
            raise PipelineError(f"missing Hangul jamo strokes for {glyph!r}")
        if glyph not in JAMO_METADATA:
            raise PipelineError(f"missing Hangul jamo metadata for {glyph!r}")
        curated = curated_jamo_rows.get(glyph)
        if curated is not None:
            key, reading, meaning = curated
            cid = f"ko-c-{key}"
        else:
            reading, meaning = JAMO_METADATA[glyph]
            cid = f"ko-c-jamo-u{ord(glyph):04x}"
        raw = [[[float(p[0]), float(p[1])] for p in s] for s in JAMO[glyph]]
        raw_strokes[glyph] = raw
        characters.append({
            "id": cid,
            "levelId": "ko-hangul",
            "glyph": glyph,
            "reading": reading,
            "meaning": meaning,
            "tags": ["hangul"],
            "strokes": _strokes_json(raw),
        })
        by_glyph[glyph] = characters[-1]

    curated_syllables = [
        ("ko-hangul", KO_HANGUL),
        ("ko-topik12", KO_TOPIK12),
    ]
    for level_id, rows in curated_syllables:
        for key, glyph, reading, meaning in rows:
            if not _is_hangul_syllable(glyph):
                continue
            strokes = compose_syllable(glyph)
            raw = [[[float(p[0]), float(p[1])] for p in s] for s in strokes]
            raw_strokes[glyph] = raw
            characters.append({
                "id": f"ko-c-{key}",
                "levelId": level_id,
                "glyph": glyph,
                "reading": reading,
                "meaning": meaning,
                "tags": ["hangul"] if level_id == "ko-hangul" else [level_id.split("-", 1)[1]],
                "strokes": _strokes_json(raw),
            })
            by_glyph[glyph] = characters[-1]

    # Assign every syllable used by curated content, PZDA words/examples and stories
    # to the lowest level that uses it (curated glyphs above already keep their IDs).
    syllable_level: dict[str, str] = {}

    def record_syllables(text: str, level_id: str) -> None:
        for ch in text:
            if _is_hangul_syllable(ch) and ch not in by_glyph and ch not in syllable_level:
                syllable_level[ch] = level_id

    for level_id in KO_LEVEL_IDS:
        for _wid, word_level, text, _reading, _meaning in KO_WORDS:
            if word_level == level_id:
                record_syllables(text, level_id)
        for _sid, sent_level, text, _reading, _translation in KO_SENTENCES:
            if sent_level == level_id:
                record_syllables(text, level_id)
        for entry in entries_by_level[level_id]:
            record_syllables(str(entry["ko"]), level_id)
            record_syllables(str(entry["ex"]), level_id)
    for level_id in KO_LEVEL_IDS:
        for story in story_source:
            if story["levelId"] != level_id:
                continue
            texts = [story["title"]] + [p["text"] for p in story["paragraphs"]]
            for text in texts:
                for ch in text:
                    if _is_hangul_syllable(ch) and ch not in by_glyph and ch not in syllable_level:
                        syllable_level[ch] = level_id

    for glyph, level_id in sorted(syllable_level.items(), key=lambda item: (KO_ORDER[item[1]], ord(item[0]))):
        strokes = compose_syllable(glyph)
        raw = [[[float(p[0]), float(p[1])] for p in s] for s in strokes]
        raw_strokes[glyph] = raw
        reading = romanize_hangul(glyph)
        short = level_id.split("-", 1)[1]
        characters.append({
            "id": f"ko-c-{short}-u{ord(glyph):04x}",
            "levelId": level_id,
            "glyph": glyph,
            "reading": reading,
            "meaning": f"{reading} syllable",
            "tags": ["hangul"] if level_id == "ko-hangul" else [short],
            "strokes": _strokes_json(raw),
        })
        by_glyph[glyph] = characters[-1]

    _check_strokes(raw_strokes, "Hangul")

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
    known_glyphs = set(glyph_to_id)

    # Curated starter words keep their IDs; PZDA words follow, deduped by text at
    # the lowest course/level.
    for wid, level_id, text, reading, meaning in KO_WORDS:
        if level_id not in KO_ORDER:
            raise PipelineError(f"curated Korean word {wid} has unknown level {level_id!r}")
        bundle["words"].append({
            "id": wid, "levelId": level_id, "text": text, "reading": reading, "meaning": meaning,
            "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"word {wid}", language="ko"),
        })
    seen_word_texts = {text for _wid, _lvl, text, _r, _m in KO_WORDS}
    seen_word_ids = {wid for wid, _lvl, _t, _r, _m in KO_WORDS}
    for level_id in KO_LEVEL_IDS:
        for entry in entries_by_level[level_id]:
            text = str(entry["ko"])
            if text in seen_word_texts:
                continue
            seen_word_texts.add(text)
            wid = f"ko-w-{entry['id']}"
            if wid in seen_word_ids:
                raise PipelineError(f"duplicate Korean word id {wid!r}")
            seen_word_ids.add(wid)
            meaning = str(entry.get("en", "")).strip()
            if not meaning:
                raise PipelineError(f"PZDA entry {entry['id']!r} has no English meaning")
            bundle["words"].append({
                "id": wid,
                "levelId": level_id,
                "text": text,
                "reading": romanize_hangul(text),
                "meaning": _truncate(meaning),
                "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"word {wid}", language="ko"),
            })

    for sid, level_id, text, reading, translation in KO_SENTENCES:
        if level_id not in KO_ORDER:
            raise PipelineError(f"curated Korean sentence {sid} has unknown level {level_id!r}")
        bundle["sentences"].append({
            "id": sid, "levelId": level_id, "text": text, "reading": reading, "translation": translation,
            "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"sentence {sid}", language="ko"),
        })
    seen_examples: set[str] = set()
    for level_id in KO_LEVEL_IDS:
        for entry in entries_by_level[level_id]:
            text = str(entry["ex"])
            if not text or text in seen_examples:
                continue
            seen_examples.add(text)
            translation = str(entry.get("exEn", "")).strip()
            if not translation:
                raise PipelineError(f"PZDA example for {entry['id']!r} has no English translation")
            sid = f"ko-s-{entry['id']}"
            bundle["sentences"].append({
                "id": sid,
                "levelId": level_id,
                "text": text,
                "reading": romanize_hangul(text),
                "translation": translation,
                "characterIds": _refs_for_text(text, glyph_to_id, known_glyphs, f"sentence {sid}", language="ko"),
            })

    # --- Korean syllable meanings: from the lowest-level context word/sentence,
    # then jamo-decomposition fallback; override every syllable placeholder.
    # Jamo characters keep their jamo names.
    syllable_meaning: dict[str, str] = {}

    def _ko_record(text: str, meaning: str) -> None:
        for ch in text:
            if _is_hangul_syllable(ch) and ch not in syllable_meaning:
                syllable_meaning[ch] = meaning

    for level_id in KO_LEVEL_IDS:
        for _wid, word_level, text, _r, meaning in KO_WORDS:
            if word_level == level_id:
                _ko_record(text, meaning)
        for entry in entries_by_level[level_id]:
            _ko_record(str(entry["ko"]), str(entry.get("en", "")).strip())
            _ko_record(str(entry["ex"]), str(entry.get("exEn", "")).strip())

    def _ko_jamo_decomposition_meaning(glyph: str) -> str:
        parts = _decompose_hangul(glyph)
        if parts is None:
            return romanize_hangul(glyph)
        names: list[str] = []
        for jamo in parts:
            if jamo:
                names.append(str(JAMO_METADATA.get(jamo, (jamo, jamo))[1]))
        return " + ".join(names) if names else romanize_hangul(glyph)

    for char in characters:
        glyph = char["glyph"]
        if _is_hangul_syllable(glyph):
            char["meaning"] = syllable_meaning.get(
                glyph, _ko_jamo_decomposition_meaning(glyph)
            )

    # --- Fallback words: one per packaged Hangul character not covered by any
    # word text, so every character is reachable through at least one word.
    ko_covered = {ch for w in bundle["words"] for ch in w["text"] if _is_hangul_practice(ch)}
    for char in characters:
        glyph = char["glyph"]
        if not _is_hangul_practice(glyph) or glyph in ko_covered:
            continue
        reading = romanize_hangul(glyph) if _is_hangul_syllable(glyph) else char["reading"]
        bundle["words"].append({
            "id": f"ko-w-c-u{ord(glyph):04x}",
            "levelId": char["levelId"],
            "text": glyph,
            "reading": reading,
            "meaning": char["meaning"],
            "characterIds": [char["id"]],
        })

    for story in story_source:
        paras = []
        for para in story["paragraphs"]:
            text = str(para["text"])
            paras.append({
                "text": text,
                "reading": str(para.get("reading") or romanize_hangul(text)),
                "translation": para["translation"],
            })
        all_text = "".join(p["text"] for p in paras)
        bundle["stories"].append({
            "id": story["id"],
            "levelId": story["levelId"],
            "title": story["title"],
            "titleReading": str(story.get("titleReading") or romanize_hangul(story["title"])),
            "paragraphs": paras,
            "characterIds": _refs_for_text(all_text, glyph_to_id, known_glyphs, f"story {story['id']}", language="ko"),
            "reviewedBy": story.get("reviewedBy"),
            "reviewedOn": story.get("reviewedOn"),
        })
    return bundle


# ---------------------------------------------------------------------------
# Public API
# ---------------------------------------------------------------------------

def build_bundle(
    language: str,
    *,
    fetch: Callable[[str], list[list[list[float]]]] | None = None,
    hsk_words: Sequence[dict[str, Any]] | None = None,
    unihan: dict[str, dict[str, str]] | None = None,
    ja_vocab: Sequence[dict[str, Any]] | None = None,
    ja_kanji: Sequence[dict[str, Any]] | None = None,
    ja_unihan: dict[str, dict[str, Any]] | None = None,
    kanjivg_strokes: dict[str, list[list[list[float]]]] | None = None,
    pzda_entries: Sequence[dict[str, Any]] | None = None,
    stories: Sequence[dict[str, Any]] | None = None,
    offline: bool = False,
) -> dict[str, Any]:
    """Build one language bundle and enforce bundle/story quality rules."""
    if language == "zh":
        if fetch is None:
            raise PipelineError("a hanzi median source is required for Mandarin")
        bundle = _build_zh(fetch, hsk_words=hsk_words, unihan=unihan, stories=stories, offline=offline)
    elif language == "ja":
        bundle = _build_ja(
            ja_vocab=ja_vocab,
            ja_kanji=ja_kanji,
            ja_unihan=ja_unihan,
            kanjivg_strokes=kanjivg_strokes,
            stories=stories,
            offline=offline,
        )
    elif language == "ko":
        bundle = _build_ko(pzda_entries=pzda_entries, stories=stories, offline=offline)
    else:
        raise PipelineError(f"unknown language {language!r}")
    errors = validate_bundle(bundle, language=language)
    if errors:
        raise PipelineError(f"{language} bundle failed validation:\n  - " + "\n  - ".join(errors))
    _enforce_level_content(bundle)
    _enforce_story_rules(bundle)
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
    """Load pinned sources, build all three bundles, validate and write assets."""
    cache = Path(cache_dir)
    out = Path(out_dir)
    content_dir = out / "content"
    content_dir.mkdir(parents=True, exist_ok=True)

    unihan = zh_sources.load_unihan(raw_dir=raw_dir, offline=offline)
    hsk_words = zh_sources.load_hsk_words(raw_dir=raw_dir, offline=offline, unihan=unihan)
    ja_vocab = ja_sources.load_openjlpt_vocab(raw_dir=raw_dir, offline=offline)
    ja_kanji = ja_sources.load_openjlpt_kanji(raw_dir=raw_dir, offline=offline)
    ja_unihan = zh_sources.load_unihan_japanese(raw_dir=raw_dir, offline=offline)
    pzda_entries = ko_sources.load_pzda_entries(raw_dir=raw_dir, offline=offline)

    def fetch(glyph: str) -> list[list[list[float]]]:
        if offline and not (cache / f"{urllib.parse.quote(glyph)}.json").exists():
            raise PipelineError(f"offline mode: {glyph!r} is not cached in {cache}")
        return fetch_hanzi_medians(glyph, cache)

    if not offline:
        needed: set[str] = set()
        for rows in (ZH_HSK1, ZH_HSK2, ZH_HSK3):
            needed.update(glyph for _key, glyph, _reading, _meaning in rows)
        for word in hsk_words:
            needed.update(ch for ch in str(word["simplified"]) if _is_hanzi(ch))
        _prefetch_hanzi(sorted(needed), cache, fetch)

    ja_required = _ja_required_glyphs(ja_vocab, ja_kanji)
    kanjivg_strokes = ja_sources.load_kanjivg_strokes(
        glyphs=ja_required, raw_dir=raw_dir, offline=offline
    )

    bundles: dict[str, dict[str, Any]] = {}
    for language in ("zh", "ja", "ko"):
        if language == "zh":
            bundle = build_bundle(
                language, fetch=fetch, hsk_words=hsk_words, unihan=unihan, offline=offline
            )
        elif language == "ja":
            bundle = build_bundle(
                language,
                ja_vocab=ja_vocab,
                ja_kanji=ja_kanji,
                ja_unihan=ja_unihan,
                kanjivg_strokes=kanjivg_strokes,
                offline=offline,
            )
        else:
            bundle = build_bundle(language, pzda_entries=pzda_entries, offline=offline)
        errors = validate_bundle(bundle, language=language)
        if errors:
            raise PipelineError(f"{language} bundle failed validation:\n  - " + "\n  - ".join(errors))
        bundles[language] = bundle

    for language, bundle in bundles.items():
        path = content_dir / f"{language}.json"
        path.write_text(
            json.dumps(bundle, ensure_ascii=False, separators=(",", ":")) + "\n",
            encoding="utf-8",
        )

    (out / "ATTRIBUTION.txt").write_text(
        ATTRIBUTION.format(
            version=HANZI_WRITER_DATA_VERSION,
            hsk_commit=zh_sources.HSK_COMMIT,
            unihan_version=zh_sources.UNIHAN_VERSION,
            meaning_limit=MEANING_LIMIT,
            openjlpt_commit=ja_sources.OPENJLPT_COMMIT,
            kanjivg_version=ja_sources.KANJIVG_VERSION,
            pzda_commit=ko_sources.PZDA_COMMIT,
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
