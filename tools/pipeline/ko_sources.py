"""Pinned, cached Korean vocabulary and example-sentence source.

Vocabulary and examples come from ``munhkuu/pzda`` at a pinned commit. PZDA's
own code and writing are MIT-licensed; the Korean word list is the National
Institute of Korean Language (NIKL) ``한국어 학습용 어휘 목록`` (2003), used
under the Korea Open Government License (KOGL) Type 1. PZDA's TOPIK 1-2 /
3-4 / 5-6 course labels are editorial estimates based on NIKL grades A/B/C,
not official TOPIK lists; the attribution file says so explicitly.

The raw files are JavaScript modules that assign a JSON array to a variable.
The loader slices out that array so the pipeline needs no JavaScript runtime.
"""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

from normalize import PipelineError
from zh_sources import fetch_cached

PZDA_REPO = "munhkuu/pzda"
PZDA_COMMIT = "261e8ae808b743c64a29f43ec91d586ea655a4c6"
PZDA_URL = "https://raw.githubusercontent.com/{repo}/{commit}/assets/js/data/vocabulary-{course}.js"
PZDA_COURSES = ("12", "34", "56")

COURSE_TO_LEVEL = {
    "12": "ko-topik12",
    "34": "ko-topik34",
    "56": "ko-topik56",
}
COURSE_TO_TOPIK = {
    "12": "TOPIK 1-2",
    "34": "TOPIK 3-4",
    "56": "TOPIK 5-6",
}

DEFAULT_RAW = Path(__file__).resolve().parent / "data" / "raw"


def parse_pzda_module(text: str, *, source: str = "pzda") -> list[dict[str, Any]]:
    """Extract and parse the JSON array assigned inside a PZDA vocabulary file."""
    start = text.find("= [")
    end = text.rfind("];")
    if start < 0 or end < 0 or end <= start:
        raise PipelineError(f"{source}: could not find a JSON array assignment")
    payload = text[start + 2 : end + 1]
    try:
        data = json.loads(payload)
    except json.JSONDecodeError as exc:
        raise PipelineError(f"{source}: invalid JSON array: {exc}") from exc
    if not isinstance(data, list) or not data:
        raise PipelineError(f"{source}: vocabulary array is empty")
    return data


def parse_pzda_entries(course: str, data: list[dict[str, Any]]) -> list[dict[str, Any]]:
    """Validate and normalise one PZDA course into flat entry records."""
    if course not in COURSE_TO_LEVEL:
        raise PipelineError(f"unsupported PZDA course {course!r}")
    out: list[dict[str, Any]] = []
    for i, entry in enumerate(data):
        if not isinstance(entry, dict):
            raise PipelineError(f"PZDA course {course} entry {i} is not an object")
        values = {}
        for field in ("id", "ko", "en", "defKo", "ex", "exEn"):
            value = entry.get(field)
            if not isinstance(value, str) or not value.strip():
                raise PipelineError(
                    f"PZDA course {course} entry {i} ({entry.get('id')!r}) is missing {field}"
                )
            values[field] = value.strip()
        out.append({
            "id": values["id"],
            "ko": values["ko"],
            "en": values["en"],
            "defKo": values["defKo"],
            "ex": values["ex"],
            "exEn": values["exEn"],
            "course": course,
            "levelId": COURSE_TO_LEVEL[course],
            "topik": COURSE_TO_TOPIK[course],
        })
    return out


def load_pzda_entries(
    *, raw_dir: Path = DEFAULT_RAW, offline: bool = False
) -> list[dict[str, Any]]:
    """Load all three pinned PZDA courses, lowest course first."""
    entries: list[dict[str, Any]] = []
    seen_ids: set[str] = set()
    for course in PZDA_COURSES:
        url = PZDA_URL.format(repo=PZDA_REPO, commit=PZDA_COMMIT, course=course)
        path = Path(raw_dir) / "pzda" / f"vocabulary-{course}.js"
        raw = fetch_cached(url, path, offline=offline)
        try:
            text = raw.decode("utf-8")
        except UnicodeDecodeError as exc:
            raise PipelineError(f"PZDA cache {path} is not UTF-8: {exc}") from exc
        parsed = parse_pzda_entries(course, parse_pzda_module(text, source=str(path)))
        for entry in parsed:
            if entry["id"] in seen_ids:
                raise PipelineError(f"duplicate PZDA entry id {entry['id']!r}")
            seen_ids.add(entry["id"])
            entries.append(entry)
    return entries
