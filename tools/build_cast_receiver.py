"""Build the hosted Google Cast page from the app's own TV screen: python3 tools/build_cast_receiver.py OUTPUT_DIR

The result is what GitHub Pages serves from the docs folder of the cast-hosting branch.
Building it from the app keeps the two TV screens the same.
"""
from pathlib import Path
import re
import shutil
import sys

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets"


def build(out: Path) -> list[str]:
    page = (ASSETS / "tv.html").read_text(encoding="utf-8")
    files = re.findall(r'(?:src|href)="((?:scripts|styles)/[^"?]+)"', page)
    for style in [f for f in files if f.endswith(".css")]:
        for link in re.findall(r'url\("?([^")]+)"?\)', (ASSETS / style).read_text(encoding="utf-8")):
            if not link.startswith("data:"):
                files.append(str((ASSETS / style).parent.joinpath(link).resolve().relative_to(ASSETS.resolve())))
    for name in dict.fromkeys(files):
        target = out / name
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(ASSETS / name, target)
    marker = '<script id="tv-compat"'
    assert page.count(marker) == 1, "tv.html changed: cannot place the Cast transport"
    (out / "tv.html").write_text(page.replace(marker, '<script src="cast-transport.js"></script>' + marker), encoding="utf-8")
    for name in ("index.html", "cast-transport.js"):
        shutil.copyfile(ROOT / "cast-receiver" / name, out / name)
    return files


if __name__ == "__main__":
    destination = Path(sys.argv[1])
    destination.mkdir(parents=True, exist_ok=True)
    print(f"Built the Cast page with {len(build(destination))} shared files in {destination}")
