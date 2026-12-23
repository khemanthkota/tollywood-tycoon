"""Validate the unsigned optimized build without exposing the mapping or APK."""
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
BUILD = ROOT / "app/build/outputs"
mapping = (BUILD / "mapping/release/mapping.txt").read_text()
classes = re.findall(r"^([^\s]+) -> ([^\s]+):$", mapping, re.M)
own = [(before, after) for before, after in classes
       if before.startswith(("com.cinematycoonbid.game.", "com.khemanthkota.tollywoodtycoon."))]
renamed = [before for before, after in own if before != after]
assert renamed, "No app-owned classes were renamed in the release mapping"
apks = list((BUILD / "apk/release").glob("*.apk"))
assert len(apks) == 1, "Expected a single optimized release APK"
with zipfile.ZipFile(apks[0]) as apk:
    names = set(apk.namelist())
    for path in ("assets/game.html", "assets/party-modes.html", "assets/scripts/auction/standalone.js",
                 "assets/scripts/party-hub.js", "assets/trivia/manifest.json", "assets/scripts/trivia/selector.js",
                 *(f"assets/trivia/categories/{name}.json" for name in ("music", "characters", "cast", "biography",
                   "directors_producers", "chronology", "stories_scenes", "dialogues", "awards_boxoffice", "filmmaking")),
                 "assets/models/studio/backlot.glb", "cinema/people.tsv", "cinema/stories.jsonl.gz"):
        assert path in names, f"Missing runtime dependency {path}"
    # Source packs, debug source maps, authoring files and imported encrypted stores must never ship.
    # Bundled runtime HTML/JS is intentionally readable (also served to offline browsers).
    authoring_suffixes = (".map", ".kt", ".java", ".py", ".ts", ".blend", ".fbx", ".obj", ".enc")
    for path in names:
        low = path.lower()
        if low.startswith("assets/"):
            assert not low.endswith(authoring_suffixes), f"Authoring/private asset packaged: {path}"
            assert not any(part in low.split("/") for part in
                           ("content-packs", "recovery-snapshots", "staging", "model-previews-v1")), f"Private source directory packaged: {path}"
            if low.endswith(".glb"):
                assert low in ("assets/models/studio/backlot.glb", "assets/models/studio/editing.glb",
                               "assets/models/studio/soundstage.glb"), f"Unexpected bundled GLB: {path}"
    # Retired drafts stay in the repository archive and must not add weight or unreviewed content to the app.
    assert not any("trivia-beta" in name or "trivia/archive" in name for name in names), "Archived trivia drafts packaged"
    dex = [apk.read(n) for n in names if re.fullmatch(r"classes\d*\.dex", n)]
    assert dex, "No DEX found"
    for name in ("networkDiagnostics", "copyPartyLink", "setAuctionActive", "findWirelessDisplays",
                 "openPublicTv", "discoverTvs", "speak", "NEWCOMER", "ESTABLISHED"):
        assert any(name.encode()+b"\0" in data for data in dex), f"Missing stable bridge or identity: {name}"
print(f"Optimized release verified: {len(renamed)} app-owned classes renamed; required assets and bridge symbols retained.")
