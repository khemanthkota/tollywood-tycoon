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

## Who knows the secrets

- **Wi-Fi:** the host's page is the referee. The Android server checks who is speaking and passes each private view to its owner only. A host who inspects the page's memory could find the roles. The host screen never shows them.
- **Online:** the server is the referee. No phone receives another player's secrets.
- The TV and the host view get public information only. After the game, only vote totals are shown, never who voted for whom.

## How clues stay fair

Every clue carries a fact, "among these people there are exactly, or at least, this many villains", which the engine checks against the real roles. A clue can be vague, but not wrong. The only false clue is the villain's fake card on Hard, and one seal check exposes it.

## Adding a story

Add the folder, ten scenarios and at least 50 clue texts, then list it in `index.json`. A story that is not listed does not exist for players. `node --test mystery/*.test.mjs` checks completeness. The engine currently has one set of rules, the possession story. The other nine stories in the brief need their own rules and are **not built**.

## Limits

- Win rates come from computer players. Real groups will differ.
- Google Cast uses a separately published page that does not contain this game yet. A TV browser, Fire TV browser or screen mirroring does.
- No physical phone or TV has run it yet.
