"""Verify Empire source group layout without changing Kotlin package identities."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACK = Path("java/com/khemanthkota/tollywoodtycoon/empire")
GROUPS = {"core", "career", "casting", "finance", "production", "distribution", "marketing", "market", "story", "studio", "simulation", "events", "learning", "ui", "integration"}
for source_set in ("main", "test", "androidTest"):
    root = ROOT / "app/src" / source_set / PACK
    files = list(root.rglob("*.kt"))
    assert files, f"Missing Empire {source_set} sources"
    seen = set()
    for file in files:
        path = file.relative_to(root)
        assert len(path.parts) == 2 and path.parts[0] in GROUPS, path
        assert file.name not in seen, f"Duplicate Kotlin source {file.name} in {source_set}"
        seen.add(file.name)
    print(f"Empire {source_set}: {len(files)} Kotlin files in domain folders.")
assert (ROOT / "app/src/main" / PACK / "story/StoryAcquisition.kt").is_file()
assert (ROOT / "app/src/main" / PACK / "core/EmpireEngine.kt").is_file()
assert (ROOT / "app/src/main" / PACK / "ui/EmpireScreen.kt").is_file()
