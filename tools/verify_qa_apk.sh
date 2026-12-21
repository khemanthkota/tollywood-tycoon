#!/usr/bin/env bash
# Verify the exact side-by-side debug APK before it is uploaded. Never sign or publish.
set -euo pipefail
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
apk="$(realpath "${1:?APK path required}")"
test -f "$apk"
test -n "${GITHUB_SHA:-}"
test "$(basename "$apk")" = "Cinema-Hotspot-Party-${GITHUB_SHA:0:7}.apk"
unzip -tq "$apk"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
test -n "$sdk"
signer="$(find "$sdk/build-tools" -type f -name apksigner | sort -V | tail -n 1)"
test -x "$signer"
aapt="$(dirname "$signer")/aapt"
test -x "$aapt"
"$signer" verify --verbose --print-certs "$apk"
badging="$("$aapt" dump badging "$apk")"
grep -Fq "package: name='com.cinematycoonbid.game.qa'" <<< "$badging"
grep -Fxq 'application-debuggable' <<< "$badging"
python3 - "$root" "$apk" <<'PY'
from pathlib import Path
from zipfile import ZipFile
import sys
root = Path(sys.argv[1]) / "app/src/main/assets"
suffixes = {".html", ".js", ".css", ".glb"}
expected = {"assets/" + p.relative_to(root).as_posix()
            for p in root.rglob("*") if p.is_file() and p.suffix in suffixes}
with ZipFile(sys.argv[2]) as apk:
    names = set(apk.namelist())
    assert "AndroidManifest.xml" in names and "classes.dex" in names, "No manifest or code"
    actual = {n for n in names if n.startswith("assets/") and Path(n).suffix in suffixes}
    assert expected == actual, (expected - actual, actual - expected)
    forbidden = ("assets/content-packs/", "assets/tools/", "assets/docs/", "assets/authoring/")
    assert not any(n.startswith(forbidden) or (n.startswith("assets/") and n.endswith((".map", ".enc"))) for n in names), "Authoring or private files packaged"
    print(f"QA APK runtime boundary verified: {len(actual)} HTML/JS/CSS/GLB files")
PY
cd "$(dirname "$apk")"
filename="$(basename "$apk")"
sha256sum "$filename" | tee "$filename.sha256"
sha256sum --check "$filename.sha256"
