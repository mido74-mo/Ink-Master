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
import re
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

# Glosses that describe a surname, a variant/abbreviation or a bound morpheme
# rather than the word itself. Raw HSK forms often list these before the common
# sense (for example 都 starts with "Dū / surname Du"), so they are skipped.
SUSPICIOUS_GLOSS = re.compile(
    r"(?i)\bsurname\b|\bvariant of\b|\bold variant\b|\bused in\b|\bused as\b|\babbr\.|"
    r"\bsee also\b|\barchaic\b"
)

# Noise segments appended to Unihan character definitions (dictionary indexes,
# astronomy and divination trivia).
CHARACTER_GLOSS_NOISE = re.compile(
    r"(?i)\bsurname\b|kangxi|\bradical\b|\blunar mansion\b|\bhexagram\b"
)

# Curated reading/gloss picks for words whose HSK forms are ambiguous, rare or
# misleading out of context. Keys are simplified words; values are (pinyin,
# meaning). Everything not listed is selected algorithmically below.
HSK_WORD_OVERRIDES: dict[str, tuple[str, str]] = {
    # Common single-character words with several readings or senses.
    "还": ("hái", "still; yet; also"),
    "都": ("dōu", "all; both; entirely"),
    "长": ("cháng", "long; length"),
    "得": ("dé", "to obtain; to get"),
    "着": ("zhe", "aspect particle indicating action in progress or ongoing state"),
    "和": ("hé", "and; together with"),
    "要": ("yào", "to want; to need; to ask for"),
    "能": ("néng", "can; to be able to"),
    "干": ("gàn", "to do; to work; to manage"),
    "差": ("chà", "different; wrong; to fall short; not up to standard"),
    "钟": ("zhōng", "clock; bell"),
    "咸": ("xián", "salted; salty"),
    "项": ("xiàng", "item; thing; term"),
    "台": ("tái", "desk; table; platform"),
    "里": ("lǐ", "inside; interior"),
    "便": ("biàn", "convenient; informal; plain"),
    "切": ("qiē", "to cut; to slice"),
    "倒": ("dǎo", "to fall; to collapse"),
    "教": ("jiāo", "to teach"),
    "喂": ("wèi", "hello; hey; to feed"),
    "熨": ("yùn", "an iron; to iron"),
    "嗯": ("en", "interjection indicating approval, appreciation or agreement"),
    "岁": ("suì", "years old"),
    "铺": ("pù", "store; shop"),
    "露": ("lù", "dew; to show; to reveal"),
    "底": ("dǐ", "bottom; base; background"),
    "丑": ("chǒu", "shameful; ugly; disgraceful"),
    "号": ("hào", "number; mark; sign; business establishment"),
    "钱": ("qián", "money; coin"),
    "张": ("zhāng", "to open up; sheet; classifier for flat objects"),
    "节": ("jié", "joint; node; section; festival"),
    # Multi-character words whose raw first form/sense is misleading.
    "东西": ("dōng xi", "thing; stuff"),
    "多少": ("duō shao", "how much; how many"),
    "大夫": ("dài fu", "doctor; physician"),
    "地方": ("dì fang", "place; area; room"),
    "故事": ("gù shi", "story; tale"),
    "便宜": ("pián yi", "cheap; inexpensive"),
    "告诉": ("gào su", "to tell; to inform"),
    "家伙": ("jiā huo", "guy; fellow; tool"),
    "老板": ("lǎo bǎn", "boss; business proprietor"),
    "超市": ("chāo shì", "supermarket"),
    "亚洲": ("Yà zhōu", "Asia"),
    "欧洲": ("Oū zhōu", "Europe"),
    "高考": ("gāo kǎo", "college entrance exam"),
    "纪录": ("jì lù", "record; note"),
    "大厦": ("dà shà", "large building; mansion"),
    "啰唆": ("luō suo", "verbose; talkative"),
    "贤惠": ("xián huì", "virtuous; kind and wise (of a woman)"),
}

# Character readings where the single most common reading is not enough for a
# learner who only sees the character on its own.
CHAR_READING_OVERRIDES: dict[str, str] = {
    "长": "cháng / zhǎng",
    "得": "dé / de / děi",
    "干": "gān / gàn",
}

# Character glosses where Unihan's first definition is misleading or missing the
# everyday sense for learners (the reading still comes from Unihan/overrides).
CHAR_MEANING_OVERRIDES: dict[str, str] = {
    "着": "aspect particle indicating action in progress or ongoing state; to touch; to wear",
    "干": "dry; to do; to work; stem",
    "丑": "shameful; ugly; disgraceful",
    "范": "pattern; model; example",
    "涂": "to smear; to spread; to paint",
    "里": "inside; interior; village; unit of distance",
}


def is_suspicious_gloss(meaning: str) -> bool:
    """Return True when a gloss describes a surname, variant or bound form."""
    return bool(SUSPICIOUS_GLOSS.search(meaning or ""))


def clean_character_gloss(meaning: str) -> str:
    """Drop dictionary-noise segments (surnames, radicals, lunar mansions)."""
    kept = []
    for segment in (meaning or "").split(";"):
        part = segment.strip()
        if part and not CHARACTER_GLOSS_NOISE.search(part) and not is_suspicious_gloss(part):
            kept.append(part)
    if not kept:
        return (meaning or "").strip()
    return "; ".join(kept)


def _select_hsk_form(
    entry: dict[str, Any],
    unihan: dict[str, dict[str, str]] | None = None,
) -> tuple[str, str]:
    """Pick the most learner-appropriate pinyin and gloss for one HSK entry."""
    simplified = str(entry.get("simplified", "")).strip()
    override = HSK_WORD_OVERRIDES.get(simplified)
    if override is not None:
        return override

    forms = []
    for form in entry.get("forms") or []:
        pinyin = str((form.get("transcriptions") or {}).get("pinyin", "")).strip()
        meanings = [str(m).strip() for m in (form.get("meanings") or []) if str(m).strip()]
        if pinyin and meanings:
            forms.append((pinyin, meanings))
    if not forms:
        raise PipelineError(f"HSK entry {simplified!r} is missing pinyin or a meaning: {entry!r}")

    def is_lowercase(pinyin: str) -> bool:
        return pinyin == pinyin.lower()

    def clean_first(meanings: list[str]) -> bool:
        return not is_suspicious_gloss(meanings[0])

    ordered = list(forms)
    if len(simplified) == 1 and unihan:
        meta = unihan.get(simplified)
        reading = str((meta or {}).get("reading", "")).strip().lower()
        if reading:
            matches = [item for item in forms if item[0].lower() == reading]
            if matches:
                ordered = matches + [item for item in forms if item not in matches]

    lowercase_clean = [item for item in ordered if is_lowercase(item[0]) and clean_first(item[1])]
    clean_forms = [item for item in ordered if clean_first(item[1])]
    if lowercase_clean:
        ordered = lowercase_clean + [item for item in ordered if item not in lowercase_clean]
    elif clean_forms:
        ordered = clean_forms + [item for item in ordered if item not in clean_forms]

    for pinyin, meanings in ordered:
        for meaning in meanings:
            if not is_suspicious_gloss(meaning):
                return pinyin, meaning
    pinyin, meanings = ordered[0]
    return pinyin, meanings[0]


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


def parse_hsk_entries(
    level: int,
    data: Sequence[dict[str, Any]],
    unihan: dict[str, dict[str, str]] | None = None,
) -> list[dict[str, Any]]:
    """Normalise one raw HSK word list into flat word records."""
    out: list[dict[str, Any]] = []
    for i, entry in enumerate(data):
        simplified = str(entry.get("simplified", "")).strip()
        if not simplified:
            raise PipelineError(f"HSK level {level} entry {i} is missing text, pinyin or a meaning: {entry!r}")
        try:
            pinyin, meaning = _select_hsk_form(entry, unihan)
        except PipelineError as exc:
            raise PipelineError(f"HSK level {level} entry {i}: {exc}") from exc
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
    unihan: dict[str, dict[str, str]] | None = None,
) -> list[dict[str, Any]]:
    """Load the pinned HSK word lists, one flat record per word.

    When `unihan` is supplied, single-character words prefer the form matching
    the character's first Unihan reading.
    """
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
        words.extend(parse_hsk_entries(level, data, unihan=unihan))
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
