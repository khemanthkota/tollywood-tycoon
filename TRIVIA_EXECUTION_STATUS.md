# Trivia execution status

Branch `feature/trivia-category-quality`, from `fix/universal-hotspot-party` at `146f9981`. Updated 2026-12-23.
Percentages count finished and validated tasks out of the tasks listed. They are not estimates.

| Phase | Target | Actual | Basis |
| --- | --- | --- | --- |
| Repository audit and backup | 100% | 100% (3/3) | Banks counted, code paths traced, originals archived in full |
| Category separation | 100% | 100% (2/2) | Ten category files and a manifest; every industry has questions in all ten |
| Question quality audit | 100% | 50% (2/4) | Done: automated screening of all rows, review of the hand-written legacy rows. Open: source verification (263 of 3,826), 1,800 per category |
| Selection engine | 100% | 100% (3/3) | Kotlin, JavaScript, and a shared fixture both reproduce |
| Platform integration | 100% | 75% (3/4) | Done: solo page, party server, TV and player messages. Open: run on a physical phone and TV |
| Automated simulations | 100% | 75% (3/4) | Done: 14,000 JavaScript and 10,000 Kotlin rounds, load time. Open: memory on an Android device |
| Regression testing | 100% | 83% (5/6) | Done: Node, engine, app unit tests, protected-release and device workflows. Open: confirm release lint after the TV fixes |
| APK/AAB generation | 100% | 50% (1/2) | Done: APK and unsigned AAB from the Trivia release candidate workflow. Open: owner signs the AAB |
| Google Play closed-testing submission | Confirmed | Not submitted | Blocked: needs a signed AAB and Play Console access |

## What the audit found

- `trivia-beta-18000.json` does hold 18,000 rows, but all are `verified: false` and the solo game skipped every one. **None were ever played.** The app still read the 4.5 MB file.
- Those rows use 8 templates. "Moondram Pirai" is a wrong option in 6,017 of them.
- Party games used 846 rows. Solo used 1,698 stored rows, 600 of them release-order questions, plus generated date comparisons. That is why chronology repeated within a round.
- Factual errors found in the live banks: "Minchagi Neenu Baralu" credited to Mungaru Male (it is from Gaalipata), and Harikatha Prasanga credited to Mansore (Ananya Kasaravalli). "Dheera Dheera" had two correct answers.
- Films filed under the wrong industry, for example Animal, Varsham, Yuva, Papanasam and Salaar, are corrected.

## Question bank

| Category | Questions | Short of 1,800 | Source-verified | Smallest industry |
| --- | --- | --- | --- | --- |
| Songs, singers and lyrics | 464 | 1,336 | 24 | 63 |
| Characters and roles | 659 | 1,141 | 5 | 71 |
| Actors and actresses | 979 | 821 | 5 | 109 |
| Biography and career | 133 | 1,667 | 0 | 20 |
| Directors and producers | 697 | 1,103 | 116 | 92 |
| Release dates | 547 | 1,253 | 56 | 69 |
| Stories and scenes | 92 | 1,708 | 0 | 14 |
| Dialogues and iconic moments | 65 | 1,735 | 0 | 9 |
| Awards and box office | 109 | 1,691 | 53 | 11 |
| Behind the scenes | 81 | 1,719 | 4 | 12 |
| **Total** | **3,826** | | **263** | |

Verification: 263 verified, 206 corroborated by an independent import, 381 carry an unreviewed citation, 48 imported only, 2,928 unverified. See `trivia/README.md` for what each means.

Legacy rows: 319 retained, 34 corrected, 17 removed, 52 duplicates dropped, 2,122 generated rows superseded, 18,000 drafts quarantined. All originals are in `trivia/archive/`; reasons are in `trivia/reports/bank-report.json`.

## Simulation (14,000 rounds, `trivia/reports/simulation.json`)

- Exactly 10 questions and 10 categories in every round. No repeated movie or person, no similar pairs, no wrong-industry question.
- Exact 3/4/3 difficulty in 85.4% of rounds; within one swap in 94.9%. Small pools cause the rest.
- Correct answer position: 25.0%, 24.9%, 25.0%, 25.0%.
- First repeat after 65 rounds for all industries, and after 9 to 12 for a single industry. Dialogues or awards run out first. A question never returned within 5 rounds.
- Selection takes 2.8 ms (median). The page loads the bank in about 0.2 s in desktop Chrome.

## Test results

- Node: 84 of 84 (71 before this work). Layout, artwork, engine-boundary and tool checks pass.
- Kotlin trivia engine: 15 of 15, compiled locally with Kotlin 2.2.20.
- App party, socket and trivia tests: 22 of 22. Real networking libraries, with stand-ins for Android system classes.
- GitHub Actions on `1de143a2`: Android unit tests, Hotspot party QA, Protected release QA, Trivia validation and Cinema Empire device tests passed.
- Release lint reported 3 existing errors in TV code. Back handling (`PartyTvReceiverActivity.kt`) and the Android 11 version check (`WirelessDisplayDiscovery.kt`) are fixed on this branch.

## Blockers

1. **Owner approval.** Draft pull request #48 is open and must not be merged before approval.
2. **Upload keystore.** The repository has no CI signing. `docs/ISSUE-41-CLOSED-TESTING.md` has the owner sign locally.
3. **Google Play Console access.** No upload workflow exists. Also confirm that version code 15 is unused.
