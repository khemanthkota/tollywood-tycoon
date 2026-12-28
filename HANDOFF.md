# Handoff

One page for whoever works next: Claude, ChatGPT or a person. Keep it short. Replace old entries instead of adding history. Details live in the linked files.

Last updated: 2026-12-27 by Claude

## 1.3.0 release candidate

- Version 1.3.0 (18) targets Closed testing – Alpha, from `feature/cinema-mystery`. It contains everything in 1.2.5 plus online play and Cinema Mystery. Whether 17 was uploaded is not recorded here; check App bundle explorer.
- The unsigned bundle comes from the Trivia release candidate workflow. Since this version it carries the online server address. That is the free test server, so a push to `feature/online-party` changes the pages that Alpha testers' guests see.
- Before rollout the owner must copy the new privacy text to the published policy (it now covers Play Online and Cinema Mystery) and check Data safety: nicknames and moves go to a server in online play.
- Sign with the existing Play upload key (`docs/ISSUE-41-CLOSED-TESTING.md`). Owner approval is required before rollout.

## Cinema Mystery (newest work)

- Branch `feature/cinema-mystery`, on top of `feature/online-party`. Read `docs/CINEMA-MYSTERY.md` first. All ten stories are playable, in a party and alone against computer players (`mystery.html?solo=1`, home screen card). Next: feedback from the first evening with real players, then tune difficulty.
- Pushing this branch does not touch the live test server.
- The TV host menu passes button presses to the host phone: `scripts/tv/remote.js` → `online-party/tv-remote.mjs` or `PartyTvRemote.kt` → `party-hub.js`. A new host button in a game page must be added to its `actions` list to appear on the TV.

## Online party

- Branch `feature/online-party`, on top of `feature/online-trivia` (PR #65). It replaces the separate Online Trivia server with one server for the whole party: lobby, Trivia Break, Cinema Codewords and Cinema Auction. Read `docs/ONLINE-PARTY.md` first.
- The game and party pages are shared by Wi-Fi and online play. A rule change goes into the Kotlin engine **and** `online-party/rules.mjs`; `parity.test.mjs` compares the two.
- The owner put the test server online on 2026-12-27: `https://cinema-tycoon-party-test.cinematycoonbid.workers.dev`. Every push to this branch updates it, except `[skip ci]` commits. A production server, merging, going private and Play uploads each need the owner's approval.

## Start here

- Newest code: branch `fix/party-auction-matches-app`, which is `fix/tv-connection` plus the party auction rebuild. `fix/tv-connection` (PR #62) is `fix/release-crash-1.2.4` plus TV connection fixes. That branch is `feature/poster-share` (PR #60, which contains #48 to #59) plus the release crash fix.
- Start new work from that branch, on a new branch. `main` and `fix/universal-hotspot-party` do not have this work yet.
- Run `git fetch` first. If #60 has moved past the commit you expect, read its new commits before editing.

## Open pull requests, in merge order

| PR | Contents | Checks |
|---|---|---|
| #48 | Trivia: 10 categories, one question from each per round, TV fixes | Passed |
| #49 | Cinema Empire: players' own photos, kept on the phone | Passed |
| #50 | Party restart, save recovery, privacy wording | Passed |
| #51 | Rotation, guest rejoin, How to Play, this handoff | Passed |
| #52 | Party auction: star ratings count, and the game can finish when a player has no movie | Passed |
| #53 | The host phone saves an unfinished party, and Resume party brings everyone back | Passed |
| #54 | Cinema Empire: late-career crew fees, side-by-side films, stuck broke studio, cancel confirmation | Passed |
| #55 | Cinema Empire: theater prices by city, owned studio lowers film costs, rental income | Passed |
| #56 | Cinema Empire: spare-hour renting, bonus coins, Research Center, advanced equipment | Passed |
| #57 | Cinema Empire: building price cycles, rental demand, wear and repairs | Passed |
| #58 | Help button, quick starts and searchable answers for every game | Passed |
| #59 | Photo albums per person, genre looks and larger movie posters | Passed |
| #60 | Poster styles, Save and Share | See the PR for the latest commit |
| #61 | Release crash fix, 1.2.4 (16) | All four workflows passed on `1cab6cb` |
| #62 | TV connection: clear Cast search, VPN warning, Smart View, device support | See the PR for the latest commit |
| #64 | Party auction on phones and TV follows the one-phone auction | See the PR for the latest commit |
| #65 | Online Trivia prototype. Included in and replaced by the online party branch | Passed |
| #66 | All party games online | See `DEVELOPMENT_STATUS.md` |

Only the owner merges, signs and uploads to Play. Do not force-push. Do not promote to production.

## Verified, no need to repeat unless the code changes

- Trivia: 14,000 simulated rounds with no rule violations. See `TRIVIA_EXECUTION_STATUS.md`.
- Party: host, two guests and a TV finished Trivia, Codewords and Auction in Chrome against the real server.
- One-phone auction finished in all 7 industry options. 280 Codewords boards ended correctly.
- Android 15 emulator: 90 tests passed on `81eae7de`, including turning the host phone.

- Party resume: the server was killed during Trivia, Codewords and Auction. After reopening, the host, two guests and the TV returned to the same question, board, budgets and bids. `PartyResumeTest` covers the rules.

- Cinema Empire: `RandomCareerTest` plays full careers with random and sensible choices. After the fixes, 72 careers of 25 years and 120 of 10 years had no lost money, stuck clock, stuck film or save that changed on reload. It does not cover the screens, the 3D studio, or buying and auctioning equipment.

- Update from 1.2.2: 316 careers saved by the 1.2.2 code, 298 with a film in production, opened in the new code with no value lost and played on for a year. `OldCareerUpgradeTest` keeps one of them. This checks the save data, not an update installed over 1.2.2 on a phone.
- #54 shows one failed hotspot run: `UniversalPartySocketTest` timed out on the test machine. The test then passed 25 of 25 repeats and on every later branch.

## Cinema Empire balance, measured but not changed

Ten careers of ten years for each row.

| Player | Difficulty | Closed at least once | Films in profit | Median cash |
|---|---|---|---|---|
| Follows the on-screen forecast | Easiest | 0 | 93% | 12,050K CC |
| Follows the on-screen forecast | Standard | 0 | 94% | 12,458K CC |
| Follows the on-screen forecast | Expert | 0 | 89% | 9,816K CC |
| Careless and cheap | Easiest | 1 | 33% | 275K CC |
| Careless and cheap | Expert | 9 | 27% | 797K CC |

A careful player barely feels the difficulty setting. Issue #42 aims for 40 to 60% survival on Expert. The simulated player compares 30 plans before every film, more than most people will.

Measured before #55. Theater, upkeep and crew prices have changed since.

## Release crash in 1.2.3 (15)

- The owner's phone logged 11 crashes on 2026-12-24, all `IllegalAccessError: Class kotlin.text.e extended by class lp2 is inaccessible`. Cause: R8 with `packageScope`. An older build crashed on 2026-12-13 with a `VerifyError` in `EmpireScreenKt`, also in an R8 build.
- Fix: R8 is off, version 1.2.4 (16). Do not restore the 1.2.2 `packageScope` setting.
- Every earlier device test ran the debug build. `tools/release_smoke_test.sh` now opens the release build in the protected-release workflow. On `1cab6cb` it opened the menu, Cinema Empire and five web pages with no crash. Not yet tried on a real phone.

## TV connection (#62)

- On 2026-12-24 the owner's Cast search stayed empty on a real phone, first with a VPN on and then with it off. The cause is not confirmed. Likely: receiver `437F56ED` is not published in the Google Cast console, or the TV has no Google Cast.
- The hosted Cast page ignored party mode, so a party stayed on "Waiting for organizer". `tools/build_cast_receiver.py` now builds that page from the app's own TV screen. Run it again when `tv.html` or its files change, and put the result in `docs` on the `cast-hosting` branch.
- GitHub Pages serves that branch. Making the repository private on a free plan takes the Cast page offline.
- `scripts/cast-receiver-e2e.cjs` shows a real party on the built page. No real TV has been tested.

## Party auction follows the one-phone auction

- On 2026-12-25 the owner played a party with friends and saw that the host and TV auction was a different game from the app. Now it has the same surprise stars, pool size, three calls, pass, one second chance, pause, reveal, SOLD stage and artwork.
- The `calls` clock in `AuctionLotState` is one deadline covering three calls. Every bid restarts it. The first call starts 4 seconds after the reveal, without a Start Bidding tap. `manual` and the old `auto` clock still work.
- The pool is not stored. `auctionPool()` in `scripts/auction/lan.js` rebuilds it from the industry and player count, and the auction history says which stars are gone. Keep its order the same for the same input.
- `scripts/auction/films.js` holds known films and photo titles for both auctions.
- A host who also plays gets the next organizer button on the Play view (`hostQuick`).
- `scripts/organizer-dashboard.js` was removed. The page now follows the phase by itself.
- The hosted Cast page must be rebuilt from this branch with `tools/build_cast_receiver.py`, or Cast TVs keep the old auction screen.
- Still different from the one-phone game: one movie per player, the full 10,000K CC can be bid (no 1,000K CC set aside), no custom bid amounts, no opening price for second chances and no correcting a sale.
- Checked with the real server in Chrome, including a full 18-star auction and a 20-player TV. Not tried on real phones or a real TV. Photos were not checked because the test machine had no Wikipedia access.
- A new branch must be added twice in `cinema-empire-device-tests.yml`: the trigger list and the `-gpu` list. Without the second, the emulator goes offline in the 3D studio test.
- `multiplayer/tv-lobby-layout.cjs` fails at 500x900. It failed before this work too.

## Who is here, and switching games

- Asked for by the owner on 2026-12-25. The party state now gives each member a `status`: here, away (page in the background), offline or left. Phones show it under the toolbar and TVs in the header and on the auction tiles.
- A closed page shows at once. A phone that dies without closing its connection showed as disconnected after 28 seconds in a test (`connectionLostTimeout` 15).
- A player who leaves keeps the seat until the next game starts, because the running game still needs it.
- The host's Games button and the Round over bar open one sheet (`switchSheet`). `inProgress` in the party state decides if a warning is needed.

## Theaters and studio ownership (#55)

- Owner's rules: theater prices differ by city, a theater costs at least four times what it can earn in a year, and owning or renting out a studio must pay.
- `TheaterCity` sets price, earnings and a limit per city. A full house all year earns a quarter of the build price. Typical payback measured 6 to 10 years. Theaters from older saves have no city, keep their price and bills, and earn less than before.
- `CraftAssets.crewSaving`: outside crews charge 35% less with basic gear and rooms, 75% less at the top level. `operationsSaving`: 15% to 40% off core running costs. Rented gear gives neither.
- Craft upkeep is now yearly, not monthly: 29K CC basic, 261K CC full.
- Renting out returns about 20% of the price in a year at most demand levels. Small items book for up to 12 months.
- The same 400 films cost 196K CC on average with nothing owned, 164 with a basic studio and 124 with a full one.
- Six careers of 25 years that put spare cash into the studio reached 72 to 94% of the full campus. The best before was 38%.
- Theaters no longer replace films: careless players with theaters ended ten years on 136 to 1,054K CC, against 45,000K CC before.

## Rent and Research Center (#56)

- Owner's rules: renting equipment and rooms to other studios stays as its own income. Coins over the buildings are an extra bonus, collected with one tap, and never stop adding up. Only the game clock counts, never real time. Research unlocks advanced equipment for every building, and a complete studio makes films 70% cheaper.
- Automatic renting pays cash each week, also during a film. Those bookings are marked `CraftRental.spareTime`: the studio's own films keep the gear and every saving. A booking the player makes by hand still ties the gear up.
- `StudioRent.kt`: the bonus is 10% of what the gear cost per year. An idle studio with everything rented earned 14 to 23% a year in total, so gear still takes over four years to pay back.
- `ResearchCenter.kt`: 21 projects, three per building, each needing better rooms. Every installed piece takes 3% off cast, director and running costs, plus 2% when everything is complete (65% at most). It is locked into `FilmPlan.studioRebate` at greenlight.
- The same 400 films cost 196K CC with nothing owned and 57K CC with a complete studio, or 37K CC with specialists hired too.
- Eleven of twelve simulated careers of 25 years finished every room, in year 10 to 19, and ended on 66,000 to 113,000K CC. The twelfth hired everyone too early and stayed broke.

## Building market, demand and care (#57)

- `StudioMarket.kt`: building prices swing from 85 to 115% of normal over four to six years, on top of 4% inflation. Theater list prices are the slow-year price, so the four-year rule always holds. In a normal year theaters cost 18% more than in #55.
- Rental demand (60 to 140% of normal) follows coming releases, rivals' favourite genres and a little weekly luck. It averages about 100%.
- `StudioCare.kt`: buildings wear 3% a year with full care, 10% with half care, 20% with no care or unpaid bills. Under 80% they save and earn less. Under 30% they close until repaired. Full care is the cheapest over time.
- Wear and market swings apply only to careers with `marketEconomy`. Theaters do not wear out: their monthly bill covers it.
- Balance stayed as in #56: 10 of 12 simulated careers finished every room in year 10 to 18, and an idle studio with everything rented earned 14 to 23% a year. The other two hired everyone too early.

## Help (#58)

- All help text lives in `assets/scripts/help/topics.js`. The web games, party guests, How to Play and Cinema Empire read the same list. Edit it there only, and keep it valid JSON between the outer braces.
- `help.js` adds the ? button, search and a one-time welcome to each web page. During a party it sits in the toolbar. Opening it pauses a one-phone auction countdown.
- `HelpTopicsTest` fails if a described web button no longer exists, or if building names and key numbers stop matching the game. When a rule changes, change its answer too.
- `control` is the element id of the button an answer describes.

## Photo albums and posters (#59)

- `PhotoLook` has ten slots per person. Everyday keeps the old file name, so photos added before albums still open. Other looks are separate encrypted files. Only look names go into a career save, never a photo.
- `posterLook` picks the photo: the player's choice, then the best look for the story genre, then Everyday, then the original picture. Films store `storyGenre` for this.
- A poster uses the large layout only when a lead has a photo of the player's own. Otherwise it looks as before.

## Poster styles and sharing (#60)

- `EmpirePosterArt` draws a full poster in five styles. Sizes are shares of the poster's width, and the saved picture is the same drawing recorded at 1080 x 1620 on every phone.
- `PosterPaint` is an offline paint filter. No picture service is used.
- Save uses the system picture store on Android 10 and later and a file picker before that, so no new permission was added. Share uses `PosterFileProvider`, limited to one cache folder that holds only the newest poster.
- Save and Share stay off until the painted version is finished.
- Every full poster says it is a made-up movie. Keep that line, because players can use photos of real people.

## From real use

- The owner played in a car with friends the week before 2026-12-23, on an older build. Turning the host phone closed the game, everyone had to rejoin, and the score was lost. #51 stops the closing. #53 keeps the party if the app closes for any other reason.

## Saved party, for anyone changing party code

- Anything new that must survive a restart has to be added to `saveParty` and `restoreParty` in `LocalPartyServer.kt`.
- The file `party.json` holds seats and hidden answers. Keep it in `noBackupFilesDir` and never send it to a page.

## Decided by the owner

- 2026-12-25: no screenshot blocking anywhere (`FLAG_SECURE` was removed from `PublicTvOutput`). It is a friendly game. A phone mirrored to a TV can show private answers, so the host should keep the public TV screen open while mirroring.
- Star ratings count in the party auction, using the one-phone formula. Overspending is the player's own lesson: no refunds, no help, and they rank last if they cannot make a movie.
- `AuctionRules.boxOffice` must stay equal to `evaluate()` in `scripts/auction/standalone.js`. `AuctionRulesTest` checks fixed figures.
- `multiplayer/server.js` is the old prototype server and keeps the old scoring. The app does not use it.

## Not verified

- Real phones, a real hotspot or a real TV. The owner is testing these.
- Picking a photo by hand on a real phone.
- That version code 16 is unused in Play. 15 is used.
- 2,928 trivia questions have no source. The owner chose to keep them playable.
- Issue #42 is only partly answered by the balance table above.
- Career files reach about 0.4 to 0.9 MB after 25 years and are rewritten every game day. Watch for stutter at 10x speed on older phones.
- Film City black surfaces reported earlier.

## Waiting for the owner's decision

- Mortgages on equipment charge no interest and have no due date (`AssetEconomy.mortgage`). Small effect.
- Checked and not loopholes: streaming-only films, renting out craft items, buying cameras to rent, reselling stories.
- Party Codewords has only Tollywood, Bollywood, Hollywood and Mix. The one-phone game has all six industries.

## In use now

List the files you are editing here, with your name, and clear the line when you push.

- None

## How to check your work

- Web and rules: `node --test multiplayer/*.test.cjs multiplayer/*.test.mjs trivia/*.test.mjs`
- Trivia rounds: `node trivia/simulate.mjs 14000`
- Full party in a browser: steps at the top of `scripts/party-browser-e2e.cjs`
- Android: push, then read the workflow results. A new branch must be added to the branch list in the four workflows that already name `feature/poster-share`.
