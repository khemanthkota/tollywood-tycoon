# Trivia question bank

The app ships ten independent category files in `app/src/main/assets/trivia/`, listed in `manifest.json`. Every round takes one question from each.

## Change or add questions

1. Edit a source table in `trivia/source/`:
   - `films.txt`: film facts. Generates cast, character, director, composer and release-date questions.
   - `curated.txt`: hand-written questions (stories, dialogues, awards, biography, behind the scenes, singers).
   - `extra-credits.txt`: cameos and supporting parts. **Add anyone who appears in a film here**, so they can never be offered as a wrong answer for it.
   - `verified-claims.json`: facts actually compared with a cited page.
   - `legacy-overrides.json`: corrections and removals made to the previous banks, with reasons.
2. `node trivia/build-bank.mjs` rebuilds the category files and `reports/`. Do not edit category files by hand.
3. `node trivia/make-fixture.mjs` refreshes the rounds that the Kotlin and JavaScript selectors must both reproduce.
4. `node --test trivia/*.test.mjs` and `node trivia/simulate.mjs 14000`.

No game code changes are needed for new content.

## Verification status

| Status | Meaning |
| --- | --- |
| `verified` | A person or assistant compared the fact with the cited page on `verifiedOn`. |
| `corroborated` | The curated fact agrees with the independent archived Wikidata import. Automated, not reviewed. |
| `source-linked` | Carries a citation from the previous bank that nobody has re-read. |
| `imported` | Comes only from the Wikidata import. Not reviewed. |
| `unverified` | Written from general knowledge. Needs a source. |

Passing the build or the tests is **not** factual verification.

## Selection rules

`scripts/trivia/selector.js` (solo) and `engines/trivia/.../TriviaSelector.kt` (party host) implement the same algorithm. For party games only the host selects; players and TVs receive the questions, option order and results from it. If a category has no question for a filter the round is refused and the category is named; it is never filled from another category.

Priority: one per category, then no shared movie or person, then unplayed questions, then the 3/4/3 difficulty mix, then movies not seen in the last five rounds. The mix is a target: near the end of a small pool it can differ.

## Archive

`trivia/archive/` keeps the previous banks in full. The 18,000 bulk drafts are quarantined: they were never verified, use eight templates and repeat the same wrong options. They are used only as a second opinion on credits.

Older import and draft tools in this folder (`import-*.mjs`, `generate-*.mjs`, `audit-*.mjs`) still work on candidate files and never change the shipped bank.
