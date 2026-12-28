"""Join three of our own Cinema Mystery scenes into the home screen card: python3 tools/draw_mystery_home_card.py (needs Pillow)"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "app/src/main"
CUTS = [("palace-oath/scene", (280, 120, 1000, 704)), ("three-faces/scene", (280, 110, 1000, 694)), ("silent-mirror/night", (690, 240, 1280, 718))]
card = Image.new("RGB", (1080, 292))
for i, (name, box) in enumerate(CUTS):
    card.paste(Image.open(ROOT / f"assets/images/mystery/{name}.webp").convert("RGB").crop(box).resize((360, 292), Image.LANCZOS), (i * 360, 0))
for x in (360, 720): ImageDraw.Draw(card).rectangle((x - 3, 0, x + 2, 292), fill=(232, 176, 74))
card.save(ROOT / "artwork/themes/default/res/drawable-nodpi/film_city_mystery.webp", quality=86, method=6)
