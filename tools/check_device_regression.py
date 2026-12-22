"""Require actual, successful Android gameplay regression evidence before QA passes."""
import argparse
from pathlib import Path
import xml.etree.ElementTree as ET

# Critical paths exercised by the full connectedDebugAndroidTest suite.
REQUIRED = {
    ("EmpireGameplayTest", "produceAndPremiereFirstFilm"),
    ("EmpireGameplayTest", "parkedMovieRetainsSchedule"),
    ("EmpireGameplayTest", "originalStoryOverviewShowsResponsiveEstimateAndExpandableRequirements"),
    ("EmpireGameplayTest", "careerAwardCardShowsRequirementsAndEarnedState"),
    ("EmpireGameplayTest", "liveDistributionShowsCircuitCapAndUpdatesTicketPrice"),
    ("EmpireGameplayTest", "storyMarketplaceFiltersDoNotConsumeTheStoryList"),
    ("StoryEconomyDeviceTest", "priorBuildAndEnsembleRoundTrip"),
    ("SandboxProductionDeviceTest", "stageChoicesAndProgressPersist"),
}


def verify(root):
    reports = sorted(Path(root).rglob("TEST-*.xml"))
    if not reports:
        raise ValueError("No Android device test XML reports found")
    passed, failed, skipped, total = set(), [], [], 0
    for path in reports:
        xml = ET.parse(path).getroot()
        for case in xml.iter("testcase"):
            total += 1
            key = (case.get("classname", "").rsplit(".", 1)[-1], case.get("name", ""))
            if case.find("failure") is not None or case.find("error") is not None:
                failed.append(key)
            elif case.find("skipped") is not None:
                skipped.append(key)
            else:
                passed.add(key)
        for suite in xml.iter("testsuite"):
            if int(suite.get("failures", "0")) or int(suite.get("errors", "0")):
                failed.append((path.name, "suite reported failure/error"))
    missing = REQUIRED - passed
    blocked = REQUIRED.intersection(skipped)
    if failed or missing or blocked:
        raise ValueError(f"Device regression incomplete: failed={failed}, "
                         f"missing={sorted(missing)}, required_skipped={sorted(blocked)}")
    return total, len(skipped)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("results", type=Path)
    args = parser.parse_args()
    try:
        total, skipped = verify(args.results)
    except (ValueError, ET.ParseError) as error:
        parser.exit(1, f"{error}\n")
    print(f"Verified {len(REQUIRED)} mandatory device scenarios; {total} test cases, {skipped} skipped.")
