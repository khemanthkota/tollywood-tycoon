# Handoff

One page for whoever works next: Claude, ChatGPT or a person. Keep it short. Replace old entries instead of adding history. Details live in the linked files.

Last updated: 2026-12-23 by Claude

## Start here

- Newest code: branch `fix/rotation-and-how-to-play` (PR #51). It already contains #48, #49 and #50.
- Start new work from that branch, on a new branch. `main` and `fix/universal-hotspot-party` do not have this work yet.
- Run `git fetch` first. If #51 has moved past the commit you expect, read its new commits before editing.

## Open pull requests, in merge order

| PR | Contents | Checks |
|---|---|---|
| #48 | Trivia: 10 categories, one question from each per round, TV fixes | Passed |
| #49 | Cinema Empire: players' own photos, kept on the phone | Passed |
| #50 | Party restart, save recovery, privacy wording | Passed |
| #51 | Rotation, guest rejoin, How to Play, this handoff | See the PR for the latest commit |

Only the owner merges, signs and uploads to Play. Do not force-push. Do not promote to production.

## Verified, no need to repeat unless the code changes

- Trivia: 14,000 simulated rounds with no rule violations. See `TRIVIA_EXECUTION_STATUS.md`.
- Party: host, two guests and a TV finished Trivia, Codewords and Auction in Chrome against the real server.
- One-phone auction finished in all 7 industry options. 280 Codewords boards ended correctly.
- Android 15 emulator: 90 tests passed on `81eae7de`, including turning the host phone.

## Not verified

- Real phones, a real hotspot or a real TV. The owner is testing these.
- Picking a photo by hand on a real phone.
- That version code 15 is unused in Play.
- 2,928 trivia questions have no source. The owner chose to keep them playable.
- Issue #42, long-career Cinema Empire economy simulation. No run was found.
- Film City black surfaces reported earlier.

## Waiting for the owner's decision

- Party auction: should star ratings affect the result? Today only cast cost and production count, so a cheap cast with maximum production wins (`AuctionRules.score`).
- Party Codewords has only Tollywood, Bollywood, Hollywood and Mix. The one-phone game has all six industries.

## In use now

List the files you are editing here, with your name, and clear the line when you push.

- None

## How to check your work

- Web and rules: `node --test multiplayer/*.test.cjs multiplayer/*.test.mjs trivia/*.test.mjs`
- Trivia rounds: `node trivia/simulate.mjs 14000`
- Full party in a browser: steps at the top of `scripts/party-browser-e2e.cjs`
- Android: push, then read the workflow results. A new branch must be added to the branch list in the four workflows that already name `fix/rotation-and-how-to-play`.
