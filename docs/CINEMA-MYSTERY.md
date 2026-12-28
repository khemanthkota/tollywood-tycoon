# Cinema Mystery

A social deduction party game for 5 to 20 phones and an optional TV. It uses the existing party: same room, code, QR, Wi-Fi or online server, and reconnect.

## Where things are

| Part | Place |
|---|---|
| Rules (one engine for Wi-Fi and online) | `app/src/main/assets/scripts/mystery/engine/` |
| Phone, host and TV screens | `scripts/mystery/{player,host,tv}/`, `styles/mystery/`, `mystery.html` |
| Stories | `data/mystery/stories/<story>/`, listed in `index.json` |
| Pictures (drawn by `tools/draw_mystery_palace.py`) | `images/mystery/silent-mirror/` |
| Wi-Fi relay | `party/MysteryRelay.kt`, `party/MysteryStories.kt` |
| Online | `online-party/party.mjs`, engine passed in by `worker.mjs` |
| Tests | `mystery/`, `scripts/mystery-party-e2e.cjs`, `scripts/mystery-layout.cjs`, `PartyResumeTest.kt`, `online-party/party.test.mjs` |

## Single player

`mystery.html?solo=1`, opened by the Cinema Mystery card on the home screen. `scripts/mystery/solo/solo.js` runs the same engine inside the page, and `engine/bots.js` plays the 4 to 9 other people. No party, server or internet.

- **Fair:** an honest computer player uses its own clues, what everybody can see and what somebody said. It never reads hidden roles or private clues; `mystery/solo.test.mjs` swaps those and expects the same moves. Hidden players know their team and lie.
- Clue notes carry `d`, the same fact as data. `personalView` never sends it to a phone.
- **For beginners:** no clock, 💡 Help me choose (not on Hard; it uses only what the person knows), Say who you suspect, Continue after leaving.
- A new story kind needs an entry in `forms`, in `talk`, and in `suspicion` if it has a vote.
- Checks: `node mystery/simulate-solo.mjs 200` prints how often honest players win; `scripts/mystery-solo-e2e.cjs` plays all ten in a phone-sized browser.

## Who knows the secrets

- **Wi-Fi:** the host's page is the referee. The Android server checks who is speaking and passes each private view to its owner only. A host who inspects the page's memory could find the roles. The host screen never shows them.
- **Online:** the server is the referee. No phone receives another player's secrets.
- The TV and the host view get public information only. After the game, only vote totals are shown, never who voted for whom.

## How clues stay fair

Every clue carries a fact, "among these people there are exactly, or at least, this many villains", which the engine checks against the real roles. A clue can be vague, but not wrong. The only false clue is the villain's fake card on Hard, and one seal check exposes it.

## The ten stories

| Story | Rules (`kind`) | Players | How it is won |
|---|---|---|---|
| The Silent Mirror | possession, in `game.js` | 5 to 20 | vote for the spirit |
| The Missing Hour | `alibi` | 5 to 12 | vote for the person whose alibi is false |
| Three Faces | `mask` | 6 to 15 | vote for the person who wears the mask now |
| The Last Witness | `testimony` | 5 to 12 | vote for a false witness |
| The Sealed Shrine | `shrine` | 5 to 15 | press the stones in the right order |
| The Seventh Case | `cases` | 6 to 20 | link old files, vote for the person who fits |
| The Palace Oath | `oath` | 6 to 20 | protect the person in danger |
| Tomorrow's Broadcast | `broadcast` | 5 to 12 | decode the signs |
| The Forgotten Night | `forgotten` | 5 to 15 | vote for the person with all three proofs, who does not know it |
| The Empty Studio | `studio` | 6 to 20 | finish enough scenes |

The nine newer games are in `engine/cases.js`. Nobody leaves the game before the end. `node mystery/simulate-cases.mjs 300` plays them with computer players, and `scripts/mystery-stories-e2e.cjs wifi|online` plays all ten in browsers. Clue texts there are made from sentence patterns, so their number says little about variety; each scenario has its own places, objects and questions.

## Adding a story

Add the folder with ten scenarios, list it in `index.json`, and give `story.json` a `kind` from `engine/cases.js`, or write a new one. A story that is not listed does not exist for players. `node --test mystery/*.test.mjs` checks completeness, secrets and solvability.

## Limits

- Win rates come from computer players. Real groups will differ.
- Google Cast uses a separately published page that does not contain this game yet. A TV browser, Fire TV browser or screen mirroring does.
- No physical phone or TV has run it yet.
