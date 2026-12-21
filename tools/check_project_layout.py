"""Audit all engine modules, build wiring and categorized runtime asset roots."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ENGINES = ROOT / "engines"
MAIN = ROOT / "app/src/main"

modules = {p.name for p in ENGINES.iterdir() if (p / "build.gradle.kts").is_file()}
assert modules, "No engine modules found"
settings = (ROOT / "settings.gradle.kts").read_text()
app = (ROOT / "app/build.gradle.kts").read_text()
ci = (ROOT / ".github/workflows/hotspot-qa.yml").read_text()
configured = set(re.findall(r'":engines:([^"]+)"', settings))
app_modules = set(re.findall(r'implementation\s*\(\s*project\s*\(\s*":engines:([^"]+)"\s*\)\s*\)', app))
ci_modules = set(re.findall(r":engines:([\w-]+):test\b", ci))
assert modules == configured == app_modules == ci_modules, (modules, configured, app_modules, ci_modules)

graph = {}
source_count = 0
test_count = 0
for module in sorted(modules):
    base = ENGINES / module
    build = (base / "build.gradle.kts").read_text()
    sources = list((base / "src/main/kotlin").rglob("*.kt"))
    tests = list((base / "src/test/kotlin").rglob("*.kt"))
    assert sources and tests, f"{module} requires engine source and tests"
    for source in sources:
        body = source.read_text()
        assert not re.search(r"^\s*import\s+(?:android\.|androidx\.|com\.khemanthkota\.tollywoodtycoon\.content\.)", body, re.M), (
            f"Engine source depends on Android or content presentation: {source}"
        )
    source_count += len(sources)
    test_count += len(tests)
    assert "libs.plugins.kotlin.jvm" in build, module
    deps = set(re.findall(r'project\s*\(\s*":engines:([^"]+)"\s*\)', build))
    assert len(re.findall(r"project\s*\(", build)) == len(deps), f"Unexpected or duplicate project dependency: {module}"
    assert deps <= modules and module not in deps, (module, deps)
    graph[module] = deps

active, complete = set(), set()
def visit(module):
    assert module not in active, f"Engine dependency cycle involving {module}"
    if module in complete:
        return
    active.add(module)
    for dependency in graph[module]:
        visit(dependency)
    active.remove(module)
    complete.add(module)

for module in modules:
    visit(module)

catalog = json.loads((MAIN / "artwork/catalog.json").read_text())
registered_drawables = {entry["path"] for entry in catalog["assets"] if entry["type"] == "drawable"}
actual_drawables = {file.relative_to(MAIN).as_posix()
                    for file in (MAIN / "artwork").rglob("*")
                    if file.is_file() and "res" in file.relative_to(MAIN / "artwork").parts}
assert registered_drawables == actual_drawables, (registered_drawables - actual_drawables, actual_drawables - registered_drawables)
for entry in catalog["assets"]:
    assert (MAIN / entry["path"]).is_file(), entry["path"]

runtime = MAIN / "assets"
scripts = list(runtime.rglob("*.js"))
styles = list(runtime.rglob("*.css"))
assert scripts and styles
for file in scripts:
    assert file.relative_to(runtime).parts[0] == "scripts", file
for file in styles:
    assert file.relative_to(runtime).parts[0] == "styles", file
for category in catalog["resourceRoots"]:
    assert (MAIN / "artwork" / category).is_dir(), f"Missing artwork root: {category}"

print(f"Architecture verified: {len(modules)} acyclic engine modules, {source_count} Kotlin engine sources, "
      f"{test_count} engine test files; {len(catalog['assets'])} catalogued assets, "
      f"{len(scripts)} scripts, {len(styles)} styles.")
