"""Verify Empire source group layout without changing Kotlin package identities."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACK = Path("java/com/khemanthkota/tollywoodtycoon/empire")
GROUPS = {"core", "career", "casting", "finance", "production", "distribution", "marketing", "market", "story", "studio", "simulation", "events", "learning", "ui", "integration", "persistence"}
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
assert (ROOT / "app/src/main" / PACK / "persistence/CareerStore.kt").is_file()
assert (ROOT / "app/src/main" / PACK / "persistence/CareerSaveCodec.kt").is_file()
assert "class CareerStore(" not in (ROOT / "app/src/main" / PACK / "ui/EmpireScreen.kt").read_text()
assert "android." not in (ROOT / "app/src/main" / PACK / "persistence/CareerSaveCodec.kt").read_text()

# Independent engine sources must remain Android-free and have no duplicate app sources.
import re
MODULES = {
    "empire-finance": [
        "BusinessCalendar",
        "CineCredits",
        "EmpireFinance",
        "MovieBudgetEstimate",
        "StudioCashJournal",
        "EconomicDifficulty",
        "ProductionPortfolio"
    ],
    "empire-production": [
        "EmpireCalendarDate",
        "ProductionCalendar",
        "EmpireProductionSchedule"
    ],
    "empire-assets": [
        "EmpireAssets",
        "EmpireAssetCompetition",
        "EmpireTechnologyRoadmap",
        "AssetRentalDesk",
        "EmpireProductionCapabilities"
    ],
    "empire-distribution": ["Circuit", "Markets", "PriceIndex", "ScreenAllocation",
                            "RightsContracts", "CommercialOutcomeRules", "OttBonusContract", "StreamingSchedule", "OttPersistence"],
    "empire-talent": ["Genre", "CelebrityRoster", "CelebritySkillRatings", "DirectorCreativeControl",
                      "TalentContractLedger", "TalentRelationships", "StudioNotifications",
                      "GenerationalRoster", "TalentCareerAge", "TalentScouting"],
    "empire-crafts": ["EmpireProductionCrafts", "EmpireManagers", "CraftStaffRules", "StudioCraftStaffPersistence", "StudioCraftAssets", "CraftQuotePersistence"],
    "empire-film": ["FilmSimulationRules", "FilmProfitAndLoss"],
    "empire-studio": ["Career", "StudioIdentity", "StudioIdentityPersistence", "StudioBusinessAssets", "EmpireMastery", "StudioOperatingCosts"],
    "empire-market": ["AudienceTrends", "EmpireMarket", "MarketIntelligence", "ReleaseMarketCalendar", "GenreBlends", "EmpirePosterDesign"],
    "empire-sourcing": ["CraftQuotes", "StoryPackages", "StudioRelationships", "ContractedTalentCrafts"],
    "empire-story": ["StoryCatalog", "StoryCatalogData", "OriginalStoryPlanner", "StoryMarketRules", "StoryAssessment",
                     "StoryLibraryPersistence", "EventCatalogRules", "EmpireEventPersistence",
                     "EmpirePreproductionEvents", "EmpireShootingEvents", "EmpirePostproductionEvents",
                     "EmpireDistributionEvents", "EmpireMarketingEvents"]
}
ALLOWED_DEPENDENCIES = {"empire-crafts": {":engines:empire-finance"},
                        "empire-story": {":engines:empire-talent", ":engines:empire-crafts"},
                        "empire-talent": {":engines:empire-production"},
                        "empire-sourcing": {":engines:empire-assets", ":engines:empire-crafts"},
                        "empire-market": {":engines:empire-assets", ":engines:empire-talent"},
                        "empire-studio": {":engines:empire-assets", ":engines:empire-finance", ":engines:empire-market", ":engines:empire-talent"},
                        "empire-film": {":engines:empire-studio", ":engines:empire-distribution", ":engines:empire-finance", ":engines:empire-market", ":engines:empire-talent"}}
assert (ROOT / "engines/empire-story/src/main/resources/cinema/stories.jsonl.gz").is_file()
assert not (ROOT / "app/src/main/resources/cinema/stories.jsonl.gz").exists()
for module, names in MODULES.items():
    base = ROOT / "engines" / module
    engine_files = list((base / "src/main/kotlin").rglob("*.kt"))
    assert {f.stem for f in engine_files} == set(names), module
    for f in engine_files:
        assert not list((ROOT / "app/src/main" / PACK).rglob(f.name)), f.name
        assert not re.search(r"^\s*import\s+(android\.|androidx\.|org\.java_websocket\.|fi\.iki\.elonen\.)", f.read_text(), re.M), f.name
    build = (base / "build.gradle.kts").read_text()
    assert "libs.plugins.kotlin.jvm" in build, module
    assert not re.search(r"com\.android|androidx|java-websocket|nanohttpd", build), module
    project_deps = re.findall(r'project\s*\(\s*"([^"]+)"\s*\)', build)
    assert set(project_deps) == ALLOWED_DEPENDENCIES.get(module, set()), module
    assert len(project_deps) == len(re.findall(r"project\s*\(", build)), module
    assert f'":engines:{module}"' in (ROOT / "settings.gradle.kts").read_text(), module
    assert f'implementation(project(":engines:{module}"))' in (ROOT / "app/build.gradle.kts").read_text(), module
print(f"Verified {sum(map(len, MODULES.values()))} independent Empire engine source boundaries.")
