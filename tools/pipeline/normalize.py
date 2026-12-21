"""Stroke normalisation and content integrity checks for the Ink Master pipeline.

Pure standard library so the content build can run anywhere Python 3 is available.
All shipped stroke points are stored in a unit writing box (0..1, origin top-left).
"""

from __future__ import annotations

import math
from typing import Any, Iterable, Sequence


class PipelineError(ValueError):
    """Raised when source data or a built bundle fails validation."""


def normalize_points(
    points: Sequence[Sequence[float]],
    *,
    source_size: float = 1024.0,
    flip_y: bool = False,
    decimals: int = 4,
) -> list[list[float]]:
    """Map source-box points into the unit box.

    Make Me a Hanzi / hanzi-writer-data uses a 1024 box with the y axis pointing up,
    so `flip_y=True` converts it to the top-left origin used by the app. KanjiVG uses
    a 109 box with y pointing down. Points may sit slightly outside the source box
    (hanzi-writer medians can reach y = -33); they are clamped into the unit box.
    """
    if source_size <= 0:
        raise PipelineError("source_size must be positive")
    if not points:
        raise PipelineError("a stroke needs at least one point")
    out: list[list[float]] = []
    for i, p in enumerate(points):
        if len(p) != 2:
            raise PipelineError(f"point {i} is not [x, y]: {p!r}")
        x, y = float(p[0]), float(p[1])
        if not math.isfinite(x) or not math.isfinite(y):
            raise PipelineError(f"point {i} is not finite: {p!r}")
        nx = x / source_size
        ny = (1.0 - y / source_size) if flip_y else (y / source_size)
        nx = min(1.0, max(0.0, nx))
        ny = min(1.0, max(0.0, ny))
        out.append([round(nx, decimals), round(ny, decimals)])
    # Collapse consecutive duplicates so resampling and path rendering stay well behaved.
    deduped: list[list[float]] = []
    for p in out:
        if not deduped or deduped[-1] != p:
            deduped.append(p)
    if not deduped:
        raise PipelineError("stroke has no usable points after normalisation")
    return deduped


def normalize_hanzi_medians(
    medians: Sequence[Sequence[Sequence[float]]],
    *,
    source_size: float = 1024.0,
    glyph: str = "",
    decimals: int = 4,
) -> list[list[list[float]]]:
    """Convert hanzi-writer-data medians (1024 box, y-up) into unit-box strokes."""
    if not medians:
        raise PipelineError(f"glyph {glyph!r} has zero strokes")
    strokes = []
    for i, median in enumerate(medians):
        try:
            strokes.append(
                normalize_points(median, source_size=source_size, flip_y=True, decimals=decimals)
            )
        except PipelineError as exc:
            raise PipelineError(f"glyph {glyph!r} stroke {i}: {exc}") from exc
    return strokes


def polyline_length(points: Sequence[Sequence[float]]) -> float:
    total = 0.0
    for i in range(1, len(points)):
        total += math.hypot(points[i][0] - points[i - 1][0], points[i][1] - points[i - 1][1])
    return total


def validate_bundle(bundle: dict[str, Any], *, language: str | None = None) -> list[str]:
    """Validate a content bundle shaped like ContentJson's schema. Returns the errors found."""
    errors: list[str] = []
    if bundle.get("schemaVersion") != 1:
        errors.append(f"schemaVersion must be 1, got {bundle.get('schemaVersion')!r}")
    lang = bundle.get("language")
    if lang not in ("zh", "ja", "ko"):
        errors.append(f"unknown language {lang!r}")
    if language is not None and lang != language:
        errors.append(f"expected language {language!r}, got {lang!r}")

    levels = bundle.get("levels") or []
    level_ids = [lv.get("id") for lv in levels]
    _check_unique(level_ids, "level id", errors)
    known_levels = set(level_ids)

    characters = bundle.get("characters") or []
    char_ids = [c.get("id") for c in characters]
    _check_unique(char_ids, "character id", errors)
    known_chars = set(char_ids)
    for c in characters:
        cid = c.get("id", "<missing id>")
        if c.get("levelId") not in known_levels:
            errors.append(f"character {cid} references unknown level {c.get('levelId')!r}")
        if not c.get("glyph"):
            errors.append(f"character {cid} has an empty glyph")
        strokes = c.get("strokes") or []
        if not strokes:
            errors.append(f"character {cid} has zero strokes")
        for i, stroke in enumerate(strokes):
            if stroke.get("index") != i:
                errors.append(f"character {cid} stroke {i} has index {stroke.get('index')!r}")
            pts = stroke.get("points") or []
            if not pts:
                errors.append(f"character {cid} stroke {i} has no points")
            for p in pts:
                if (
                    len(p) != 2
                    or not all(isinstance(v, (int, float)) and math.isfinite(v) for v in p)
                    or any(v < 0.0 or v > 1.0 for v in p)
                ):
                    errors.append(f"character {cid} stroke {i} has invalid point {p!r}")
                    break

    for kind, key in (("word", "words"), ("sentence", "sentences"), ("story", "stories")):
        items = bundle.get(key) or []
        _check_unique([it.get("id") for it in items], f"{kind} id", errors)
        for it in items:
            iid = it.get("id", "<missing id>")
            if it.get("levelId") not in known_levels:
                errors.append(f"{kind} {iid} references unknown level {it.get('levelId')!r}")
            for ref in it.get("characterIds") or []:
                if ref not in known_chars:
                    errors.append(f"{kind} {iid} references unknown character {ref!r}")
            if kind == "story":
                if not it.get("paragraphs"):
                    errors.append(f"story {iid} has no paragraphs")
                for pi, para in enumerate(it.get("paragraphs") or []):
                    if not para.get("text"):
                        errors.append(f"story {iid} paragraph {pi} has no text")
                    if not para.get("reading"):
                        errors.append(f"story {iid} paragraph {pi} has no reading aid")
                    if not para.get("translation"):
                        errors.append(f"story {iid} paragraph {pi} has no translation")
            else:
                if not it.get("reading"):
                    errors.append(f"{kind} {iid} has no reading aid")
    return errors


def _check_unique(ids: Iterable[Any], what: str, errors: list[str]) -> None:
    seen: set[Any] = set()
    for i in ids:
        if i in seen:
            errors.append(f"duplicate {what}: {i!r}")
        seen.add(i)
