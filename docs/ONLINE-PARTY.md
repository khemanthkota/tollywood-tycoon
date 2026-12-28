# Online party

One Cloudflare Worker runs every online party. The host uses the app or a browser. Guests need only a browser.

## How it works

- Each room is one Durable Object, named by its six-digit code. Rooms cannot see each other.
- The server speaks the same messages as `LocalPartyServer.kt`, so `party-modes.html`, `multiplayer.html`, `trivia-lan.html`, `codewords-lan.html` and `tv.html` serve both Wi-Fi and online play. `scripts/party/socket.js` chooses the connection.
- `online-party/rules.mjs` holds the game rules, `party.mjs` the room, `worker.mjs` the Cloudflare part. `prepare.mjs` collects the pages and the question bank. The bank and the rules stay on the server.
- A room is saved after every change. It ends when the host ends it, 30 minutes after everyone left, after 3 hours without any action, or 12 hours after it started. Its data is then deleted.
- Protection: only the host's secret opens host controls. One answer or bid counts once. Answers, star ratings and Codewords colors are not sent early. Other websites, floods, large messages and more than 10 new parties a minute from one address are refused. The host can lock the party and remove a player.

## Try it

On Windows, double-click `online-party/Online-Party.cmd` (Node.js 22.12 or newer). Choice 1 stays on the laptop, 2 runs the tests, 3 deploys the test server after you type YES, 4 checks it.

The owner also connected Cloudflare Workers Builds to this branch: every push to `feature/online-party` updates the test server. Settings: build `node prepare.mjs`, deploy `npx wrangler deploy`, root `online-party`. A commit marked `[skip ci]` does not update it.

By hand, in `online-party`: `npm ci`, then `npm run dev`, then open `http://127.0.0.1:8795/party-modes.html?host=1`.

## Connect the app

- Release and QA builds read the server address from the Gradle property `onlinePartyOrigin`. GitHub Actions takes it from the repository variable `ONLINE_PARTY_ORIGIN`; without it, the QA APK uses the test server `https://cinema-tycoon-party-test.cinematycoonbid.workers.dev`. Players never type an address.
- Without that setting, Play Online says it is not ready yet. Debug builds also show **Test server**, which accepts a `workers.dev` address and remembers it.

## Tests

| Command | What it covers |
|---|---|
| `npm test` in `online-party` | 14 room tests, and complete sessions on a real local Worker: 2, 5, 10 and 20 players at once, 10 players with up to 1 second of delay, dropped phones, a returning host, a server restart, refused strangers |
| `PARITY=1 node --test parity.test.mjs` | The same random parties on the Android server and online |
| `node scripts/online-party-e2e.cjs` | Host, two guests and a TV in Chrome through all games, slow internet, refresh, resume, lock, remove |
| `Online party live check` on GitHub | The two checks above it and `smoke.mjs`, on the live test server after every update |
| `node scripts/party-browser-e2e.cjs` | Wi-Fi party, unchanged |

## Expected use on the free plan

Estimate from `node online-party/usage.mjs`: everyone plays two hours a day, in rooms of five, with 90 taps per player per hour. The percentages are of the free daily limits.

| Players online together | Rooms of 5 | Requests per day | Storage writes per day | Working time per day, GB-s |
|---|---|---|---|---|
| 20 | 4 | 2,596 (3%) | 7,520 (8%) | 15 (0%) |
| 100 | 20 | 12,980 (13%) | 37,600 (38%) | 74 (1%) |
| 500 | 100 | 64,900 (65%) | 188,000 (188%) | 370 (3%) |
| 1000 | 200 | 129,800 (130%) | 376,000 (376%) | 740 (6%) |

Free limits are reached at about 265 players for 2 hours a day.

Storage writes run out first. Past a limit, Cloudflare refuses further use until midnight UTC; it does not charge. Real numbers will replace this estimate after the first test evenings. The per-visitor limits use a Cloudflare binding whose free-plan availability was not confirmed; if deployment refuses it, remove both `[[ratelimits]]` blocks, and the server still works.

## Making the repository private

Online play does not depend on GitHub. Two things do:

1. **Chromecast.** The Cast page is on GitHub Pages from the `cast-hosting` branch. On a free GitHub plan, Pages needs a public repository. Before going private, put the output of `python3 tools/build_cast_receiver.py` in a small public repository of its own, change the address in the Google Cast console, and test a real TV. It holds only the TV screen, which every TV already downloads.
2. **Builds.** GitHub Actions is free without limit only for public repositories. The emulator tests use the most minutes.

Pages sent to phones can always be read by the people who open them. The question bank and the scoring rules of online parties are not sent, but the Android app contains its own copy for offline play.

## Not tested yet

- Phones on different networks or in different countries.
- A real Android phone or BlueStacks, sharing the link from the app, and calls or screen locks during a game.
- Google Cast with an online party on a real TV.

## Host menu on a TV, and a new host

- A TV sends a random key of its own with `party_watch`. `party_tv_ask` shows a number on the TV and the host phone; `party_tv_allow` accepts it. Only then does the server pass `party_remote` presses to the host phone and `party_panel` back.
- `party_take_host` works when no host page has been connected for 15 seconds. The old credential stops working, and its owner returns as a player.
