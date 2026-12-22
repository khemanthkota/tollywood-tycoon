"""Check current artwork inventory and resource IDs without modifying assets."""
import json
from pathlib import Path
import re
import struct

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

# The Filament backlot is a packaged model, not a static illustration. Each
# room has a real pickable mesh; catch accidental omission in asset refreshes.
backlot = (MAIN / "assets/models/studio/backlot.glb").read_bytes()
magic, version, length, json_length, json_type = struct.unpack_from("<5I", backlot)
assert (magic, version, length, json_type) == (0x46546C67, 2, len(backlot), 0x4E4F534A)
model = json.loads(backlot[20:20+json_length])
pickable = {node["name"] for node in model["nodes"] if "name" in node and "mesh" in node}
for required in ("High bay structure", "Soundstage marquee roof", "Edit house main mass", "Edit roof sign",
                 "Recording walls", "Recording rooftop sign", "Wardrobe walls", "Wardrobe rooftop sign",
                 "Effects walls", "Effects rooftop sign", "CameraDepot walls", "CameraDepot rooftop sign",
                 "ProductionOffice walls", "ProductionOffice rooftop sign", "SetWorkshop walls", "SetWorkshop rooftop sign",
                 "Distribution walls", "Distribution rooftop sign"):
    assert required in pickable, f"Missing pickable backlot component: {required}"
assert all("uri" not in item for item in model.get("buffers", []) + model.get("images", [])), "Backlot must work offline"
packaged_bytes = sum((MAIN / entry["path"]).stat().st_size for entry in catalog["assets"])
assert packaged_bytes <= 5_000_000, f"Categorized artwork and models exceed 5 MB: {packaged_bytes} bytes"
print(f"Verified nine pickable backlot rooms and {packaged_bytes:,} bytes of categorized artwork/models.")
