"""Check current artwork inventory and resource IDs without modifying assets."""
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "app/src/main"
catalog = json.loads((MAIN / "artwork/catalog.json").read_text())
roots = set(catalog["resourceRoots"])
seen = set()
for entry in catalog["assets"]:
    path = Path(entry["path"])
    assert not path.is_absolute() and ".." not in path.parts, path
    assert (MAIN / path).is_file(), f"Missing {path}"
    if entry["type"] == "drawable":
        assert entry["category"] in roots, entry
        assert path.parent == Path("artwork") / entry["category"] / "res/drawable-nodpi", path
        assert path.stem == entry["id"], path
        assert re.fullmatch(r"[a-z][a-z0-9_]*", entry["id"]), entry
        assert entry["id"] not in seen, f"Duplicate drawable ID: {entry['id']}"
        seen.add(entry["id"])
        assert not (MAIN / "res/drawable-nodpi" / path.name).exists(), f"Old duplicate {path.name}"
    else:
        assert entry["type"] == "asset" and path.parent == Path("assets/models/studio"), entry
        assert not (MAIN / "assets/studio3d" / path.name).exists(), f"Old model duplicate {path.name}"
gradle = (ROOT / "app/build.gradle.kts").read_text()
for category in roots:
    assert f'"{category}"' in gradle, f"Unregistered artwork resource root {category}"
assert 'src/main/artwork/$it/res' in gradle, "No resource roots wired into Android build"
print(f"Verified {len(catalog['assets'])} categorized assets and {len(roots)} resource roots.")
