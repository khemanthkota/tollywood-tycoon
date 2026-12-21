# Cinema Tycoon project structure

## Phase 1 — organized web assets
```
app/src/main/assets/
  *.html              # Stable game entry points (Auction, Codewords, Trivia, Party, TV)
  images/             # Extracted original Auction and shared web art
  scripts/            # Shared rules, audio, credits, roster, party and TV controllers
  styles/             # Shared cinema theme and UI styles
  data/               # Trivia question banks
  models/studio/      # 3D models
app/src/main/java/
  com/cinematycoonbid/game/             # Android WebView, hotspot, TV and game rules grouped by responsibility
  com/khemanthkota/tollywoodtycoon/     # App launcher and native Cinema Empire
    empire/                           # Native career game grouped by domain (same Kotlin package)
app/src/main/artwork/                 # Categorized artwork resource roots; unchanged R IDs
app/src/main/res/                     # Android icons and platform UI resources
app/src/test/                         # Native unit tests
multiplayer/                          # Optional Node server and browser tests
trivia/                               # Question generation and validation tools
scripts/                              # Project-level QA scripts (not packaged web scripts)
tools/                                # Resource generators
docs/                                 # Architecture and testing notes
```

Keep HTML entry URLs at the asset root so existing WebView navigation, QR codes and TV bookmarks work. The LAN server explicitly allows both legacy script/style URLs and their new organized paths; it does not expose arbitrary files or question banks. Data files remain byte-identical. No game rules or saved-game identifiers change in phase 1.

## Phase 2 — Codewords and Trivia page modules

- `scripts/codewords/standalone.js` and `lan.js` own the existing single-device and network controllers; corresponding styles are in `styles/codewords/`.
- `scripts/trivia/` contains standalone and LAN controllers, existing facts and dialogue datasets in JavaScript, and the industry-tile helper. `styles/trivia/` holds their distinct presentation rules.
- The original HTML entry points remain unchanged URLs and load these files in the original order. New LAN assets use exact allowlisted paths. No new question data is exposed via LAN.
- Source protection is a later release phase: private repository (owner decision), release obfuscation, selective dataset and save encryption with appropriate key handling. Offline clients cannot guarantee secrecy of executable assets.

## Follow-up phases
1. Split game logic further by responsibility (controller, state, presentation), preserving behavior and using browser regression tests.
2. Refine native Empire domain boundaries after physical source grouping. Preserve the existing package names and save contracts until a tested API boundary exists.
3. Continue splitting multiplayer game state and handlers from the shared transport; pure rule modules and the route allowlist have already been extracted.
4. Validate Android builds, hotspot, TV and standalone gameplay at each checkpoint. Only merge when approved.

## Independent local content packs (v1)

The `content/` native package validates and stores presentation-only JSON separately from game logic and saves. `content-packs/` contains the format and a starter seasonal theme. The launcher and Empire profile renderer consume presentation overlays keyed by existing enum IDs; the game engine continues to use original roster identities and economics. See [content packs](../content-packs/README.md) for scope and limits.

## Artwork organization

Existing character portraits, campus artwork, posters, production scenes, default launch artwork and studio GLB models are organized in category directories, with reserved folders for cameras, equipment, film-set assets, theaters, audio and animations. `app/src/main/artwork/catalog.json` records the existing assets. Seasonal content-pack folders are under `content-packs/themes/`. No new images or 3D models were created. Android resources are merged by Gradle, preserving their existing names; the only runtime change is the path to already existing GLB model files. See [artwork guide](../app/src/main/artwork/README.md).

## Phase 3 — Auction and shared party/TV pages

`scripts/auction/` and `styles/auction/` contain onboarding, single-device and LAN controllers, tutorial and visual rules. `styles/party/` contains lobby styles, and `scripts/tv/` and `styles/tv/` contain compatibility helpers, display and theme logic and TV layout. `images/auction/` and `images/shared/` hold eight byte-identical WebP images extracted from data URIs. Legacy page URLs and game rules are unchanged; the LAN server explicitly serves the required assets. Native engine splitting and release protections remain follow-up.

## Phase 4 — Native Cinema Empire source organization

All 153 native Empire Kotlin source files and 111 unit/instrumentation tests have been physically grouped by domain without changing a single moved Kotlin blob or its package declaration. This is a source-tree refactor, not yet separate Gradle modules or engine APIs. The main directory `app/src/main/java/com/khemanthkota/tollywoodtycoon/empire/` contains:

- `core/` — 8 source files
- `career/` — 10 source files
- `casting/` — 17 source files
- `finance/` — 10 source files
- `production/` — 14 source files
- `distribution/` — 17 source files
- `marketing/` — 5 source files
- `market/` — 4 source files
- `story/` — 7 source files
- `studio/` — 15 source files
- `simulation/` — 18 source files
- `events/` — 8 source files
- `learning/` — 11 source files
- `ui/` — 9 source files

Unit and instrumentation tests use corresponding domain folders and retain the same qualified class names. The story resource generator now targets `story/StoryAcquisition.kt`. Recovery snapshots remain untouched. A CI layout check confirms source files don't return to the flat folder. Existing imports, manifest activities, state serialization, engine math and gameplay remain unchanged.

## Phase 5 — Multiplayer responsibility boundaries

The Android LAN package has folder groups `app/`, `transport/`, `party/`, `tv/`, `auction/`, `codewords/` and `trivia/`. Shared package names remain unchanged. New rule components are:

- `auction/AuctionRules.kt`: movie submission validation and deterministic results.
- `codewords/CodewordsRules.kt`: board creation, visibility filtering, team assignment, reveal outcomes.
- `trivia/TriviaRoundRules.kt`: bank loading and points calculation.
- `transport/PartyAssetRoutes.kt`: explicit network asset allowlist/MIME types.

The existing `transport/LocalPartyServer.kt` still owns the synchronized server, room state, authentication, timers and message dispatch. No transport protocol changes or game data changes. Further extraction of individual round state and handlers can be tested against the existing integration tests.


## Phase 6 — Release and local content protection

The release optimization scope now includes application-owned Kotlin code, with explicit WebView and Cast boundaries and stable enum names for saved identities. The protected-release QA workflow builds an unsigned release, checks actual mapping and required runtime assets, and compiles the Android encryption instrumentation test. Imported JSON content packs use device-bound authenticated encryption and migrate older local packs atomically. See [release protection](RELEASE_PROTECTION.md). Existing game saves, packaged web assets and repository visibility are unchanged.

## Phase 7 — Independent presentation content sections

One device-encrypted atomic store merges validated theme, profile and artwork sections. Importing a seasonal theme preserves profiles and other artwork; profile fields and existing artwork IDs are updated independently. The home screen can reset each section. New artwork entries support existing building district details, marketplace equipment previews and stage backgrounds. They do not replace meshes, add playable entities, or affect economics and saves. The combined content budget remains 5 MiB.

## Phase 8 — Saved theme library and model preflight

Up to 12 themes share the existing encrypted, bounded presentation store; activate, deactivate or delete independently without modifying profiles or artwork. Older single-theme files stay readable and normalize on update. The 3D model authoring folders and offline GLB preflight stage test copies only. No untrusted models are loaded by the runtime.

## Phase 9 — Local 3D model preview library

`content/models/` maintains isolated, authenticated at-rest storage for one Building, Film set and Camera model each. A bounded CPU triangle reader projects wireframes in Compose; no untrusted GLB is passed to Filament, a WebView, the game engine or LAN transport. Imports update preview slots only, independent of theme/profile/artwork imports and all saves. Future live scene replacement requires explicit renderer and gameplay validation. Model source folders remain independent.

## Phase 10 — Live presentation adapter and public-state boundaries

Explicit opt-in validated model triangles feed the existing CPU campus/shooting scene renderer through `empire/studio/ImportedSceneGeometry.kt`, bounded at 1,200 triangles per category and fit into existing presentation envelopes. No new economic objects or game save fields. The native Filament prototype is unchanged. Codewords and trivia snapshot serialization is now in the independent game-rule modules; transport retains credential authorization, clocks and socket dispatch. Release verification rejects authoring/private asset leaks. Public browser-executable files are not encrypted.

## Phase 11 — Transport-independent multiplayer round state

`codewords/CodewordsRoundState.kt`, `trivia/TriviaRoundState.kt`, and `auction/AuctionLotState.kt` now own game board/lot and question transitions, reset, bid and deadline rules. `LocalPartyServer` authorizes requests and delegates actions under the existing synchronized room lock; player connection state and settlement stay in transport. Unit tests exercise these state components without sockets. No game URLs, host credentials, public message keys or rules intentionally changed.

## Phase 12 — Game-owned player state

AuctionContestant owns budget, acquired contracts, submission and result ranking. TriviaScoreCard owns one response and accumulated score per player. CodewordsRoster owns names and roles. The shared transport stores socket/credential associations only and delegates game data operations under the existing lock. CI checks the engine components do not depend on Android or socket/server types. The Kotlin sources still build in one Android app; this is not a split APK or independent deployment.

## Phase 13 — compiled LAN game modules
```
engines/
  auction/    # Auction rules, lots, budget, settlement; JVM-only tests
  codewords/  # Board, clue, turn, roster, snapshot rules; JVM-only tests
  trivia/     # Question selection, scoring, round state; JVM-only tests
app/          # Shared Android UI, LAN server, network/TV, asset integration, Empire
````
Each engine is a Kotlin/JVM library targeting Java 11. They do not depend on Android, transport, or one another. Kotlin packages and public wire formats remain stable; app owns host authorization, threading and asset loading. Android provides org.json at runtime. For local JVM verification use `bash gradlew :engines:auction:test :engines:codewords:test :engines:trivia:test`; app integration and packaged-bank tests remain `:app:testDebugUnitTest`. These are build-time boundaries, not separate apps, dynamic downloads or encryption.

## Phase 14 — Empire independent JVM engines
```
engines/empire-finance/     # Loans, cash journal, taxes, currency, movie budget, difficulty
engines/empire-production/  # Game date, film schedule, resource bookings and delays
engines/empire-assets/      # Asset economy, rental, technology catalog, auctions/collateral
app/                        # Integrated career state, production settlement, UI, persistence, content
```
All three libraries retain the original Empire package and existing game/save representations. They have no Android, UI, network or sibling-module dependency. The app integrates them in one APK, keeping existing resource IDs and offline content. Finance uses compile-only JSON with Android providing runtime JSON; the other modules need no JSON dependency. Independent tests run via `:engines:empire-finance:test`, `:engines:empire-production:test`, `:engines:empire-assets:test`. Cross-module integration tests remain in app.
