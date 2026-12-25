"""Pinned, cached Japanese vocabulary, kanji and stroke-order sources.

Vocabulary, kanji metadata and example sentences come from OpenJLPT at a pinned
commit. Stroke paths for every shipped kana and kanji come from the KanjiVG release
asset pinned to ``r20260714``. Both are cached under ``tools/pipeline/data/raw/`` so
the content build runs offline once the cache is warm.

Licences:
  * OpenJLPT: CC BY-SA 4.0, incorporating Jonathan Waller's JLPT lists (CC BY),
    JMdict/KANJIDIC2 (EDRDG, CC BY-SA 4.0) and Tatoeba examples (CC BY 2.0 FR).
  * KanjiVG: CC BY-SA 3.0 (Copyright Ulrich Apel and contributors).
See ``app/src/main/assets/ATTRIBUTION.txt`` and the bundled licence texts.
"""

from __future__ import annotations

import gzip
import json
import math
import re
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any, Iterable, Sequence

from normalize import PipelineError, normalize_points
from zh_sources import fetch_cached

OPENJLPT_REPO = "evanclan/OpenJLPT"
OPENJLPT_COMMIT = "0d1d3410bec90bd4098a7c72de820543cb4f707c"
OPENJLPT_URL = "https://raw.githubusercontent.com/{repo}/{commit}/data/json/{kind}/{level}.json"
JLPT_LEVELS = ("n5", "n4", "n3", "n2", "n1")

KANJIVG_REPO = "KanjiVG/kanjivg"
KANJIVG_VERSION = "r20260714"
KANJIVG_URL = (
    f"https://github.com/{KANJIVG_REPO}/releases/download/{KANJIVG_VERSION}/"
    f"kanjivg-{KANJIVG_VERSION.lstrip('r')}.xml.gz"
)
KANJIVG_SOURCE_SIZE = 109.0

DEFAULT_RAW = Path(__file__).resolve().parent / "data" / "raw"

_FURIGANA_RE = re.compile(r"\{([^|}]+)\|([^}]+)\}")


def is_kana_glyph(ch: str) -> bool:
    """True for hiragana, katakana and the Japanese marks KanjiVG files as kana."""
    code = ord(ch)
    return (
        0x3040 <= code <= 0x309F
        or 0x30A0 <= code <= 0x30FF
        or ch == "々"
    )


def is_cjk_kanji(ch: str) -> bool:
    """True for CJK ideographs (including extension blocks and 々)."""
    code = ord(ch)
    return (
        0x4E00 <= code <= 0x9FFF
        or 0x3400 <= code <= 0x4DBF
        or 0x20000 <= code <= 0x2A6DF
        or 0x2A700 <= code <= 0x2B73F
        or 0x2B740 <= code <= 0x2B81F
        or 0x2B820 <= code <= 0x2CEAF
        or 0x2CEB0 <= code <= 0x2EBEF
        or ch == "々"
    )


def is_practice_char(ch: str) -> bool:
    return is_kana_glyph(ch) or is_cjk_kanji(ch)


def furigana_to_kana(text: str) -> str:
    """Replace OpenJLPT ``{kanji|kana}`` markup with its kana reading."""
    if not isinstance(text, str):
        raise PipelineError(f"furigana text must be a string, got {text!r}")
    out = _FURIGANA_RE.sub(lambda m: m.group(2), text)
    if "{" in out or "}" in out or "|" in out:
        raise PipelineError(f"unconverted furigana markup remains in {out!r}")
    return out


def load_openjlpt_vocab(
    *, raw_dir: Path = DEFAULT_RAW, offline: bool = False
) -> list[dict[str, Any]]:
    """Load all OpenJLPT vocabulary entries with their JLPT level attached."""
    entries: list[dict[str, Any]] = []
    for level in JLPT_LEVELS:
        url = OPENJLPT_URL.format(
            repo=OPENJLPT_REPO, commit=OPENJLPT_COMMIT, kind="vocab", level=level
        )
        path = Path(raw_dir) / "openjlpt" / "vocab" / f"{level}.json"
        raw = fetch_cached(url, path, offline=offline)
        try:
            data = json.loads(raw.decode("utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError) as exc:
            raise PipelineError(f"OpenJLPT vocab cache {path} is not valid JSON: {exc}") from exc
        if not isinstance(data, list) or not data:
            raise PipelineError(f"OpenJLPT vocab cache {path} is not a non-empty list")
        for entry in data:
            if not isinstance(entry, dict):
                raise PipelineError(f"OpenJLPT vocab entry in {path} is not an object")
            item = dict(entry)
            item["jlpt"] = level
            entries.append(item)
    return entries


def load_openjlpt_kanji(
    *, raw_dir: Path = DEFAULT_RAW, offline: bool = False
) -> list[dict[str, Any]]:
    """Load all OpenJLPT kanji entries with their JLPT level attached."""
    entries: list[dict[str, Any]] = []
    for level in JLPT_LEVELS:
        url = OPENJLPT_URL.format(
            repo=OPENJLPT_REPO, commit=OPENJLPT_COMMIT, kind="kanji", level=level
        )
        path = Path(raw_dir) / "openjlpt" / "kanji" / f"{level}.json"
        raw = fetch_cached(url, path, offline=offline)
        try:
            data = json.loads(raw.decode("utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError) as exc:
            raise PipelineError(f"OpenJLPT kanji cache {path} is not valid JSON: {exc}") from exc
        if not isinstance(data, list) or not data:
            raise PipelineError(f"OpenJLPT kanji cache {path} is not a non-empty list")
        for entry in data:
            if not isinstance(entry, dict):
                raise PipelineError(f"OpenJLPT kanji entry in {path} is not an object")
            item = dict(entry)
            item["jlpt"] = level
            entries.append(item)
    return entries


# --- SVG path flattening for KanjiVG ---------------------------------------

_PATH_TOKEN_RE = re.compile(
    r"[MmCcSsLlHhVvQqTtAaZz]|[-+]?(?:\d*\.\d+|\d+\.?)(?:[eE][-+]?\d+)?"
)


def _cubic_point(
    p0: tuple[float, float],
    p1: tuple[float, float],
    p2: tuple[float, float],
    p3: tuple[float, float],
    t: float,
) -> tuple[float, float]:
    mt = 1.0 - t
    a = mt * mt * mt
    b = 3.0 * mt * mt * t
    c = 3.0 * mt * t * t
    d = t * t * t
    return (
        a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0],
        a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1],
    )


def _quad_point(
    p0: tuple[float, float],
    p1: tuple[float, float],
    p2: tuple[float, float],
    t: float,
) -> tuple[float, float]:
    mt = 1.0 - t
    return (
        mt * mt * p0[0] + 2 * mt * t * p1[0] + t * t * p2[0],
        mt * mt * p0[1] + 2 * mt * t * p1[1] + t * t * p2[1],
    )


def parse_svg_path(d: str, *, curve_segments: int = 3) -> list[list[float]]:
    """Flatten a KanjiVG stroke path into a list of ``[x, y]`` points.

    KanjiVG uses absolute/relative move and cubic Bezier commands (``M``, ``C``,
    ``c``, ``s``, ``m``, ``S``); the other SVG commands are handled defensively.
    Curves are sampled into straight segments so the app can resample the stroke.
    """
    tokens = _PATH_TOKEN_RE.findall(d)
    if not tokens:
        raise PipelineError(f"empty SVG path: {d!r}")

    points: list[tuple[float, float]] = []
    current = (0.0, 0.0)
    start = (0.0, 0.0)
    prev_cmd: str | None = None
    prev_cubic_ctrl: tuple[float, float] | None = None

    def read_numbers(i: int, count: int) -> tuple[list[float], int]:
        values: list[float] = []
        while len(values) < count:
            if i >= len(tokens):
                raise PipelineError(f"truncated SVG path {d!r}")
            token = tokens[i]
            if token.isalpha():
                raise PipelineError(f"unexpected command {token!r} in SVG path {d!r}")
            values.append(float(token))
            i += 1
        return values, i

    i = 0
    cmd: str | None = None
    while i < len(tokens):
        token = tokens[i]
        if token.isalpha():
            cmd = token
            i += 1
        elif cmd is None:
            raise PipelineError(f"SVG path does not start with a command: {d!r}")
        # Implicit repeated commands: after M/m the extra pairs are L/l.
        if cmd in ("M", "m"):
            first = True
            while True:
                vals, i = read_numbers(i, 2)
                if cmd == "M":
                    current = (vals[0], vals[1])
                else:
                    current = (current[0] + vals[0], current[1] + vals[1])
                if first:
                    start = current
                    points.append(current)
                    first = False
                else:
                    points.append(current)
                prev_cubic_ctrl = None
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
                # treat further pairs as implicit line-to of the same relativity
                cmd = "L" if cmd == "M" else "l"
        elif cmd in ("L", "l"):
            while True:
                vals, i = read_numbers(i, 2)
                if cmd == "L":
                    current = (vals[0], vals[1])
                else:
                    current = (current[0] + vals[0], current[1] + vals[1])
                points.append(current)
                prev_cubic_ctrl = None
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
        elif cmd in ("H", "h"):
            while True:
                vals, i = read_numbers(i, 1)
                current = (vals[0], current[1]) if cmd == "H" else (current[0] + vals[0], current[1])
                points.append(current)
                prev_cubic_ctrl = None
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
        elif cmd in ("V", "v"):
            while True:
                vals, i = read_numbers(i, 1)
                current = (current[0], vals[0]) if cmd == "V" else (current[0], current[1] + vals[0])
                points.append(current)
                prev_cubic_ctrl = None
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
        elif cmd in ("C", "c"):
            while True:
                vals, i = read_numbers(i, 6)
                if cmd == "C":
                    c1 = (vals[0], vals[1])
                    c2 = (vals[2], vals[3])
                    end = (vals[4], vals[5])
                else:
                    c1 = (current[0] + vals[0], current[1] + vals[1])
                    c2 = (current[0] + vals[2], current[1] + vals[3])
                    end = (current[0] + vals[4], current[1] + vals[5])
                p0 = current
                for step in range(1, curve_segments + 1):
                    points.append(_cubic_point(p0, c1, c2, end, step / curve_segments))
                current = end
                prev_cubic_ctrl = c2
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
        elif cmd in ("S", "s"):
            while True:
                vals, i = read_numbers(i, 4)
                if prev_cmd in ("C", "c", "S", "s") and prev_cubic_ctrl is not None:
                    c1 = (2 * current[0] - prev_cubic_ctrl[0], 2 * current[1] - prev_cubic_ctrl[1])
                else:
                    c1 = current
                if cmd == "S":
                    c2 = (vals[0], vals[1])
                    end = (vals[2], vals[3])
                else:
                    c2 = (current[0] + vals[0], current[1] + vals[1])
                    end = (current[0] + vals[2], current[1] + vals[3])
                p0 = current
                for step in range(1, curve_segments + 1):
                    points.append(_cubic_point(p0, c1, c2, end, step / curve_segments))
                current = end
                prev_cubic_ctrl = c2
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
        elif cmd in ("Q", "q"):
            while True:
                vals, i = read_numbers(i, 4)
                if cmd == "Q":
                    c1 = (vals[0], vals[1])
                    end = (vals[2], vals[3])
                else:
                    c1 = (current[0] + vals[0], current[1] + vals[1])
                    end = (current[0] + vals[2], current[1] + vals[3])
                p0 = current
                for step in range(1, curve_segments + 1):
                    points.append(_quad_point(p0, c1, end, step / curve_segments))
                current = end
                prev_cubic_ctrl = None
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
        elif cmd in ("T", "t"):
            while True:
                vals, i = read_numbers(i, 2)
                if prev_cmd in ("Q", "q", "T", "t") and prev_cubic_ctrl is not None:
                    c1 = (2 * current[0] - prev_cubic_ctrl[0], 2 * current[1] - prev_cubic_ctrl[1])
                else:
                    c1 = current
                end = (vals[0], vals[1]) if cmd == "T" else (current[0] + vals[0], current[1] + vals[1])
                p0 = current
                for step in range(1, curve_segments + 1):
                    points.append(_quad_point(p0, c1, end, step / curve_segments))
                current = end
                prev_cubic_ctrl = c1
                prev_cmd = cmd
                if i >= len(tokens) or tokens[i].isalpha():
                    break
        elif cmd in ("Z", "z"):
            current = start
            points.append(current)
            prev_cubic_ctrl = None
            prev_cmd = cmd
        else:
            raise PipelineError(f"unsupported SVG path command {cmd!r} in {d!r}")

    return [[p[0], p[1]] for p in points]


def parse_kanjivg(
    data: bytes,
    *,
    glyphs: Iterable[str] | None = None,
    curve_segments: int = 3,
    decimals: int = 4,
) -> dict[str, list[list[list[float]]]]:
    """Parse the gzipped KanjiVG XML into glyph -> unit-box stroke polylines."""
    if data[:2] == b"\x1f\x8b":
        try:
            xml_bytes = gzip.decompress(data)
        except OSError as exc:
            raise PipelineError(f"KanjiVG cache is not valid gzip: {exc}") from exc
    else:
        xml_bytes = data
    try:
        root = ET.fromstring(xml_bytes)
    except ET.ParseError as exc:
        raise PipelineError(f"KanjiVG cache is not valid XML: {exc}") from exc

    wanted = set(glyphs) if glyphs is not None else None
    out: dict[str, list[list[list[float]]]] = {}
    for elem in root.iter():
        tag = elem.tag.rsplit("}", 1)[-1]
        if tag != "kanji":
            continue
        ident = elem.get("id", "")
        if "_" not in ident:
            raise PipelineError(f"KanjiVG kanji element has unexpected id {ident!r}")
        hex_part = ident.rsplit("_", 1)[-1]
        try:
            glyph = chr(int(hex_part, 16))
        except ValueError as exc:
            raise PipelineError(f"KanjiVG kanji id {ident!r} has no codepoint") from exc
        if wanted is not None and glyph not in wanted:
            continue
        if glyph in out:
            raise PipelineError(f"KanjiVG contains duplicate entries for {glyph!r}")
        strokes: list[list[list[float]]] = []
        for child in elem.iter():
            child_tag = child.tag.rsplit("}", 1)[-1]
            if child_tag != "path":
                continue
            d = child.get("d")
            if not d:
                continue
            raw_points = parse_svg_path(d, curve_segments=curve_segments)
            try:
                normalized = normalize_points(
                    raw_points,
                    source_size=KANJIVG_SOURCE_SIZE,
                    flip_y=False,
                    decimals=decimals,
                )
            except PipelineError as exc:
                raise PipelineError(f"KanjiVG {glyph!r} has invalid stroke: {exc}") from exc
            if len(normalized) < 2:
                # A tiny dot can round to one point; keep it writable by giving it
                # a hair of movement along the diagonal.
                x, y = normalized[0]
                normalized.append([round(min(1.0, x + 0.004), decimals), round(min(1.0, y + 0.004), decimals)])
            strokes.append(normalized)
        if not strokes:
            raise PipelineError(f"KanjiVG entry for {glyph!r} has no path strokes")
        out[glyph] = strokes
    return out


def load_kanjivg_strokes(
    *,
    glyphs: Iterable[str] | None = None,
    raw_dir: Path = DEFAULT_RAW,
    offline: bool = False,
    curve_segments: int = 3,
) -> dict[str, list[list[list[float]]]]:
    """Load (and cache) the pinned KanjiVG release and return unit-box strokes."""
    path = Path(raw_dir) / "kanjivg" / "kanjivg.xml.gz"
    raw = fetch_cached(KANJIVG_URL, path, offline=offline)
    return parse_kanjivg(raw, glyphs=glyphs, curve_segments=curve_segments)


# --- Kana metadata for all 185 KanjiVG kana entries -------------------------

_HIRAGANA_ROMAJI = {
    "あ": "a", "い": "i", "う": "u", "え": "e", "お": "o",
    "か": "ka", "が": "ga", "き": "ki", "ぎ": "gi", "く": "ku", "ぐ": "gu",
    "け": "ke", "げ": "ge", "こ": "ko", "ご": "go",
    "さ": "sa", "ざ": "za", "し": "shi", "じ": "ji", "す": "su", "ず": "zu",
    "せ": "se", "ぜ": "ze", "そ": "so", "ぞ": "zo",
    "た": "ta", "だ": "da", "ち": "chi", "ぢ": "ji", "つ": "tsu", "づ": "zu",
    "て": "te", "で": "de", "と": "to", "ど": "do",
    "な": "na", "に": "ni", "ぬ": "nu", "ね": "ne", "の": "no",
    "は": "ha", "ば": "ba", "ぱ": "pa", "ひ": "hi", "び": "bi", "ぴ": "pi",
    "ふ": "fu", "ぶ": "bu", "ぷ": "pu", "へ": "he", "べ": "be", "ぺ": "pe",
    "ほ": "ho", "ぼ": "bo", "ぽ": "po",
    "ま": "ma", "み": "mi", "む": "mu", "め": "me", "も": "mo",
    "や": "ya", "ゆ": "yu", "よ": "yo",
    "ら": "ra", "り": "ri", "る": "ru", "れ": "re", "ろ": "ro",
    "わ": "wa", "ゐ": "wi", "ゑ": "we", "を": "wo", "ん": "n",
    "ゔ": "vu", "ゕ": "ka", "ゖ": "ke",
    "ぁ": "a", "ぃ": "i", "ぅ": "u", "ぇ": "e", "ぉ": "o",
    "ゃ": "ya", "ゅ": "yu", "ょ": "yo", "ゎ": "wa", "っ": "tsu",
}

_KATAKANA_ROMAJI = {
    "ア": "a", "イ": "i", "ウ": "u", "エ": "e", "オ": "o",
    "カ": "ka", "ガ": "ga", "キ": "ki", "ギ": "gi", "ク": "ku", "グ": "gu",
    "ケ": "ke", "ゲ": "ge", "コ": "ko", "ゴ": "go",
    "サ": "sa", "ザ": "za", "シ": "shi", "ジ": "ji", "ス": "su", "ズ": "zu",
    "セ": "se", "ゼ": "ze", "ソ": "so", "ゾ": "zo",
    "タ": "ta", "ダ": "da", "チ": "chi", "ヂ": "ji", "ツ": "tsu", "ヅ": "zu",
    "テ": "te", "デ": "de", "ト": "to", "ド": "do",
    "ナ": "na", "ニ": "ni", "ヌ": "nu", "ネ": "ne", "ノ": "no",
    "ハ": "ha", "バ": "ba", "パ": "pa", "ヒ": "hi", "ビ": "bi", "ピ": "pi",
    "フ": "fu", "ブ": "bu", "プ": "pu", "ヘ": "he", "ベ": "be", "ペ": "pe",
    "ホ": "ho", "ボ": "bo", "ポ": "po",
    "マ": "ma", "ミ": "mi", "ム": "mu", "メ": "me", "モ": "mo",
    "ヤ": "ya", "ユ": "yu", "ヨ": "yo",
    "ラ": "ra", "リ": "ri", "ル": "ru", "レ": "re", "ロ": "ro",
    "ワ": "wa", "ヰ": "wi", "ヱ": "we", "ヲ": "wo", "ン": "n",
    "ヴ": "vu", "ヵ": "ka", "ヶ": "ke",
    "ァ": "a", "ィ": "i", "ゥ": "u", "ェ": "e", "ォ": "o",
    "ャ": "ya", "ュ": "yu", "ョ": "yo", "ヮ": "wa", "ッ": "tsu",
    "ヷ": "va", "ヸ": "vi", "ヹ": "ve", "ヺ": "vo",
}

_SMALL_KANA = set("ぁぃぅぇぉゃゅょゎゕゖァィゥェォャュョヮヵヶっッ")
_ARCHAIC_KANA = set("ゐゑヰヱ")
_MARK_METADATA = {
    "゛": ("dakuten", "voicing mark"),
    "゜": ("handakuten", "semi-voicing mark"),
    "ゝ": ("iteration", "hiragana iteration mark"),
    "ゞ": ("voiced iteration", "voiced hiragana iteration mark"),
    "ヽ": ("iteration", "katakana iteration mark"),
    "ヾ": ("voiced iteration", "voiced katakana iteration mark"),
    "ー": ("long vowel", "prolonged sound mark"),
    "・": ("middle dot", "katakana middle dot"),
    "々": ("repetition", "kanji repetition mark"),
}


def kana_metadata(glyph: str) -> tuple[str, str]:
    """Return (reading, meaning) for any kana/mark packaged from KanjiVG.

    Reading aids in the Japanese pack are kana (or the mark itself), never
    romanisation, so a kana character is its own reading aid.
    """
    if glyph in _MARK_METADATA:
        return glyph, _MARK_METADATA[glyph][1]
    if glyph in _HIRAGANA_ROMAJI:
        romaji = _HIRAGANA_ROMAJI[glyph]
        parts: list[str] = []
        if glyph in _SMALL_KANA:
            parts.append("small")
        if glyph in _ARCHAIC_KANA:
            parts.append("archaic")
        parts.append("hiragana")
        parts.append(romaji)
        return glyph, " ".join(parts)
    if glyph in _KATAKANA_ROMAJI:
        romaji = _KATAKANA_ROMAJI[glyph]
        parts = []
        if glyph in _SMALL_KANA:
            parts.append("small")
        if glyph in _ARCHAIC_KANA:
            parts.append("archaic")
        parts.append("katakana")
        parts.append(romaji)
        return glyph, " ".join(parts)
    raise PipelineError(f"no kana metadata for {glyph!r}")


# Hepburn-style kana table used to convert Unihan's uppercase romanised
# kJapaneseOn/kJapaneseKun readings into kana for display.
_ROMAJI_TO_KANA: dict[str, str] = {
    "A": "あ", "I": "い", "U": "う", "E": "え", "O": "お",
    "KA": "か", "KI": "き", "KU": "く", "KE": "け", "KO": "こ",
    "KYA": "きゃ", "KYU": "きゅ", "KYO": "きょ",
    "GA": "が", "GI": "ぎ", "GU": "ぐ", "GE": "げ", "GO": "ご",
    "GYA": "ぎゃ", "GYU": "ぎゅ", "GYO": "ぎょ",
    "SA": "さ", "SI": "し", "SHI": "し", "SU": "す", "SE": "せ", "SO": "そ",
    "SHA": "しゃ", "SHU": "しゅ", "SHO": "しょ",
    "ZA": "ざ", "ZI": "じ", "JI": "じ", "ZU": "ず", "ZE": "ぜ", "ZO": "ぞ",
    "JA": "じゃ", "JU": "じゅ", "JO": "じょ",
    "TA": "た", "TI": "ち", "CHI": "ち", "TU": "つ", "TSU": "つ",
    "TE": "て", "TO": "と", "CHA": "ちゃ", "CHU": "ちゅ", "CHO": "ちょ",
    "DA": "だ", "DI": "ぢ", "DU": "づ", "DE": "で", "DO": "ど",
    "NA": "な", "NI": "に", "NU": "ぬ", "NE": "ね", "NO": "の",
    "NYA": "にゃ", "NYU": "にゅ", "NYO": "にょ",
    "HA": "は", "HI": "ひ", "FU": "ふ", "HU": "ふ", "HE": "へ", "HO": "ほ",
    "HYA": "ひゃ", "HYU": "ひゅ", "HYO": "ひょ",
    "FA": "ふぁ", "FI": "ふぃ", "FE": "ふぇ", "FO": "ふぉ",
    "BA": "ば", "BI": "び", "BU": "ぶ", "BE": "べ", "BO": "ぼ",
    "BYA": "びゃ", "BYU": "びゅ", "BYO": "びょ",
    "PA": "ぱ", "PI": "ぴ", "PU": "ぷ", "PE": "ぺ", "PO": "ぽ",
    "PYA": "ぴゃ", "PYU": "ぴゅ", "PYO": "ぴょ",
    "MA": "ま", "MI": "み", "MU": "む", "ME": "め", "MO": "も",
    "MYA": "みゃ", "MYU": "みゅ", "MYO": "みょ",
    "YA": "や", "YU": "ゆ", "YO": "よ",
    "RA": "ら", "RI": "り", "RU": "る", "RE": "れ", "RO": "ろ",
    "RYA": "りゃ", "RYU": "りゅ", "RYO": "りょ",
    "WA": "わ", "WI": "ゐ", "WE": "ゑ", "WO": "を",
    "VA": "ゔぁ", "VI": "ゔぃ", "VU": "ゔ", "VE": "ゔぇ", "VO": "ゔぉ",
    "N": "ん",
}
_ROMAJI_KEYS = sorted(_ROMAJI_TO_KANA, key=len, reverse=True)


def _romaji_segment_to_kana(segment: str) -> str:
    text = segment.upper().replace("'", "")
    out: list[str] = []
    i = 0
    while i < len(text):
        # A doubled consonant (except N) becomes a small tsu; TCH is handled
        # as a single consonant plus CHA/CHI/CHU/CHO.
        if (
            i + 1 < len(text)
            and text[i] == text[i + 1]
            and text[i] not in "AEIOUN"
        ):
            out.append("っ")
            i += 1
            continue
        if text.startswith("TCH", i):
            out.append("っ")
            i += 1
            continue
        matched = False
        for key in _ROMAJI_KEYS:
            if text.startswith(key, i):
                out.append(_ROMAJI_TO_KANA[key])
                i += len(key)
                matched = True
                break
        if not matched:
            raise PipelineError(f"cannot convert Unihan romaji reading {segment!r}")
    return "".join(out)


def romaji_to_kana(reading: str) -> str:
    """Convert an uppercase Unihan on/kun reading (e.g. ``YASU.MU``) to kana.

    Dots and hyphens mark okurigana/affix boundaries in Unihan and are kept in
    place, so ``YASU.MU`` becomes ``やす.む`` and ``-DERU`` becomes ``-でる``.
    """
    text = str(reading).strip()
    if not text:
        return ""
    if any(ch in text for ch in "あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをんっゃゅょー"):
        # Already kana (some Unihan-like test inputs may be pre-converted).
        return text
    out: list[str] = []
    buffer: list[str] = []
    for ch in text:
        if ch in ".-":
            if buffer:
                out.append(_romaji_segment_to_kana("".join(buffer)))
                buffer = []
            out.append(ch)
        elif ch.isalpha():
            buffer.append(ch)
        else:
            if buffer:
                out.append(_romaji_segment_to_kana("".join(buffer)))
                buffer = []
            out.append(ch)
    if buffer:
        out.append(_romaji_segment_to_kana("".join(buffer)))
    return "".join(out)


# Every hiragana, katakana and kana mark entry present in the KanjiVG release.
KANA_GLYPHS: tuple[str, ...] = tuple(
    sorted(set(_HIRAGANA_ROMAJI) | set(_KATAKANA_ROMAJI) | set(_MARK_METADATA))
)
if len(KANA_GLYPHS) != 185:  # guard against accidental edits to the metadata tables
    raise RuntimeError(f"expected 185 kana glyphs, found {len(KANA_GLYPHS)}")
