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
                 "assets/scripts/party-hub.js", "assets/data/trivia-lan-bank.json",
                 "assets/models/studio/backlot.glb", "cinema/people.tsv", "cinema/stories.jsonl.gz"):
        assert path in names, f"Missing runtime dependency {path}"
    dex = [apk.read(n) for n in names if re.fullmatch(r"classes\d*\.dex", n)]
    assert dex, "No DEX found"
    for name in ("networkDiagnostics", "copyPartyLink", "setAuctionActive", "findWirelessDisplays",
                 "openPublicTv", "discoverTvs", "speak", "NEWCOMER", "ESTABLISHED"):
        assert any(name.encode()+b"\0" in data for data in dex), f"Missing stable bridge or identity: {name}"
print(f"Optimized release verified: {len(renamed)} app-owned classes renamed; required assets and bridge symbols retained.")
