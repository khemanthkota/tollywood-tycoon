#!/usr/bin/env python3
"""Check the Film City asset budget, sprite layout, local references and inline JS syntax."""
from pathlib import Path
from html.parser import HTMLParser
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets"
DRAWABLES = ROOT / "app/src/main/res/drawable-nodpi"
EXPECTED = {
    ASSETS / "film-city-auction-atlas.webp": (1440, 810),
    ASSETS / "film-city-quiz-atlas.webp": (1440, 810),
    ASSETS / "film-city-industry-tollywood.webp": (320, 320),
    ASSETS / "film-city-industry-bollywood.webp": (320, 320),
    ASSETS / "film-city-industry-hollywood.webp": (320, 320),
    ASSETS / "film-city-industry-kollywood.webp": (320, 320),
    ASSETS / "film-city-industry-mollywood.webp": (320, 320),
    ASSETS / "film-city-industry-sandalwood.webp": (320, 320),
    ASSETS / "film-city-industry-mix.webp": (320, 320),
    DRAWABLES / "film_city_empire_campus.webp": (1280, 720),
    DRAWABLES / "film_city_launcher_atlas.webp": (1152, 768),
}
total = 0
for path, dims in EXPECTED.items():
    raw = path.read_bytes()
    assert raw[:4] == b"RIFF" and raw[8:12] == b"WEBP", f"Not WebP: {path}"
    assert raw[12:16] == b"VP8 " and raw[23:26] == b"\x9d\x01\x2a", f"Unexpected WebP frame: {path}"
    actual = (int.from_bytes(raw[26:28], "little") & 0x3fff, int.from_bytes(raw[28:30], "little") & 0x3fff)
    assert actual == dims, f"{path}: expected {dims}, got {actual}"
    assert not path.with_suffix(".png").exists(), f"Duplicate PNG: {path}"
    total += len(raw)
assert total <= 1_300_000, f"Film City artwork exceeds 1.3 MB budget: {total}"

for filename, required in {
    "cinema-auction-visuals.css": ["film-city-auction-atlas.webp"],
    "cinema-party-visuals.css": ["film-city-quiz-atlas.webp"],
    "cinema-lan-visuals.css": ["film-city-auction-atlas.webp", "film-city-quiz-atlas.webp"],
}.items():
    content = (ASSETS / filename).read_text(encoding="utf-8")
    for asset in required:
        assert asset in content and (ASSETS / asset).is_file(), f"Missing reference: {filename} -> {asset}"
        assert asset.replace(".webp", ".png") not in content
server = (ROOT / "app/src/main/java/com/cinematycoonbid/game/LocalPartyServer.kt").read_text(encoding="utf-8")
for asset in ("film-city-auction-atlas.webp", "film-city-quiz-atlas.webp", "cinema-lan-visuals.css"):
    assert f'"/{asset}" -> "{asset}"' in server, f"Missing explicit LAN route: {asset}"
assert 'filename.endsWith(".webp") -> "image/webp"' in server

class Page(HTMLParser):
    def __init__(self):
        super().__init__()
        self.styles = []
        self.scripts = []
        self.current = None
    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "link" and attrs.get("rel") == "stylesheet":
            self.styles.append(attrs.get("href", ""))
        if tag == "script" and "src" not in attrs and attrs.get("type", "") in ("", "text/javascript", "application/javascript"):
            self.current = []
    def handle_data(self, data):
        if self.current is not None:
            self.current.append(data)
    def handle_endtag(self, tag):
        if tag == "script" and self.current is not None:
            self.scripts.append("".join(self.current))
            self.current = None

for filename, stylesheet in {
    "index.html": "cinema-auction-visuals.css", "game.html": "cinema-auction-visuals.css",
    "trivia.html": "cinema-party-visuals.css", "cinema-codewords.html": "cinema-party-visuals.css",
    "tv.html": "cinema-lan-visuals.css", "multiplayer.html": "cinema-lan-visuals.css",
    "trivia-lan.html": "cinema-lan-visuals.css", "codewords-lan.html": "cinema-lan-visuals.css",
    "party-modes.html": "cinema-lan-visuals.css",
}.items():
    page = Page()
    page.feed((ASSETS / filename).read_text(encoding="utf-8"))
    assert stylesheet in page.styles, f"{filename}: missing visual stylesheet"
    for src in page.scripts:
        with tempfile.NamedTemporaryFile(suffix=".js", mode="w", encoding="utf-8") as temp:
            temp.write(src)
            temp.flush()
            result = subprocess.run(["node", "--check", temp.name], capture_output=True, text=True)
            assert result.returncode == 0, f"{filename}: {result.stderr}"
print(f"Film City assets: {total:,} bytes; references and inline JavaScript verified.")
