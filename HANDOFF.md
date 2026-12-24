# Handoff

One page for whoever works next: Claude, ChatGPT or a person. Keep it short. Replace old entries instead of adding history. Details live in the linked files.

Last updated: 2026-12-23 by Claude

## Start here

- Newest code: branch `feature/party-resume` (PR #53). It already contains #48 to #52.
- Start new work from that branch, on a new branch. `main` and `fix/universal-hotspot-party` do not have this work yet.
- Run `git fetch` first. If #53 has moved past the commit you expect, read its new commits before editing.

## Open pull requests, in merge order

| PR | Contents | Checks |
|---|---|---|
| #48 | Trivia: 10 categories, one question from each per round, TV fixes | Passed |
| #49 | Cinema Empire: players' own photos, kept on the phone | Passed |
| #50 | Party restart, save recovery, privacy wording | Passed |
| #51 | Rotation, guest rejoin, How to Play, this handoff | Passed |
| #52 | Party auction: star ratings count, and the game can finish when a player has no movie | Passed |
| #53 | The host phone saves an unfinished party, and Resume party brings everyone back | See the PR for the latest commit |

Only the owner merges, signs and uploads to Play. Do not force-push. Do not promote to production.

## Verified, no need to repeat unless the code changes

- Trivia: 14,000 simulated rounds with no rule violations. See `TRIVIA_EXECUTION_STATUS.md`.
- Party: host, two guests and a TV finished Trivia, Codewords and Auction in Chrome against the real server.
- One-phone auction finished in all 7 industry options. 280 Codewords boards ended correctly.
- Android 15 emulator: 90 tests passed on `81eae7de`, including turning the host phone.

- Party resume: the server was killed during Trivia, Codewords and Auction. After reopening, the host, two guests and the TV returned to the same question, board, budgets and bids. `PartyResumeTest` covers the rules.

## From real use

- The owner played in a car with friends the week before 2026-12-23, on an older build. Turning the host phone closed the game, everyone had to rejoin, and the score was lost. #51 stops the closing. #53 keeps the party if the app closes for any other reason.

## Saved party, for anyone changing party code

- Anything new that must survive a restart has to be added to `saveParty` and `restoreParty` in `LocalPartyServer.kt`.
- The file `party.json` holds seats and hidden answers. Keep it in `noBackupFilesDir` and never send it to a page.

## Decided by the owner

- Star ratings count in the party auction, using the one-phone formula. Overspending is the player's own lesson: no refunds, no help, and they rank last if they cannot make a movie.
- `AuctionRules.boxOffice` must stay equal to `evaluate()` in `scripts/auction/standalone.js`. `AuctionRulesTest` checks fixed figures.
- `multiplayer/server.js` is the old prototype server and keeps the old scoring. The app does not use it.

## Not verified

- Real phones, a real hotspot or a real TV. The owner is testing these.
- Picking a photo by hand on a real phone.
- That version code 15 is unused in Play.
- 2,928 trivia questions have no source. The owner chose to keep them playable.
- Issue #42, long-career Cinema Empire economy simulation. No run was found.
- Film City black surfaces reported earlier.

## Waiting for the owner's decision

- Party Codewords has only Tollywood, Bollywood, Hollywood and Mix. The one-phone game has all six industries.

## In use now

List the files you are editing here, with your name, and clear the line when you push.

- None

## How to check your work

- Web and rules: `node --test multiplayer/*.test.cjs multiplayer/*.test.mjs trivia/*.test.mjs`
- Trivia rounds: `node trivia/simulate.mjs 14000`
- Full party in a browser: steps at the top of `scripts/party-browser-e2e.cjs`
- Android: push, then read the workflow results. A new branch must be added to the branch list in the four workflows that already name `feature/party-resume`.
