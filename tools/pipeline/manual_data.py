"""Hand-authored stroke data for Japanese kana and Korean Hangul.

These are small, human-written preview sets. They are intentionally kept in a
separate module with explicit comments so their provenance is clear: unlike the
Hanzi data (Make Me a Hanzi / hanzi-writer-data), these strokes are original
approximations created for this project, not calligraphic masters.
"""

from __future__ import annotations

import math
from typing import Callable, Sequence

Point = list[float]
Stroke = list[Point]


def _circle(cx: float, cy: float, rx: float, ry: float, n: int = 20, start: float = -math.pi / 2) -> list[Point]:
    """Circle drawn counterclockwise on screen from the top (standard ㅇ order)."""
    pts: list[Point] = []
    for i in range(n + 1):
        # Screen y grows downward, so decreasing the angle moves top -> left -> bottom -> right.
        t = start - 2 * math.pi * i / n
        pts.append([round(cx + rx * math.cos(t), 4), round(cy + ry * math.sin(t), 4)])
    return pts


# --- Korean jamo (standalone, unit box) ------------------------------------

JAMO: dict[str, list[Stroke]] = {
    "ㄱ": [[[0.18, 0.24], [0.55, 0.22], [0.82, 0.24], [0.78, 0.55], [0.72, 0.84]]],
    "ㄴ": [[[0.22, 0.18], [0.22, 0.5], [0.22, 0.8], [0.55, 0.8], [0.84, 0.8]]],
    "ㄷ": [
        [[0.2, 0.24], [0.55, 0.22], [0.82, 0.24]],
        [[0.2, 0.24], [0.22, 0.52], [0.2, 0.8], [0.82, 0.8]],
    ],
    "ㄹ": [
        [[0.2, 0.22], [0.55, 0.22], [0.82, 0.22], [0.82, 0.52]],
        [[0.2, 0.52], [0.55, 0.52], [0.82, 0.52]],
        [[0.2, 0.52], [0.22, 0.8], [0.55, 0.8], [0.82, 0.8]],
    ],
    "ㅁ": [
        [[0.24, 0.24], [0.24, 0.52], [0.24, 0.8]],
        [[0.24, 0.24], [0.55, 0.24], [0.8, 0.24], [0.8, 0.52], [0.8, 0.8]],
        [[0.24, 0.8], [0.55, 0.8], [0.8, 0.8]],
    ],
    "ㅇ": [_circle(0.5, 0.52, 0.27, 0.28)],
    "ㅂ": [
        [[0.24, 0.22], [0.24, 0.52], [0.24, 0.82]],
        [[0.78, 0.22], [0.78, 0.52], [0.78, 0.82]],
        [[0.24, 0.52], [0.55, 0.52], [0.78, 0.52]],
        [[0.24, 0.82], [0.55, 0.82], [0.78, 0.82]],
    ],
    "ㅅ": [
        [[0.5, 0.22], [0.36, 0.5], [0.2, 0.82]],
        [[0.5, 0.22], [0.66, 0.52], [0.82, 0.82]],
    ],
    "ㅈ": [
        [[0.2, 0.24], [0.5, 0.22], [0.82, 0.24]],
        [[0.5, 0.24], [0.36, 0.52], [0.2, 0.82]],
        [[0.5, 0.24], [0.66, 0.54], [0.82, 0.82]],
    ],
    "ㅎ": [
        [[0.36, 0.16], [0.5, 0.14], [0.64, 0.16]],
        [[0.2, 0.32], [0.5, 0.3], [0.8, 0.32]],
        _circle(0.5, 0.63, 0.22, 0.2),
    ],
    "ㅏ": [
        [[0.46, 0.1], [0.46, 0.5], [0.46, 0.9]],
        [[0.46, 0.52], [0.62, 0.52], [0.78, 0.52]],
    ],
    "ㅣ": [[[0.58, 0.1], [0.58, 0.5], [0.58, 0.9]]],
}


def _map_stroke(stroke: Stroke, fx: Callable[[float], float], fy: Callable[[float], float]) -> Stroke:
    return [[round(fx(p[0]), 4), round(fy(p[1]), 4)] for p in stroke]


def _left_side(stroke: Stroke) -> Stroke:
    # Consonant sits in the left 46% of the box, slightly inset.
    return _map_stroke(stroke, lambda x: 0.06 + 0.46 * x, lambda y: 0.13 + 0.74 * y)


def _right_vowel(stroke: Stroke) -> Stroke:
    # Vertical vowel sits on the right.
    return _map_stroke(stroke, lambda x: 0.54 + 0.4 * x, lambda y: 0.08 + 0.84 * y)


def compose_cv(consonant: str, vowel: str) -> list[Stroke]:
    """Compose a simple C+V syllable (e.g. 가, 기) from jamo stroke templates."""
    for code in (consonant, vowel):
        if code not in JAMO:
            raise KeyError(f"unknown jamo {code!r}")
    strokes = [_left_side(s) for s in JAMO[consonant]]
    strokes += [_right_vowel(s) for s in JAMO[vowel]]
    return strokes



# --- Full Korean jamo set and Hangul composition ---------------------------

# The six consonants and two vowels above are the original preview templates.
# The rest of the modern jamo are authored here in the same simplified style.
# Keep these additions after the original literals so the starter syllables
# (가 나 다 라 마 아 바 사 자 하 기 이) keep their exact shipped strokes.


def _scale_stroke(stroke: Stroke, x0: float, y0: float, x1: float, y1: float) -> Stroke:
    return _map_stroke(stroke, lambda x: x0 + (x1 - x0) * x, lambda y: y0 + (y1 - y0) * y)


def _double_consonant(base: str) -> list[Stroke]:
    left = [_scale_stroke(s, 0.08, 0.18, 0.48, 0.84) for s in JAMO[base]]
    right = [_scale_stroke(s, 0.52, 0.18, 0.92, 0.84) for s in JAMO[base]]
    return left + right


def _with_bar(base: str, y: float) -> list[Stroke]:
    strokes = [[list(p) for p in s] for s in JAMO[base]]
    strokes.append([[0.18, y], [0.5, y - 0.02], [0.82, y]])
    return strokes


def _compound_vowel(horizontal: str, vertical: str) -> list[Stroke]:
    left = [_scale_stroke(s, 0.10, 0.16, 0.54, 0.90) for s in JAMO[horizontal]]
    right = [_scale_stroke(s, 0.58, 0.08, 0.96, 0.92) for s in JAMO[vertical]]
    return left + right


JAMO.update({
    "ㄲ": _double_consonant("ㄱ"),
    "ㄸ": _double_consonant("ㄷ"),
    "ㅃ": _double_consonant("ㅂ"),
    "ㅆ": _double_consonant("ㅅ"),
    "ㅉ": _double_consonant("ㅈ"),
    "ㅋ": _with_bar("ㄱ", 0.52),
    "ㅌ": [
        [[0.2, 0.24], [0.55, 0.22], [0.82, 0.24]],
        [[0.2, 0.52], [0.55, 0.52], [0.82, 0.52]],
        [[0.2, 0.24], [0.22, 0.52], [0.2, 0.8], [0.82, 0.8]],
    ],
    "ㅍ": [
        [[0.18, 0.26], [0.5, 0.25], [0.82, 0.26]],
        [[0.32, 0.26], [0.32, 0.52], [0.32, 0.78]],
        [[0.68, 0.26], [0.68, 0.52], [0.68, 0.78]],
        [[0.18, 0.78], [0.5, 0.78], [0.82, 0.78]],
    ],
    "ㅊ": [
        [[0.42, 0.1], [0.5, 0.16], [0.58, 0.1]],
        *[[list(p) for p in s] for s in JAMO["ㅈ"]],
    ],
    "ㅑ": [
        [[0.42, 0.1], [0.42, 0.5], [0.42, 0.9]],
        [[0.42, 0.35], [0.62, 0.35], [0.78, 0.35]],
        [[0.42, 0.65], [0.62, 0.65], [0.78, 0.65]],
    ],
    "ㅓ": [
        [[0.62, 0.1], [0.62, 0.5], [0.62, 0.9]],
        [[0.22, 0.52], [0.42, 0.52], [0.62, 0.52]],
    ],
    "ㅕ": [
        [[0.62, 0.1], [0.62, 0.5], [0.62, 0.9]],
        [[0.22, 0.35], [0.42, 0.35], [0.62, 0.35]],
        [[0.22, 0.65], [0.42, 0.65], [0.62, 0.65]],
    ],
    "ㅐ": [
        [[0.38, 0.1], [0.38, 0.5], [0.38, 0.9]],
        [[0.38, 0.52], [0.56, 0.52], [0.72, 0.52]],
        [[0.74, 0.1], [0.74, 0.5], [0.74, 0.9]],
    ],
    "ㅒ": [
        [[0.36, 0.1], [0.36, 0.5], [0.36, 0.9]],
        [[0.36, 0.35], [0.55, 0.35], [0.72, 0.35]],
        [[0.36, 0.65], [0.55, 0.65], [0.72, 0.65]],
        [[0.78, 0.1], [0.78, 0.5], [0.78, 0.9]],
    ],
    "ㅔ": [
        [[0.48, 0.1], [0.48, 0.5], [0.48, 0.9]],
        [[0.24, 0.52], [0.36, 0.52], [0.48, 0.52]],
        [[0.78, 0.1], [0.78, 0.5], [0.78, 0.9]],
    ],
    "ㅖ": [
        [[0.46, 0.1], [0.46, 0.5], [0.46, 0.9]],
        [[0.22, 0.35], [0.34, 0.35], [0.46, 0.35]],
        [[0.22, 0.65], [0.34, 0.65], [0.46, 0.65]],
        [[0.78, 0.1], [0.78, 0.5], [0.78, 0.9]],
    ],
    "ㅗ": [
        [[0.5, 0.18], [0.5, 0.45], [0.5, 0.72]],
        [[0.18, 0.72], [0.5, 0.72], [0.82, 0.72]],
    ],
    "ㅛ": [
        [[0.36, 0.18], [0.36, 0.45], [0.36, 0.72]],
        [[0.64, 0.18], [0.64, 0.45], [0.64, 0.72]],
        [[0.18, 0.72], [0.5, 0.72], [0.82, 0.72]],
    ],
    "ㅜ": [
        [[0.18, 0.42], [0.5, 0.42], [0.82, 0.42]],
        [[0.5, 0.42], [0.5, 0.66], [0.5, 0.9]],
    ],
    "ㅠ": [
        [[0.18, 0.42], [0.5, 0.42], [0.82, 0.42]],
        [[0.36, 0.42], [0.36, 0.66], [0.36, 0.9]],
        [[0.64, 0.42], [0.64, 0.66], [0.64, 0.9]],
    ],
    "ㅡ": [[[0.18, 0.52], [0.5, 0.52], [0.82, 0.52]]],
})

JAMO["ㅘ"] = _compound_vowel("ㅗ", "ㅏ")
JAMO["ㅙ"] = _compound_vowel("ㅗ", "ㅐ")
JAMO["ㅚ"] = _compound_vowel("ㅗ", "ㅣ")
JAMO["ㅝ"] = _compound_vowel("ㅜ", "ㅓ")
JAMO["ㅞ"] = _compound_vowel("ㅜ", "ㅔ")
JAMO["ㅟ"] = _compound_vowel("ㅜ", "ㅣ")
JAMO["ㅢ"] = _compound_vowel("ㅡ", "ㅣ")

# Unicode Hangul syllable decomposition tables (modern jamo, no archaic jamo).
HANGUL_CONSONANTS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
HANGUL_VOWELS = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
FINAL_JAMO = (
    "", "ㄱ", "ㄲ", "ㄳ", "ㄴ", "ㄵ", "ㄶ", "ㄷ", "ㄹ", "ㄺ", "ㄻ", "ㄼ",
    "ㄽ", "ㄾ", "ㄿ", "ㅀ", "ㅁ", "ㅂ", "ㅄ", "ㅅ", "ㅆ", "ㅇ", "ㅈ",
    "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ",
)
FINAL_COMPONENTS = {
    "ㄳ": ("ㄱ", "ㅅ"),
    "ㄵ": ("ㄴ", "ㅈ"),
    "ㄶ": ("ㄴ", "ㅎ"),
    "ㄺ": ("ㄹ", "ㄱ"),
    "ㄻ": ("ㄹ", "ㅁ"),
    "ㄼ": ("ㄹ", "ㅂ"),
    "ㄽ": ("ㄹ", "ㅅ"),
    "ㄾ": ("ㄹ", "ㅌ"),
    "ㄿ": ("ㄹ", "ㅍ"),
    "ㅀ": ("ㄹ", "ㅎ"),
    "ㅄ": ("ㅂ", "ㅅ"),
}

_VERTICAL_VOWELS = set("ㅏㅐㅑㅒㅓㅔㅕㅖㅣ")
_HORIZONTAL_VOWELS = set("ㅗㅛㅜㅠㅡ")
_MIXED_VOWELS = {
    "ㅘ": ("ㅗ", "ㅏ"),
    "ㅙ": ("ㅗ", "ㅐ"),
    "ㅚ": ("ㅗ", "ㅣ"),
    "ㅝ": ("ㅜ", "ㅓ"),
    "ㅞ": ("ㅜ", "ㅔ"),
    "ㅟ": ("ㅜ", "ㅣ"),
    "ㅢ": ("ㅡ", "ㅣ"),
}


def _final_strokes(final: str, *, x0: float = 0.18, x1: float = 0.82, y0: float = 0.70, y1: float = 0.96) -> list[Stroke]:
    if not final:
        return []
    if final in FINAL_COMPONENTS:
        left, right = FINAL_COMPONENTS[final]
        mid = (x0 + x1) / 2
        strokes = [_scale_stroke(s, x0, y0, mid - 0.015, y1) for s in JAMO[left]]
        strokes += [_scale_stroke(s, mid + 0.015, y0, x1, y1) for s in JAMO[right]]
        return strokes
    if final not in JAMO:
        raise KeyError(f"unknown final jamo {final!r}")
    return [_scale_stroke(s, x0, y0, x1, y1) for s in JAMO[final]]


def compose_syllable(syllable: str) -> list[Stroke]:
    """Compose any modern Hangul syllable from the authored jamo templates."""
    if len(syllable) != 1:
        raise ValueError(f"expected one syllable, got {syllable!r}")
    code = ord(syllable) - 0xAC00
    if not 0 <= code < 11172:
        raise ValueError(f"not a precomposed Hangul syllable: {syllable!r}")
    consonant = HANGUL_CONSONANTS[code // 588]
    vowel = HANGUL_VOWELS[(code % 588) // 28]
    final = FINAL_JAMO[code % 28]
    if consonant not in JAMO or vowel not in JAMO:
        raise KeyError(f"missing jamo template for {syllable!r}")

    if vowel in _VERTICAL_VOWELS:
        if not final:
            # Preserve the original preview composition exactly for 가/기 etc.
            strokes = [_left_side(s) for s in JAMO[consonant]]
            strokes += [_right_vowel(s) for s in JAMO[vowel]]
            return strokes
        strokes = [_scale_stroke(s, 0.06, 0.03, 0.50, 0.56) for s in JAMO[consonant]]
        strokes += [_scale_stroke(s, 0.54, 0.03, 0.94, 0.62) for s in JAMO[vowel]]
        strokes += _final_strokes(final)
        return strokes

    if vowel in _HORIZONTAL_VOWELS:
        if not final:
            strokes = [_scale_stroke(s, 0.16, 0.03, 0.84, 0.45) for s in JAMO[consonant]]
            strokes += [_scale_stroke(s, 0.12, 0.44, 0.88, 0.92) for s in JAMO[vowel]]
            return strokes
        strokes = [_scale_stroke(s, 0.16, 0.02, 0.84, 0.34) for s in JAMO[consonant]]
        strokes += [_scale_stroke(s, 0.12, 0.34, 0.88, 0.62) for s in JAMO[vowel]]
        strokes += _final_strokes(final)
        return strokes

    horizontal, vertical = _MIXED_VOWELS[vowel]
    if not final:
        strokes = [_scale_stroke(s, 0.04, 0.04, 0.54, 0.58) for s in JAMO[consonant]]
        strokes += [_scale_stroke(s, 0.04, 0.46, 0.56, 0.94) for s in JAMO[horizontal]]
        strokes += [_scale_stroke(s, 0.58, 0.04, 0.96, 0.92) for s in JAMO[vertical]]
        return strokes
    strokes = [_scale_stroke(s, 0.04, 0.03, 0.52, 0.42) for s in JAMO[consonant]]
    strokes += [_scale_stroke(s, 0.04, 0.34, 0.54, 0.64) for s in JAMO[horizontal]]
    strokes += [_scale_stroke(s, 0.58, 0.03, 0.96, 0.64) for s in JAMO[vertical]]
    strokes += _final_strokes(final)
    return strokes


# Revised Romanization of Korean, applying the standard pronunciation-change
# rules to Hangul syllables: liaison (including ㅆ before a vowel), final
# neutralisation, nasalisation, ㄹ assimilation, palatalisation, aspiration and
# ㅎ deletion. Tensification is not written, as in the official system. It is a
# pronunciation-based reading aid, not a hand-checked pronunciation dictionary.
_INITIAL_RR = {
    "ㄱ": "g", "ㄲ": "kk", "ㄴ": "n", "ㄷ": "d", "ㄸ": "tt", "ㄹ": "r",
    "ㅁ": "m", "ㅂ": "b", "ㅃ": "pp", "ㅅ": "s", "ㅆ": "ss", "ㅇ": "",
    "ㅈ": "j", "ㅉ": "jj", "ㅊ": "ch", "ㅋ": "k", "ㅌ": "t", "ㅍ": "p",
    "ㅎ": "h",
}
_VOWEL_RR = {
    "ㅏ": "a", "ㅐ": "ae", "ㅑ": "ya", "ㅒ": "yae", "ㅓ": "eo", "ㅔ": "e",
    "ㅕ": "yeo", "ㅖ": "ye", "ㅗ": "o", "ㅘ": "wa", "ㅙ": "wae", "ㅚ": "oe",
    "ㅛ": "yo", "ㅜ": "u", "ㅝ": "wo", "ㅞ": "we", "ㅟ": "wi", "ㅠ": "yu",
    "ㅡ": "eu", "ㅢ": "ui", "ㅣ": "i",
}
_FINAL_RR = {
    "": "", "ㄱ": "k", "ㄲ": "k", "ㄳ": "k", "ㄴ": "n", "ㄵ": "n", "ㄶ": "n",
    "ㄷ": "t", "ㄹ": "l", "ㄺ": "k", "ㄻ": "m", "ㄼ": "l", "ㄽ": "l",
    "ㄾ": "l", "ㄿ": "p", "ㅀ": "l", "ㅁ": "m", "ㅂ": "p", "ㅄ": "p",
    "ㅅ": "t", "ㅆ": "t", "ㅇ": "ng", "ㅈ": "t", "ㅊ": "t", "ㅋ": "k",
    "ㅌ": "t", "ㅍ": "p", "ㅎ": "t",
}

# Final clusters as (first jamo kept in the coda, second jamo that moves or
# combines with the next onset).
_CLUSTER_SPLIT = {
    "ㄳ": ("ㄱ", "ㅅ"), "ㄵ": ("ㄴ", "ㅈ"), "ㄶ": ("ㄴ", "ㅎ"),
    "ㄺ": ("ㄹ", "ㄱ"), "ㄻ": ("ㄹ", "ㅁ"), "ㄼ": ("ㄹ", "ㅂ"),
    "ㄽ": ("ㄹ", "ㅅ"), "ㄾ": ("ㄹ", "ㅌ"), "ㄿ": ("ㄹ", "ㅍ"),
    "ㅀ": ("ㄹ", "ㅎ"), "ㅄ": ("ㅂ", "ㅅ"),
}
# Representative (neutralised) sound of a coda.
_FINAL_NEUTRAL = {
    "": "", "ㄱ": "ㄱ", "ㄲ": "ㄱ", "ㅋ": "ㄱ", "ㄳ": "ㄱ", "ㄺ": "ㄱ",
    "ㄴ": "ㄴ", "ㄵ": "ㄴ", "ㄶ": "ㄴ",
    "ㄷ": "ㄷ", "ㅅ": "ㄷ", "ㅆ": "ㄷ", "ㅈ": "ㄷ", "ㅊ": "ㄷ",
    "ㅌ": "ㄷ", "ㅎ": "ㄷ",
    "ㄹ": "ㄹ", "ㄼ": "ㄹ", "ㄽ": "ㄹ", "ㄾ": "ㄹ", "ㅀ": "ㄹ",
    "ㅁ": "ㅁ", "ㄻ": "ㅁ",
    "ㅂ": "ㅂ", "ㅍ": "ㅂ", "ㄿ": "ㅂ", "ㅄ": "ㅂ",
    "ㅇ": "ㅇ",
}
_NEUTRAL_KO = {"ㄱ": "k", "ㄴ": "n", "ㄷ": "t", "ㄹ": "l", "ㅁ": "m", "ㅂ": "p", "ㅇ": "ng"}
# Coda consonant plus following ㅎ -> aspirated onset (ㅅ becomes ㅌ, as in
# 못하다 -> motada); ㅎ + following consonant -> aspirated (놓고 -> noko).
_TO_ASPIRATED = {
    "ㄱ": "ㅋ", "ㄲ": "ㅋ", "ㅋ": "ㅋ", "ㄷ": "ㅌ", "ㅅ": "ㅌ", "ㅆ": "ㅌ",
    "ㅈ": "ㅊ", "ㅊ": "ㅊ", "ㅌ": "ㅌ", "ㅂ": "ㅍ", "ㅍ": "ㅍ",
}
_H_ASPIRATES_ONSET = {"ㄱ": "ㅋ", "ㄷ": "ㅌ", "ㅈ": "ㅊ", "ㅂ": "ㅍ"}


def _decompose_hangul(ch: str) -> tuple[str, str, str] | None:
    code = ord(ch) - 0xAC00
    if not 0 <= code < 11172:
        return None
    return (
        HANGUL_CONSONANTS[code // 588],
        HANGUL_VOWELS[(code % 588) // 28],
        FINAL_JAMO[code % 28],
    )


def _neutral(coda: str) -> str:
    return _FINAL_NEUTRAL.get(coda, coda)


def _resolve_pair(syllable: tuple[str, str, str], coda: str, onset: str,
                  next_vowel: str) -> tuple[str, str, bool]:
    """Return (new coda, new onset, hard-l) for a coda before the next onset.

    ``hard-l`` marks an onset ㄹ that came from ㄴ+ㄹ or ㄹ+ㄹ assimilation and
    is written ``l`` (신라 -> silla) instead of ``r``.
    """
    if coda == "":
        return "", onset, False
    is_balp = syllable == ("ㅂ", "ㅏ", "ㄼ")  # 밟- is pronounced with ㅂ before consonants

    if onset == "ㅇ":
        if coda == "":
            return "", "ㅇ", False
        # Palatalisation: ㄷ/ㅌ + 이 -> 지/치 (같이 -> gachi).
        if next_vowel == "ㅣ" and coda in ("ㄷ", "ㅌ"):
            return "", ("ㅈ" if coda == "ㄷ" else "ㅊ"), False
        # ㅎ is silent before a vowel; a preceding ㄴ/ㄹ moves into the onset
        # (좋아 -> joa, 많아 -> mana, 싫어 -> sireo).
        if coda == "ㅎ":
            return "", "ㅇ", False
        if coda == "ㄶ":
            return "", "ㄴ", False
        if coda == "ㅀ":
            return "", "ㄹ", False
        # Liaison: the coda (or the second half of a cluster) becomes the onset.
        if coda in _CLUSTER_SPLIT:
            head, tail = _CLUSTER_SPLIT[coda]
            if tail == "ㅎ":
                return "", head, False
            return head, tail, False
        if coda == "ㅇ":
            return "ㅇ", "ㅇ", False
        if coda == "ㄹ":
            return "", "ㄹ", False
        return "", coda, False

    if is_balp and onset not in ("ㅎ",):
        coda = "ㅂ"  # 밟다 bapda, 밟는 bamneun, 밟아 balba is handled above

    if onset == "ㄴ":
        # ㅎ before ㄴ disappears (놓는 -> nonneun); clusters reduce first.
        if coda == "ㅎ":
            return "ㄴ", "ㄴ", False
        if coda == "ㄶ":
            return "ㄴ", "ㄴ", False
        if coda == "ㅀ":
            return "ㄹ", "ㄹ", True
        coda = _neutral(coda)
        if coda == "ㄹ":  # ㄹ+ㄴ -> ㄹㄹ
            return "ㄹ", "ㄹ", True
        if coda == "ㄱ":
            return "ㅇ", "ㄴ", False
        if coda == "ㄷ":
            return "ㄴ", "ㄴ", False
        if coda == "ㅂ":
            return "ㅁ", "ㄴ", False
        return coda, "ㄴ", False

    if onset == "ㅁ":
        if coda == "ㅎ":
            return "ㅁ", "ㅁ", False
        if coda == "ㄶ":
            return "ㄴ", "ㅁ", False
        if coda == "ㅀ":
            return "ㄹ", "ㅁ", False
        coda = _neutral(coda)
        if coda == "ㄱ":
            return "ㅇ", "ㅁ", False
        if coda == "ㄷ":
            return "ㄴ", "ㅁ", False
        if coda == "ㅂ":
            return "ㅁ", "ㅁ", False
        return coda, "ㅁ", False

    if onset == "ㄹ":
        if coda == "ㅎ":
            return "", "ㄹ", False
        if coda == "ㄶ":
            return "ㄴ", "ㄴ", False
        if coda == "ㅀ":
            return "ㄹ", "ㄹ", True
        coda = _neutral(coda)
        if coda in ("ㄴ", "ㄹ"):  # ㄴ+ㄹ / ㄹ+ㄹ -> ll (신라 -> silla)
            return "ㄹ", "ㄹ", True
        if coda == "ㄱ":  # 독립 -> dongnip
            return "ㅇ", "ㄴ", False
        if coda == "ㄷ":
            return "ㄴ", "ㄴ", False
        if coda == "ㅂ":  # 협력 -> hyeomnyeok
            return "ㅁ", "ㄴ", False
        if coda in ("ㅁ", "ㅇ"):  # 담력 -> damnyeok, 강력 -> gangnyeok
            return coda, "ㄴ", False
        return coda, "ㄴ", False

    if onset == "ㅎ":
        # ㄷ/ㅌ + 히 -> 치 (굳히다 -> guchida).
        if next_vowel == "ㅣ" and coda in ("ㄷ", "ㅌ"):
            return "", "ㅊ", False
        if coda in _CLUSTER_SPLIT:
            head, tail = _CLUSTER_SPLIT[coda]
            if tail == "ㅎ":
                return head, "ㅇ", False
            if tail in _TO_ASPIRATED:
                # 밝히다 -> balkida, 넓히다 -> neolpida, 앉히다 -> anchida.
                return head, _TO_ASPIRATED[tail], False
            return head, "ㅎ", False
        if coda == "ㅎ":
            return "", "ㅇ", False
        if coda in _TO_ASPIRATED:
            # 축하 -> chuka, 맏형 -> mateong, 맞히다 -> machida, 잡히다 -> japida.
            return "", _TO_ASPIRATED[coda], False
        return coda, "ㅎ", False  # 전화 jeonhwa, 실학 silhak

    # Any other consonant onset.
    if coda == "ㅎ":
        # 좋다 -> jota, 놓고 -> noko, 놓지 -> nochi; before ㅅ the ㅎ drops (좋소 -> joso).
        return "", _H_ASPIRATES_ONSET.get(onset, onset), False
    if coda == "ㄶ":
        return "ㄴ", _H_ASPIRATES_ONSET.get(onset, onset), False  # 많다 -> manta
    if coda == "ㅀ":
        return "ㄹ", _H_ASPIRATES_ONSET.get(onset, onset), False  # 싫다 -> silta
    if coda == "ㄺ" and onset == "ㄱ":
        # 읽고 -> ilgo (tensification is not written).
        return "ㄹ", "ㄱ", False
    return _neutral(coda), onset, False


def _romanize_run(run: list[tuple[str, str, str]]) -> str:
    codas = [s[2] for s in run]
    onsets = [s[0] for s in run]
    hard_l = [False] * len(run)
    for i in range(len(run) - 1):
        new_coda, new_onset, hard = _resolve_pair(
            run[i], codas[i], onsets[i + 1], run[i + 1][1]
        )
        codas[i] = new_coda
        onsets[i + 1] = new_onset
        hard_l[i + 1] = hard
    # Word-final codas are neutralised.
    codas[-1] = _neutral(codas[-1])
    out: list[str] = []
    for (_, vowel, _), onset, coda, hard in zip(run, onsets, codas, hard_l):
        initial = "l" if (hard and onset == "ㄹ") else _INITIAL_RR[onset]
        final = _NEUTRAL_KO[_neutral(coda)] if coda else ""
        out.append(initial + _VOWEL_RR[vowel] + final)
    return "".join(out)


def romanize_hangul(text: str) -> str:
    """Romanize Hangul with Revised Romanization sound-change rules.

    Non-Hangul characters (spaces, punctuation, digits) are left unchanged and
    break phonological contact between runs of syllables.
    """
    out: list[str] = []
    run: list[tuple[str, str, str]] = []
    for ch in text:
        syllable = _decompose_hangul(ch)
        if syllable is None:
            if run:
                out.append(_romanize_run(run))
                run = []
            out.append(ch)
        else:
            run.append(syllable)
    if run:
        out.append(_romanize_run(run))
    return "".join(out)


# --- Japanese kana (original preview approximations, unit box) --------------

HIRAGANA: dict[str, list[Stroke]] = {
    "あ": [
        [[0.24, 0.3], [0.5, 0.27], [0.76, 0.25]],
        [[0.5, 0.1], [0.49, 0.4], [0.46, 0.68], [0.38, 0.88]],
        [[0.3, 0.52], [0.5, 0.43], [0.72, 0.48], [0.74, 0.68], [0.52, 0.82], [0.3, 0.7], [0.28, 0.52]],
    ],
    "い": [
        [[0.28, 0.22], [0.31, 0.48], [0.26, 0.74], [0.22, 0.82]],
        [[0.62, 0.22], [0.68, 0.46], [0.65, 0.72], [0.58, 0.86]],
    ],
    "う": [
        [[0.42, 0.12], [0.5, 0.19], [0.56, 0.24]],
        [[0.28, 0.34], [0.52, 0.3], [0.72, 0.4], [0.66, 0.62], [0.48, 0.8], [0.36, 0.86]],
    ],
    "え": [
        [[0.4, 0.14], [0.5, 0.19], [0.57, 0.23]],
        [[0.26, 0.33], [0.5, 0.31], [0.7, 0.3], [0.54, 0.43], [0.4, 0.52], [0.3, 0.56], [0.5, 0.6], [0.68, 0.66], [0.62, 0.8], [0.4, 0.87]],
    ],
    "お": [
        [[0.24, 0.3], [0.5, 0.27], [0.74, 0.25]],
        [[0.5, 0.1], [0.48, 0.42], [0.44, 0.66], [0.36, 0.84], [0.3, 0.88]],
        [[0.42, 0.52], [0.62, 0.43], [0.78, 0.52], [0.72, 0.72], [0.54, 0.79], [0.4, 0.66]],
    ],
}

KATAKANA: dict[str, list[Stroke]] = {
    "ア": [
        [[0.22, 0.28], [0.5, 0.26], [0.78, 0.25]],
        [[0.56, 0.27], [0.52, 0.46], [0.42, 0.68], [0.28, 0.86]],
    ],
    "イ": [
        [[0.66, 0.2], [0.52, 0.32], [0.34, 0.44]],
        [[0.52, 0.34], [0.52, 0.58], [0.52, 0.86]],
    ],
    "ウ": [
        [[0.45, 0.12], [0.52, 0.2]],
        [[0.24, 0.3], [0.52, 0.27], [0.72, 0.32], [0.7, 0.56], [0.58, 0.8], [0.52, 0.86]],
        [[0.35, 0.44], [0.36, 0.64], [0.38, 0.82]],
    ],
    "エ": [
        [[0.22, 0.26], [0.5, 0.25], [0.78, 0.26]],
        [[0.22, 0.78], [0.5, 0.78], [0.78, 0.78]],
        [[0.5, 0.26], [0.5, 0.52], [0.5, 0.78]],
    ],
    "オ": [
        [[0.2, 0.32], [0.5, 0.3], [0.8, 0.29]],
        [[0.58, 0.12], [0.56, 0.46], [0.5, 0.72], [0.42, 0.86]],
        [[0.36, 0.43], [0.3, 0.64], [0.22, 0.82]],
    ],
}

KANA: dict[str, list[Stroke]] = {**HIRAGANA, **KATAKANA}
