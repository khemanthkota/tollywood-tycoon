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
  com/cinematycoonbid/game/             # Android WebView, hotspot, TV and LAN servers
  com/khemanthkota/tollywoodtycoon/     # App launcher and native Cinema Empire
    empire/                           # Native career, finance, casting, production, simulation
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
2. Group native Empire files by finance, production, casting, distribution, simulation, and UI. Keep package names until imports, tooling and persistence have been audited.
3. Split shared LAN transport from individual game engines and protocol tests without changing message formats.
4. Validate Android builds, hotspot, TV and standalone gameplay at each checkpoint. Only merge when approved.

## Independent local content packs (v1)

The `content/` native package validates and stores presentation-only JSON separately from game logic and saves. `content-packs/` contains the format and a starter seasonal theme. The launcher and Empire profile renderer consume presentation overlays keyed by existing enum IDs; the game engine continues to use original roster identities and economics. See [content packs](../content-packs/README.md) for scope and limits.

## Artwork organization

Existing character portraits, campus artwork, posters, production scenes, default launch artwork and studio GLB models are organized in category directories, with reserved folders for cameras, equipment, film-set assets, theaters, audio and animations. `app/src/main/artwork/catalog.json` records the existing assets. Seasonal content-pack folders are under `content-packs/themes/`. No new images or 3D models were created. Android resources are merged by Gradle, preserving their existing names; the only runtime change is the path to already existing GLB model files. See [artwork guide](../app/src/main/artwork/README.md).

## Phase 3 — Auction and shared party/TV pages

`scripts/auction/` and `styles/auction/` contain onboarding, single-device and LAN controllers, tutorial and visual rules. `styles/party/` contains lobby styles, and `scripts/tv/` and `styles/tv/` contain compatibility helpers, display and theme logic and TV layout. `images/auction/` and `images/shared/` hold eight byte-identical WebP images extracted from data URIs. Legacy page URLs and game rules are unchanged; the LAN server explicitly serves the required assets. Native engine splitting and release protections remain follow-up.
