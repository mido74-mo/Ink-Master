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
    pts: list[Point] = []
    for i in range(n + 1):
        t = start + 2 * math.pi * i / n
        pts.append([round(cx + rx * math.cos(t), 4), round(cy + ry * math.sin(t), 4)])
    return pts


# --- Korean jamo (standalone, unit box) ------------------------------------

JAMO: dict[str, list[Stroke]] = {
    "ㄱ": [[[0.18, 0.24], [0.55, 0.22], [0.82, 0.24], [0.78, 0.55], [0.72, 0.84]]],
    "ㄴ": [[[0.22, 0.18], [0.22, 0.5], [0.22, 0.8], [0.55, 0.8], [0.84, 0.8]]],
    "ㄷ": [
        [[0.2, 0.24], [0.55, 0.22], [0.82, 0.24]],
        [[0.82, 0.24], [0.8, 0.55], [0.82, 0.8], [0.5, 0.8], [0.2, 0.8]],
    ],
    "ㄹ": [
        [[0.2, 0.22], [0.55, 0.22], [0.82, 0.22]],
        [[0.82, 0.22], [0.8, 0.52], [0.52, 0.52], [0.2, 0.52]],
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
        [[0.24, 0.22], [0.55, 0.22], [0.78, 0.22], [0.78, 0.82]],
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
