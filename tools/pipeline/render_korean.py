"""Render Korean jamo and syllables as PNG images for visual checking."""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent / "tools" / "pipeline"))

import manual_data  # noqa: E402

OUT = Path("/tmp/opencode/korean_render")
OUT.mkdir(parents=True, exist_ok=True)

SCALE = 600
PAD = 40


def render_strokes(strokes, path, title=None):
    """Render a list of strokes (each a list of [x, y] in 0..1) to a PNG."""
    img = Image.new("RGB", (SCALE, SCALE), "white")
    draw = ImageDraw.Draw(img)
    for stroke in strokes:
        pts = [(p[0] * SCALE, p[1] * SCALE) for p in stroke]
        for i in range(len(pts) - 1):
            draw.line([pts[i], pts[i + 1]], fill="black", width=6)
        # draw start point (green) and end point (red) to show direction
        if pts:
            draw.ellipse([pts[0][0] - 8, pts[0][1] - 8, pts[0][0] + 8, pts[0][1] + 8], fill="green")
            draw.ellipse([pts[-1][0] - 8, pts[-1][1] - 8, pts[-1][0] + 8, pts[-1][1] + 8], fill="red")
    if title:
        draw.text((10, 10), title, fill="black")
    img.save(path)


# Basic jamo to render
jamo_list = ["ㄱ", "ㄴ", "ㄷ", "ㄹ", "ㅁ", "ㅂ", "ㅅ", "ㅇ", "ㅈ", "ㅎ", "ㅏ", "ㅣ"]

for jamo in jamo_list:
    if jamo in manual_data.JAMO:
        render_strokes(
            manual_data.JAMO[jamo],
            OUT / f"jamo_{jamo}.png",
            title=jamo,
        )
        print(f"rendered jamo {jamo}: {len(manual_data.JAMO[jamo])} strokes")

# Syllables to render
syllables = ["다", "도", "바", "타", "파", "라"]
for syl in syllables:
    strokes = manual_data.compose_syllable(syl)
    render_strokes(
        strokes,
        OUT / f"syllable_{syl}.png",
        title=syl,
    )
    print(f"rendered syllable {syl}: {len(strokes)} strokes")

print(f"\nImages written to {OUT}")
