"""Pinned, cached Mandarin vocabulary and character-reference sources.

The HSK 2.0 word lists (old exclusive levels 1-6) come from
`drkameleon/complete-hsk-vocabulary` at a pinned commit. Single-character readings
and glosses for characters without a curated entry come from the Unicode Unihan
database (pinned version). Both downloads are cached under
`tools/pipeline/data/raw/` (git-ignored) so the pipeline can run offline once the
cache is warm, the same way Hanzi stroke medians are cached.

Licences:
  * complete-hsk-vocabulary: MIT; its definitions are derived from CC-CEDICT
    (CC BY-SA 4.0). The word lists are the HSK 2.0 lists from
    `clem109/hsk-vocabulary`.
  * Unihan: Unicode License v3.
See `app/src/main/assets/ATTRIBUTION.txt` and the bundled licence texts.
"""

from __future__ import annotations

import io
import json
import time
import urllib.request
import zipfile
from pathlib import Path
from typing import Any, Sequence

from normalize import PipelineError

HSK_REPO = "drkameleon/complete-hsk-vocabulary"
HSK_COMMIT = "7ac65bf1a6387d35f1ade478906172a19311c7f9"
HSK_LEVELS = (1, 2, 3, 4, 5, 6)
HSK_URL = "https://raw.githubusercontent.com/{repo}/{commit}/wordlists/exclusive/old/{level}.json"

UNIHAN_VERSION = "16.0.0"
UNIHAN_URL = "https://www.unicode.org/Public/{version}/ucd/Unihan.zip"

DEFAULT_RAW = Path(__file__).resolve().parent / "data" / "raw"


def _fetch(url: str, path: Path, *, offline: bool = False, retries: int = 3) -> bytes:
    """Return the cached bytes for `url`, downloading to `path` when absent."""
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        return path.read_bytes()
    if offline:
        raise PipelineError(f"offline mode: {url} is not cached at {path}")
    last_error: Exception | None = None
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "ink-master-content-pipeline/1.0"})
            with urllib.request.urlopen(req, timeout=60) as resp:
                raw = resp.read()
            tmp = path.with_suffix(path.suffix + ".part")
            tmp.write_bytes(raw)
            tmp.replace(path)
            return raw
        except Exception as exc:  # network hiccups, 5xx, timeouts
            last_error = exc
            time.sleep(0.5 * (attempt + 1))
    raise PipelineError(f"could not fetch {url}: {last_error}") from last_error


def parse_hsk_entries(level: int, data: Sequence[dict[str, Any]]) -> list[dict[str, Any]]:
    """Normalise one raw HSK word list into flat word records."""
    out: list[dict[str, Any]] = []
    for i, entry in enumerate(data):
        simplified = str(entry.get("simplified", "")).strip()
        forms = entry.get("forms") or []
        form = forms[0] if forms else {}
        pinyin = str((form.get("transcriptions") or {}).get("pinyin", "")).strip()
        meanings = form.get("meanings") or []
        meaning = str(meanings[0]).strip() if meanings else ""
        if not simplified or not pinyin or not meaning:
            raise PipelineError(f"HSK level {level} entry {i} is missing text, pinyin or a meaning: {entry!r}")
        try:
            frequency = int(entry.get("frequency"))
        except (TypeError, ValueError):
            frequency = 1_000_000
        out.append({
            "level": level,
            "simplified": simplified,
            "pinyin": pinyin,
            "meaning": meaning,
            "frequency": frequency,
        })
    return out


def load_hsk_words(
    levels: Sequence[int] = HSK_LEVELS,
    *,
    raw_dir: Path = DEFAULT_RAW,
    offline: bool = False,
) -> list[dict[str, Any]]:
    """Load the pinned HSK word lists, one flat record per word."""
    words: list[dict[str, Any]] = []
    for level in levels:
        url = HSK_URL.format(repo=HSK_REPO, commit=HSK_COMMIT, level=level)
        path = Path(raw_dir) / "hsk" / f"old-{level}.json"
        raw = _fetch(url, path, offline=offline)
        try:
            data = json.loads(raw.decode("utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError) as exc:
            raise PipelineError(f"HSK level {level} cache {path} is not valid JSON: {exc}") from exc
        if not isinstance(data, list) or not data:
            raise PipelineError(f"HSK level {level} cache {path} is not a non-empty list")
        words.extend(parse_hsk_entries(level, data))
    return words


def parse_unihan_readings(text: str) -> dict[str, dict[str, str]]:
    """Extract the first kMandarin reading and kDefinition gloss per character."""
    readings: dict[str, str] = {}
    definitions: dict[str, str] = {}
    for line in text.splitlines():
        if not line or line.startswith("#"):
            continue
        parts = line.split("\t", 2)
        if len(parts) != 3:
            continue
        codepoint, field, value = parts
        if not codepoint.startswith("U+"):
            continue
        try:
            ch = chr(int(codepoint[2:], 16))
        except ValueError:
            continue
        if field == "kMandarin":
            readings[ch] = value.strip()
        elif field == "kDefinition":
            definitions[ch] = value.strip()
    out: dict[str, dict[str, str]] = {}
    for ch, mandarin in readings.items():
        definition = definitions.get(ch)
        if not definition or not mandarin:
            continue
        out[ch] = {"reading": mandarin.split()[0], "meaning": definition}
    return out


def load_unihan(*, raw_dir: Path = DEFAULT_RAW, offline: bool = False) -> dict[str, dict[str, str]]:
    """Load the pinned Unihan archive and return char -> reading/gloss."""
    url = UNIHAN_URL.format(version=UNIHAN_VERSION)
    path = Path(raw_dir) / "unihan" / "Unihan.zip"
    raw = _fetch(url, path, offline=offline)
    try:
        with zipfile.ZipFile(io.BytesIO(raw)) as archive:
            text = archive.read("Unihan_Readings.txt").decode("utf-8")
    except (zipfile.BadZipFile, KeyError, UnicodeDecodeError) as exc:
        raise PipelineError(f"Unihan cache {path} is invalid: {exc}") from exc
    readings = parse_unihan_readings(text)
    if not readings:
        raise PipelineError(f"Unihan cache {path} has no kMandarin/kDefinition entries")
    return readings


def parse_unihan_japanese(text: str) -> dict[str, dict[str, Any]]:
    """Extract Japanese on/kun readings and the definition gloss per character.

    Unihan stores kJapaneseOn/kJapaneseKun as space-separated uppercase romanised
    readings (e.g. ``UN`` or ``IU``). They are kept as lists here so callers can
    format them for display. Only characters with a kDefinition and at least one
    Japanese reading are returned.
    """
    on: dict[str, list[str]] = {}
    kun: dict[str, list[str]] = {}
    definitions: dict[str, str] = {}
    for line in text.splitlines():
        if not line or line.startswith("#"):
            continue
        parts = line.split("\t", 2)
        if len(parts) != 3:
            continue
        codepoint, field, value = parts
        if not codepoint.startswith("U+"):
            continue
        try:
            ch = chr(int(codepoint[2:], 16))
        except ValueError:
            continue
        if field == "kJapaneseOn":
            on[ch] = [v for v in value.split() if v]
        elif field == "kJapaneseKun":
            kun[ch] = [v for v in value.split() if v]
        elif field == "kDefinition":
            definitions[ch] = value.strip()
    out: dict[str, dict[str, Any]] = {}
    for ch in sorted(set(on) | set(kun)):
        definition = definitions.get(ch)
        if not definition:
            continue
        out[ch] = {
            "onyomi": on.get(ch, []),
            "kunyomi": kun.get(ch, []),
            "meaning": definition,
        }
    return out


def load_unihan_japanese(
    *, raw_dir: Path = DEFAULT_RAW, offline: bool = False
) -> dict[str, dict[str, Any]]:
    """Load the pinned Unihan archive and return char -> Japanese readings/gloss."""
    url = UNIHAN_URL.format(version=UNIHAN_VERSION)
    path = Path(raw_dir) / "unihan" / "Unihan.zip"
    raw = _fetch(url, path, offline=offline)
    try:
        with zipfile.ZipFile(io.BytesIO(raw)) as archive:
            text = archive.read("Unihan_Readings.txt").decode("utf-8")
    except (zipfile.BadZipFile, KeyError, UnicodeDecodeError) as exc:
        raise PipelineError(f"Unihan cache {path} is invalid: {exc}") from exc
    readings = parse_unihan_japanese(text)
    if not readings:
        raise PipelineError(f"Unihan cache {path} has no kJapaneseOn/kJapaneseKun entries")
    return readings


# Public alias used by the newer source loaders so the download/cache logic lives
# in one place.
fetch_cached = _fetch
