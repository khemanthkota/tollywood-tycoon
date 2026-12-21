# Cinema Tycoon project structure

## Phase 1 — organized web assets
```
app/src/main/assets/
  *.html              # Stable game entry points (Auction, Codewords, Trivia, Party, TV)
  scripts/            # Shared rules, audio, credits, roster, party and TV controllers
  styles/             # Shared cinema theme and UI styles
  data/               # Trivia question banks
  studio3d/           # 3D models
app/src/main/java/
  com/cinematycoonbid/game/             # Android WebView, hotspot, TV and LAN servers
  com/khemanthkota/tollywoodtycoon/     # App launcher and native Cinema Empire
    empire/                           # Native career, finance, casting, production, simulation
app/src/main/res/                     # Android images, icons and UI resources
app/src/test/                         # Native unit tests
multiplayer/                          # Optional Node server and browser tests
trivia/                               # Question generation and validation tools
scripts/                              # Project-level QA scripts (not packaged web scripts)
tools/                                # Resource generators
docs/                                 # Architecture and testing notes
```

Keep HTML entry URLs at the asset root so existing WebView navigation, QR codes and TV bookmarks work. The LAN server explicitly allows both legacy script/style URLs and their new organized paths; it does not expose arbitrary files or question banks. Data files remain byte-identical. No game rules or saved-game identifiers change in phase 1.

## Follow-up phases
1. Extract large inline HTML scripts/styles into per-game controller, state, and presentation files, one game at a time, with browser regression tests.
2. Group native Empire files by finance, production, casting, distribution, simulation, and UI. Keep package names until imports, tooling and persistence have been audited.
3. Split shared LAN transport from individual game engines and protocol tests without changing message formats.
4. Validate Android builds, hotspot, TV and standalone gameplay at each checkpoint. Only merge when approved.
