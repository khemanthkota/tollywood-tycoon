## Cinema Mystery: single player and home screen card (unmerged)

Branch `feature/cinema-mystery`, not on the live test server. A Cinema Mystery card on the home screen opens all ten stories against 4 to 9 computer players, offline. See [docs/CINEMA-MYSTERY.md](docs/CINEMA-MYSTERY.md).

- Passed: 1,800 simulated games in the tests, a check that honest computer players cannot see secrets, all ten stories played in phone-sized browsers, including leaving and continuing.
- Seen on the owner's phone: the home card is right; the story picture was hidden by the app's color theme, fixed since. Not done: a real beginner, and the fix on a real phone. Honest players win between about 35% and 100% of simulated games, depending on the story; The Palace Oath on Hard with 9 others is very hard (about 17%).

## Cinema Mystery: all ten stories

Branch `feature/cinema-mystery`, also on `feature/online-party` and its live test server. Ten stories with ten different sets of rules and ten scenarios each, original art, Telugu lines, awards and posters. See [docs/CINEMA-MYSTERY.md](docs/CINEMA-MYSTERY.md).

- Passed: all ten played in browsers by six phones and a TV on the Wi-Fi server and an online server; 1,350 simulated games of the nine new ones in the tests; every story is solvable from its true clues; 6,812 drawn screens up to 20 players.
- Not done: real people, phones and TVs. Difficulty of the nine new stories is a first guess. On a small phone, some screens need up to about three screens of scrolling. A native speaker should check the Telugu lines.

## Cinema Mystery: film titles, suspense, spoken lines, prizes and poster (unmerged)

Branch `feature/cinema-mystery`, after the merge into `feature/online-party`.

- TV: film titles with the players as the cast, votes shown one at a time, drum roll, big words with an original Telugu line and English below, then prizes and the clues in turn. Sounds are made in the browser and need one button press on the TV; the host menu can switch them off.
- Phone: short buzz at big moments, waits for the drum roll, prizes, and a poster to share. `sharePoster` in the app; the share list or press-and-hold in a browser.
- Votes stay secret: only totals are shown, and no prize says how anybody voted.
- New permission: `VIBRATE` (no question to the player).
- Checks: 2,198 drawn screens, complete parties on both servers. Not tried: a real TV's sound, a real phone's buzz and share list. The Telugu lines need a check by a native speaker.

## Host menu on the TV, side join code, settings per game, host takeover (unmerged)

Branch `feature/cinema-mystery`.

- **TV:** a join code stays at the side in every game. 🎮 Host menu changes games, settings and rounds with arrow keys and OK. The TV shows a number and the host phone allows it once. The host phone must stay on, because it still runs the game page. Not on Google Cast or the read-only fallback.
- **Settings:** each game shows only its own, as buttons.
- **Late guests** can join a running auction with a full budget, until the movie stage.
- **Host lost:** online, any player can become the host after 15 seconds; the first host returns as a player with the same score. On Wi-Fi the host phone is the server, so nobody can take over; Resume party brings the party back.
- Checks: `scripts/tv-remote-e2e.cjs wifi|online`, `scripts/tv-side-layout.cjs` (60 TV screens), room and Android tests. No physical TV or phone yet.

## Cinema Mystery (unmerged)

Branch `feature/cinema-mystery`, on top of `feature/online-party`. One playable story, The Silent Mirror: 10 scenarios, 86 clue texts, Quick and Classic, three difficulties, 5 to 20 players. The other nine stories are not built and not shown. Details: [docs/CINEMA-MYSTERY.md](docs/CINEMA-MYSTERY.md).

- Passed: complete browser parties on the real Wi-Fi server and a local online server (six phones and a TV; tie, runoff, right and wrong votes, ghost hint, fake card, pause, reloads, Trivia and back). 1,202 drawn screens for 6, 12 and 20 players on four TV sizes and two small phones. Web, online server and Android unit tests, except `TriviaSelectorTest`, which needs generated data.
- Not done: any physical phone or TV, Google Cast, the live online test server, balance with real people.

## Online multiplayer (unmerged, test server live)

Branch `feature/online-party`. The percentage is the share of the listed checks that have passed, not a guess about effort.

| Phase | Done | Evidence | Still open |
|---|---|---|---|
| 1. Online Trivia connection | 95% | Passed on the live HTTPS test server and locally | Phones on Wi-Fi and mobile data |
| 2. All party games online | 90% | 40 random parties (9,332 steps) matched the Android server. 2, 5, 10 and 20 players finished all three games in separate rooms at once | Phones in different networks |
| 3. Android and TV | 70% | Offline / Wi-Fi / Online menu, online TV page and Cast code. Wi-Fi party test passed again | Real phone, real TV, online Cast |
| 4. Hosting and privacy | 80% | Test server live on the owner's free plan, usage estimate, privacy text, private-repository plan | Real usage numbers, production server, private repository |
| 5. Testing and delivery | 85% | `Online party live check` played all three games with a host, two guests and a TV on the live server at `161e26c` | Physical checks |

Builds: Hotspot party QA and the Trivia release candidate passed on `cfa892e` (QA APK `Cinema-Online-QA-cfa892e.apk`, run `52146210809`). The emulator tests passed on `350e465`, whose app code is the same. Protected release QA on `350e465` passed on a rerun after a download outage. Draft PR #66.

Known limits: the new Android menu has not been looked at on a screen yet. `TriviaSelectorTest` needs generated data and fails only outside the GitHub build.

Bug check on 2026-12-27, up to `62ef990`: about 9,000 random taps on the one-phone pages at four screen sizes, and five random online parties with refreshes and two server crashes each, found no page error, overflow or stuck screen. Reading the code found and fixed: endless Google Cast reconnects after an online party, a wrong message when leaving an online party, frozen second tabs, and five Trivia questions that contained their answer. All workflows passed on `3f084b4`; on `62ef990` all but the emulator tests had finished and passed.

Fixed afterwards: late guests keep their auction seat on Wi-Fi too, a locked online party asks for the seat's own credential instead of a name, and a Codewords captain sees the board above the clue box. Open: 2,924 Trivia questions have no checked source.

## Cinema Tycoon Bid 1.2.5 (17)

- Closed testing – Alpha candidate on `fix/party-auction-matches-app`. R8 remains off. Release checks, signing, Play verification and owner rollout approval are pending.

## Release crash fix 1.2.4 (unmerged)
- 1.2.3 (15) crashed on the owner's phone with `IllegalAccessError` caused by R8 `packageScope`. R8 is off in 1.2.4 (16). Branch `fix/release-crash-1.2.4`, PR #61, stacked on #60.
- On `1cab6cb`: 97 of 97 Android 15 emulator tests passed (debug build). The release build opened the menu, Cinema Empire and five web pages without a crash. Hotspot QA and the release candidate build passed. Pending: signed bundle on a real phone, and an existing career. No merge or publication.

## Party restart, save recovery and privacy wording (unmerged)
- The party server uses a new WebSocket server for each start, so a busy port or a stopped party no longer blocks later attempts until the app restarts; its timer ends with the party. A failed Cinema Empire save restores the last good career in memory instead of blocking later saves. The privacy page now explains the location and nearby-device permissions used for wireless display search. Branch `fix/party-save-privacy`, stacked on `feature/player-photos`. See the pull request for test results. No merge or publication.

## Player photos for Cinema Empire (unmerged)
- Players can choose their own picture for an actor, actress or director from the Profile screen, after a warning. A small encrypted copy stays in private, never-backed-up storage. It appears in casting, production and the premiere poster; imported pack portraits now appear on the poster too. No new permission, artwork, save or economy change. Branch `feature/player-photos`, stacked on `feature/trivia-category-quality`. See the pull request for test results; physical-phone checks are pending. No merge or publication.

## Trivia category restructuring (unmerged)
- Trivia uses ten category files with one question from each per round, shared selection rules in Kotlin and JavaScript, and history kept across restarts. The 18,000 unverified drafts and previous banks moved to `trivia/archive`. Version 1.2.3 (15) proposed.
- Node 84/84, trivia engine 15/15 and party server 22/22 passed locally; 14,000 simulated rounds had no rule violations. Gradle build, device tests, protected-release QA and physical-phone checks are pending. 2,928 questions still need a source. Details: [TRIVIA_EXECUTION_STATUS.md](TRIVIA_EXECUTION_STATUS.md). No merge or publication.

## Film City surface blackout remediation candidate (unmerged)
- Replaced sampled-image materials in procedural districts/interiors with CPU-baked vertex-color modulation. The installed atlas supplies a 4×4 grid with each grayscale multiplier bounded to 0.72–1.0. A shared subdivided cube and per-tile COLOR_0 accessor preserve the base material hue without embedded PNGs, UVs, mipmaps or GPU image sampling. Plain geometry remains unchanged. This is coarse baked color detail, not full-resolution texture mapping; the precise cause of the prior black sampled surfaces remains unconfirmed.
- Surface detail is opt-in with a fresh setting, retains the plain retry, and is named accurately in the UI. Bundled models and installed artwork inventory remain unchanged (4,605,868 bytes). Runtime cache stays at 768 KiB; no economy, ownership or save changes.
- Replaced texture structure checks with bounded vertex color, buffer alignment, material/triangle budget and plain fallback checks. Device QA captures plain/detail with matching daylight camera and controls hidden, comparing lit non-sky pixels for severe darkening (more than 12% dropping under 45% of reference luminance fails). This supplements, not replaces, visual screenshot and physical GPU review.
- Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Previous containment checkpoint 94ae721 passed Hotspot QA (51246694227) and Protected release QA (51246694178); Device QA (51246694244) was still in progress. New Android compilation, visual comparison, and phone performance remain pending. Do not claim the visual issue fixed until rendered evidence passes. No merge or publication.

## Film City visual QA — texture preview containment (unmerged)
- Reviewed six screenshots from successful device run 51208050723 (artifact 17611467804). Backlot daylight/golden/night and bundled Soundstage/Editing render visibly distinct scenes. The textured Finishing district daylight screenshot shows nearly black roof/wall surfaces despite colored trim and windows. This is an unresolved visual defect, not a failing structural test or a confirmed root cause. Night backlot is also dark; physical-phone readability and visual quality remain open.
- Procedural texture mode is now explicitly labeled Texture preview and defaults off using a new preference key (intentionally disregards prior texture selection). Plain geometry remains available; users can opt in to the experimental mode and retry plain if needed. Added an equivalent plain Finishing district device capture for side-by-side diagnosis and an explicit visual release gate. No new assets or changes to engine behavior.
- Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. New Android runs and a comparison of actual plain/textured screenshots are pending; this is a containment measure, not a confirmed texture-rendering fix. No merge or publication.

## Film City camera transitions and idle rendering checkpoint (unmerged)
- Camera orbit buttons now ease pixel-space displacement at the selected frame rate, snap the remaining pixel without overshoot, and apply immediately when reduced motion is enabled. Direct gestures still cancel queued button movement. Preset changes and resets retain the native viewer rebuild (not a continuous 3D camera flight); a 220 ms reveal masks incomplete frames and is disabled with reduced motion.
- Still scenes automatically limit render attempts to 30 fps after settling, even if the selected maximum is 60. Loading, animated scenes, camera input, lighting/shadow changes and motion-mode changes restore the requested cap. The choice remains persistent; renderer logs show the effective target and reset timing samples when it changes. No new artwork or engine/save changes.
- Added JVM checks for orbit convergence at 30/60/120 Hz, direction, snapping, and adaptive frame-cap selection. Extended the release QA checklist for transitions and static-scene pacing. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Previous architecture/lighting checkpoint 9a4320ac passed Hotspot QA (51208050668), Protected release QA (51208050725) and Device QA (51208050723); its device evidence artifact is available (17611467804). New Android compile/device tests, visual quality review and physical-phone performance remain pending. No merge or publication.

## Film City architecture and cinematic lighting checkpoint (unmerged)
- All 20 buildings across the three procedural districts now have varied facade palettes, metallic rooftop ventilation units and emissive entrance fixtures. Building picking continues to use existing craft prefixes. Every one of the 27 procedural interiors adds two high-mounted practical light fixtures and upper wall trim without enclosing the open room or intercepting equipment detail taps.
- Golden-hour key light now contrasts with cooler ambient fill; interior key direction is world-space front-side lighting rather than the exterior sun direction. Night interiors use a warm practical-key/cool-fill combination while outdoor night remains blue. Fixtures use emissive surface materials, not volumetric glows or extra shadow-casting light sources. The two bundled interiors and bundled backlot retain their original geometry; lighting refinements apply to them too. No changes to gameplay, economy, saves or packaged artwork (4,605,868 bytes).
- Expanded JVM checks for every generated district and interior: geometric budgets, facade diversity, material emissivity/metallicity, picking and front-facing lighting directions. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Prior crew/cart checkpoint bb5fd728 passed Hotspot QA (51198622727), Protected release QA (51198622751) and Device QA (51198622696). New JVM/Android rendering, screenshot comparison and physical phone visual/performance review remain pending. No merge or publication.

## Film City crew detail, utility carts and landscaping activity (unmerged)
- Expanded both procedural crew characters in each generated district from 15 to 18 articulated parts, adding hands and an identification badge with distinct skin, hair and trouser colors. These are stylized low-poly characters rather than photorealistic people.
- Added a small bidirectional electric equipment trolley in the avenue of each of the three generated districts. Its 13 components share a smooth 3.6-metre shuttle path; four cylindrical wheels and their contrasting hubs rotate in proportion to distance. No trolley crosses the pavement or changes gameplay, assets or ownership. Replaced block tree crowns with rounded canopies and subtle looping lateral sway. Existing reduced-motion logic freezes all new activity.
- Extended animation structure tests to check crew counts, cart translation synchronization, wheel rolling, lane bounds, foliage movement and loop closure. Existing static geometry budgets and named building picking checks remain in place. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed; no new packaged artwork (4,605,868 bytes).
- Previous 30/60 fps checkpoint f01c1a6 passed Hotspot QA (51185703088), Protected release QA (51185703068) and Device QA (51185702980). New Kotlin compilation/device rendering and physical phone visual/performance measurements remain pending. Bundled backlot scenes are unchanged. No merge or publication.

## Film City frame pacing and animation refinement (unmerged)
- Added a persistent Up to 30/60 fps control in the immersive viewer; Economy campus quality defaults to 30, other presets to 60. Phase-based vsync pacing limits render attempts without rebuilding the scene, requesting a display refresh mode or slowing animation time. Reduced-motion poses and shadow state are no longer reapplied every frame after loading; hidden scenes reset pacing and performance sampling.
- Doubled generated ambient clip sampling from 17 to 33 keyframes over four seconds, preserving playback duration, loop closure and equipment activity. Articulated crew ease into/out of path reversals with reduced gait swing at the endpoints; the motion remains stylized rather than motion capture. No new packaged art, economy or save changes.
- Added unit tests for 30/60 fps pacing on simulated 60/90/120 Hz displays, jitter, rate switching and pause recovery; extended Android regression to toggle the cap without scene reload. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Previous textured-model commit 3cdb424 passed Hotspot QA (51182868077), Protected release QA (51182868267), and Device QA (51182868071). New Kotlin compilation/device tests, visual review and physical-phone frame delivery, battery and thermal measurements are pending. The caps are targets, not guaranteed measured FPS. No merge or publication.

## Film City textured surfaces and bounded model cache checkpoint (unmerged)
- Reused the installed campus material atlas to produce compact, repeatable 128-pixel grayscale detail tiles for grass, roads, walls, roofs and floors. Procedural GLBs now support embedded PNG images and shared UV accessors, preserving their existing base colors and named pickable parts. The three generated districts and 27 generated interiors use this option; bundled backlot, soundstage and editing assets are unchanged.
- Added a persistent Textures on/off chip (defaults off when campus quality is Economy), plus Retry without textures when rendering fails. Changing this option reloads the scene. A 768 KiB byte-weighted LRU cache retains recently generated model bytes only, not native rendering objects or activity references. Atlas tiles are reused. No additional packaged artwork (inventory remains 4,605,868 bytes), ownership, finance or save changes. These are existing atlas-based surface details, not newly captured photorealistic textures.
- Added unit checks for embedded image alignment and bytes, UV mapping, plain-model compatibility, byte budget and LRU eviction; extended device scenario to load, toggle and capture textured district scenes. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Prior articulated crew commit 916b644 passed all three hosted workflows; new Kotlin and texture rendering verification, visual review and physical phone performance measurements pending. No merge or publication.

## Film City articulated crew and rounded equipment checkpoint (unmerged)
- Replaced the previous seven block-shaped sliding crew pieces with 15 rounded articulated pieces per person. The procedural gait includes opposing arm and leg swing, knee bend, hip-height adjustment, pavement clearance, and looping translation/rotation tracks sampled 17 times across four seconds. Two crew per generated district retain the existing routes; reduced motion still freezes their pose. This is a stylized articulated approximation, not a skinned photorealistic character or motion-capture walk.
- Shared smooth-normal ellipsoid and cylindrical geometry now shapes camera lenses, speaker drivers, microphones and wheels. All 27 generated rooms have thin floor joints and baseboards; the new detail uses geometry/materials, not photographic textures. Named equipment and ownership routing are preserved. No packaged assets added (inventory remains 4,605,868 bytes), and no change to game economy or saves.
- Expanded JVM coverage for geometry budgets, curved mesh shape, normalized rotational keyframes, finite values, loop closure, pavement clearance and unique animation channels; device scenario captures the animated finishing district. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Prior compact UI and camera-reset commits 61b60b0 and 19aa790 passed every hosted workflow. New Kotlin compilation, renderer animation/appearance and physical device performance tests pending; no merge or publication.

## Camera reset device regression follow-up (unmerged)
- Device run 51122989484 on camera checkpoint 53f9eb3 completed with one failed test: Overview was not displayed after camera reset. The compact overlay checkpoint 61b60b0 separates the camera controls from the management panel and adds non-overlap assertions. Its follow-up explicitly scrolls to the tagged camera control after close-up and reset, asserting both its visible state and correct selected label. The failure is not considered resolved until hosted device tests pass.
- Earlier camera Hotspot dependency failure was retried; previous animation checkpoint passed all workflows. No game engine change or release.

## Film City compact controls and release QA checkpoint (unmerged)
- Reorganized the immersive overlay into separate top, camera and bottom regions. The management panel is limited to 43% of available height and scrolls when needed; camera buttons scroll in the remaining center region. District, lighting and utility rows remain horizontally scrollable. Shorter header and persistent Close free more space on small screens.
- Added Hide/Show for a clear 3D view without destroying the loaded model, camera or selected lighting. All original management, facility search, performance and shadow controls remain accessible when the overlay is restored.
- Expanded device regression to hide/show controls, verify renderer readiness and nonoverlapping camera/management regions, and capture a clear-view screenshot. Added [Film City release QA checklist](docs/FILM-CITY-RELEASE-QA.md) with compact/landscape/font-scale, offline, lifecycle, performance, ownership and save cases; wider release gates remain independently required.
- Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Earlier animation commit 5187723 passed all three hosted QA workflows. Camera commit 53f9eb3 passed Protected release QA, had device testing in progress, and Hotspot QA failed a Kotlin Compose plugin resolution; the failed workflow was retried. Current Android compile/device and physical layout verification pending. No merge or publication.

## Film City camera and material polish checkpoint (unmerged)
- Added Overview, Low angle and Close-up camera presets across all districts and rooms, left/right camera rotation controls, frame-rate-independent eased zoom, reduced-motion instant zoom, and reset to the overview. Camera presets intentionally rebuild the local viewer to establish the requested home pose; rotation and zoom do not rebuild it. A multi-touch gesture no longer selects a building or equipment on release.
- Added physically based finish variants to procedural GLBs: matte surfaces, smoother glass/mirrors, metallic stands/rails and restrained emissive screens and lamp housings. Meshes remain shared by color and finish. These are stylized surfaces, not new photo-textured assets or actual additional light sources. Existing art inventory stays 4,605,868 bytes. No gameplay or save-format changes.
- Added JVM checks for camera pose separation, zoom convergence/reduced motion and material properties; extended the device test for rotation, close-up and overview reset. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Previous animation commit 5187723 passed Hotspot and Protected release QA; device validation was still running. New Android compile/device tests, physical phone camera feel and visual quality review pending. No merge or publication.

## Film City environment and ambient animation checkpoint (unmerged)
- Expanded the creative, technical and finishing district geometry with facade cornices, plinths, door frames, window mullions and sills, sidewalks, curbs and lamp geometry. The original craft building picking prefixes and layouts remain intact.
- Added two lightweight stylized moving crew silhouettes to each generated district, and looping fader/waveform/scope movements to the recording, lighting, production sound, sound design and color grading rooms. The procedural GLB builder can emit embedded glTF animation channels while keeping a static geometry variant for validation. Existing renderer motion reduction freezes activity; no gameplay, ownership, economy or save changes. No new packaged artwork files (4,605,868 bytes).
- Added checks for animated GLB buffers, loop closure, node references and model size; the device scenario now verifies animation clips load in the finishing district and production sound room. Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Lighting commit 36450ab passed Hotspot and Protected release QA; its device workflow was in progress. New Android compile, rendering/picking, animation visual quality and physical performance pending. No merge or publication.

## Immersive Film City lighting checkpoint (unmerged)
- Added live Daylight, Golden hour and Night modes across all four immersive districts and all 29 rooms. Each profile sets its own sky color, key light color/direction/intensity and ambient light, with a brighter night interior fill for readability. Changes keep the same scene, camera and selection and release replaced renderer lighting resources.
- The career map and immersive viewer share the selected lighting mode, including direct room entry and returning to the map. Standalone sandbox/map and standalone immersive previews retain local selection. Shadow controls remain independent; no economic, career, asset ownership or save-format changes.
- Added unit assertions for color, light energy, directions and nighttime interior fill; device coverage for applied renderer presets, retained night lighting on entering a room, and shared map selection. The device scenario captures golden-hour and night screenshots. No additional artwork files; existing inventory remains 4,605,868 bytes.
- Local architecture/artwork checks, eight Python tests and all 47 multiplayer tests passed. Prior 29-room commit 4cc06f5 passed all three hosted workflows after retrying a transient Gradle Compose plugin download failure. New Android compile, renderer output, screenshots and physical performance pending; no merge or publication.

## Interactive Film City checkpoint — all 29 craft interiors (unmerged)
- Added the seven remaining dedicated procedural interiors: Production Sound, Sound Design, Dubbing, Color Grading, Publicity, Hair Styling and Vocal Recording. Each has distinct named equipment and informational tap details. All 29 crafts now have a corresponding immersive interior, grouped across four selectable 3D districts.
- The fourth district uses seven pickable buildings and horizontally scrollable district controls. Existing owned-campus entry and craft management routing cover all 29; unbuilt plots still open management. No ownership, economy, production or save changes; no new packaged art files.
- Expanded JVM coverage for all craft mappings, all generated room geometry, the seven new equipment labels and building picking; expanded device scenario to navigate the new district. Artwork inventory remains 4,605,868 bytes, under 5 MB.
- Local layout, artwork and engine boundary checks, eight Python tests and 47 multiplayer tests passed. Previous technical district checkpoint 7915f365 passed Hotspot and Protected release QA; its device workflow remains in progress. New Android compilation, visual rendering and physical device performance verification pending. No merge or publication.

## Interactive Film City checkpoint — technical district (unmerged)
- Added seven dedicated procedural 3D interiors and their selectable buildings: Art Design Studio, Location Office, Stunt Training Gym, Choreography Studio, Props Workshop, Practical Effects Lab and Transport Garage. Each has distinct named equipment, informational inspection details and a direct route to its existing craft-management controls. Twenty-two of the 29 crafts now have interiors; the remaining seven stay accessible through the management directory.
- Generalized district navigation to Backlot, Creative and Technical. The new seven-building campus uses two rows and shared color/mesh resources; existing owned-map entry automatically supports all seven new rooms. No game economics, ownership or save changes.
- Added JVM coverage for new scene geometry, seven-building picking, detail labels and navigation; expanded hosted device scenario with technical district entry and return. Existing artwork and model inventory remains 4,605,868 bytes, under 5 MB.
- Local architecture/artwork checks, eight Python tests and 47 multiplayer tests passed. Creative district commit 2064eb3 and unified campus commit eaaab29 passed all three hosted QA workflows. New Android build, rendering, picking and physical performance validation pending. No merge or publication.

## Unified campus navigation checkpoint — direct entry from owned facilities (unmerged)
- Linked the career's existing 29-plot Film City map to its immersive 3D room system. Tapping an owned building with one of the 15 implemented interiors opens that exact room directly; the clock pauses just as it does for craft management. The focused-facility action row offers both Enter 3D and Manage. Close returns to the existing campus; Manage routes to the original facility controls.
- Unbuilt plots, owned crafts without an implemented interior, and sandbox plot placement retain their original management behavior. The independent 3D preview still allows visiting unowned rooms. No ownership, purchasing, sourcing, save, cost or entitlement changes.
- Added JVM routing coverage for every available interior and the unowned/unsupported/placement fallbacks, Compose coverage for direct map touch and focused actions, and device coverage for opening the 3D viewer at a specific owned room.
- Architecture/artwork checks, eight Python tests and all 47 multiplayer tests passed locally. Previous creative-district Android workflows were in progress at this checkpoint; the prior nine-room build passed all four. New hosted Android verification and physical map/3D testing remain pending. No main merge or publication.

## Interactive Film City checkpoint — separate creative district (unmerged)
- Added a second navigable 3D district with six selectable buildings and distinct offline interiors: Script Studio, Director Suite, Casting Studio, Rehearsal Stage, Lighting Workshop and Makeup Salon. Each routes to the corresponding existing craft and shows informational equipment details. Fifteen of the 29 crafts now have dedicated 3D previews; the other 14 remain accessible via the existing management directory.
- Backlot/Creative filters keep each district compact on a phone; room cards match the new buildings' roof colors. Returning from a room restores its own district, while directory search spans both. No changes to facility ownership, production costs, career progression or save data.
- Generated models reuse a cube mesh/material per color while retaining separate named pickable nodes, so the new district and interiors add no packaged GLB files. The existing artwork/model inventory remains 4,605,868 bytes, below 5 MB. Added JVM geometry, per-district routing, search and detail assertions; expanded device test with district switching and room management.
- Local architecture/artwork checks, eight Python tests and all 47 multiplayer tests passed. Previous nine-room commit caab6b3 passed all four hosted workflows, including device tests. New Kotlin build, runtime rendering/picking and physical phone performance remain pending. No main merge or publication.

## Visual and interactive 3D checkpoint — nine-room campus and facility finder (unmerged)
- Added selectable Camera Depot, Production Office, Set Workshop and Distribution Office buildings, with a second avenue and distinct original roof signs, loading bays, glass windows and release marquee. Each opens a new offline procedural room with named equipment and informational tap details, then routes management to the corresponding existing craft. The campus now has nine immersive room previews, not 29 unique interiors.
- The 3D facility directory now searches all 29 crafts and room names, optionally filters to the nine 3D previews, and clearly distinguishes entering an interior from managing another craft. Existing asset ownership, sourcing, finances and saves remain untouched.
- Regenerated only the backlot GLB; locally rendered and visually checked the expanded lot. All 96 categorized artwork/model files total 4,605,868 bytes, below 5 MB. Added GLB checks for nine selectable buildings, JVM navigation/geometry/search assertions and a device search-to-workshop navigation regression.
- Local architecture/artwork checks, eight Python tests and all 47 multiplayer tests passed. Previous five-building checkpoint 7edcb98 passed Hotspot, Protected release and browser QA; its device test was still running when this checkpoint was prepared. New Android and physical graphics/performance validation remains pending. No main merge or publication.

## Visual and interactive 3D checkpoint — five-building backlot (unmerged)
- Expanded the offline Filament backlot from two selectable buildings to five: Soundstage, Editing, Recording, Wardrobe and Effects. Added distinct facades, roof signs, entry paths and named pickable meshes. Each routes to its existing room preview and the corresponding craft management callback; the game still manages all craft ownership independently.
- Improved room discovery instructions and clarified the difference between active rented/unowned facilities and owned facilities. A slightly wider opening orbit accommodates the expanded lot. Existing rooms, simulation, economy and save format remain unchanged.
- Original GLB regenerated in Blender and inspected with a local render; only the backlot model changed. All 96 categorized artwork/model files total 4,454,816 bytes (below 5 MB). Added automated pickable-node/offline-artwork checks, JVM route checks and device test navigation through all five rooms.
- Local architecture checks, artwork checks, 8 Python unit tests and 47 Node tests passed. Previous OTT confirmation commit f135083 passed all three hosted QA workflows. New Android build, runtime picking/graphics performance and physical device verification remain pending; no main merge or publication.

## Release polish checkpoint — OTT signing confirmation (unmerged)
- The approved production rail and side panel are unchanged. Accept now shows a confirmation with the selected buyer, exact guaranteed amount, theatrical/streaming terms, payment timing and any conditional bonus before committing rights. Cancel does not sign; changing a quote or its open/expired status dismisses stale confirmation. Existing save-time identity and expiry guards remain in force.
- Clarified that theatrical payment follows the negotiated window, rather than always 28 days. No pricing, settlement or clock rules changed.
- Added a device regression for cancel, changed quote, explicit signing and expiry during confirmation. Previous asset artwork commit b8d53de passed Hotspot Party QA, Protected release QA and Cinema Empire device tests. New hosted Android/device validation and physical review pending. No main merge or publication.

## Release graphics checkpoint — asset category illustrations (unmerged)
- Added 16 original category illustrations for all technology families and theaters, replacing generic stage art in the equipment and theater markets. Imported asset-specific artwork remains preferred; built-in art remains labeled as an illustration, not a depiction of an exact model.
- Categorized assets remain separate from source and engine modules: cameras, buildings, film-set designs, equipment and theaters. 256×256 WebP files add 181,544 bytes; total categorized artwork remains under the 5 MB cap.
- Added a JVM regression for distinct and complete family coverage and safe fallback. No changes to game economics, save format or asset eligibility.
- Prior casting and Film City checkpoint passed Hotspot and protected release QA; device workflow was still running at this checkpoint. New Android build/device checks and physical phone profiling remain pending. No main merge or Play publication.

## Release polish checkpoint — casting and interactive Film City (unmerged)
- Casting search now supports sorting by current quoted fee or name and filtering by published genre specialty, while preserving availability/booking ordering and all selection gates. Supporting-role fee sorting uses actual supporting quotes. Cards adapt to narrow dialogs and show age-appropriate existing portraits; historic rosters are explicitly browse-only.
- The interactive Film City finder filters owned, actively used, or unbuilt craft facilities and can center the actual world-space camera on a searched facility without changing ownership. A highlighted plot and Manage action route to the existing craft management. Placement mode retains its existing behavior. Offline Filament preview exposes every existing room in a swipeable row rather than just two rooms; no additional 3D models or economy systems.
- Stage artwork remains the approved artwork with a lighter hero overlay; phase progress animates only when reduced motion is disabled. No additional image bytes, no game mechanics changes.
- Added quote-ordering JVM regression and focus/management device coverage. Prior Career/Premiere build passed Hotspot, protected release and device tests at beac9bc. New validation and physical phone/3D profiling pending. No main merge or Play publication.

## Visual presentation phase 3 — Career and Premiere (unmerged)
- Career portfolio has an illustrated premiere banner. Movie Library adds a horizontally browsable recent film archive using existing artwork; every selectable tile opens the exact film's performance report. Older titles remain reachable through existing library pagination/filters.
- Featured film and premiere/film financial reports show a cumulative opening-week line chart sourced exclusively from reconciled recorded daily collections. The chart starts at zero and ends at the last settled day (at most day 7). No hypothetical future collections or legacy partial series are graphed. Theatrical gross and recognized rights are kept separate from profit, and post-release OTT action is emphasized when the negotiation round opens.
- Premiere report keeps Continue and Open movie library visible below scrollable results, with existing figures, settlement and verdict rules intact. Awards and previous navigation remain unchanged. Existing artwork reused rather than generating new posters.
- Added device regressions for partial/legacy chart data, exact archive selection, and long premiere-report action visibility. Prior shortcut workflows running at checkpoint; new validation and physical visual review pending. No merge or release.

## Production shortcut rail — approved layout (unmerged)
- Active production has four narrow interactive shortcuts beside the existing stage artwork: OTT, Release, Crew and Details. Horizontal production timeline and demand indicators unchanged. Prior theme and bottom navigation retained.
- OTT opens a right-side modal with actual persisted open-offer count, selectable text-based quotes, expiry/closed state, and existing negotiation terms/counter/accept/reject actions. Opening the panel uses the existing offer-generation condition; selection itself never signs or changes terms. Previous post-release rights and payment locations unchanged.
- Crew and Release panels preview status and lead to existing sourcing and release-calendar controls; original release stage gate preserved. Film details show the existing budget/story agreement information. Existing asset/career screens and game engines unchanged.
- Added narrow-screen button/panel and offer selection regressions. Previous Market/Assets commit Hotspot, protected release and Cinema Empire device workflows all passed. New workflow validation and physical layout inspection pending; no merge or release.

## Visual presentation phase 2 — Market and Assets (unmerged)
- Market now opens with an illustrated banner and one-tap story rights access with actual rotating offer count and date. Story rows use existing setting artwork and show titles, writer, production scope and rights price beside compact thumbnails. Search, filters, buy/use/sell callbacks, availability and price calculation unchanged.
- Assets groups Equipment, Theaters and Relationships into browsable sections with live counts and a crafts shortcut. Recovery and booking-deadline entry default to equipment; all existing economic and eligibility rules remain. Theater and equipment listings use compact illustration cards; content-pack asset art takes precedence, and fallback stage artwork is explicitly illustrative, not a specific equipment model.
- Added asset navigation device regression. Visual phase 1 Hotspot QA (including actual socket reconnect) protected release QA, and device tests all passed. New CI and physical visual validation pending. No merge or release.

## Visual presentation phase 1 — studio, planning and active production (unmerged)
- Studio opens with existing Film City cover art, live cash, active project and credibility metrics, prominent Plan/Resume action, and a toggle for the actual interactive campus. The cover is illustrative, not a claim of building ownership. The existing campus controls and 3D preview are retained.
- Active production uses existing stage-specific cinematic artwork as its overview, with a dedicated live-set inspection entry. Existing simulation, controls, stage readiness and booking calculations remain intact. Cast and director now have swipeable portrait cards with roles and primary strengths instead of a text-only row; planning cast/director tiles show selected portraits. Missing portraits use the established fallback, no new talent profiles or asset packs.
- Added narrow-screen Studio action regression. Previous Hotspot QA failed one of 379 JVM tests at real-socket reconnect; device, protected and browser workflows passed. Kept the socket scenario required, matched the real browser reconnect request (includes member name), extended bounded wait and retained failed-test XML for diagnosis. This is a provisional test adjustment, not a confirmed connectivity fix. New CI and on-device visual review pending, no merge or release.

## Release readiness checkpoint — real multiplayer transport (unmerged)
- Added a JVM loopback integration test using the production NanoHTTPD and WebSocketServer listeners, with organizer, two members, TV and separate gameplay connections. Covers public HTTP routing, QR response, reconnect identity, host-only switching, all three shared party games, stale-round rejection, private state suppression and ending the shared room.
- Browser QA now also runs on multiplayer changes, including the TV lobby geometry check. The test uses local loopback, not physical Wi-Fi, hotspot, Android, iOS or Fire TV; those and the Play-signed upgrade remain release holds. New GitHub verification pending; no merge or publication.

## Release readiness checkpoint — automated gameplay evidence (unmerged)
- Source `aae3f4f` passed Hotspot Party QA (all engine and app JVM tests, multiplayer tests, architecture checks, verified debug APK), Protected release QA (optimized unsigned release and asset/mapping verification), and Cinema Empire device tests (75 tests, zero failed/errors/skipped). Market, talent and finance checkpoints also passed all three workflows.
- The full Android device workflow now requires XML evidence of eight named critical scenarios: first film through premiere, parked movie, original premise requirements, award progress, live ticket pricing, marketplace scrolling, prior-build migration, and sandbox stage persistence. Missing reports, skipped required cases or reported failures block QA; the focused prototype-only run does not claim full coverage. Six Python fixture tests validate the checker. Added a JVM last-day exhibition, cash reconciliation, career-award and save/reload regression.
- Physical Android/Fire TV, real LAN/hotspot pairing, Play-signed in-place upgrade, independent beginner playability and the owner's explicit release approval are still open. No merge or publication. New workflow validation pending.

## Completion checkpoint — career awards and progression (unmerged)
- Studio and Career now share a career achievement panel, with milestones, awards and genre mastery in separate sections. Awards derive from saved movie results, including profitable releases, blockbusters, quality recognition and genre specialization.
- Commercial awards exclude ongoing theatrical collections and use full movie cost including prepaid story rights. Cinematography and technical recognition reuse the existing asset eligibility requirements without changing the thresholds. No prize money, tax, revenue or save-format changes; progress reflects the current recorded results.
- Added JVM award/eligibility regression and narrow-screen Compose award card test. New CI and physical phone verification pending; no merge or release.

## Completion checkpoint — market competition and release strategy (unmerged)
- Talent/employee checkpoint passed all three GitHub workflows. Market outlook uses the active movie's actual timeline and appeal/genre, shows public/private screens, occupancy and which announced competitors affect its date. Stronger alternative dates rank by the existing screens × occupancy measure; forecasts are not guarantees.
- Named AI studio target days are explicitly indicative, separate from the announced competition calendar that drives screen capacity. Rival cards show real saved career releases, budgets, gross, net result and 90-day performance, not projected fictional results.
- Release calendar compares recommended and selected days against the earliest possible release, shows public/private screens and competitor screen requests, and corrects streaming-payment wording. No economic or settlement formulas changed. Industry news labels ongoing collections rather than giving an early verdict. Added JVM comparison/history/news tests and device market smoke; new hosted and physical device verification pending, no merge or release.

## Completion checkpoint — talent agreements and employee management (unmerged)
- All three CI workflows passed for the studio finance checkpoint. Department management now has a compact roster, wage/skill/reliability information, explicit training costs and dismissal confirmation. Hiring checks the added next-bill reserve in addition to the unchanged 20K CC recruitment fee. Transaction validation is centralized and respects existing unlock and idle-studio requirements.
- Signed talent agreements remain visible during production, with expiry, films remaining and paid signing fee. Searchable available talent, explicit confirmation, active versus expired/exhausted history and accurate premiere-based discount terms; no changes to contract prices or settlement.
- Craft staff shows permanent/temporary counts and combined base wages; prevents accidental dismissals. Added funding boundary and agreement-state tests plus device card regression. New CI and physical phone verification pending; no merge or release.

## Completion checkpoint — studio cash-flow dashboard (unmerged)
- Balance reconciles cash against active film, parked film and next scheduled bill reserves. Displays the full funding shortfall before the existing intermediate clamp, while spendable cash and purchase/Greenlight rules remain unchanged.
- Next bill includes salary/benefits, bank payment including overdue, studio and theater operations, tax and unpaid bills. Signed receipts due by the bill date have a separate conditional outlook (excludes uncertain future revenue/spending). Net worth includes only player-owned technology and current indexed theater exit values.
- Monthly/annual journal categories display received and paid separately rather than hiding offsetting cash movements. Added pure tests for exact deficit, due-date cutoff, category reconciliation and a narrow-screen Compose balance test.
- Previous theater and premiere workflows running at checkpoint; poster Hotspot and protected QA passed. New CI/physical verification pending; no merge or release.

## Completion checkpoint — theaters and live distribution management (unmerged)
- Circuit releases show the true public screen cap as a percentage, not an absolute screen count. Legacy releases retain their original requested-count controls. Latest settled day uses actual admissions ledger screens, tickets, shows and occupancy; before settlement or absent data, do not present forecasts as actuals.
- Movie library offers ticket-price selection for every active circuit release using existing price change API, and explains promotion availability and private screen adjustments. Past collections, prices and allocation formulas unchanged.
- Theater portfolio shows open/reserved/available screens, construction count, next scheduled bill, monthly operating commitment and opening time. Added a confirmation before sale/exit; existing exit price and capacity rules remain.
- Added pure delivery tests and narrow-screen action wiring test. Prior interactive set CI all passed; poster Hotspot and protected QA passed, device pending. New CI and physical verification pending. No merge or release.

## Completion checkpoint — premiere and theatrical result presentation (unmerged)
- Commercial verdict is prominent at the top of the final report, with a brief award icon animation only for hits and a static icon in reduced-motion mode. No premature hit/flop during a live theatrical run.
- Distinguish day-zero, opening-day, live collections and completed theatrical gross; show elapsed first-three-day and first-week gross only where actual settled history supports it. Legacy incomplete history is not treated as opening-day data. Recognized final revenue is labeled separately from cash.
- Removed duplicated cast credits under the new library posters. No economic, clock, or persistence changes. Added JVM period-collection tests and narrow-screen Compose opening/final report checks.
- Interactive set Hotspot and protected release QA passed; device checks still running. Prior poster CI and this update's CI/physical display verification pending. No merge or release.

## Completion checkpoint — credited film posters (unmerged)
- Premiere and library artwork reuses the existing story backdrop and actual credited lead profiles, with age-appropriate stored portraits selected for the film's release day. Lead names remain visible if artwork is unavailable, director credit is added, and old films without saved credits retain the original title/backdrop.
- Added a narrow-screen Compose regression for both credited and legacy posters. No new assets, cast selection, production economics or saved data changes. Poster styling is not yet validated on physical phones.
- Active production dashboard Hotspot QA, protected release and device tests passed. Interactive set visual polish checks still running at this checkpoint. New poster CI pending; no merge or release.

## Completion checkpoint — interactive production set visual polish (unmerged)
- Stage/genre-specific lighting palettes, world-space crew contact shadows, legible scene names, distinct comedy kitchen set, gentle builtin camera-head pan and editing/storyboard display activity. Imported set/camera meshes retain their precedence and fixed positions.
- Clock pause retains the preview animation phase; resume offsets the next cycle from that point. Reduced motion fixes the pose, and Economy quality uses simpler crew meshes and skips extra screen/rig animation. No strobing, new purchases or game-engine timing changes.
- Added bounded motion and palette JVM checks plus device inspection of all four stages, comedy variant, orbit controls and screenshots. No new photorealistic imported models or validated on-phone performance yet. Current and previous CI pending; no merge or release.

## Completion checkpoint — active production dashboard (unmerged)
- Unified timeline calculations for Produce, Studio and career portfolio, using the actual script workload, current game date, incident delays and booked release date. The release segment stays pending until settlement; 100% production is not a released film. Parked film forecasts are labeled as estimates if resumed.
- Produce shows the movie title and current stage first, a single overall bar, partial stage indicators, clearer stage days versus release countdown and revised forecast when delays push beyond booking. Removed the duplicate progress text. Existing interactive set, casting, budgets, release controls and clock remain.
- Added deterministic timeline tests for original workloads, delayed shoots, partial phases, bookings and delayed release; device smoke asserts new stage markers. This is a presentation refactor, not a production-clock or economic change. Prior physical-feedback Hotspot Android/unit QA passed; device and protected workflows still running when prepared. New CI and physical UI verification pending; no merge or release.

## Physical phone feedback checkpoint — marketplace, premiere and assets (unmerged)
- Owner screenshots show the story-rights dialog header occupying most of the list, generated theater IDs, and a day-zero cash result alongside an inconsistent streaming profit label. Replaced the fixed-height nested story list with a full-height scrollable marketplace and collapsible filters, keeping Close accessible. Added a Compose test proving the first story card is reachable with filters expanded.
- Premiere now displays actual cash received, full movie costs, and a separate result including recognized but unpaid rights. Pending OTT payment is labeled as not yet received; ongoing theatrical collections are not represented as the final verdict. Existing revenue and cost formulas unchanged.
- Generated theater IDs remain intact in saves but current portfolio entries display readable numbered labels (may renumber after sale). Preserved explicitly named halls. Asset purchase and sealed auction UI now use spendable cash rather than gross cash, with clear winning-bid explanation; no auction settlement formula changes.
- Screenshots confirm physical gameplay reached premiere, studio, assets and bidding dialogs; no complete real-device regression claim. New source requires hosted build and phone verification. No main merge or release.

## Completion checkpoint — visual original-story plan (unmerged)
- Previous economic audit [Hotspot QA](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50939902529) passed the 270 quote cases and nine lifecycle scenarios as part of the full JVM suite. Device and protected workflows still running at this checkpoint; no profitability target or balance change.
- Replaced the original-premise text block with a proportional prep/shoot/post timeline, cast/location/crew metrics, base cost and booked crew amounts, and expandable sets/stunts/VFX and required-craft details. Active films show their locked brief; cast planning shows only relevant performer counts. Timeline includes the director's prep-day adjustment, not future incident delays.
- Added a narrow-screen Compose regression with dynamic brief update and requirement expansion, and existing gameplay assertions. New visual checkpoint requires hosted validation; physical viewing and artwork remain open. No new assets, gameplay changes, main merge or release.

## Completion checkpoint — original production economic audit (unmerged)
- Added a deterministic 270-case quote audit across five primary genres, three scopes, three economic difficulties, two premise workloads and three quote dates, including an inflation-indexed five-year date. Verify crew, ensemble and operation invoice reconciliation, required crafts, zero story-rights fee, deficient-funding rejection and opening-capital feasibility.
- Added nine funded original-film lifecycle scenarios (each difficulty and scope) using actual Greenlight, event resolution, production-stage transitions, save/reload, premiere settlement and theatrical collection. Assert daily cash conservation, no duplicate settlement, itemized production cost and unchanged brief. Funded fixture intentionally isolates accounting from beginner affordability; no economic constants have been changed.
- Audit outputs describe profitability and feasibility, not a promised profit rate or a calibration result. Current and prior genre-blend hosted checks still pending; no merge or release.

## Completion checkpoint — original genre-blend workload and release gates (unmerged)
- Prior original-story QA: [Hotspot](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50930249522), [device](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50929369207) and [protected release](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50929369137) all passed after the layout correction.
- Original production workload now includes unlocked extra genres before quoting and validation; plain action and romance get consistent practical/stunt and choreography work. Add deterministic tests for all five primary genres, all three scopes, genre-unlock filtering, supplier exemption, cost and save round-trip. Existing locked briefs and purchased scripts are unchanged; no general economic recalibration.
- Next gates: this checkpoint's hosted builds and tests; real phone/TV/hotspot and beginner validation, original premise economic playthroughs, visual polish, existing Play-signed upgrade verification and owner-approved signing/upload. No merge or publishing.

## Original screenplay production planning — first implementation (unmerged)
- Original premises now generate a deterministic, offline planning brief using the selected genre, recognized words, and adjustable lean/standard/ambitious scope. Review inferred locations, named roles/extras, crew size, sets, stunts/VFX workloads, craft needs and preparation/shoot/post duration before greenlight. This is a transparent estimate, not an AI-written or semantically rated screenplay; the existing writing craft is included, no separately simulated writer contract yet.
- Purchased catalog scripts and original briefs use the same production workload interface, existing supplier quote engine, ensemble invoice, operations quote and stage scheduling. Original rights fee remains zero. Generated role descriptions drive supporting casting; lead talent remains genre-fit rated. Original story details are saved with active and parked productions (version-1 career JSON optional field); already-started legacy premises and existing purchased stories retain their prior behavior. Scope may be adjusted before locking; production brief and cost quote are checked at greenlight.
- Added pure engine tests, app cost/crew/exemption/greenlight and save compatibility tests, and a device UI assertion in the existing full first-film scenario. No new graphics, actual screenplay generation, standalone writer-contract subsystem or gameplay-wide economic rebalance. Initial Hotspot QA failed because the Empire engine layout guard did not list the new planner source ([run 50929369153](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50929369153)). Corrected the explicit source manifest in `8d6e551`; [rerun](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50930249522) passed project/artwork/Empire layout, engine boundaries and Node tests. Gradle and device/release results remain pending; no merge or release.

## Phase 33 — Final regression and QA APK integrity gate (unmerged)
- Phase 32 passed all three workflows; the D-pad readiness correction also passed all three workflows. [Hotspot party QA](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50918690124) verified 14 acyclic engine modules, 80 engine Kotlin source files, 46 engine test files, 80 categorized assets, 13 resource roots, 24 scripts and 25 styles. All 47 Node tests and the engine/app JVM test tasks passed. [Device QA](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50918690169) reports 65 tests, 0 failures/errors/skips. [Protected build](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50918690090) built optimized unsigned release and passed mapping/runtime boundary verification.
- Independently downloaded Phase 32's GitHub artifact, SHA-256 matches GitHub archive digest `a1c57a745effbc297ccabb74e26075d7a80cb59072aee8b406a734749619302e`. Its `Cinema-Hotspot-Party-4be5852.apk` (52,569,237 bytes) SHA-256 is `6e87ce143f9770601b5857f40db7d46ae6d46277ec2fd41374850b962c67fd6e`. ZIP CRC validation passed; manifest, 12 DEX entries, 24 JS, 25 CSS and APK signing-block marker present. The local environment lacked Android signature verification tools, so marker presence is not a verified signature.
- Added a repeatable pre-upload gate for the side-by-side debug build: archive integrity, Android SDK apksigner verification, exact QA package/debug status, runtime HTML/JS/CSS/GLB path equality against source, authoring/private-file exclusion, source commit filename, SHA-256 sidecar. Fixed a harmless nullable system-property test warning. New Phase 33 CI must pass before declaring final verification complete.
- The planned architecture and content-separation implementation is complete. This is not a Play release, production signature, or guarantee against extraction of executable assets. Physical TV/phone and old Android crypto/document-provider testing remain; no merge, publishing, new scenery, or changes to underlying game economics.

## Phase 32 — Final folder/content independence audit (unmerged QA)
- Phase 31 all three workflows passed (Hotspot party QA, Protected release QA, Cinema Empire device tests). Subsequent D-pad readiness correction is still being validated at preparation.
- Consolidated existing presentation-only roster/artwork identity allowlists and added a JVM check of all authoring example JSON using the actual importer. CI architecture audit now rejects Android or content-presentation imports from all engine Kotlin modules. Added a Sankranti color-only theme sample; no new portraits, buildings, models or scenery generated.
- Added isolated Android regression validation across theme, actor/actress/director profile, building/equipment/stage artwork, and building/film-set/camera model categories: edits/removals must preserve other content, exact career JSON, cash journal, talent pricing and skills. JSON sections remain in an intentionally atomic shared encrypted file; model slots remain individually encrypted.
- All planned folder separations are implemented; Phase 32 hosted validation pending. Existing presentation imports work for existing IDs only; new playable identities, web/TV skins, reserved art/audio content, physical document providers and old Android crypto compatibility remain outside the completed architecture migration. No release or merge.

## Phase 31 QA correction — D-pad focus readiness (unmerged)
- [Phase 30 device run](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50914592266): 61 of 62 tests passed; sole failure was EmpireGameplayTest.reducedMotionKeepsStudioTabsFocusableAndSelectable, initial Studio tab had Focused=false. No encryption/recovery test failed. Hotspot and protected builds passed. Phase 31 hotspot and protected builds also passed; emulator result pending at correction time.
- Hardened the test setup to wait for actual host-window focus, send an actual D-pad event to establish non-touch input, wait for input-mode readiness, and wait for expected semantic changes after simulated navigation. All original focused/selected/not-selected assertions remain; no test skipped or relaxed. The timing race is suspected, not proven. No production navigation or gameplay changes; fresh hosted validation required.

## Phase 31 — Encryption and recovery validation (unmerged QA)
- Phase 30 Hotspot party QA and Protected release QA passed; Android emulator validation still in progress at preparation. Added one reusable backup document-transfer boundary: both normal export and protection close the writer, reopen the destination, compare exact bytes and reject partial, altered, unreadable or failed-close output before reporting success or invoking migration.
- JVM tests cover real file round-trip and close/readback failure paths; Android device test uses actual ContentResolver local file streams, verifies rejected destination cannot encrypt a career, and checks verified backup permits encrypted saves and independent recovery. Added JVM and Android interoperability fixtures for PBKDF2/AES-GCM from an independent Python implementation, including a non-ASCII passphrase.
- Unsupported cryptographic providers are labeled in the backup dialog and the operation is disabled rather than downgraded. Older Android providers and physical Storage Access Framework/cloud document pickers remain to be verified; a matching readback does not guarantee remote sync. No gameplay change, release or merge. Phase 31 workflows pending.

## Phase 30 — Opt-in local career encryption (unmerged QA)
- Phases 28 and 29 passed all six hosted workflows (Hotspot party QA, Protected release QA, Cinema Empire device tests). Added per-career Protect local career action and status. Existing careers are not automatically encrypted; a restored career starts with normal local saves unless separately protected.
- Requires explicitly creating an encrypted portable backup, closing the output, reading it back and comparing the bytes, authenticating the passphrase and verifying the exact current career JSON/tutorial preference before migration. Stale, missing, invalid and tampered backups cannot trigger migration. Failed commit is not reported as success; best-effort rollback. No plaintext fallback for encrypted writes. No password persisted. Keep backup and passphrase separately, export new backups as progress changes.
- Added device tests proving stale/wrong/tampered backup rejection, isolated successful migration, unchanged state and journal, stale writer rejection, encrypted subsequent transactions and independent restore. Physical document-provider/picker validation is still needed. No merge or release; Phase 30 hosted validation pending.

## Phase 29 — Portable encrypted career backup and restore (unmerged QA)
- Added password-derived portable v1 AES-256-GCM file with authenticated format/salt, randomized IV and PBKDF2-HMAC-SHA256. It preserves the exact career JSON including journal plus tutorial preference, works independently of AndroidKeyStore, bounds imports and validates before creating a separate slot. No existing career overwrite. Inaccessible slots remain listed without blocking independent recovery.
- Added career menu export/restore document picker and transient masked passphrase entry; crypto and document IO run off the UI thread. No automatic local save migration yet. Restore uses current normal local save policy. Backup passphrase is not persisted and cannot be recovered; the 32 MiB plaintext payload limit is specific to backups.
- Added JVM round-trip/wrong-password/tamper tests and Android device restore test including encrypted source, stale-slot isolation and journal. Phase 28 validation was still running at preparation; Phase 29 validation pending. No release or merge.

## Phase 28 — Career encryption backend and migration QA (unmerged)
- Phase 26 and 27 passed all three workflows. Added separate AES-256-GCM career envelope, installation-owned key, authenticated slot identity, explicit validated migration with atomic preference commit, and continued encrypted writes for an already-protected career. Invalid protected data cannot be silently overwritten; stale writers retain existing protection.
- No automatic migration or player-facing toggle: normal career and backup behavior remains unchanged until independent portable recovery/export and restore are implemented. The Android installation key is not portable. QA uses disposable isolated slots.
- Added JVM authentication/random-IV tests and device migration, financial transition, stale-writer, tampering and cross-slot rejection tests. No game economics, save JSON schema, release or merge changes. New CI validation pending.

## Phase 27 — Complete folder and protection audit (unmerged QA)
- Verified 14 independent JVM modules, all registered with the app/settings and hotspot unit-test tasks; no dependency cycles. Inventory: 80 engine Kotlin files, 46 engine test files, 80 catalogued artwork/model assets, 13 registered artwork roots, 24 scripts and 25 styles. Six reserved roots intentionally contain no dedicated visuals/audio. No new art generated.
- Added repository-wide module graph and asset-boundary audit in hotspot QA, documented folder locations and safe content upload scope. Corrected stale model/artwork documentation.
- Verified source uses AES-256-GCM/AndroidKeyStore for imported content/model copies; release R8 and APK exclusion gate are not encryption for bundled scripts, datasets or career saves. Existing save encryption remains a separate migration/recovery task. No changes to gameplay or save data.
- Phase 25 all workflows passed; Phase 26 protected QA passed, other checks pending at audit time. Phase 27 new CI audit pending. No merge or release.

## Phase 26 — Career save and recovery boundary (unmerged QA)
- Extracted career Save state and version-1 JSON serialization from the main Compose game screen into app/persistence. The Android CareerStore retains the same preference file/key, stale snapshot protection, synchronization, atomic commit, cash journal and notification behavior. JSON decoding completes before updating in-memory cash and journal; invalid versions are still rejected.
- Moved existing OTT offer/negotiation codec into the distribution JVM module, with the same saved keys/defaults. Added direct JVM save codec tests for legacy defaults, active and parked productions, negotiated rights and cash journal round trips; retained device save/reload and duplicate settlement checks. No schema migration, gameplay change, merge or release.
- Phase 24 fully green; Phase 25 hotspot and protected build passed, device validation pending. Phase 26 requires new QA.

## Phase 25 — Independent film simulation and financial reporting (unmerged QA)
- Moved core weighted film quality, seeded release/demand/gross/rights/revenue, career settlement and premiere cash arithmetic plus recognized profit/ROI/receivable matching/break-even into a fourteenth JVM engine. Retained original random draw order, arithmetic and legacy receivable ambiguity handling.
- App adapters retain production plan validation, story and cast inputs, film result/save models, payment application and UI. No economic tuning, save keys or content change. Existing integrated tests retained; independent golden quality, deterministic release, settlement and financial reporting regression tests added. Phase 22 fully green; Phase 23 and 24 hotspot passed; additional validation pending. No merge or release.

## Phase 24 — Independent studio and career rules (unmerged QA)
- Moved Career state and unlock thresholds, studio branding and unchanged JSON codec, mastery levels/hit rules, theater acquisition/margins, and base monthly operating-cost calculation into a thirteenth JVM module. Moved independent concurrent production commitments and budget reservations into empire-finance.
- Existing Save, indexed prices, theater booking history and actual cash settlement stay in app adapters; no tuning, save changes, release or merge. Added pure career, branding, theater, operating and portfolio regression tests, updated CI and boundaries. Phase 22 hotspot QA passed; latest other validation pending.

## Phase 23 — Independent audience, market and marketing rules (unmerged QA)
- Moved seeded rival studio competition, genre demand cycles, market signals, holiday/release forecasts, campaign spending and postponement costs, hybrid genre unlock and audience adjustment, and poster backdrop selection to a twelfth JVM module. Direct dependencies are the existing talent and asset engines.
- Retained news feed integration, poster rendering, actual production and cash settlement in app; no economic formula, content, UI or save key changes. Added pure market and campaign regression tests, retained app integration tests, updated CI and source-boundary guard.
- Phase 21 hotspot and protected builds passed; device and Phase 22 checks were still running during preparation. Phase 23 validation pending. No merge or release.

## Phase 22 — Independent crew sourcing and supplier pricing engine (unmerged QA)
- Extracted existing market fees, supplier catalogue, story workload package pricing and pooled invoice rounding, locked bookings, crew optimization/auto planning, contracted talent role list and supplier relationship scoring into an eleventh JVM module. Only asset and craft engines are direct project dependencies.
- App adapters retain Production/Save integration, story lookup, effective schedule, and cash settlement. Story package workload is explicitly passed as data; existing formulas, supplier IDs, fee rules and save keys are unchanged.
- Added independent sourcing and package regression tests, retained integration tests and enabled new module CI and layout guard. Phase 21 was still running during preparation; Phase 22 validation pending. No release or merge.

## Phase 21 — Independent production capabilities and equipment ownership (unmerged QA)
- Phase 19 12162b6 and Phase 20 f05fd04 both passed all three workflows (hotspot, protected release and Cinema Empire device tests).
- Moved existing hybrid film/capability assessment into empire-assets without changing any calculations or asset IDs. Moved the 29-craft equipment/facility pricing, ownership, investment basis, rental state, resale, maintenance and JSON codec plus accepted quote persistence into empire-crafts with no new engine dependencies.
- Kept Save cash movement, rival transactions, operating reserves, and sandbox orchestration in the app; existing save keys and prices unchanged. Added independent capability, equipment, rental and save-codec regression tests; retained app integration tests. This checkpoint requires new CI validation. No release or merge.

## Phase 20 — Generational casting and scouting engine (unmerged QA)
- Moved deterministic recruitment, career-age and retirement rules, optional newcomer market overlay and scouting cooldown/eligibility into the existing talent JVM module. The talent module explicitly depends on the production module's existing UTC calendar helpers; no app dependency.
- Kept Save history, form calculations, profile presentation and career integration in the app. Maintained enum IDs, roster seeds, date calculations, existing casting/scouting rules and saved data.
- Added independent 120-year roster, age, market-overlay and scouting tests; retained original app tests and updated the module boundary guard. Phase 19 build was still running when this checkpoint was prepared; Phase 20 validation pending. No release or merge.

## Phase 19 — Independent story catalogue and event rules engine (unmerged QA)
- Phase 18 be4378a passed hotspot 50879113058, protected release 50879118017 and device 50879118036 (58/58, zero failures/errors/skips).
- Extracted all 1,500 existing story IDs, catalogue row decoder, marketplace rotation/search, rights library/codec, quality rules and 100 base production events/ledger/codec into a tenth JVM Gradle module. Existing 1,000-story compressed resource moved byte-for-byte to module resources, with generator paths updated; runtime resource name unchanged. Only the talent and craft modules are direct engine dependencies; no app/Android dependency.
- Kept Save purchases/resales, production duration/scheduling, event settlement and UI in app. Added catalogue coverage, rotation, rights, resource and event regressions to independent module tests; retained integrated tests. Source separation only, no economic tuning, new stories, save key changes, merge or release. Build and device QA pending.

## Phase 18 — Independent craft staffing and management engine (unmerged QA)
- Phase 17 2c87bcd passed hotspot 50874399061, protected release 50874399056 and device 50874399074 (58/58, no failures/errors/skips).
- Moved existing 29-craft enums, assignment rules, manager delegation, specialist recruitment/training/contract/salary calculations and staff JSON codec into a ninth JVM Gradle module. Its only engine dependency is the existing finance module for payroll; no app or Android dependency. Career Save application and ledger settlement remain in app. Existing rates, weights, IDs, formulas and JSON keys retained.
- Added eight existing pure regression scenarios and a staff persistence test to the new module; kept the app integration tests, and updated layout validation to allow only the declared crafts-to-finance dependency. New compilation, tests and device validation pending. No economic tuning, content change, merge or release.

## Phase 17 — Independent talent roster and contract engine (unmerged QA)
- Phase 16 5b94e9e passed hotspot 50862378520, protected release 50862378507 and device 50862378482 (58/58, zero failures/errors/skips).
- Extracted the existing genre enum and complete actor/actress/director roster, skill rules, creative control, standalone contract ledger, crew relationships and notification inbox into an eighth independent Gradle JVM module. Stable enum IDs/ordinals, names, fees, skills, terms and calculations are unchanged. Career-scoped agreements, generation/scouting, profile presentation, resources and actual save persistence remain in app.
- Moved existing relationship and notice tests; added pure module regressions for roster identity, rating bounds, director terms and contract cash/booking settlement; integrated module tests and boundary guard into CI. Source extraction verified; full build/test/device validation pending. No merge, public release or new portraits.

## Phase 16 — Independent release rights, payments and verdict rules (unmerged QA)
- Phase 15 b8eb99b passed hotspot 50859678999, protected release 50859679043 and device 50859678987 (58/58, no failures/errors/skips).
- Expanded the existing distribution JVM module with pure rights contracts, negotiation, seeded audience surprise, scheduled streaming payment and commercial outcome rules. Theatrical bonus JSON encoding stays identical. App-dependent offer generation, FilmResult bonus recognition, history ordering and Save orchestration stay in app. No financial tuning, saved-game schema, content or gameplay changes.
- Moved the existing independent streaming and rights tests into the module, retained integrated release tests in app and added negotiation-expiration, verdict threshold and bonus persistence tests. Updated the source boundary guard. New Gradle and device validation pending; no merge or release.

## Phase 15 — Independent theatrical distribution engine (unmerged QA)
- CI reliability commit c04a56e passed both hotspot 50855323894 and protected release 50855323885; earlier phase 14 device run passed 58/58. Phase 14 hotspot retry also passed.
- Extracted the existing theatrical circuit, market capacity data, pricing index and proportional screen allocation into a seventh independent JVM Gradle module. Kept existing package/API names, calculations and Track JSON fields; app-side save and distribution integration delegate to the same allocation implementation. No new content, economic tuning or production changes.
- Added independent module tests for screen tie breaks/zero capacity, annual inflation, daily receipt conservation and existing Track JSON round-trip; added the module to hotspot tests and layout validation. Source-level extraction checked locally; Gradle, Android emulator and physical-device validation pending. No main merge or release.

## CI reliability follow-up (unmerged QA)
- Phase 14 commit cc22bec: protected release 50852525884 passed; full Android device run 50852525923 passed 58/58 (zero failures/errors/skips). Hotspot 50852526264 attempt 1 failed during Kotlin Compose 2.2.10 plugin resolution; attempt 2 was already running at review time. The same error occurred on protected release 50842486114 attempt 1, which passed on retry. Earlier casting, browser, lint and trivia failures have newer successful runs.
- Added a shared Gradle CI wrapper to hotspot and protected-release workflows. Retries once only on the observed Compose plugin artifact resolution error, retaining output and refreshing dependencies; all other failures and the retry's final exit code propagate. No game code, dependencies, economics, saves or publishing changes.
- Local wrapper simulation passed 5/5 cases (success, compiler failure, unrelated missing plugin, matching failure/recovery, matching failure/repeated failure). GitHub QA of this CI change is pending. No main merge or release.

## Phase 14 — Separately compiled Empire finance, production calendar and asset economy (unmerged QA)
- Phase 13 commit 6e8de89 passed protected release 50850389808 hotspot 50850389817 and Android device workflow 50850390049.
- Moved existing finance (ledger, difficulty, cash journal, business charges, budget estimate and currency), production (date, delay and booking calendars), and asset marketplace (ownership, rental, collateral, research catalog, maintenance) into three independent JVM modules. Thirteen original declarations/files are now outside app, with five existing tests relocated and three new module-test files. Packages, public behavior and JSON keys retained; visibility expanded only for module consumers. No balance, UI, theme, asset data or save format changes.
- Empire screen, integrated production settlement, career Save model, story/casting, craft sourcing and distribution still live in app because of shared dependencies. Local layout/boundary check passed for all 13 Empire module files. Gradle builds/tests and physical QA pending. No merge or publishing.

## Phase 13 — Independently compiled multiplayer game engines (unmerged QA)
- Phase 12 c2df346 passed hotspot 50842486205, protected release 50842486114 (successful retry after plugin download failure), and Android device 50842486162 (58/58).
- Auction, Codewords and Trivia now have separate JVM Gradle modules under engines/, with 10 original source files moved intact except module-visible API declarations. Nine pure unit-test files moved to their owning modules; transport and packaged-bank tests stay in app. JVM-only JSON dependency is compile-only in production; Android supplies JSON at runtime. CI now explicitly executes module unit tests, verifies boundaries and builds the same single APK.
- Gameplay rules, asset URLs, identity, hotspot/TV transport and content stay unchanged. CI validation of this phase is pending; no merge or release. Native Cinema Empire remains in app for future staged extraction.

## Phase 12 — Independent multiplayer player and settlement state (unmerged QA)
- Phase 11 commit ece0b1b passed hotspot 50839489921, protected release 50839489918 and full Android device 50839489932 (58/58, zero failures/errors/skipped).
- AuctionContestant now owns the 100-credit budget, contract settlement, movie submission and ranked results. TriviaScoreCard owns responses and cumulative score, with duplicate reveal credit prevention. CodewordsRoster owns names and team assignments, including unique captains. The transport only holds connection/credential wrappers and calls game state methods. Reconnects reuse existing player progress. Public JSON shapes and existing game rules retained. Added direct player-state tests and a source boundary guard; new CI pending.
- This is source-level engine isolation; modules still share one app/build and synchronization/room transport. No new content, economic calibration, merge or release. Physical hotspot/TV QA, optional separate build modules and offline asset protection limitations remain.

## Phase 11 — Independent multiplayer round state (unmerged QA)
- Phase 10 commit a6d1822 passed all three workflows: hotspot 50835109663, protected release 50835109707 and emulator 50835109580 (58/58 tests, zero failures/errors/skipped).
- Introduced transport-independent CodewordsRoundState, TriviaRoundState and AuctionLotState. Codewords owns board, clue, turn, reveal and reset transitions; Trivia owns question lifecycle, reveal scheduling, deadline and reset; Auction owns lot, bid, deadline, history and relisting. Shared LAN transport still handles authorization, socket membership, QR, connection lifecycle, score/budget settlement and synchronization; existing protocol keys/errors and gameplay rules retained. Trivia score/budget calculations unchanged. Added direct reset, timer, stale bid, sold/unsold and reveal concealment unit tests.
- This is further separation, not separate deployable applications. Imported content and live scene behavior unchanged. Android CI pending; no merge/publish. Physical validation, further player/score-state APIs and any additional offline executable asset protection remain follow-up.

## Phase 10 — Live imported model presentation and rule boundaries (unmerged QA)
- Phase 9 commit 165e788 passed protected 50828761971, hotspot 50828762164 and full device 50828762041 (58/58, zero failures/errors/skips).
- Added per-slot opt-in to live CPU-rendered scenes, restricted to 1,200 validated triangles each. Building targets Set Construction workshop exterior, Film set targets shooting scene scenery and Camera targets shooting rig. Fits within scene envelope, preserves hit testing against displayed workshop mesh, fallback to built-ins if disabled, damaged, over budget or degenerate. Replacement requires new opt-in. No saves, ownership, prices, crew or stage timing changes. Native Filament prototype unchanged; larger models remain previews.
- Extracted Codewords and Trivia public snapshot serialization into each game rule component; socket/auth/room/timers stay in transport. Added public visibility and answer concealment unit tests plus geometry bounds tests and Android storage opt-in/tamper fallback checks.
- Protected release verification rejects source maps, source/authoring files and staging/private model paths in assets, plus unexpected packaged GLBs. Packaged runtime scripts and bundled assets remain readable; full secrecy is not practical in the offline browser protocol. Remaining: further game-state extraction, physical performance and visual QA, stronger packaged asset protection where compatible. New CI pending. No merge or publish.

## Phase 9 — Encrypted on-device model library (unmerged QA)
- Commit 7415392 completed all three latest workflows successfully (50812779048 hotspot, 50812779088 protected release, 50812779159 device suite: 57/57 passed, 0 failures/errors/skipped).
- Added local Building, Film set and Camera preview slots, each using a separately stored authenticated encrypted GLB with category binding. Import, validate, replace, preview with rotate/tilt and remove independently; game assets, saves, themes and profiles are unchanged.
- Bounded CPU-only geometry parser, 2 MiB, 8,000 triangles; supports flat static untextured triangle scenes with local TRS, no nested node hierarchy or matrices, no extensions or remote resources. Not a native-renderer certification. No native mesh replacement or new shipped art. Added parser unit tests and encrypted slot-isolation Android test. New CI pending.
- Packaged executable asset protection and further engine boundary extraction remain pending. Physical validation, native 3D scene integration and release approval remain pending. No merge/publish.

## Casting picker and profile visibility regression repair (unmerged QA)
- Commit 1356748: hotspot QA 50808238343 and protected release 50808238450 passed; Android device run 50808238374 passed 54/57 (four previously failing scenarios now pass). Remaining three failures: actor profile button, Filmography tab, unbooked actor select button not displayed.
- Made the roster picker body vertically scrollable with persistent Close action; kept horizontal cards and all filters/booking rules. Compose celebrity profile modal after planning dialogs; added stable profile/picker tags. Existing tests now scroll to actual actions, verify the expected profile identity, and retain all relationship, fee, skill, cast persistence and booking assertions.
- No roster, economics, saved careers, content, or network behavior changes. Full emulator regression and Android build required to confirm. No merge or publish.

## Compact-planning Android regression repair (unmerged QA)
- Device QA runs 50804357578 and 50805548349 each completed 57 tests (50 passed, 7 failed). Verified failure XML: six test classes failed because compact planning moved former inline controls into Story, Cast, Director, Budget and Film crew dialogs. No compile failures or content encryption failures.
- Updated the seven existing scenarios to navigate the actual planning tile tags and dialog Done control. Original story selection uses the current Write your own premise label; crew planning uses the existing Film crew tile. Added a stable Done test tag and common test navigation helper. Actor/director selection, profile, market forecast, budget, greenlight, production/premiere, parked-film and scouting assertions remain in place.
- No economic, gameplay, content pack, or save behavior changes. Full 57-test emulator run required to verify corrections and identify any subsequent failures. Hotspot debug run 50806844986 succeeded for saved-theme checkpoint. New build/test status pending. No merge or publish.

## Phase 8 — Saved themes and initial 3D authoring preflight (unmerged QA)
- Prior protected-release and hotspot checks were green before phase 7. Full emulator run 50804357578 reported 50/57 passed, with seven earlier compact-planning UI traversal/assertion failures. Downloaded report and confirmed failures in CastingProfilesTest, CelebrityPortraitTest, EmpireGameplayTest (two), ExpandedRosterGameplayTest, MarketIntelligenceGameplayTest and TalentScoutingGameplayTest. Content encryption test passed. Added CI failure summaries; the latest complete device run still needs remediation and is not suppressed.
- Saved-theme library supports up to 12 themes within the existing 5 MiB encrypted store. Imports activate or update by ID; selecting built-in colors retains imported themes, and per-theme removal retains unrelated content. Legacy single themes remain readable and normalize on update. Portable JSON format unchanged; internal saved-theme fields accepted only from the local store.
- Added independent building, set and camera GLB source folders plus bounded offline static geometry preflight and staging tool. Runtime 3D import/preview is deliberately not enabled until model rendering and gameplay safety are validated. No shipped models or existing assets replaced.
- Added theme library unit and Android store tests, GLB validation tests and CI checks. Local GLB preflight tests 2/2 passed. Phase 7 hotspot QA 50805548368 succeeded. Android build/test for this phase pending. No merge or publish.

## Phase 7 — Independent content section imports (unmerged QA)
- Protected release QA 50803075931 succeeded, confirming 799 renamed app-owned classes and required runtime dependencies. Trivia validation 50804356933 and hotspot QA 50804357273 succeeded. Previous full emulator run pending at this checkpoint.
- Imported content now merges theme, profile fields and artwork independently into the existing encrypted atomic store. Theme changes preserve actor and director profile overlays; profile updates preserve other profiles and fields. Section reset restores built-in presentation only. Corrupt existing packs cannot be silently overwritten; explicit remove-all provides recovery.
- New strictly allowlisted 2D artwork appears on existing building district details, asset marketplace equipment cards and stage backgrounds. Existing asset IDs, game economics, saves, geometry and bundled artwork unchanged. Added Christmas winter color pack and profile example, plus artwork authoring guide. No new images or 3D models created. A 5 MiB combined limit remains; unknown keys, executable fields and invalid images rejected. One active theme at a time.
- Added pure merge/validation unit tests plus Android encrypted multi-import, partial reset and tamper-preservation checks. Android build, regression and on-device verification pending. No merge or publishing.

## Historical CI audit and deterministic trivia QA (unmerged)
- Reviewed recent failed runs across the active hotspot, TV, compact-planning, closed-testing and Filament branches. Active hotspot failure 50665544888 (transient Kotlin plugin resolution) was followed by success 50665642002; browser artwork assertion failure 50733782390 was followed by success 50734674006. TV QR geometry and older Android compile failures were superseded by passing builds (TV 50645215654, compact-planning 50588617512, closed testing 50418586794). Prior Filament device-test failure 50497417237 was followed by all 56 passing in 50498280650.
- Release lint fix 26eda5a: hotspot debug tests passed again; optimized release QA in progress at audit time. Historic failed run records are retained.
- Trivia run 50726926975 imported only 12,781 of 18,000 drafts after 17 failed external source windows. Split regular CI into deterministic tests and validation of existing packaged bank. Optional research refresh retains full audit/verification coverage and emits artifacts only; incomplete candidate counts are reported without overwriting the tracked bank. Complete drafts are still unverified and not automatically published. No existing questions modified. Local 24/24 trivia tests and validation of the exact 18,000-question tracked asset (matching Git blob 0f9769e7964b34137c54a5a72519260c89b4c6c8) passed; workflow YAML parsed.
- Enabled full Android emulator test workflow on active hotspot branch with the prior working ANGLE mode, including the new content encryption device test. No production merge/publish. New CI verification pending.

## Protected release QA — Fragment dependency correction (unmerged)
- Phase 6 hotspot debug build and JVM tests succeeded (including the new cipher tests). Release compilation and device-test APK assembly succeeded; the protected release workflow failed at lintVitalRelease with InvalidFragmentVersionForActivityResult for the existing nearby-device and microphone permission callbacks in MainActivity.
- Explicitly require AndroidX Fragment 1.6.2 (compatible with the Activity Result API) to replace the older transitive dependency. No lint suppressions, no changes to permissions or gameplay and no removal of release protection. New protected-release and hotspot workflows pending. Physical Android test execution remains pending.

## Project structure phase 6 — release and imported-content protection (unmerged QA)
- Prior phase 5 Android and browser CI succeeded. Release optimization now covers application-owned Kotlin code; explicit keep boundaries protect WebView bridges, Cast provider and stable enum identities. Protected-release QA checks the actual mapping, expected runtime files and bridge identifiers without distributing a release APK or mapping.
- Imported content packs validated before AES-256-GCM encryption using a per-install AndroidKeyStore key. Valid older plaintext packs migrate by atomic replacement; wrong-key/tampered data retains the file and reports a recovery warning. Source JSON and game saves unchanged. Added JVM cipher tests and Android instrumentation coverage of stored-pack migration, tampering and invalid-import preservation.
- Local browser/transport Node tests 47/47 passed again; Python protection checker syntax passes. Android release build, JVM tests, and device-test compilation pending CI. Physical release gameplay and AndroidKeyStore device tests remain pending. No publishing or merge.
- Packaged web scripts/assets, career save encryption, repository visibility and more content types remain separate follow-up. No new images or gameplay/economic changes.

## Project structure phase 5 — multiplayer rules and transport boundaries (unmerged QA)
- Prior native Empire folder refactor Android build and full browser workflow both succeeded.
- Organized 14 Android LAN/TV/app sources and eight existing tests under responsibility folders without changing package names. Extracted pure Codewords board creation, masked public board, assignment and reveal rules; Auction cast/budget validation and result scoring; trivia bank loading and scoring; explicit transport asset allowlist/MIME table. LocalPartyServer delegates to these functions while retaining connection authorization, room state, clocks, reconnect, QR, snapshots and message handling.
- New JVM tests cover concealed captain key, card outcomes, cast duplicates, budget floor, exact scoring, question bank loading, and public route safety. Existing browser test asset reader now uses the independent route table. Local 47/47 Node tests pass; Android compile/unit tests and physical phones/TV checks pending.
- This is a behavior-preserving rule extraction, not full independent server processes. Further game state and transport boundaries plus release protection remain follow-up. No economic formulas, QR links, room codes or save formats intentionally changed.

## Project structure phase 4 — native Cinema Empire domain folders (unmerged QA)
- Physically grouped 153 native Empire source files into 14 responsibility folders (core, career, casting, finance, production, distribution, marketing, market, story, studio, simulation, events, learning, UI). Also grouped 87 unit and 24 instrumented test files by domain. All 264 original Kotlin blobs and package names retained; no engine or save logic modified.
- Updated the story resource generator path, project documentation and native layout CI check. Recovery snapshots not modified. This is source organization, not yet separate Gradle modules or API boundaries.
- Previous Phase 3 Android build and unit tests passed. Actual browser QA failed only at an outdated assertion expecting an embedded image data URI; updated the assertion to check the new URL and decode the actual WebP. Re-run pending.
- Projected source tree inventory and Git blob identity verified; Android compile/tests and full-browser QA for this commit pending. Shared LAN engine separation and release source protections remain future work.

## Project structure phase 3 — Auction and shared party/TV page modules (unmerged QA)
- Earlier categorized-artwork Android build, inventory verification and unit tests succeeded.
- Extracted Auction onboarding, single-device game, LAN controller, tutorial, party lobby and TV display scripts/styles into distinct folders, preserving HTML entry URLs, order, legacy-compatible TV script initialization and rules. Privacy page CSS also separated.
- Moved eight unique original WebP images from embedded CSS into reusable images/auction and images/shared files, deduplicating repeated base64 without creating art. Relative paths verified; LAN server explicitly allows needed assets and serves WebP MIME.
- Updated browser regression and TV geometry smoke fixtures to read extracted files. All new JavaScript syntax checks and 47/47 local Node tests passed. Local full-browser geometry smoke could not start because Chromium binary was missing; enabled existing real-browser QA workflow on this development branch and added TV geometry stage.
- Android build/unit tests, real browser and physical device results pending. Native Cinema Empire and shared transport modularization still pending; no changes to game economics, save schemas or encryption.

## Categorized artwork and seasonal content folders (unmerged QA)
- Prior content pack Android build and unit tests passed. Reorganized 80 existing visual/model assets without regenerating media: 24 actor, 24 actress and 13 director portraits including age variants; two campus/building visuals, four production-stage artworks, four posters, six default-theme visuals, and three studio GLB models.
- Android Gradle merges category resource roots preserving original resource names and file qualifiers; existing GLB loader and generator now use assets/models/studio/. All moved media use their original Git blob IDs (no recompression or duplication).
- Added reserved source folders for film-set designs, cameras, equipment, theaters, audio and animations; added Christmas/Diwali/Sankranti/default content-pack folders and moved existing Diwali example. Added catalog, instructions and CI layout check.
- Existing engine, roster, save schema and gameplay unchanged. The category folders alone do not add new runtime asset types to the Content Manager. Existing compiled artwork replacements require rebuilding until rendering/import adapters exist. No encryption work in this checkpoint.
- Projected Git tree inventory checked; Android compilation/resource merge and physical game verification pending.

## Independent content packs v1 — local presentation overlays (unmerged QA)
- Added strict versioned JSON format, bounded reads and image checks, private no-backup AtomicFile storage, replacement after validation, and a removal action. Import through the native home Theme panel.
- Packs currently change the native launcher gradient/hero image, Empire stage lighting and biographies/portraits of existing roster identities. No game engine, fees, skill, role, ID, saves, multiplayer or web game logic changes.
- Added sample Diwali JSON and content-pack specification plus parser unit tests for unsupported fields, unknown/duplicate IDs, colors and sizes. Fixed remaining native trivia fallback asset path after the earlier folder migration.
- Last modularization Android CI passed. Existing 45/45 browser regression tests passed locally; this native feature's Android compilation/unit tests and physical import validation pending. New roster entries, shared web/TV themes, content publishing/signatures and selective encryption remain future work.

## Project structure phase 2 — separate Codewords and Trivia page modules (unmerged QA)
- Extracted existing scripts and styles into scripts/codewords/, styles/codewords/, scripts/trivia/, styles/trivia/ for both offline and LAN play. Trivia fact and dialogue scripts separated from the controller. Original page URLs, script execution order, CSS ordering and gameplay preserved.
- Updated explicit LAN asset routes and VM test readers; added structural tests to guard against reintroducing inline controllers and styles. All new JavaScript syntax checks and 45/45 local multiplayer/browser tests passed.
- Android QA build/unit tests and physical validation pending. Auction and TV/party page refactoring, native module organization and release source protections remain follow-up. Repository visibility unchanged pending an explicit owner decision; no encryption performed yet.

## Project structure phase 1 — web asset organization (unmerged QA)
- Moved nine shared JavaScript modules, two stylesheets and two trivia banks into scripts/, styles/ and data/ under app/src/main/assets. Original Git blob contents preserved; HTML entry URLs, QR codes, save keys, game rules and public protocol unchanged.
- Updated HTML asset imports, native asset readers, explicit LAN server routes (with legacy aliases), trivia export workflow and browser test paths. Added asset-layout regression test and expanded hotspot QA to all multiplayer Node tests.
- Updated older embedded-host test fixture to supply current round/attempt and DOM summary lookup. Local browser and multiplayer suite passed 44/44. Android unit/build and physical device checks pending.
- Architecture and staged game/controller/native engine split documented in docs/PROJECT_STRUCTURE.md. Inline page logic and native game packages are not yet split.

## Shared local party: mobile play and organizer participation (unmerged QA)
- Full available mobile viewport for active games with compact Play/Host/Menu toolbar; room settings and QR invitations remain accessible without unloading game frames.
- Optional named organizer player identity at room creation (enabled by default); distinct private player and organizer credentials retained on reconnect. Organizer can play Auction, Codewords and Trivia on the same phone and switch back to host controls. Public snapshots remain token-free.
- Separate frame readiness, retry and round checks; auction start waits for the organizer's own player connection when participating.
- Local Node regression suite: 21/21 passed (party hub, TV connection, selected Codewords). Android build/unit tests and physical multi-phone verification pending. Existing hotspot connection flow unchanged; reported Samsung connection case deferred until device is available.

## Hotspot party round recovery and compact mobile controls (unmerged QA)
- Physical tester confirmed hotspot QR and registration worked; screenshot showed Codewords preparing while nested legacy host/join appeared and host disconnected.
- Shared game rounds now retain state if their host frame disconnects. Authenticated organizer reattachment for all three games is scoped to the active party and round; stale credentials rejected. Standalone host disconnect behavior retained.
- Child frames initialize only for matching round and load attempt, no duplicate native server startup in the embedded host, hidden redundant setup controls, automatic reconnect and explicit retry without ending party. Codewords team-assignment controls remain accessible.
- Compact game chooser shown first; invite/TV/settings collapse when a round opens, reduced mobile QR and header space. QR credentials privacy unchanged.
- 19/19 targeted browser tests passed, including stale-frame, retry, and child handshake tests; Android protocol regression added for disconnect/rejoin of all games. Android build and physical regression testing pending.

## Hotspot two-step QR invitation (unmerged QA)
- Universal local party now presents separate hotspot Wi-Fi and player-join QR codes. Organizer manually enters the hotspot's exact SSID and password; native generation is local with escaped Wi-Fi fields and UTF-8 QR support. Guests scan Wi-Fi first, then game link; same room for all three games.
- Hotspot credentials are not sent over the game protocol, included in the player link, or persisted in session storage. Inputs clear on successful QR generation. Hide/edit clears the QR; ending a party clears it as well. Guests should not share or photograph the Wi-Fi QR outside their trusted group.
- 17/17 targeted browser tests passed (including two Wi-Fi QR tests covering escaping, privacy, separate game link, clearing, and host-mode gating). Android build and physical phone QR/camera interoperability still pending. WPA2-style password QR supported; manual Wi-Fi joining remains the fallback for incompatible scanner/security or isolated hotspot clients.

## Codewords selected-card clarity (unmerged QA)
- Both captains, ordinary players, single-device and public TV boards distinguish used cards with a check mark, muted color and dashed border. Only selected cards are marked. Hidden colors remain private and selected cards remain locked.
- Screen-reader labels identify selected versus available cards on phone boards.
- Added four browser rendering tests (both captains, guesser, single-device, TV); all 15 targeted browser tests passed. Added Android protocol regression covering guesses from both teams and private unselected colors; Android build/device verification pending.

## Phone hotspot party (unmerged QA)
- Universal party supports a phone hotspot setup, optional TV, QR/player link copying, selectable local address and refresh; no internet-backed service required for supported local connections.
- Android hotspot owner can use settings shortcut; guests join the hotspot manually. iPhone can supply the hotspot or join in Safari; hosting the bundled game server still requires Android.
- Preserve one party and organizer-only game selection for Auction, Codewords and Trivia. Road-trip mode does not automatically scan for TVs. The foreground organizer screen stays awake while the party is open; this does not guarantee Android background hosting.
- Pending physical verification: Android hotspot with Android/iPhone clients, iPhone hotspot with Android organizer and another client, no-internet behavior, tethering isolation, connection loss/reconnect, all three games. If hotspot isolates clients, use a different hotspot or router.
- 11/11 local browser unit tests passed. Android CI build and unit tests pending; no release or main merge authorized.

## Priority: Smart View and wireless public display (unmerged QA)

- User device showed Living Room in Samsung Smart View while LAN discovery found none. Added opt-in public Wi-Fi Direct peer discovery with Android-version-specific permission, bounded scan, display candidate classification, cancellation, and system-picker guidance. No private Miracast APIs or automatic P2P group joins; detected peers are not proof of cast compatibility.
- New bridge-free public display uses read-only local HTTP snapshots, validated LAN join QR, and separates phone preview (not a TV heartbeat) from supported Android Presentation displays. Organizer window uses FLAG_SECURE during public output; this is best-effort window protection, not protection of notifications or other apps. Mirroring-only TVs must keep the public screen open or use a second device. On supported external displays, the phone can remain the organizer. Stop protection only after disconnecting system mirroring.
- 24/24 local web tests passed. Android QA passed on dd1005a (run 50642678376): 345/345 unit tests, 24/24 CI web tests, debug APK built and four relevant embedded assets verified. Additional local bridge dispatch regression passed. Physical Smart View and separate-display validation remain mandatory; no merge.

## Priority: shared TV party hub (unmerged QA)

- One organizer room and common QR code for Auction, Trivia and Codewords. The organizer chooses a game and the existing host and player modules initialize automatically. A single TV connection follows active game snapshots over WebSocket or HTTP. TV game selection over WebSocket is opt-in by the organizer; compatibility mode and Cast remain read-only.
- Party tokens authorize participants, round generations reject stale joins, and TV snapshots never include hidden Codewords colors or unrevealed Trivia answers. Game changes end the previous round; completed rounds retain their original score/ROI/team-winner records (not an arbitrary combined points ranking). The party lives in memory during the host app session. Legacy individual room links remain available.
- 21/21 local Node web tests passed. First Android build identified a ConcurrentHashMap membership compilation error; explicit containsKey correction passed on 76e52d2 (run 50640677001): 342/342 Android unit tests, 21/21 CI web tests, debug APK packaged and all seven modified web assets hash-verified. An additional local VM child-module initialization test passed for host/member requests across all three games. Real browser smoke could not run because the local Chromium executable was missing. Physical Android WebView/TV receiver/Cast deployment and device interoperability remain outstanding; do not merge or publish yet.

## Priority: end-to-end universal TV network reliability (unmerged QA)

- Prefer real Wi-Fi/Ethernet LAN interfaces, exclude VPN/cellular/P2P addresses, preserve alternate hotspot/LAN IPs, show alternate copyable TV links and detect stale advertised addresses. Host diagnostics report the listener's state, not proof of reachability by a TV.
- Public read-only HTTP compatibility mode automatically starts when a browser WebSocket fails, closes or times out; manual compatibility button is also available. Three games use public state snapshots, preserve private codeword colors/trivia answers, and hide host controls in polling mode. Existing Cast transport stays independent.
- Android host advertises public service via mDNS; TV receiver resolves and validates the service, with bounded subnet-aware HTTP scan/manual IP fallback. No room credentials in service advertisement.
- Local web regression 17/17 passed including HTTP fallback across all games, blocked WebSocket, handshake timeout and alternate IP controls. Android QA passed on 9a7e708 (run 50637959481): 341/341 unit tests, debug APK built and embedded TV assets verified. Physical device checks remain mandatory: Samsung/LG browser + system mirroring, Fire TV Silk or installed receiver, Android/Google TV native receiver and Cast, Roku installed receiver, Apple TV AirPlay on separate public display, HDMI laptop fallback; guest-Wi-Fi and VPN cases. Direct launching is only possible with supported receiver protocols, and Cast may require receiver publication/registration. No merge until validated.

## Priority: universal TV connectivity (unmerged QA)

- First increment: active native Google Cast chooser; targeted SSDP discovery with Wi-Fi multicast lock; independent Cast/AirPlay mDNS hints; connection panel for all three games; copy-link and system screen-sharing fallback with private-screen warning. Detection is not equivalent to direct launch.
- Includes legacy TV browser compatibility commit 3d702fe; preserves the original fix branch for independent device QA.
- Local Node regression: 13/13 passed. First Android build failed because the AndroidX chooser requires an unavailable AppCompatDialog; replaced it with a native Android AlertDialog and a MediaRouter active-scan callback, with cleanup. Retry succeeded on 03de659 (run 50636346511): 13/13 web, 337/337 Gradle unit tests, debug APK generated and embedded TV assets verified. Physical Samsung, LG, Roku, Fire TV and Android/Google TV checks pending. Next: prioritize correct LAN host address selection and receiver-specific direct launch only where supported; verify Cast receiver publication/registration and real network isolation behavior.

## Filament physical-device QA

- The QA workflow builds a debug-signed APK with package `com.cinematycoonbid.game.filamentqa` and launcher label **Cinema Empire Filament QA**. Android assigns it its own app data directory. It starts with a separate career and changes no gameplay rules, economic formulas or save schemas.
- In Studio, open **Explore 3D studio · Preview**, then tap **Stats**. The overlay samples Android window frame completions, mean window frame duration and process PSS. The TextureView is composited into the dialog window. Use an Android 12+ Perfetto trace with the `android.surfaceflinger.frametimeline` data source for actual presentation intervals. The overlay explicitly identifies presented FPS as unavailable.
- Physical checks remain open. Install alongside the existing app, confirm its existing career still loads, then test both rooms, repeated entry and exit, app background and resume, and shadows on and off. Record the phone model, Android version and any stutter, black frames or crashes.


## Filament studio prototype

- Opt-in Android renderer on a dedicated branch. Three original offline GLBs show the backlot, soundstage and edit studio. The feature reads existing ownership and current-stage assignments and opens the existing craft management flow. It introduces no changes to career serialization or pricing.
- Filament provides glTF PBR materials, directional shadows and GPU depth, plus an orbit manipulator and GPU picking. The prototype uses a fullscreen dark-and-gold dialog, floating zoom controls and an accessible room selector. Blender source is in `tools/build_studio_prototype.py`.
- All three GLBs passed Khronos validation with zero errors and warnings. They total 1,773,396 bytes. Filament's compressed native libraries total 4.42 MB for ARM64 in the upstream archives, and their load segments are 16 KB aligned. The package-level cost and alignment still require APK verification.
- Android JVM and lint passed on `81a086e` (run `50428461987`). Texture-backed checkpoint `f8f9963` compiled and installed in run `50432405763`. ADB lost the API 35 emulator during instrumentation. Full run `50432406628` also lost the emulator after Filament initialized on the legacy SwiftShader OpenGL path.
- API 35 with ANGLE and SwiftShader completed the three-scene instrumentation scenario in 35.055 seconds (run `50496710167`, artifact `17313062819`). The artifact includes the backlot, soundstage and editing studio captures. Focused repeat `50497381278` recorded another instrumentation pass in 31.237 seconds and captured all three scenes (artifact `17313457470`). Both focused jobs reported workflow failures in the post-instrumentation success check. Commit `6a84ceb` corrects the check with a literal match verified against the output. Full regression `50497417237` uses the same texture-backed app code.
- The initial ANGLE run measured 6.6–27.7 render callbacks per second, 2.4–63.9 ms mean render-call duration by sampled window, and 177,750–181,634 KiB process PSS. SurfaceFlinger returned no presented frames, so these screening measurements do not establish delivered FPS. Physical Android profiling and comparison against the procedural renderer remain open, along with rigged characters and wider UI cleanup.

- Full ANGLE regression `50497417237` passed the Filament scenario and reproduced two failures because the preview shortcut pushed Plan new movie offscreen. `bd26f3c` moves the shortcut below the primary action. Full run `50498280650` then passed all 56 device tests, with zero failures, errors or skips. Artifact `17314660063` contains all three gameplay screenshots and frame logs.
- The passing full run recorded 6.8–17.0 render callbacks per second, 8.4–67.9 ms mean render-call duration by sampled window, and 275,796–282,448 KiB process PSS. These are software-emulator readings. The prototype stays on the feature branch pending a physical-device performance comparison.

## Closed testing 1.2.2 | Cine Credits and interactive campus

- Integrated the tested Cine Credits commit `97159f8`. Six auction, save-format and LAN web regression tests passed locally. The mobile Auction browser workflow also passed.
- Campus stages `62d026b`, `98b88c8` and `cfb46c5` add persistent Economy, Balanced and High graphics settings, road crossings, landscaping, curved soundstage roofs, eased camera buttons and visual progress indicators. The campus uses the approved `film_city_campus.webp` as its visual reference. Photorealistic models, rigged characters and physical Android performance measurements remain open.
- The display uses existing facility ownership and production progress. Graphics preferences use separate storage from career and sandbox data. The Android device suite covers full-screen selection, graphics preferences, orbit and zoom, and captures campus and editing-room screenshots.
- Cine Credits passed Android build and JVM checks (run `50417753725`) and 54 API 35 emulator tests (run `50417753762`). The standalone LAN server test passed locally.
- Campus source `345c0f5` passed Android build and JVM checks (run `50418586794`) and all 55 API 35 emulator tests (run `50418586855`). Device artifact `17280757248` includes actual gameplay captures of the campus, editing interior, live production planning and premiere.

## 2026-12-18 | Cine Credits

- Android, auction, multiplayer and TV now show fictional Cine Credits. Each lakh displays as 1K CC and each crore as 100K CC. Auction fields accept K CC and convert back to the original crore values. Daily ticket averages use CC.
- The Kotlin and JavaScript formatters leave economic formulas, network amounts and save formats unchanged. No migration is needed.
- Passed 329 Android unit tests, 54 API 35 emulator tests, 32 Node tests and the auction browser suite. Debug and release lint each reported 49 warnings and no errors. The gameplay test uses the crew button's semantics action while the budget keyboard is open.

## 2026-12-18 | Autonomous rival studios in Simulation Mode

- Enable Studio calendar and AI studio competition in Studio productions. Five studios now finance and cast films, select opening dates and ticket strategies, share the daily Circuit with player titles, and reinvest producer receipts after each 28-day run. The dashboard shows cast, dates, budgets, cash, releases and earnings. Calendar jumps simulate intervening days in the background.
- Each studio spends its ambition percentage of available cash, bounded to 115–2,500 lakh with no borrowing. A studio below 115 lakh stops commissioning films. Each runs one film at a time. Casting uses sandbox talent without reserving career actors. Rival earnings are theatrical only.
- The existing sandbox v1 portfolio stores optional studio ledgers, production countdowns and theatre tracks. Disabling competition freezes them. Old enabled portfolios start fresh studios on their current date. No retroactive changes to player receipts, career storage, base prices, distribution formulas or standalone simulation.
- Local verification before pushing source: 328 unit tests passed, Android test sources compiled, release lint passed with 0 errors and 49 existing warnings. Regression coverage includes shared screens, independent financing, cast affordability, reinvestment, old saves, mid-run reload, pause and calendar jumps. Previous commit 32107e6 passed build and device CI.
- Pending verification: run the dashboard on phone and TV, including long jumps, relaunch and toggle behavior. No Google Play publication.

## 2026-12-18 | Sandbox distributor contracts, OTT negotiations and AI market

- Prior interactive distribution checkpoint b7fd9cb: Android build #225 and device tests #154 passed.
- Before opening-day collections, choose one distributor: existing standard-wide terms, regional (50% producer share/75% market request cap), or independent (55%/50%). Terms lock after the first collection; existing price and screen controls still apply below contract cap. Circuit receipts use negotiated share and saved daily rows retain contract identity; legacy default is unchanged.
- Unsold theatrical films can negotiate StreamVista/CinemaPlus deals after seven collection days and before day-28 settlement. Offers use existing performance-based OTT valuation and counter-offer risk; negotiated/withdrawn offers persist for the current quote round. Accepted rights pay at the existing 28/56-day window, or acceptance if already due. Guaranteed/direct-streaming or settled films cannot sell twice. Post-settlement negotiation is intentionally excluded to preserve immutable results.
- Optional AI market switch in calendar mode uses existing EmpireMarket rounds to generate deterministic named rivals, genres, budgets and staggered releases; active announcements subtract market screen availability and audience pressure through the existing forecast. Upcoming rivals are visible on the studio dashboard. Rival finances and complete independent rival production/exhibition runs are not yet simulated; these are market-level competing announcements, not a persistent rival career.
- Added contract, negotiation, payment, double-sale, AI competition and persistence tests. Latest CI pending.

## 2026-12-18 | Interactive sandbox distribution management

- Prior live-release checkpoint 8d291a9: Android build #224 and device tests #153 passed.
- Calendar film results now include next-day distribution controls: use planned opening/later price or select an explicit price class; cap screen requests at 0/25/50/75/100% of market capacity; and buy a three-day promotion for ₹6L (existing Circuit 25% demand uplift). Screen cap is a request, not guaranteed allocation; scenario market supply and competition remain in force. Zero request releases the film's claim on the shared pool.
- Changes save immediately and apply to the next calendar collection day, never to past records. Campaigns cannot overlap or start with fewer than three days remaining. Campaign costs are included in cash result and final settlement, with no wallet restriction. Completed and streaming-only runs cannot be edited.
- New daily ledger rows record price class, requested cap and promotion status; old saved rows and runs load with compatible defaults. Existing career and independent-simulation behavior unchanged. Added engine/model regression tests for pricing, zero screens/reopening, campaign duration/cost, finalization and migration. New CI pending.

## 2026-12-18 | Calendar-driven theatrical and streaming receipts

- Prior studio-calendar checkpoint c6eb002: Android build #223 and device tests #152 passed.
- New calendar premieres initialize a persistent live release and advance one theatrical day per studio tick (28 days). Overlapping live movies share the existing Circuit allocation, with saved ticket, seat capacity, screen, show, exact rupee gross and producer receipt records. New releases affect only future booking days. Clock jumps are disabled while a live release is collecting or awaiting payment. Prior independent/legacy results remain unchanged.
- Guaranteed OTT payment timing is configurable at premiere or 28/56/90 days after theatrical release (28 default); direct streaming pays at premiere with no theatrical booking. Cash result includes only received rights. Calendar films auto-settle when collection and payment finish; date, daily ledger and settlement persist without replaying past days.
- Dashboard and film results show current gross, admissions, occupancy, screens, daily receipts and streaming due/received status; detailed history expands to all collection days. Calendar mode cannot be switched off during an active live release from the dashboard. Movie costs remain the sandbox engine's final cost, not a daily cash wallet. Guaranteed rights only; negotiated offers, contractual bonuses and career integration remain future work.
- Added unit coverage for single-film parity, staggered shared slate parity, exact ledger persistence, 28-day completion, delayed rights and direct streaming. New CI pending.

## 2026-12-18 | Optional shared studio calendar

- Prior owned campus booking checkpoint 82564e5: Android build #222 and device tests #151 passed.
- Optional studio calendar advances one day per work tick, including manual idle days. New projects schedule their start at the target release less standard stage work, or today if the target is already close. Unstarted films can switch between today and target-based start. Existing saves default to unrestricted mode and retain their original results.
- Future starts and the final premiere hold do not reserve resources or incur conflict delays. Run ready films automatically skips periods with no eligible work to the next ready scheduled event; manual step and jump are available. Shared resource queues still accrue delay. Actual completion cannot precede the requested release date and records a release-date floor so a late film's subsequent report uses its actual studio date (subject to the existing engine's release-day bounds).
- Dashboard, individual production, and 3D campus reservation view show calendar dates. Estimated release accounts for remaining stage work; it excludes unknown future decisions/queues. Individual screens defer work advancement to the dashboard when calendar mode is enabled.
- Added unit and Compose device tests for date gates, resource availability, idle jumping, late releases, no double-counted delay, and legacy persistence. New CI pending. Continuous theatrical daily collections and simulation calendar integration with career mode are not yet implemented.

## 2026-12-18 | Owned campus bookings and 3D reservation view

- Previous optional resource scheduling checkpoint 0eb738b: Android build #221 and device tests #150 passed.
- Optional "Reserve owned campus assets" condition uses the same fully equipped craft departments as the movie's frozen campus snapshot and the engine's in-house sourcing. Each craft has one exclusive facility and equipment package, reserved atomically for the current stage. Films using distinct departments, outsourcing partial builds, or using different stages can proceed together; queued films advance when the bundle frees and accumulate existing delay days. Capability tiers affect quality/cost as before, not duplication of inventory. Unrestricted play remains default.
- Studio productions link directly to the editable 3D campus. The campus highlights current-layout departments reserved for the next studio tick, displays the assigned movie when a plot is opened, and flags reservations from older snapshots if their buildings were removed from the current layout. This is a next-tick reservation preview when paused, not background real-time activity. Existing frozen movie conditions and career inventory remain unchanged.
- Added tests for same-asset contention, distinct/partial ownership, stage separation, unlimited mode, atomic reservation and persistence. New build/device verification pending. Exact live career rental/inventory scheduling, calendar integration and further 3D visual fidelity remain pending.

## 2026-12-18 | Optional shared production resources

- Previous shared-release checkpoint 34d6f41: Android build #220 and device tests #149 passed.
- Sandbox studio dashboard now has optional cast/director conflicts and independent limits for crew teams, equipment kits and studio spaces (unlimited or one to four per stage). Unlimited remains the default, with no wallet restrictions. The capacities represent abstract stage-level pools, not individual inventory items or real-world scheduling.
- Ready films reserve their full resource bundle atomically each studio tick. In-progress stages take priority, then older films; blocked films wait and accumulate one release-delay day per tick. Distinct stages can use separate pools simultaneously. Completed films and films awaiting decisions hold no resources. Limits and resource delay persist; older saves default to unlimited. With limits enabled, individual film screens defer advancement to the shared dashboard to prevent skipping queues.
- Added regression tests for unrestricted mode, cast/director bookings, crew/equipment/studio capacities, priority, delay and persistence. New Android CI pending. Exact craft inventory/booking integration, continuous career calendar and photorealistic 3D remain pending.

## 2026-12-18 | Shared sandbox theatrical releases

- Previous multi-film checkpoint: Android builds #218 and #219 and device tests #147 and #148 passed.
- Completed sandbox films can be settled together in a shared daily theatrical circuit. Overlapping films compete for the most restrictive active screen forecast, while direct-streaming and zero-screen films do not compete. Nonoverlapping films retain their independent outcome. External rivals and demand remain scenario-specific.
- The studio dashboard distinguishes independent previews from settled results and aggregates only settled profit and costs. Shared results persist with project IDs and cannot be retroactively changed by future settlement batches. Finish intended competitors before settling; competition is limited to an explicit batch, not between past and future batches. Existing portfolio saves load unchanged.
- Added regression tests for allocation competition, nonoverlap, streaming/zero-screen isolation, result persistence and immutable settlement. New CI and physical-phone validation pending. Shared crew/asset capacity, continuous calendar and photorealistic 3D remain pending.

## 2026-12-18 | Multi-film sandbox studio portfolio

- New persistent production dashboard keeps multiple independent movie projects instead of replacing the existing session. Add another movie from current setup, open its interactive stage scene, and return to the dashboard. The accelerated studio clock advances all films with locked stage decisions together until they need a new decision; pause, 1×/5× and manual step-all controls. Returning from a movie or reopening the studio resumes paused.
- Existing single-production saves migrate losslessly into the portfolio on first save. Stable project IDs, isolated frozen scenarios, removal confirmation, progress/next-decision status and aggregate completed-film cost/profit. Release dates within seven days warn of a clash (including specified delay); direct streaming is excluded. Films remain independent engine trials, not shared-market competitors, and opening a movie pauses the dashboard clock.
- Added parallel-tick, waiting/finished isolation, codec, release-clash and legacy migration/device persistence tests. Previous 214e098 build #218 passed, device #147 running at checkpoint. New build/device verification and physical-phone visual/performance QA pending.
- Remaining: simultaneous shared-theatre competition, calendar-driven career time, real shared crew/asset capacity and photorealistic graphics.

## 2026-12-18 | Playable sandbox movie production sessions

- New Play interactive production action freezes the current movie scenario (one run) and opens four live illustrated stages: pre-production, shooting, post-production, premiere/release. Choose fast track, standard or extra polish/campaign at each stage. Choices adjust target release date, bounded quality points, additional spending or release demand. Standard reproduces the existing simulation conditions.
- Stage progress is accelerated, with play/pause, 1×/5× and manual step; choices lock once per stage. The active session auto-persists separately from career/scenario saves, resumes paused after leaving, and can be explicitly replaced. Completed sessions calculate a real movie-engine report; their final conditions can be saved as a scenario. Stage-time progress is illustrative, not real elapsed production days.
- Optional stage quality term (±6) applies only to sandbox scenario engine calls, independent of equipment adjustment. Backward-compatible saved scenario codec; existing career defaults unchanged. The current interactive session handles one film at a time, not a continuous multi-movie studio career.
- Added unit tests for session/codec/persistence, deterministic standard outcome, accumulated impact and device stage choice/step/resume state. Previous e2eca62 build #217/device #146 passed; new build/device verification and physical-phone visual QA pending.

## 2026-12-17 | Articulated character activity and higher-detail models

- Replaced simple box-bodied workers with rounded torso/head geometry, joint-based limb poses, varied skin/hair/clothing palettes, and close-up eyes, ears, nose, shoes and clothing details. Six activities (walk, seated desk work, camera operation, acting, greeting, idle) reuse continuous poses; campus walking now follows a bounded loop without endpoint teleporting.
- Stage scenes feature seated office/editing workers, camera operator, expressive performers, and premiere guests. Equipment workbenches use matching poses; reduced-motion production scenes keep a fixed pose. Lower polygon counts for distant campus workers.
- Improved camera rig geometry with focus rings, shoulder pad, mount and viewfinder detail; replaced the rectangular entry beam with a segmented sandstone arch. No production costs, saves or ownership changes.
- Added joint motion cycle, ground clearance, distinct pose and path tests. Prior dee3efe build #216/device #145 passed; new build/device and physical-phone visual/performance verification pending. Still procedural stylized models, not scanned photorealistic human meshes or motion capture.

## 2026-12-17 | Campus lighting and architectural detailing

- Added Daylight, Golden hour and Night visualization modes to shared 3D campus controls, including fullscreen and sandbox. Sun direction, ambient/diffuse face shading, sky gradient, cached world-space building shadow polygons and night window/streetlamp illumination change together. Shadows follow relocated sandbox plots and remain in world coordinates while orbiting.
- Added recessed glazing, window frames/mullions, side windows, drainage pipes and roof/facade detail to the existing 29 procedural buildings. No gameplay, economy, asset ownership or save schema changes.
- World-space shadow and surface-normal unit tests plus Android lighting-switch/rotation and existing campus management regression coverage. Previous 1c791d2 build #215 and device #144 passed. New build/device and physical-device visual QA pending.
- This is improved stylized 3D lighting and architectural detail, not a photorealistic model/physically based renderer. Realistic character rigging and continuous production gameplay remain pending.

## 2026-12-17 | Equipment operation linked to sandbox movie trials

- Workbench shows illustrative movie-genre director briefs; power on, log settings, then explicitly apply the latest logged sample for that department. Saved settings restore when entering the room again. Attaching the studio freezes eligible owned/equipped settings along with assets; saved scenarios preserve the optional snapshot, and players can ignore it.
- Shared movie engine accepts a sandbox-only bounded quality adjustment: one point per equipment category for close brief match, minus one for distant match, averaged within each category to prevent stacking. At most ±5 points; no change to career saves, costs or budget. The quality adjustment is visible before the run and in reports. These are game-design parameters, not real technical exposure or audio standards.
- Improved interiors with textured floor/wall surfaces, more detailed desk edges, display stands, and monitor interface details using existing material atlas. Procedural render remains stylized; photorealistic geometry and physically based lighting are still outstanding.
- Added deterministic quality/ownership/codec checks and device application persistence assertions. Build #214/device #143 still running when preparing this checkpoint; new verification pending.

## 2026-12-17 | Interactive sandbox equipment rooms

- Built, equipped sandbox craft facilities now open full-screen orbitable practice rooms. Five operation types cover camera pan/focal length, lighting intensity/color warmth, audio gain and monitor level, editing timeline/playback speed, and display exposure/saturation.
- Control changes alter the actual procedural camera mesh, lighting beam/pool, synthetic audio console meters, edit playhead or grading color patches. Worker animation runs during operation; floor and room detailing improved. Start/stop, log control-setting samples, reset, and close. Controls and sample logs are session-local; they are illustrative controls, not calibrated optical/acoustic physics or actual video/audio recording.
- Added control bounds, power gating, sample snapshot, craft mapping and Android workbench navigation/logging/isolation tests. Prior revision 286e89f passed build #213 and device tests #142; this revision's verification pending.
- Remaining: photorealistic model assets, physically detailed equipment simulation, additional departments and direct movie-production decisions tied to these operations.

## 2026-12-17 | Sandbox placement test correction

- Device tests #141 passed; build #212 compiled but reported one failed unit test (280/281 passed). The test's intended free ground at (6.75, -6.75) was inside the 1.38-unit clearance of the camera plot at (5.38, -5.4). The placement rejection was correct.
- Preserved the collision guard and made the rejected coordinate an explicit regression assertion. The successful placement now uses clear ground at (6, -7.25), with explicit non-null diagnostics, quarter-unit snapping and persistence round-trip verification.
- Verified the two coordinates against the default 29-plot geometry; new GitHub build and device verification pending. No gameplay, economics or career layout changes.

## 2026-12-17 | Editable 3D sandbox layout

- Sandbox plot management now provides Move / swap: choose a craft plot, tap clear ground to reposition it on a quarter-unit grid, or tap another craft plot to exchange positions. A selected-plot indicator and searchable facility picker work with the existing orbit/zoom view. Clear ground excludes roads, perimeter, entry structures, fountain, landscaping and occupied plots; no money or career unlocks apply.
- Campus rendering, shadows, labels, crew previews and hit testing use the same saved world coordinates. Layout persists separately from assets; reset restores positions without removing equipment or buildings. Original career geometry and saved movie economics remain unchanged.
- Added tests for world-to-screen inverse projection, valid and rejected placements, swap/codec and on-device swap/reset persistence. Previous 0ec45e3 build #211 and device #140 passed. This revision's build/device verification and visual QA pending.
- Buildings remain procedural meshes and roads/scenery fixed; no arbitrary terrain editing or manual equipment operation yet.

## 2026-12-17 | Persistent unlimited 3D sandbox campus

- Separate 3D studio builder inside Simulation Mode. All 29 existing interactive craft plots support immediate construction, equipment, five tiers, downgrade and removal with no money or unlock requirement. Build-all presets, activity preview and confirmed clear; assets persist in sandbox-only preferences.
- Attach a frozen campus snapshot to a movie scenario. Equipped departments use the real in-house crew source and equipment quality bonus; incomplete departments retain external crew. Talent contracts still use the contracted source. Movie results exclude campus acquisition/upkeep; no career state or balance is changed.
- Saved scenarios preserve campus snapshots with backward-compatible optional JSON; paired comparisons can compare equipped and outsourced studios under matched market conditions.
- Added engine/codec and Android builder persistence tests. Previous interactive stations commit 121d40e passed Build #210 and Device #139; this checkpoint's CI and visual device review pending.
- Fixed campus plots, stylized procedural geometry and preview-only activity remain limitations; freely placed buildings, realistic assets, direct equipment operation and continuous unrestricted career gameplay remain pending.

## 2026-12-17 | Interactive production departments

- Full-screen live production scenes now include 11 orbit/zoom-aligned station markers for script, direction, production coordination, camera, lighting, performers, editing, grading, sound, publicity and distribution. Scrollable station controls are available when markers leave the viewport.
- Selecting a station shows its function, actual booked crew source/fee and ownership status. Manage department opens the real existing craft/asset manager (pauses the clock) without adding inventory or bypassing career rules.
- Camera geometry now has lens rings, glass, monitor, battery and handle detail. Existing stylized procedural meshes remain; photorealistic art and direct crew/equipment operation are pending.
- Build #209 and device tests #138 passed on 6ffda7f. Added stage station selection and detail assertions to the real production gameplay regression; new build/device tests pending. No economy or save format changes.

## 2026-12-17 | Simulation scenario device-test correction

- Build #208 passed; device tests #137 recorded 42 passes and one failure. The saved-scenario test matched both the editable movie title and a saved-scenario button, so it could not inject a touch.
- Added stable per-scenario load and baseline selectors keyed by saved ID, and updated the test to use them. No numerical or save-format changes. Regression rerun pending.

## 2026-12-17 | Saved simulation scenarios and matched comparisons

- Independent sandbox presets persist in dedicated preferences; save, reopen or delete named movie conditions without touching career data.
- Matched baseline/challenger trials reuse the same release environment, incident/delay, random seed and repetition count. Each film retains its cast, story, crew, rights fee and additional expense. Compare average profit, quality, paired wins/ties/losses; these are independent trials, not simultaneous head-to-head distribution.
- Budget target now affects only the benchmark, not indicative crew quotes. Added deterministic pair/target tests, complete scenario codec round-trip, and on-device save/reopen/compare coverage.
- Previous 811b094 build #207 and device tests #136 passed. New workflows and physical-device visual checks pending. Persistent unlimited 3D career gameplay, simultaneous movies and deeper graphical interactions remain future milestones.

## 2026-12-17 | Cinema Empire Simulation Mode (first sandbox checkpoint)

- Separate entry on the career menu; no CareerStore writes, career unlocks, casting availability, cash balance, story-market rotation, or booking restrictions. All packaged actors, actresses, directors and story entries searchable.
- Uses existing FilmPlan, production quality engine and 28-day Circuit admissions/revenue model in isolated experiments, with indicative crew rates, indexed story acquisition cost, and explicit optional guaranteed streaming rights.
- Adjustable release date, screens, competitor releases, audience demand, festival, opening/later ticket prices, opening window, reach, forced incident response, extra expense and delay, seed, and 1/10/50 repetitions. Budget is a benchmark only. Reports profit, total cost, studio receipts, quality, admissions, daily collections and profit range.
- Pending: build, deterministic sandbox tests, full device regression and phone visual review. This is a standalone film experiment, not yet unrestricted persistent campus/career gameplay. Supporting-cast/asset scenario controls, multi-film comparison and saved scenarios remain future work. No normal economy or saved-career schema changes; no publish.
- Previous production-stage commit a6967fd passed Android build #206 and device tests #135.

## 2026-12-17 | Interactive production stage and financial presentation

- Converted the production set inspector to full-screen interactive orbit/zoom; added richer planning and editing rooms, shooting equipment and theatre staging using real projected geometry. Illustrative scenery is not new studio inventory.
- Compact active-film budget, top cost categories, optional expanded full breakdown; clarify estimates vs cash ledger. Film agreements and story detail are expandable. Existing budget, save, production scheduling, and theatrical settlement formulas are unchanged.
- Opening report distinguishes pending collection from a recorded zero; shows first-day gross when recorded, otherwise actual collections-to-date. Final report shows studio revenue and costs separately and a stronger verdict presentation.
- R12 commit 694ade4 passed build #205 and all 42 device tests #134. New build and updated full-screen navigation test pending; physical phone verification and more realistic art/interactive stage operations remain pending.

## 2026-12-17 | Cinema Empire campus presentation follow-up

- Career selection now uses the approved film-city concept artwork as a vision of the developed studio; the playable campus keeps real ownership and empty plots.
- Added an immersive full-screen orbit/pan/zoom mode, larger controls, zoom-dependent facility labels, a searchable craft/district picker, perimeter walls and surrounding landscape. Road layout avoids the center office plots.
- Existing save format, financial rules and facility purchases untouched. Added full-screen navigation and screenshot coverage to the device test.
- Pending: GitHub Android build and device tests, visual verification on the user's phone, later higher-detail buildings and production animations. No production publish.

## 2026-12-12 | Closed Testing 1.2.2 (14)

- Integrated 157a250 on release/closed-testing-1.2.2. Prior release source remains at cinema-bid-1.2.0-closed-testing (5ccc0d8). Keep the installed track until verified. For recovery ship a higher-code compatible fix, never uninstall or clear data.
- 269 JVM tests passed. Release lint and bundle passed after whitespace-only correction in ReleaseOperations.kt. No new gameplay or save edits. Prior API 35 synthetic saves passed. Physical Play upgrade remains unverified.
- Pending Play access, code check, local upload-key signing, certificate verification and Alpha upload. No Production changes. Use docs/ISSUE-41-CLOSED-TESTING.md with the new version.
- Next week prioritize real saves, four-game phone/TV, LAN and offline checks, beginner feedback and lint warnings. Review theater occupancy discontinuity, equipment upkeep, OTT reliance and contingency coverage separately.

# Cinema Empire development status

## Matched theater economics review (2026-12-12)

- Continues 218c739 on development/story-economy-review only. Index new rights and resale, whole lead quotes, supporting roles, incidents and new streaming offers. Post-release pricing already uses nominal receipts and cost. Keep historic prices and signed terms. Movie success formulas and the two existing theater revenue methods are unchanged.
- CE_MATCHED writes a matched panel, default CE_SEEDS=63, each seed paired across four ownership states and OTT off/on. Opening acquisitions use cash to isolate asset effects. MarketCoverageTest with CE_VENUE writes the ticket split controls. Application 732bd69 passed the four focused checks, 269 JVM tests in the full suite and three API 35 instrumentation checks. Cold medians were 773 ms for catalog access, 380 ms per 100 plans and 74/87 ms write/read for the synthetic 50-film snapshot.
- 504 paths across 63 matched seed blocks, 12,442 settled films. Healthy 357, distressed 11, dormant 136 and no proxy closure. Seven incident stops. Film profitability 29.33% without pre-release OTT versus 63.03% with it. The optional reserve covered 27.24% of settled films. These are descriptive results without tuning. See Cinema_Empire_Ownership_and_Inflation_2026-12-12.pdf for definitions and limitations.
- Basic kit upkeep alone requires 400 eligible shooting days per year at base rates, before rentals or resale. Ordinary theater returns change sharply at 50% occupancy. Review both costs before integration.
- Ordinary programming uses occupancy proxies without a ticket ledger or distinct payroll and maintenance. Evaluate separately before integration. Review slow-device performance and real player saves when available.

## Studio continuity and production estimates (2026-12-12)

- Continued from ecba678 on development/story-economy-review only. No fixed debut target. Named roles, separately signed supporting performers and background calls reconcile in a persisted pooled invoice. The draft shows an advisory buffer and flags incomplete crew quotes.
- Single-round ticket indexing and theater purchase/resale indexing for market studios. A booked local screen replaces one house program, retains running expense and leaves other theaters operating. Existing distribution splits, audience behavior, tax and profitability rules remain in place.
- 1,000 invoice cases checked, 975 complete opening-day quotes. A second production waits for a transport supplier in the overlap test. The five new focused checks and four related tests passed after correcting ticket rounding and testing the booking conflict. The full rerun passed 264 JVM checks and two Android tests including a generated historical fixture. Three emulator cold-process measurements had median catalog access of 727 ms.
- App commit 8aceaec: 84 paired paths from two seeds, 83 reached day 7305, 73 recorded a settled film released in the final year, 2,269 settled films and 49.45% profitable. No automatic bankruptcy. Hard 81000 star-led stalled at CE-0114-I03 with all cash committed. The CE_BRIDGE replay confirmed denied credit at credibility 23. Reserving the optional cushion led to 31 premieres by day 7305 without new credit. Median ending real cash in the bundled ownership arm was 8.5 times that in the comparator. Audit ordinary theater cash before integration.
- Reproduce with CE_MATCHED pointing to a fresh CSV and CE_SEEDS=2 for the 20-year paired simulation. CE_QUOTES captures the catalog from StudioContinuityTest. Use the ecba678 synthetic instrumentation fixture for compatibility testing. Real archived player saves, idle theater economics and non-indexed legacy prices remain review items.

## Story economics review (2026-12-12)

- Development branch only, based on development/story-gameplay-1000 at 866a286. New UI studios use newMarketStudio. Existing studios retain their original economy and signed prices.
- Added 90 newcomer profiles, workload and equipment quotes for the integrated catalog, practical incident suggestions, indexed costs, daily admissions with simultaneous release allocation and adjustable release terms. Keep the original OTT and accounting flows.
- The first combined build failed four legacy checks. Separating new-studio rules restored 257/257 unit checks. The first strict pilot rejected 582/582 bids. The scoped revision built CE-0978 for 48 lakh on all difficulties, with three theatrical losses. One later 47 lakh release profited with OTT.
- d3c680f passed 257 JVM checks, then two additional package and simultaneous release tests passed separately. One API 35 emulator instrumentation test passed (catalog and people 655 ms, 100 auto-plans 541 ms). The 30 matched seeds across seven policies and three levels yielded 6,115 releases, 45.66% profitable. 561 of 630 finished ten films. All 69 stops were rejected slates, not confirmed bankruptcies.
- Run testDebugUnitTest and opt into MatchedEconomyTest with CE_MATCHED pointing to a fresh CSV outside the repo and CE_SEEDS per difficulty. Android smoke test is StoryEconomyDeviceTest. Pending final balance, physical device profiling, archive migration and mixed distribution stress testing. No main or QA integration approved.

## Story marketplace integration (2026-12-12)

- Based on QA 454f98f. Rebuild the offline resource with Python 3.12 and tools/build_story_resource.py, passing data/stories/cinema_empire_stories.json from the story archive 7b36751. The generator enforces the source SHA-256.
- 500 legacy stories and 1,000 imports use independent offer rotations. Existing IDs, rights postings and contract prices remain intact. Three shared premise pairs use distinct synopses. Stage schedules, critical crafts, location needs, optional cast slots and seeded incidents feed native gameplay.
- Offline testDebugUnitTest passed 255 tests. mergeDebugJavaResource included the 392,606-byte catalog. For the economic sweep, set CE_STORY_AUDIT to an unused absolute CSV path outside the repository and rerun ImportedStoryTest with --rerun-tasks.
- Across 3,000 first offers, 1,902 released and 21.24% of releases profited. No strict ₹50L bid qualified in 582 attempts. Of 600 ten-film starts, 33 completed. The harness stops on rejected proposals, not just insolvency.
- Pending: test Android upgrades and archived player saves, confirm casting assumptions, model conditional savings only against verified paid invoices, and calibrate low-budget quotes. Unnamed roles are planning counts. Negative incident prices never create automatic credits.

## Issue #41 — P0 finance checkpoint

- Base: `cinema-bid-production-budget` at `324b8fd6edbd6093d900c820bf2a2afe13649fdf`, the latest integrated 1.2.1 candidate source at inspection. Compared with its ancestor `cinema-empire-release-preparation` at `63aca28619ac070222b7d23ad376267719e3b8cb`. The tracker contains earlier APK and LoveStory evidence. The tester's exact installed APK and original career save are still needed to reconcile that report.
- Deterministic fixtures cover a month-end premiere blocked despite sufficient film cash, protection for a second film, a first-film financing shortfall, and nonzero stale fees attached to already-covered craft selections. The older LoveStory figures remain open for transaction-level reconciliation.
- Month-end theater bills and negative theater operations respect committed film cash. Premiere protects other films without requiring an extra month of studio expenses at settlement. Funding forecasts show estimated cash after commitments, dated receipts and scheduled bills. New purchases and discretionary incident spending still account for upcoming bills.
- A 12-month production bridge caps borrowing by film commitments, credibility, signed receipts and existing liabilities. Financing is available from blocked production decisions or Studio recovery. Facility sales and mortgages are available in a shortfall, along with date changes and the existing confirmed studio restart. Loans post cash and matching debt.
- Sourcing, commitments, invoices and release totals use the same fee rule for included craft assignments. The save schema and historical invoices have no migration.
- Gradle passed all 213 debug unit tests and compiled Android instrumentation, including the new legacy-save fixture. The initial Gradle run exposed an Android stub JSONObject in the existing OTT persistence test. The JVM suite now uses a test-only JSON dependency. Android instrumentation execution remains pending.
- The expanded first-film matrix completed 10,000 seeded scenarios with no cash or invoice reconciliation failures. 5,315 films were profitable, with profitability ranging from 9% to 92% across difficulty and strategy combinations. The marketplace tests verified 500 rotating stories and 100 per genre.
- Coverage pending includes the tester save, on-device reload and repeat-settlement checks, 1/5/10/25-year end-to-end careers and the four-game tester triage. Empire-named bundled image files total 3,683,126 bytes across 103 resources. The asset cap automation and poster simplification remain open.

## Story marketplace integration (2026-12-12)

- Based on QA 454f98f. Rebuild the offline resource with Python 3.12 and tools/build_story_resource.py, passing data/stories/cinema_empire_stories.json from the story archive 7b36751. The generator enforces the source SHA-256.
- 500 legacy stories and 1,000 imports use independent offer rotations. Existing IDs, rights postings and contract prices remain intact. Three shared premise pairs use distinct synopses. Stage schedules, critical crafts, location needs, optional cast slots and seeded incidents feed native gameplay.
- Offline testDebugUnitTest passed 255 tests. mergeDebugJavaResource included the 392,606-byte catalog. For the economic sweep, set CE_STORY_AUDIT to an unused absolute CSV path outside the repository and rerun ImportedStoryTest with --rerun-tasks.
- Across 3,000 first offers, 1,902 released and 21.24% of releases profited. No strict ₹50L bid qualified in 582 attempts. Of 600 ten-film starts, 33 completed. The harness stops on rejected proposals, not just insolvency.
- Pending: test Android upgrades and archived player saves, confirm casting assumptions, model conditional savings only against verified paid invoices, and calibrate low-budget quotes. Unnamed roles are planning counts. Negative incident prices never create automatic credits.

## Issue #41 — Financial validation and career checkpoints

- The game clock and premiere use the same settlement functions as the simulator. Successful transitions save the game and its cash journal together. The persistence guard rejects replay from a stale snapshot, and the production model rejects a repeat close for a posted date or a second settlement for a released film.
- Discretionary spending accounts for the full bank installment, previous bills, scheduled payroll and its annual bonus, and estimated tax. Talent agreements distinguish the signing fee from the per-film rate, respect reserves, and can be renewed after expiry without reusing their ID.
- One seeded career per difficulty used affordable casting and crews, scheduled releases, and selected the strongest available modeled OTT offer. Each run reached years 1, 5, 10 and 25 with 3, 16, 33 and 84 releases respectively. The test reconciles every day and premiere, rejects duplicate posts, and checks committed production funding. Targeted scenarios cover bridge eligibility and concurrent films through month-end and premiere, plus a dated OTT guarantee and performance bonus paid once. The clean finance Gradle build passed 218 unit tests and compiled Android instrumentation.
- At year 25 Easy ended with 83 profitable releases and ₹33,805L cash, Normal with 82 and ₹29,718L, and Expert with 78 and ₹25,383L. No run needed to delay a film for cash. These results describe a guided policy on one seed per difficulty. Player-facing balance still needs validation under more varied choices.

### Tester build trace

The owner identified the Play tester version as 1.2.0. The integrated repository has several version-code-12 source checkpoints, including the closed-testing build source at `c3bfb26` and the branded rebuild at `4e33d4b`. Both use the approved budget as base cost, add craft and event charges at release, require cash for future payroll at premiere, and gate regular loans behind three completed films. The newer code-12 branch also includes itemized costing before the later 1.2.1 bump. The version name alone therefore cannot select the exact uploaded revision. GitHub listed no release assets or Actions package from the integrated code-12 branches. A build link or fingerprint and the original career save would resolve the remaining LoveStory discrepancies.

## Story marketplace integration (2026-12-12)

- Based on QA 454f98f. Rebuild the offline resource with Python 3.12 and tools/build_story_resource.py, passing data/stories/cinema_empire_stories.json from the story archive 7b36751. The generator enforces the source SHA-256.
- 500 legacy stories and 1,000 imports use independent offer rotations. Existing IDs, rights postings and contract prices remain intact. Three shared premise pairs use distinct synopses. Stage schedules, critical crafts, location needs, optional cast slots and seeded incidents feed native gameplay.
- Offline testDebugUnitTest passed 255 tests. mergeDebugJavaResource included the 392,606-byte catalog. For the economic sweep, set CE_STORY_AUDIT to an unused absolute CSV path outside the repository and rerun ImportedStoryTest with --rerun-tasks.
- Across 3,000 first offers, 1,902 released and 21.24% of releases profited. No strict ₹50L bid qualified in 582 attempts. Of 600 ten-film starts, 33 completed. The harness stops on rejected proposals, not just insolvency.
- Pending: test Android upgrades and archived player saves, confirm casting assumptions, model conditional savings only against verified paid invoices, and calibrate low-budget quotes. Unnamed roles are planning counts. Negative incident prices never create automatic credits.

## Issue #41 — Four-game usability audit

The owner approved [cinematic feedback](https://github.com/khemanthkota/tollywood-tycoon/issues/41#issuecomment-7452131782) and [first-session and replay usability](https://github.com/khemanthkota/tollywood-tycoon/issues/41#issuecomment-7452196076) after the initial finance checkpoint. The following came from reproductions or source review of the integrated application. The available attributable tester report covers Empire’s LoveStory career.

| Severity | Game | Evidence and existing features |
| --- | --- | --- |
| High | Empire | The delayed premiere, charge reconciliation and recovery scenarios now have deterministic coverage. Existing guided setup, deadlines, difficulty visibility and forecast screens remain the entry points. Closing the original report still requires the exact tester save and build. |
| High | Auction | A host could bypass the auction, late arrivals could enter after start, and a leader could raise their own bid. Another player's submission could clear cast selections. The existing auction already has countdowns, celebrity reveals and winner presentation. |
| High | Trivia | Double Next skipped a question in all 21 solo industry and difficulty configurations tested. Embedded help altered answers' visible text and broke correct/incorrect highlighting. The bundled 18,000 entries are marked unverified. A playable bank needs separate structural and editorial checks. |
| High | Codewords | Uncovering an opponent’s last card left the solo board active at zero cards. A nested help control could intercept taps on a tile. LAN already has authoritative wins and a shared timer. |
| Medium | TV/LAN | The auction clock froze between packets and the join QR used an external service. Validate host and player roles, reconnect, the offline join address, and usable focus order under equivalent TV input. |
| Pending evidence | All games | Test first-run comprehension, pacing and repeat-session depth with voluntary participants on phones and actual TV controls. Local automated interaction tests provide regression evidence for the exercised paths. |

### Implemented and checked

- **Empire.** Added a green clapperboard action, confirmation only after a successful save, and short procedural casting, stage, premiere, award, financing and streaming cues. Added confirmation vibration and reduced-motion controls alongside mute. Poster backdrops use the saved story or original premise when available. Existing portrait and age variants remain. Removing pose albums and cast composites reduced Empire artwork to 1,911,206 bytes in 69 bundled files. Gradle checks the 5,000,000-byte limit.
- **Auction.** Both LAN servers enforce start, phase and bid-price rules. The Android host renders join QR locally. Phone cast selections survive another player's submission, and the TV clock runs between packets. The winner banner leaves controls accessible. ZXing round-tripped the locally generated SVG in a CPU test.
- **Trivia.** Solo scoring and answer feedback handle rapid taps. Imported unreviewed questions stay out of scored rounds until reviewed. LAN preserves real Expert sets, uses a labeled fallback where Medium is sparse, and guards submissions by question.
- **Codewords.** Ends when either team uncovers its last card. Removed nested help controls from gameplay tiles, preserved elapsed time across visibility changes, and kept team assignment IDs separate from reconnect credentials. Trivia and Codewords use optional tones and haptics with reduced-motion support.
- **Party navigation.** The shared TV Party Play screen now explains the actual phone, QR and TV join flow. Offline Chromium exercised 10 pages at 360 × 640 and 1920 × 1080 with keyboard focus and reduced motion. A further run completed all 21 solo trivia setups and exercised the Codewords win and pause/replay paths plus scripted LAN views.
- **Balance.** Matched 720 first-film setups with 1,440 settlements. On Expert, the guided policy with hidden incident-quality scores was profitable 95/120 with OTT and 51/120 without it. The visible cost-and-delay policy was profitable 12/120 with OTT. Payouts remain at established rates pending evidence from real play choices.

### Combined checkpoint verification

- The four-game checkpoint at `74d2876` passed 227 Gradle JVM tests and 28 Node tests. Android instrumentation sources compiled and debug APKs assembled. The app keeps `com.cinematycoonbid.game` and the phone and Leanback launcher activities.
- Chromium passed the offline layout and keyboard checks at phone and TV viewport sizes, including a complete Auction practice loop. The embedded server passed isolated loopback checks for Auction, Trivia, and Codewords. These results cover scripted inputs and the exercised game loops.
- API 35 software-emulator attempts installed the debug packages. The finance build hit an app startup ANR. The precompiled combined build started the portrait test, then timed out without a completed suite. The finance-only retry also timed out. Android regressions remain compiled and need a reliable device or hardware-accelerated emulator. The cinematic status layer now leaves overlapping input controls interactive, with an Android regression for a pointer tap through the visual layer.
- Release gates still include the exact 1.2.0 tester artifact and LoveStory save, real phone-to-TV gameplay and QR scanning, independent trivia fact review, and voluntary first-session and replay playtesting.

## Completed

- APK source checkpoint `c082b03` includes the available-cash header, finance dashboard, story-aware supporting cast, supplier quotes, and Learning Center.
- Recovery checkpoint `4449d84` preserves later local commits and exact snapshots from four worktrees under `recovery-snapshots/`.

## Pending

- Finish end-to-end gameplay verification for the recovered changes on Android phone and TV.
- Complete Android CI and TV validation before merging gameplay changes into `cinema-empire`.

## Known bugs and limitations

- The Android roster-to-gallery test timed out before completing.
- The original dual-lead conflicts remain archived under `recovery-snapshots/cinema-gameplay-corrections/`.

## Test results

- Previous APK checkpoint `c082b03` with test-only follow-up `f90a2f3` passed 134 JVM tests. API 35 checks passed for finance, practice, three persistence cases, and premiere artwork.
- The recovered integration checkpoint has its own test results below.

## Recovered integration checkpoint

App source for this checkpoint is `711f9f1b01dd8e6e88cf3a52da0307312101a432`, pushed to `cinema-empire-recovered-integration` before APK assembly.

| Recovered worktree | Integration | Scope |
| --- | --- | --- |
| Gameplay corrections | `4a73a98` | Separate actor, actress, and director choices, cast booking and fee checks, combined credits, staged theatrical receipts, budget planner, and ensemble poster inputs. |
| Balance and deadlines | `7b3c0e6`, `711f9f1` | HUD hosted directly over the game screen, deadline selection retained when the list changes, and Android interaction tests. |
| Visual library | `7cd27c6` | Poster cards, filters, sorting, credits where recorded, financial reports, and commercial tiers independent of quality. |
| OTT valuation | `711f9f1` | Open offers refresh from a stable quote basis. Signed and expired offers keep their terms. Post-release sales use theatrical results to date. |

### Requirement review

The checkpoint integrates **4/4 recovered worktrees (100%)**. The program denominator is 67 numbered requirements. A requirement earns full credit only when all of its approved conditions are implemented and verified. The deadline HUD (#65) is the one item verified against its feature criteria in this batch, **1/67 (1.5%)** of the full list. This is new verification coverage, not the overall program completion rate. The partial implementation ranges below receive no full credit from this checkpoint.

| Approved requirements | Existing evidence and remaining work |
| --- | --- |
| 1–15 | Core production, event scheduling, market intelligence, time controls, talent scouting, exhibition, theater ownership, finance, and basic progression exist. Rich industry simulation, dynamic publicity, theater operations, and manager coverage remain partial. JVM scheduling tests reach all 100 events across seeds and check all 300 choices. Android gameplay coverage for the individual events remains open. |
| 16–31 | Existing systems include deadlines, story purchase, casting fit, craft choices, creative control, test-screening logic, rival activity, finance, relationships, and licensing. Expanded resource planning, certification, financing, comprehensive reputation, and industry systems still need work. |
| 32–41 | Story choice is required, expanded searchable rosters exist, and all 24 requested crafts are represented in sourcing. Staff progression covers four specialties. Construction, full department staffing, and cross-production vendor capacity remain partial. |
| 42–51 | The global cash header, finance reports, profiles, practice, questionnaires, contextual help, supplier quotes, and performance analysis are available. Portrait and album coverage, actual recorded and localized training, and complete Android validation remain open. |
| 52–56 | Independent principal casting, film credits, three additional portraits, expandable budget review, and poster composition are integrated. Full genre expansion, full cast coverage in every event and publicity surface, and department allocation are still open. |
| 57–63 | The 28-day theatrical ledger, OTT valuation, cash-flow views, commercial tiers, poster library, and studio operations card are integrated. The theatrical run distributes the release forecast over time. Live changes to screen supply, ticket promotions, OTT bonus recognition against observed receipts, and career mastery redesign remain open. |
| 64–67 | Learning Center and deadline HUD are available. Narrated game recordings, device coverage, series of economy balance simulations, and full end-to-end regression remain open. |

### Validation

- `testDebugUnitTest`, `assembleDebug`, and `assembleDebugAndroidTest` passed for the pushed code checkpoint. All 142 JVM tests passed, including dual-lead bookings and credits, theatrical receipt idempotence, and OTT valuations and settlement.
- Nine API 35 emulator instrumentation tests passed for Android persistence of active and parked productions, story and casting data, supplier quotes, and finance records.

- Two Android HUD interaction tests passed, including activation over a scrolled screen at 10×, pause, review, and retention of selection when deadline entries change.
- The subsequent test-only balance matrix raised the JVM total to 143 passing tests. It simulated 960 films across five genres, three budgets, two lead configurations, and 32 seeds. Of these, 134 were profitable and none scored 100/100. The matrix uses a debut director and does not cover stacked event gains or long-term careers.
- The Android casting-through-Greenlight test started but did not return within 140 seconds. The original emulator save was restored byte-for-byte. The full phone and TV gameplay checks remain open.
- Manual smoke on the exact APK opened Studio and displayed its operations card and cash balance. A follow-up navigation attempt hit the emulator's “Process system isn't responding” dialog. A dedicated Android TV image was unavailable in this environment.

## Numbered requirement tracker

A row is complete only when its requested behaviors have been implemented and verified. **Complete 1/87 (1.1%)**, **partial 81/87**, **open 5/87**. This is verified coverage under the strict completion rule. The numbered additions in the later producer brief take precedence where headings 16–20 overlap earlier briefs. Earlier balance, presentation and validation work remains tracked under the corresponding later rows.

| # | Requirement | Status and outstanding acceptance |
| --- | --- | --- |
| 1 | Cinematic interface | Partial · Compact navigation and stage art shipped. TV and remaining small-screen flows need verification. |
| 2 | Studio identity | Partial · Studio branding and premiere labels exist. Awards gallery and visual growth remain. |
| 3 | Individual casting | Partial · Independent principal casting and search exist. Full contracts, scheduling and lifecycle remain. |
| 4 | Celebrity albums | Partial · Starter albums work in supported profiles. Full roster and genre coverage remain. |
| 5 | Market intelligence | Partial · First-film forecasts and rivalry exist. Demographics and regional forecasting remain. |
| 6 | Live production | Partial · Parked productions and stage deadlines exist. Richer daily activity and postponement remain. |
| 7 | 100 events | Partial · JVM scheduling reaches 100 events and checks 300 choices. Device coverage and contextual cascades remain. |
| 8 | Posters and publicity | Partial · Cast posters exist. Persistent scheduled publicity campaigns remain. |
| 9 | OTT and distribution | Partial · Quotes and signing exist. Wider rights and negotiated territories remain. |
| 10 | Premiere | Partial · Premiere art and staged collections exist. Live occupancy and premiere presentation remain. |
| 11 | Financial simulation | Partial · Accounts, tax, receivables and financing exist. Full cost allocation and longer cash-flow forecasts remain. |
| 12 | Theater ownership | Partial · Acquisition and daily margins exist. Ticket prices and screen scheduling remain. |
| 13 | Managers and employees | Partial · Managers and specialties exist. Delegation policy and staffing breadth remain. |
| 14 | Industry simulation | Partial · Rivals, news, relationships and bids exist. Full independent industry lifecycle remains. |
| 15 | Release calendar | Partial · Holidays, demand, screens and rivals exist. More booking and milestone integrations remain. |
| 16 | Deadline alerts | Partial · Overlays and automatic time controls exist. Deadline categories and device coverage remain. |
| 17 | Story acquisition | Partial · Story marketplace and original premises exist. Writer profiles, pitches and revisions remain. |
| 18 | Auditions | Partial · Story suitability and chemistry rehearsals exist. Fuller individual auditions remain. |
| 19 | Resource planning | Partial · Craft sourcing and budget review exist. Detailed logistics and insurance remain. |
| 20 | Director control | Partial · Creative agreements affect timing and quality. Broader negotiations remain. |
| 21 | Crew demands | Open · Persistent contract negotiation for work and travel requirements remains. |
| 22 | Test screenings | Partial · Simulation logic exists. Full release workflow and varied audiences need verification. |
| 23 | Competitor intelligence | Partial · Rival bids and releases exist. Confidential plans and rival production pipelines remain. |
| 24 | Investors | Partial · Bank loans exist. Investor and co-production share accounting remain. |
| 25 | Audience engagement | Partial · Marketing events exist. Scheduled publicity and touring remain. |
| 26 | Certification | Open · Classification rules, cuts, appeals and release delays remain. |
| 27 | Reputation | Partial · Credibility and relationships exist. Independent operational reputation dimensions remain. |
| 28 | Library rights | Partial · Post-release OTT exists. Renewals and broader long-term rights remain. |
| 29 | Networking | Partial · Gifts and birthdays exist. Event-based networking and separate accounting remain. |
| 30 | Integrated gameplay | Partial · Story, cast, events, release and finances share saves. Certification and long-term rights remain. |
| 31 | Advanced validation | Partial · Targeted Android and JVM tests exist. Full integrated gameplay coverage remains. |
| 32 | Preproduction and expanded roster | Partial · Mandatory story and searchable 50/50/50 catalog exist. Art and marketplace coverage remain. |
| 33 | 24 crafts | Partial · All requested crafts appear in sourcing. Department staffing and capability depth remain. |
| 34 | Permanent employees | Partial · All 24 craft specialties can hire and train staff, with production credits and payroll. Retention and retirement remain. |
| 35 | Resource sourcing | Partial · In-house, freelance and vendor assignments exist. Mixed sourcing and director recommendations remain. |
| 36 | Infrastructure upgrades | Partial · Facilities, upkeep and depreciation exist. Construction and broader capabilities remain. |
| 37 | Specialization | Partial · Technology and film capability links exist. Broader upgrade paths and rival demand remain. |
| 38 | Rentals | Partial · Facility rental and income exist. Negotiations and cross-production bookings remain. |
| 39 | Studio management dashboard | Partial · Operations card and craft grouping exist. Unified capacity and profitability views remain. |
| 40 | Studio and movie accounting | Partial · Facility expenses and payroll are tracked separately. Full departmental accounting remains. |
| 41 | Studio validation | Partial · Staff, sourcing and ledger regressions exist. Multi-device and full workflows remain. |
| 42 | Cash dashboard | Partial · Global cash and cash-flow reports exist. Full transaction categorization and notification coverage remain. |
| 43 | Ensemble casting | Partial · Multiple principals and supporting roles exist. Full story-defined ensembles remain. |
| 44 | Profile detail | Partial · Skill charts exist. Complete preferences, demographics and career histories remain. |
| 45 | Photo albums | Partial · Aadi and Sahiti have multi-image genre albums. Remaining roster coverage is open. |
| 46 | Contextual help | Partial · Key mechanics have information buttons. Complete coverage remains. |
| 47 | Training videos | Open · Walkthroughs exist. Recorded, narrated and localized gameplay video remains. |
| 48 | Practice and questionnaires | Partial · Three mock-budget scenarios and 48 questions exist. The setup guide adds live crew-cost and film-count practice. Guided highlights and practice depth remain. |
| 49 | Supplier sourcing | Partial · Named, locked, scoped quotes and auto-planning exist. Cross-production vendor capacity remains. |
| 50 | Film performance analysis | Partial · Cost, returns, demand, screens and word of mouth exist. Full marketing and ticket-price attribution remain. |
| 51 | Manual correction validation | Partial · Finance, practice and persistence passed. Full phone and TV paths remain. |
| 52 | Independent leads | Partial · Choices, credit persistence and booking checks exist. Full event and publicity use and Greenlight verification remain. |
| 53 | Profiles and artwork | Partial · Search, charts, 17 portraits, studio filmography and booking context exist. Full genre artwork and external career data remain. |
| 54 | Expanded genres | Partial · Five primary genres and hybrid secondary genres exist. All requested primary genres remain. |
| 55 | Budget planner | Partial · Lead fees, minimum and reserves are visible. Editable department allocation remains. |
| 56 | Movie posters | Partial · Ensemble art uses available portraits. Design selection and publicity galleries remain. |
| 57 | Progressive theatrical play | Partial · Daily receipts, paid promotions and competition for shared screens are implemented. Ticket pricing, observed-gross contract bonuses and end-to-end device coverage remain. |
| 58 | Dynamic OTT | Partial · Dynamic quotes, fixed terms and due-date tests exist. Observed-gross bonuses and broader rights remain. |
| 59 | Financial dashboard | Partial · Balance, charts, and journal exist. Complete expense and revenue segmentation remains. |
| 60 | Outcomes | Partial · Nine commercial outcome tiers are separate from quality. Awards, audience ratings and cult longevity remain. |
| 61 | Career mastery | Open · Existing genre mastery remains. Multidisciplinary progression and rewards remain. |
| 62 | Visual library | Partial · Posters, sorting, credits and detailed finance are integrated. Ratings, contracts and awards remain. |
| 63 | Studio home | Partial · Operations card, cash and shortcuts exist. Broader department models and visualization remain. |
| 64 | Help and training | Partial · Contextual help, walkthroughs, practice and quizzes exist. Guided first film and recorded localization remain. |
| 65 | Transparent deadline HUD | Complete · API 35 tested scroll overlay at 10×, Pause and Review, and stable selection. |
| 66 | Balance study | Partial · Veteran and first-film scenario matrices ran. Long-term balance and stacked event coverage remain. |
| 67 | End-to-end validation | Open · Selected Android tests pass. Complete playthrough, TV, and full regression gate remain. |
| 68 | Premium cinematic UI | Partial · Studio and library gradient panels, colored metrics, animated navigation and action feedback are integrated. Complete screen coverage and phone/TV layout validation remain. |
| 69 | Contextual help | Partial · All five major areas expose contextual help. Net worth, annual taxes, and production choices have local explanations. Audit remaining unfamiliar stats and decisions. |
| 70 | Authorized genre artwork | Partial · Aadi, Sahiti, Sravya, and Vihan have Action, Romance, Comedy, Historical, and Sci-fi looks. Full celebrity coverage and identity verification remain. |
| 71 | Story-driven cinematic posters | Partial · Location plates, slanted lead and supporting frames, cast credits, lighting, and saved treatments are integrated. Full cast art and on-device premiere/library verification remain. |
| 72 | Information beside gameplay actions | Partial · Production, distribution and resource actions have paired explanations. Audit every remaining gameplay button before release. |
| 73 | Automatic in-house selection | Partial · Greenlight and production-stage transitions reserve available internal crews. Verify full phone and TV flows. |
| 74 | Director alternatives | Partial · Genre, script, director skill, available capacity and crew experience inform role recommendations. Verify breadth and device behavior. |
| 75 | Accept and override | Partial · A producer can accept the director's quote, choose a different source or keep base crew. Full interaction verification remains. |
| 76 | Monthly in-house expenses | Partial · Payroll and benefits, maintenance, utilities and insurance enter the studio ledger. Validate across a full device career cycle. |
| 77 | Account for studio resources once | Partial · Internal bookings have zero film rental cost. Vendor quotes remain movie-specific. Validate release settlement across device saves. |
| 78 | Concurrent resource availability | Partial · Parked projects reserve remaining stage capacity. Sourcing rejects occupied roles and can suggest outside quotes. Exact date-based bookings and device coverage remain. |
| 79 | Source comparisons | Partial · Sourcing exposes cost, estimated craft quality, current booking availability and projected stage dates. Exact supplier availability by date and phone/TV verification remain. |
| 80 | Visual redesign and profile layout | Partial · Studio uses a poster summary. Profiles split about, skill bars, and albums into tabs. A full screen and popup audit remains. |
| 81 | Accessible help and tutorials | Partial · Permanent Help across all five tabs with simple examples, next-step suggestions, and links to practice and narrated lessons. Full control/statistic help and illustrated beginner flow remain. |
| 82 | Celebrity profiles and careers | Partial · Profiles display time-based age, fee, studio experience, booking, popularity and stunt-readiness bars where available. Changing fees, retirement, new entrants and full albums remain. |
| 83 | Visible genre combinations | Partial · Show up to two extra genres, gated by completed films, with demand and equipment consequences. Android selection and save/reload checks remain. |
| 84 | Beginner gameplay guidance | Partial · First-film prompts and contextual next steps complement automatic crew reservations and director advice. A full tutorial through the first premiere remains. |
| 85 | Manual feedback validation | Partial · Focused regressions and build checks cover this batch. Full phone and TV beginner playthrough and per-screen interaction audit remain. |
| 86 | New studio capital and empty setup | Partial · New careers receive ₹500L extra and begin without assets or staff. Android blank-career storage check passes. Restart and setup tutorial playthrough validation remain. |
| 87 | Named Cinema Empire careers | Partial · Continue, create, confirm restart and confirm deletion are implemented with independently stored careers, setup preferences and legacy save access. API 35 storage regression passes. Complete phone and TV interaction validation remains. |


## Career and distribution checkpoint

- `03a2db1` filters the actor search independently and adds stage logging to the Android casting test.
- `407f6e3` adds first-film simulations using five genres, 24 seeds, three budgets, early-career cast, actual event scheduling, and release forecasts.
- `f3eaa80` adds portraits for Sravya, Kavya, Vihan, and Suman. Profiles now show recorded studio credits and bookings.
- `ddaa205` expands specialist recruitment and training to all 24 requested crafts. Wages, assignments, and project credits remain integrated. The quality adjustment has diminishing returns beyond the existing four-specialty maximum.
- `5f41b80` makes released films request public screens from a shared market and lets the player fund a three-day local promotion. Previously posted receipts remain fixed. Promotion spend is recorded once against cash, film cost, and taxable result. New theatrical runs award genre mastery at settlement. Accepted OTT performance bonuses are still calculated at release from forecast gross.
- `c718080` moves booking, rights and funds checks into the Greenlight transaction used by the screen and adds a focused Android save regression.

### First-film economy

Each cell covers the same 120 first-film cases across the five primary genres and 24 seeds. The model used a debut director, early-career leads, original stories and zero-cost event responses.

| Budget | Earliest date, theatrical only | Better date, theatrical only | Better date plus theatrical OTT |
| --- | --- | --- | --- |
| ₹165L | 10/120 profitable, average −₹93L | 17/120, average −₹67L | 81/120, average +₹41L |
| ₹200L | 8/120, average −₹121L | 15/120, average −₹93L | 54/120, average +₹15L |
| ₹275L | 2/120, average −₹183L | 10/120, average −₹151L | 31/120, average −₹42L |

The earlier 14% result used a veteran career and ₹425–800L budgets. The first-film matrix shows strategy matters. The budget planner offers guidance on starting near the minimum and comparing dates and OTT terms. The figures describe film profitability, with OTT receipts arriving on contract dates.

With actual opening-day rival fees enabled (`2db47d0`), the ₹165L plan was below the Greenlight minimum in 95/120 cases. At ₹200L every case could greenlight. Of these, 13/120 made a theatrical-only profit on the recommended date and 51/120 made a profit with a theatrical OTT deal. At ₹275L the corresponding counts were 10/120 and 28/120. Early play is unforgiving if players ignore OTT or overspend. The current batch improves guidance and leaves the economic constants unchanged.

### Current validation

- Code SHA `c718080dc79f00c8be08ea71784af53736694aff` was on GitHub before Android APK generation. The app and test APKs assembled successfully.
- Fifteen focused JVM regressions passed for staffing, the theatrical ledger, promotions, screen allocation, and OTT. Both first-film economy studies passed separately. Previously successful suites were not rerun.
- The traced casting UI test on the first checkpoint timed out before emitting its first UI step. The saved career was restored byte-for-byte. The emulator had logged a system input-dispatch timeout on the previous smoke attempt.
- The focused JVM Greenlight regression passed (`9f2caf9`). It exercises the same transaction as the button and verifies that unowned stories, booked talent, missing premises and commitments exceeding available funds block approval. An approved plan preserves the parked film and all three principal selections.
- The exact APK was installed and its on-device SHA-256 matched. Android instrumented Greenlight validation remained blocked on this emulator. A fresh boot and retry both produced an instrumentation process crash. Android logged the first as an app process that failed to complete startup, during high guest CPU pressure and system-service failures. The emulator save matched its original bytes after the retry.


## Mandatory cinematic integration gates

Requirements 68–71 are pre-integration gates. Keep Cinema Empire on its development branch until these features are complete and verified.

- `1b196ec` and `2ebf04a` add translucent gradient panels, colored metrics and progress, animated navigation and primary-action feedback, and accessible contextual explanations.
- `1be2173` adds 14 in-character stills and four original location plates. The new stills were generated from fictional character reference headshots already in the project. No third-party photographs were used for this batch.
- Premiere and library posters use story and supported genre treatments, matched costume stills, angled cast framing, location artwork, and credit text. For cast members without a matching still, retain credits and use the location composition. Previously saved films still load with poster metadata optional.

### Cinematic checkpoint validation

- Code commit `f8e9e17fe78434314d33d5abb55eb09b4f24e2d8` was pushed before packaging. Both Android APKs assembled successfully.
- Seven targeted JVM regressions passed on the first run. The new hybrid-poster case initially lacked the asset economy required by the production engine. After correcting its fixture, the focused rerun passed.
- The exact APK's on-device SHA-256 matched the packaged file. The targeted API 35 Android poster test passed, including rendering the matched lead and selecting the new sci-fi and drama stills. The emulator career save matched its original bytes.
- Portrait emulator smoke reached Studio after dismissing a transient System UI hang. The redesigned gradient panel, colored metrics, navigation highlight, and contextual help icon rendered. Full help interaction and TV/layout coverage remain open.


## Mandatory resource planning and action help gates

Requirements 72–79 must be complete and verified before release. Completing the previously recorded cinematic gates remains mandatory before main-app integration.

- In-house defaults reserve available roles when Greenlight opens pre-production and when shooting or post-production begins. Assignments from completed phases no longer block later phases.
- Parked films preserve their uncompleted internal bookings. This uses conservative stage-level capacity rather than a supplier-by-day calendar.
- Directors assess the story needs, role specialization, available crew and budget. Choosing base crew records an explicit override. Outside quotes spend money only after a producer acts.
- Monthly operating costs are studio expenses, including upkeep, utilities and insurance. Year-end still handles asset depreciation. The old annual upkeep amount is not also charged through the studio ledger.

### Resource checkpoint validation

- Source `babaa404f0813394154b5753caa37ffaa3c7610d` was on GitHub before APK assembly. Both Android APKs built successfully and all 17 targeted JVM tests passed.
- On the exact API 35 emulator build, the Greenlight persistence regression passed. The test blocked a booked lead and verified the approved cast and parked film after reload. The original career save matched byte-for-byte after the run.
- A complete interaction audit still needs to verify gameplay help coverage, recommendation handling, and studio accounting on phone and TV.


## Beginner experience integration gates

Requirements 80–85 are mandatory before Cinema Empire is integrated into Cinema Tycoon Bid. Keep every item partial until the whole requirement and its device checks pass.

- `cccad64` shows optional blend choices during genre selection. Sports and College open after one released film, Historical and Horror after three, and Fantasy and Sci-fi after five. Saved productions retain both extra genres.
- `331b89d` makes Help available on every major screen and puts the newest movie poster on Studio with its result.
- `985a77a` separates profile information, skill charts and available photo albums. Displayed age advances with the game calendar. Fees and celebrity supply still use the existing model.

### Beginner experience checkpoint validation

- APK source `ae5c58e686b835a141ed63639698d4991d1f4e4b` was pushed before assembly. Debug and Android test APK assembly succeeded.
- All six focused JVM tests passed (genre blends, dual-lead casting, and Greenlight).
- On the API 35 phone emulator, the gallery regression passed. It opened the photo tab, swiped between two genre photos, returned to the profile, and opened the graphical skills tab. The installed APK hash matched the build and the existing career save matched its original bytes.
- The new genre choices and Help interactions still need device coverage. The complete beginner career, narrow-screen and TV navigation, and full popup and control audit remain open for validation.

## Mandatory studio ownership and Greenlight gates

These gates extend the existing requirements below. Requirement 86 records the new-career capital and empty-studio policy. Every gate must be implemented and verified before integration.

| Requested gate | Existing requirements | Current checkpoint and outstanding scope |
| --- | --- | --- |
| 1. Starting capital and setup | 47, 81, 84, 86 | New careers and bankruptcy restarts receive ₹500L extra, with no owned equipment or staff. A four-step illustrated setup guide is available. Interactive practice and plain-language lessons for all 24 crafts remain. |
| 2. Individual craft ownership | 33–38 | Each of the 24 specialties has equipment and facility purchases and upgrades plus staff recruitment and training. Defined-period specialists, itemized reliability and availability, and resale or rentals of individual craft assets remain. |
| 3. Mandatory pre-production planning | 32, 35, 49, 55, 73 | New careers review a crew plan and estimate before Greenlight. Unavailable roles need a valid outside quote or story exemption. Precise schedule checks and the full on-device path remain. |
| 4. Director advice and player override | 74–75, 79 | Recommendations compare script, genre, skill, availability and funded options. Players can override individual choices. Broader reliability and deadline effects and device validation remain. |
| 5. Recurring studio expenses | 40, 59, 76–77 | Individual asset upkeep enters the monthly ledger even without a film. Owned staff sourcing has zero film rental cost. Itemized repairs, per-craft depreciation, contract bills, and end-to-end reconciliation remain. |
| 6. Individual progression | 36–37 | Five capability levels affect upkeep and in-house quality. Reliability, efficiency, and investment recovery still need simulation and validation. |
| 7. Reuse and long-term strategy | 37–38, 60–61, 78 | Parked films reserve purchased crew capacity and completed stages release it. Day-level calendars, individual asset rentals and sales, wear, utilization and a repeatable long-term profitability run remain. |
| 8. Visual planning and guidance | 39, 46–48, 72, 79–81, 84 | The craft dashboard and sourcing comparisons expose purchases, upgrades, staff, quotes, and a confirmed auto-plan preview. Illustrated lessons, recommended investment plans, control-by-control help and layout coverage remain. |
| 9. Validation | 41, 67, 85 | Focused regressions cover opening capital, required plans, cost and ownership checks, mixed sourcing and parked-crew conflicts. Android storage regression passes. Full phone and TV playthroughs and long-term profitability require further validation. |

Existing career saves default to their original sourcing rules so an upgrade does not invalidate a movie that is already in progress. New careers use the funded sourcing rules from the first movie.

### Studio ownership checkpoint validation

- Source `1bfa16eae7a51889a249d8f4e38410dd5718af09` was pushed before the debug and instrumentation APKs assembled successfully.
- All 11 targeted JVM tests passed. These exercised starting cash for all difficulties, Greenlight and funding, role exemptions, mixed sourcing and reuse, parked bookings, individual upgrades, and next-month upkeep.
- The API 35 emulator passed the Android storage regression for a blank career, craft purchase and reload, and legacy-save defaults. The original emulator career file matched byte-for-byte after the regression.
- Full UI workflows, exact scheduling, individual craft rental or resale, fixed-period specialist contracts, equipment condition, and long-run financial tests remain integration gates.

### Asset marketplace manual feedback

- Fixed the base camera and stage entries appearing in unrelated categories. Both base and roadmap assets now respect the selected category, discovery, prerequisites, and calendar year. Empty categories and unavailable research show a message.
- The industry year now comes from the same game date as the header. Completed films still control purchase progression.
- The targeted marketplace and calendar JVM suites passed. A phone walkthrough of category switching remains open.

### Career management and marketplace checkpoint

- Basic equipment is purchasable from the first film in all 15 technology categories. Assets and Career share the 24-craft ownership catalog with individual upgrade, staffing and upkeep information. Locked listings describe remaining film and achievement requirements.
- Named Cinema Empire slots use distinct preference files. The original save remains accessible. Restart preserves the selected studio identity, difficulty and tutorial preference while resetting game progress and owned resources.
- Debug and instrumentation APKs assembled from pushed commit `dbf53a16c074f4eb136ad617c161336befe81ec8`. All seven targeted JVM tests passed, including category filtering, first-film eligibility, Greenlight, mixed sourcing and upkeep. The API 35 emulator passed the independent career create, restart and delete test. Its original Cinema Empire career file remained byte-for-byte identical.
- Full phone and TV interaction checks, rental and resale for individual craft assets, contract duration, and a complete financial reconciliation through release remain pending. Previous integration gates still apply.

### Resource lifecycle and theatrical checkpoint

- Craft resale credits cash, removes the selected equipment or facility and its upkeep, and contributes to estimated net worth. A 30-day rental pays once, reserves the craft from in-house use, and preserves its monthly upkeep. The studio can reuse the asset after it returns. Equipment wear and precise production-slot calendars remain. See the subsequent crew contract checkpoint.
- Premiere, Studio and library show an in-progress theatrical run until the commercial verdict is ready. Screen allocation uses proportional demand, and catch-up collections limit promotion boosts to the purchased days.
- Debug and instrumented APKs built from pushed source `748cd49`. All 168 JVM tests passed. The API 35 phone emulator passed two career storage regressions, covering isolated restart/deletion and craft purchase/reload. Its original career save was identical after the run. Full gameplay and TV controls remain unverified.
- The legacy source for Auction, Trivia and Cinema Codewords is `3f1276ba68d860ee94d615066308f2a397435f4d` on `ui/organizer-dashboard-redesign`. It uses Android package `com.cinematycoonbid.game` and WebView storage. The Empire development package is `com.khemanthkota.tollywoodtycoon`. Four-game integration requires preserving the legacy app identity and storage or proving a migration.
- The environment has an API 35 phone emulator and no Android TV image. The project has no release signing configuration. TV gameplay, each legacy game's local/LAN and save regression, confirmed release identity, and an approved Play upload signing path remain required before integration and release.

### Crew contracts, setup practice, and owned theaters

- `1fd0b47` adds prepaid 120-day specialist contracts. The crew planner checks that the expected stage fits inside the contract. Contracts have no permanent payroll or per-film rental charge. Agreements survive save and reload. Rescheduling after a production delay and full operational coverage remain partial.
- `965e213` adds an interactive, isolated budgeting exercise to the setup guide and makes help text respond to each screen and the current production or release state.
- `d2510d4` reserves only the owned screens allocated to a release. Players can release or reclaim the opening private-screen allocation from the next game day. Historical receipts retain their existing values.
- The APK from pushed commit `d2510d4` built successfully along with the instrumentation APK. All 171 JVM tests passed. On the API 35 emulator, the setup interaction and contract/rental round-trip tests passed.
- The first end-to-end run timed out before Greenlight on the software phone emulator. The original career was restored byte-for-byte. `c447ae9` moves long gameplay tests to disposable career slots. Its instrumentation APK compiled successfully. The isolated retry also reached the 200-second timeout without a runner result. The original save remained byte-for-byte unchanged in this retry.
- Full phone and Android TV gameplay, integration against the original `com.cinematycoonbid.game` app and its save data, and release signing remain gates. No production application identity was changed.

### Studio craft shop shortcut

- Studio shows **Buy or upgrade craft resources** above production when no film is active or parked. The setup guide links directly to the same shop. Assets and Career still use the shared purchase and staff dialog.
- The debug APK built from `0b90ef7` and all six targeted ownership tests passed. The API 35 phone emulator rendered the new Studio shortcut above the production action.

### First-film cash reserve

- For careers with funded crew planning, craft purchases, upgrades and paid staff changes preserve ₹700L for the first production after upcoming bills. The shop shows the remaining craft shopping budget. Resale stays available for studios that already spent their cash.
- All 13 targeted ownership and staff tests passed, including an attempted shopping spree followed by successful Greenlight. The Android debug APK built from pushed commit `bf9e26c`.

### Independent beginner playability gate

Mandatory before release. This extends the existing help, craft, learning, and first-film validation requirements.

- The replayable **Meet the movie crew** lessons cover all 24 crafts with an icon, short example, and a choice to try with or without that craft. Optional read-aloud uses the Android English voice when available. The shop explains Buy, Rent, Hire and Upgrade, offers a sample first investment, and describes what to compare in an outside quote. The ₹700L first-film reserve remains in place.
- First-film context cards show an in-game next step on each of the five main tabs. Per-control recovery explanations, a complete guided path through release and profit, live lease-versus-own pricing comparisons, gradual disclosure of advanced mechanics, and default collapse of advanced details remain partial.
- Debug and instrumentation APKs built. Seven targeted ownership tests passed. The API 35 emulator passed the craft lesson interaction test, covering the first scenario choice, forward navigation and replay. Read-aloud audio and an end-to-end beginner playthrough were not validated.
- To close the gate, run a fresh career from studio setup through a released movie and its profit calculation without coaching. Seek age-appropriate usability feedback through a parent or guardian. Record where the player hesitates or asks for help, and check that they can explain craft choices, the reserve, how to recover from a blocked action, and the difference between studio receipts and profit. This checkpoint does not establish independent playability for an eight-year-old.

### Cinema Tycoon Bid release preparation

- Newest consolidated Empire baseline is `24fa7a1`. Release reconcile `06c06c9` is already included. The older release market, accounting, switching, and theater branches require a behavior comparison before any additional changes are carried over. Preserve current progressive collections, save formats, and signed agreement terms.
- `1903865` explains which first-film step must be fixed before Greenlight. All 172 JVM tests passed, and the standalone Empire debug APK built successfully.
- Legacy checkpoint `9a745a7` fixes a syntax error in the alternate Node WebSocket server. Two localhost clients created a room, joined, started an auction, bid and settled a contract. Android embedded LAN, cross-device play and TV remain unverified. The legacy trivia validation reported 231 review flags, including mislabeled difficulty. Trivia editorial review is still open.
- Release identity is `com.cinematycoonbid.game`. The latest inspected legacy source is configured for version code 8 (1.0.7). The highest uploaded code across Play tracks and approved upload signing configuration are unverified. Select the next code only after confirming Play, then verify an in-place upgrade with existing WebView data before building or signing a release candidate.
- Combined launcher, four-game phone/TV/LAN/offline regression, signed AAB and approval remain open. Independent beginner playability and the prior development gates remain required. Draft release notes are in [RELEASE_NOTES.md](RELEASE_NOTES.md).

### Combined four-game QA candidate

- The isolated `cinema-bid-combined-qa` branch incorporates the legacy Auction, Trivia, Codewords and embedded LAN sources from `3f1276b`, the server repair from `9a745a7`, and the latest Empire release-preparation branch. The native selector opens Empire or the original legacy game URLs. The APK uses `com.cinematycoonbid.game`; the legacy WebView asset origin and DOM storage settings are preserved. Existing data from the separate standalone Empire package remains in that package.
- The combined APK at `5232446` built, all 172 JVM tests passed, and the API 35 emulator rendered all four native selector entries. Legacy inline and bundled JavaScript passed syntax checks. An earlier launch of the legacy WebView on the software emulator hit an Android renderer crash. The native selector can now open independently and the legacy activity handles renderer failure.
- The debug build uses the repository's recorded version code 8. The highest uploaded Play version, approved upload signing, a signed in-place upgrade, all-four-game phone/TV, LAN and offline gameplay regression, and the beginner playability gate remain open. Use a spare device or emulator for debug testing because its signing certificate differs from the Play release. No production branch or Play track was updated.

### 1.2.0 closed-testing candidate

- Source `c3bfb26` builds `com.cinematycoonbid.game` at version 1.2.0, code 12. The debug APK and unsigned release AAB built, including release lint. The bundle archive passed integrity checks and jarsigner confirmed it was unsigned. SHA-256 of the exported AAB is `257bed47cab23ab3504daec5691c8fbc71b7f81767d3c5212a1ba169bbdd1125`.
- The debug in-place upgrade from code 8 to 12 preserved all six existing WebView storage files byte-for-byte. This verifies emulator storage retention. Loading populated saves from an existing Play-signed install remains an essential physical-device check.
- The native selector rendered on API 35. Auction's WebView renderer still stopped on the software emulator. The app displayed the new recovery screen with Retry and Games menu, preserving the bundled game URL on retry. A working legacy game launch on a supported physical-device WebView remains unverified.
- The previous 172 passing JVM tests were not rerun. Closed-testing publication and production publication did not occur. Local signing must use the existing Play upload key. Verify its certificate before uploading and check the four game entry points and a populated save on the Play-signed upgrade.

### Unified Games navigation

- Source `09becea` keeps the native selector as the shared destination. Auction opens dedicated onboarding without duplicate Trivia or Codewords links. The legacy native toolbar shares Games navigation and retains the auction leave-and-save confirmation. Trivia and Codewords retain their direct entry URLs. TV/LAN, save storage and gameplay data paths remain in place.
- Empire's dark career picker exposes New Career and per-studio Continue Career. Its Games control and the in-career Games control return to the native selector, while system Back from an active Empire session opens its career picker.
- Debug APK, unsigned release AAB and release lint passed. Auction HTML links and script syntax passed checks, including the continued TV/LAN entry. On API 35, the dark Empire picker rendered and Games returned to the native selector. Full legacy UI traversal remains unverified on the software emulator because of the prior WebView renderer failure.
- Version stays at 1.2.0, code 12. This candidate can replace the earlier unsigned code 12 artifact before any Play upload.

### Shared cinema theme and New Career

- `46cfc19` applies the legacy Bid colors to the combined selector and native Empire screens. The web games share focus, type, and dialog styling while keeping their own boards and backdrops. `4c47615` serves the stylesheet with the correct MIME type to LAN and TV clients.
- Empire's New Career dialog uses the dark palette, a full-width studio field, and selectable Easy, Normal and Expert cards showing ₹17.5 crore, ₹15 crore and ₹13 crore. These are the existing balances. Setup help remains optional and the dialog offers read-aloud.
- Debug and unsigned release builds and release lint passed. The API 35 phone emulator displayed the selector, Empire picker, and new dialog with all three cards. Static checks passed for nine stylesheet links and 19 inline scripts. Legacy WebView gameplay, physical TV/tablet and live LAN navigation, read-aloud audio, and independent child playability remain unverified. The prior 172 JVM tests were not repeated for this visual checkpoint.

### Restored Cinema Tycoon Bid branding

- `4e33d4b` restores the original Play-source adaptive and round icons, all five legacy density variants, the gold-and-red source artwork, and the dark starting theme from `3f1276b`. On Android 12 and later the restored icon is explicitly selected for the system splash.
- Added a 320×180 Android TV banner using the original artwork and declared a Leanback launcher route. The packaged TV banner, adaptive and round references, and five legacy densities were checked. The installed API 35 phone emulator resolved the Leanback intent and displayed the restored icon in the app drawer and splash. Physical TV launcher appearance remains unverified.
- Debug APK, release lint, and unsigned AAB passed for package `com.cinematycoonbid.game` at 1.2.0, code 12. This was a branding-only build.

## Production budgets and crew pricing

QA build `d1545ba6dc5327e41c3a42c308ebde46ebcf7f47` is on `cinema-bid-production-budget`.

| Request | Status |
| --- | --- |
| 1–2. Accounting and planned expenditure | The old calculation charged the full approved target as base cost, then added crew and events. New plans use the base estimate, booked crew and actual extras. Legacy records keep their original accounting. Base production currently uses a ₹60L allowance. Previously purchased story rights remain a studio transaction. |
| 3. Cast fees | The planner itemizes signed talent, including supporting cast and rival offers. The reported ₹39L difference requires the original draft or save to attribute. |
| 4. Crew assignments | Acting and direction covered by signed contracts are zero-cost assignments in new plans and excluded from paid bulk quotes. Role bookings remain stage-specific. Replacement uses the current booking and quote. |
| 5. Quote balance | Role, scale, duration and production needs affect price and quality. Low-cost auto-plan strategies have profitable cases. Supplier-specific experience, relationships and premium strategy balance still need review. |
| 6. Live planner and release reporting | Adds estimated totals, available cash, contingency, budget use, overrun confirmation and release cost items. More granular location, equipment and distribution invoices remain. |
| 7–8. Guidance and layout | Adds Start Production with 1×, a paused-stage resume action, crew progress and budget indicators. Universal Next Step guidance, stage-by-stage first-film training and a complete visual audit remain. |
| 9. Validation | Earlier checkpoint passed 174 JVM tests. QA checkpoint passed eight targeted JVM tests and built both debug APKs. Device validation is pending because the API 35 emulator rejected startup for insufficient disk space. |
| 10. Delivery | Debug QA build retains package `com.cinematycoonbid.game` and version 1.2.0/code 12. Availability of Play version code 13 is unverified. |

The controlled comparison retains ₹140L talent, ₹60L core production, ₹228L crew and ₹82L event spending. The old calculation yields ₹560L from a ₹250L approved budget. The new calculation yields ₹510L for the same commitments. These figures illustrate the accounting effect and do not reconstruct the reported LoveStory save.

The 240-run first-film simulation covered five genres, 16 seeds and three difficulties with an identical signed ₹115L OTT contract. Profitable cases were Easy 24/80, Normal 17/80 and Expert 14/80. Each run reconciled film costs and studio cash. Those rates are specific to the simulated strategy and contract.

## Combined gameplay feedback and approval hold

**Approval history** — The owner recorded this feedback at `2785efa`, then approved all 12 requirements and authorized implementation to resume on `cinema-bid-production-budget`. See the checkpoint below for current status.

1. **Budgeting and accounting.** Keep approved budgets as spending targets. Audit duplicate acting, direction, department and stage charges, including supplier replacements. Separate planned, committed and actual expenses. Provide detailed production invoices and transaction histories, reconcile movie expenses to studio cash, and preserve existing saves and historical records. Investigate the unresolved ₹39L talent difference and audit LoveStory if its original save is available.
2. **24-craft pricing.** Explain the distinction between unique crafts and stage-specific assignments. Charge for additional services only when genuinely needed. Price by scale, genre, duration, equipment, supplier experience and crew requirements. Support relationship discounts and negotiations. Factor in owned resources and permanent staff, retain viable small-budget strategies, vary freelance and outsourced capabilities and risks, and avoid guaranteeing better quality with higher spending.
3. **Profitability.** The baseline strategy produced 30% Easy, 21.25% Normal and 17.5% Expert profitability. Investigate cost, theatrical revenue, OTT valuation and other drivers across strategies, genres, budgets and casts before changing balance. Suggested ranges for sensible beginner strategies are Easy 65–80%, Normal 45–60% and Expert 25–40%. Individual outcomes should remain uncertain.
4. **Story Marketplace.** Add at least 500 distinct concepts, with roughly 50–100 per genre where practical. Cover all supported genres and meaningful combinations. Each entry needs a unique title and synopsis, writer and reputation, primary and secondary genres, lead and supporting requirements, audience, scale, rights price, commercial and artistic potential, complexity, originality and market relevance. Differentiate debut, experienced, established and premium writers. Rotate inventory, add stories as careers progress, and let rival studios acquire rights. Support purchasing, holding, development, negotiation, resale, sequels, remakes and franchises. Filter and sort by genre, price, writer and scale. Tie pricing to reputation, demand and potential. Affordable stories should be capable of becoming blockbusters through excellent execution.
5. **Difficulty and information visibility.** Easy shows exact story quality, casting suitability and crew quality, highlights recommended choices, explains consequences, guides budgeting, simplifies business operations, provides step-by-step tutorials and clear forecasts, and supports independent play by an eight-year-old. Normal uses estimated quality ranges, general casting suitability, partial recommendations, moderate uncertainty, contextual help, assisted budgeting and more independent decisions. Expert hides exact story and crew quality, internal casting compatibility, decision quality points and predetermined success indicators. Use public information, historical performance, market research, professional opinions and uncertain forecasts to reward independent judgment, negotiation, experience, financial planning and risk management. Apply these rules throughout the game.
6. **Celebrity professional profiles.** Add Filmography alongside About, Skills and Photos for every actor, actress and director. Include studio and rival films with title, year, studio, genre, role, budget and box office when public, commercial verdict, critical reception, awards and nominations. Show totals, hits, flops, average films, blockbusters, overall and genre success rates, the latest five films, reputation, fee, prior studio collaborations and relationship, commitments and availability. Seed believable histories for established talent and update them when either the player or rivals release films. Evolve reputation, popularity, fee and demand with performance. Separate artistic achievement from commercial results and apply difficulty visibility to internal ratings while keeping public career information.
7. **Artwork coverage.** See the revised 115-portfolio target below. Audit mappings for every actor, actress and director. Replace initials with unique portraits and verify full roster coverage for portraits and galleries, including new and unlocked talent, with assets loading offline.
8. **Gallery diversity.** Provide a unique headshot plus at least six genuinely distinct gallery photographs per celebrity. Vary casual, contemporary Western, formal, traditional Indian, red-carpet and genre outfits, plus styling, poses, expressions, locations, framing, lighting and angles. Give each celebrity a recognizable identity and individual style. Match apparent age to roster age and gradually reflect aging while keeping faces consistent. Support full-screen swiping, use suitable genre images for posters, and optimize storage and loading while preserving image quality.
9. **First-movie guidance.** Keep Start Production after required choices, automatic 1× after confirmation and clear Resume Production actions. Add a persistent contextual Next Step, highlight and explain Pause, 1×, 2×, 5× and 10×, explain pauses, link directly to pending decisions and pause automatically for critical ones. Guide setup through pre-production, shooting, post-production, marketing, release, OTT negotiations and revenue collection. Tutorials are interactive, dismissible and reopenable from Help. Validate independent Easy play by an eight-year-old. Expert guidance is optional and honors information visibility.
10. **Visual presentation.** Maintain the unified dark-and-gold theme. Use compact visual cards, progress bars, icons and meaningful status indicators. Improve story cards and talent profiles and galleries. Show budget usage, expected overruns and available cash clearly, and distinguish selected, booked and unavailable choices. Use expandable sections to limit scrolling and keep primary actions easy to reach on phones, tablets and supported TVs.
11. **Validation.** Resolve emulator disk space or use another Android environment. Complete first movies on all three difficulties and exercise low, medium and high budgets, manual and automatic sourcing, in-house, freelance and outsourced work, replacements, repeated bookings and concurrent movies. Verify transaction reconciliation and save reload, marketplace rotation and ownership, filmography updates, full roster artwork and offline image loading. Check difficulty visibility across all screens, tooltips and recommendations for Expert leaks. Verify Cinema Auction, Trivia Break and Cinema Codewords still work.
12. **Delivery.** Follow AGENTS.md, retain completed and validated features, and work in batches of 5–10 related improvements once approved. Push incremental checkpoints, maintain requirement-by-requirement tracking, report implementation and validation separately, and record blockers. Avoid redundant tests for unchanged functionality. Push source before building APKs. Retain package identity and original app branding. Prepare 1.2.1 with version code 13 only after confirming availability. Main merges and Google Play publication require explicit approval.

### LoveStory gameplay evidence

- The performance screen shows ₹250L approved, ₹560L production cost and a ₹310L overrun, with quality 78/100, 12 days of recorded delays and a Below average commercial result.
- Theatrical gross was ₹503L. The studio recognized ₹226L of box office and ₹189L of OTT and rights revenue, totaling ₹415L. The reported loss was ₹145L with −26% return on production cost. The screen shows 70% baseline demand, 100 available screens, no competing releases, 56% estimated occupancy and a projected break-even gap of about ₹323L in additional gross at the same split and rights income.
- Five visible decisions total ₹53L and 10 days. Earlier gameplay feedback reports ₹82L in total event spending, leaving ₹228L of the reported overrun to reconcile from the full save and ledger. The screenshots provide a partial record.
- A separate draft screen shows a ₹200L minimum, ₹140L cast and director total, a ₹20L director fee with shared approval and 0/29 crew assignments. Earlier gameplay feedback lists visible selected fees of ₹35L, ₹46L and ₹20L, totaling ₹101L. The ₹39L difference remains open for contract-level investigation.

## Combined gameplay implementation checkpoint

Source checkpoint `3a54e9378c8f06bf2384de10eacc2d40e80aa78a` on `cinema-bid-production-budget`. Completion is measured against all acceptance criteria in the 12 approved requirements. **0 of 12 fully implemented and verified (0%)**. All 12 have implementation or validation activity recorded below.

| Requirement | Implementation in this checkpoint | Work or validation still open |
| --- | --- | --- |
| 1. Budget and accounting | Hold shared payroll and loans once across active and parked films. Record invoice lines for supplier and production decisions separately from totals. Keep existing historical records. | Obtain the original LoveStory save or detailed transactions to resolve its ₹228L remainder and the separate ₹39L talent discrepancy. Complete full Android transaction and legacy-save reconciliation. |
| 2. Craft pricing | Crew quotes account for story scope and vendor trust. The studio updates trust for suppliers used. The draft keeps sourcing when only title or budget changes. | Interactive supplier negotiations, broader cost/quality validation, and a full manual replacement/repeated-booking playthrough. |
| 3. Profitability | Compare 1,920 simulations using modeled OTT offers and multiple release, cast, crew and event strategies. Easy offers a low-cost first-film event recommendation. | The guided strategy exceeds the proposed ranges in this model. Validate other beginner strategies and real gameplay before changing economic multipliers. |
| 4. Story Marketplace | 100 authored concepts across five primary genres, 20 per genre. Ten rotate every 14 game days. Search writer and plot, filter genre and scale, buy, retain and resell rights, and see active and completed adaptations. Block simultaneous reuse of the same script. | Target is 500 concepts. Remaining scope includes all supported genres and blends, writer tiers, rivalry for rights, negotiation, public metadata and franchise progression. |
| 5. Difficulty | Easy exact scores and guidance, Normal estimated ranges, Expert removes internal planning scores from updated flows including archived decisions and financial reports. | Verify all UI and tooltips for leaks on Android. Review Expert business complexity and forecasting uncertainty independently. |
| 6. Professional profiles | Filmography tab combines player films, seeded rival history and ongoing monthly rival releases. Shows recent results, commercial and genre stats, critical recognition for rivals, current fee and studio commitments. | Make popularity, fees and demand evolve from performance. Improve rival historical breadth and verify save reload on Android. |
| 7. Portrait coverage | Added 12 portraits. 29/151 mapped roster portraits (19.2%), covering 22 of 101 performers and seven of 50 directors. | The figure is from the previous roster checkpoint. Use the revised 115-person active roster and separate archived identities when measuring coverage now. |
| 8. Gallery diversity | Added six gallery scenes covering an outdoor shoot, red carpet, genre costumes and candid settings. Gallery now has tappable thumbnails and retains full-screen swipe. All 57 mapped WebP files decoded in an offline resource check. | Reach at least six varied gallery photographs plus a headshot per celebrity, add visual aging, and validate offline galleries, portrait accuracy and poster selection across the roster. |
| 9. First-movie guidance | Persistent Easy/Normal Next Step, 1× start/resume guidance and Easy incident recommendations. Optional Help remains for Expert. | Validate start-to-release flow independently on three difficulties with phone and TV layouts. Age-appropriate feedback remains pending. |
| 10. Presentation | Added filmography cards, thumbnails and expandable invoice details within the existing style. | Verify major screens for layout, focus and navigation on supported form factors. |
| 11. Validation | Early integrated checkpoint passed 186 JVM tests. Final focused checks, device status and artifact are listed below. | Complete full first movies, scenario matrix, offline device artwork checks and four-game smoke coverage. |
| 12. Delivery | Incremental source checkpoints pushed, with QA builds following the push. Package and branding retained. | Google Play version code 13 availability remains unverified. Main merge and publication require explicit approval. |

### Profitability simulations

Each strategy and difficulty contained 160 runs across five genres and 32 seeds. This benchmark uses simulated licensing offers and different budgets, crew choices and release dates per strategy.

| Strategy | Easy | Normal | Expert |
| --- | --- | --- | --- |
| Lean, earliest release | 33/160 | 27/160 | 22/160 |
| Guided, selective spending and stronger release date | 147/160 | 144/160 | 131/160 |
| Targeted, fit and focused upgrades | 142/160 | 129/160 | 119/160 |
| Premium, highest-cost production and earliest release | 47/160 | 40/160 | 33/160 |

These are strategy-specific results. They do not measure observed beginner play.

### QA artifact and tests

- The earlier integrated JVM suite passed 186 tests. At `3a54e93`, 23 focused JVM tests passed, including the four-strategy simulation, rival credits, script rotation and resale, production budgeting and difficulty visibility.
- The combined debug and instrumentation APKs assembled successfully from the pushed source. The debug APK verifies with APK Signature Scheme v2 and retains `com.cinematycoonbid.game`, version 1.2.0, code 12, and the phone and Android TV launcher entry points.
- Debug APK SHA-256 is `ed8430420b2b5101641a3ab87623f05ad8ffbaaeb045501e1cfc8a4abe56565e`. This is an interim QA build.
- Android API 35 phone smoke installed the exact APK and matched its hash. After a System UI stall, the combined launcher rendered all four game tiles and the TV and LAN entry points. This confirms launcher rendering only.
- Android instrumentation reported an app-process startup ANR before any of the three focused save and Greenlight methods ran. A fresh 1.5 GiB emulator data image cleared the host storage check and kept the established save untouched. Phone gameplay, save reload, TV navigation and LAN connectivity remain unverified.

## Revised celebrity roster and generational progression

This replaces the previous 600-celebrity expansion proposal. The opening active casting market has these targets. Later active counts can vary as described in the career transition update below.

| Category | Active portfolios | Generation interval |
| --- | ---: | ---: |
| Actors | 30 | 20 game years |
| Actresses | 60 | 10 game years |
| Directors | 25 | 25 game years |
| Total | 115 | |

- **Generation and casting.** Keep the active pool balanced through 100+ years. Start each generation on its interval and introduce newcomers gradually. New identities must be distinct, with potential debuts at both player and rival studios. Model individual aging, career development and retirement. Support transitions into senior and supporting parts. Keep former performers' credits, achievements and studio relationships accessible.
- **Portfolios.** Provide a unique identity, biography, age and personality, genre strengths and weaknesses, career results and awards, dynamic fees and popularity, relationships and booking availability. Keep difficulty-based visibility for quality and suitability.
- **Offline artwork.** Provide a unique headshot and at least six varied gallery photos for each portfolio. The initial 115 portfolios require at least 805 images. Vary modern, traditional, casual, formal and genre looks, poses, expressions, hairstyles and backgrounds while preserving facial identity and age accuracy. Avoid repeated photo templates, compress assets for offline use and create new portraits for future identities.
- **Save and simulation validation.** Keep old talent IDs and historical financial and credit records intact. Test the opening pool, phased entry, retirement and availability, player and rival debuts, save/reload and casting continuity across an accelerated century or more.

### Implementation checkpoint

- `c1e352c` sets the opening casting market to 30 actors, 60 actresses and 25 directors. It adds ten opening actresses and 46 distinct scheduled entrants. Each category starts introducing its next group at its interval, with a second entrant several years later.
- Casting and rival credits use the active market. New talent ages from debut, and the replacement ranking combines age and an individually seeded factor. Original enum IDs and ordinals stay intact for saved bookings, contracts, relationships and credits. Active market entry remains separate from studio eligibility and scouting.
- This was the initial implementation. The career transition update below supersedes the replacement-based retirement rule. The named schedule remains finite.
- The opening roster has mapped headshots for 29 of 115 celebrities (25.2%). The earlier 57 packaged WebP resources remain. Full gallery and age-appropriate artwork validation are pending.
- Automated validation passed all 192 JVM tests. The accelerated roster test covers years 0–120 across three seeds, checking all category counts, year-boundary entry, no repeated entrant, and continued access to eligible starting talent. It also checks age at debut and legacy credit ID lookup. This is a roster simulation. It does not simulate 120 years of film production or prove Android save migration.

## Celebrity career transition and remuneration

This update supersedes the fixed-size rule after opening day. New cohorts may overlap and their entry does not force any existing celebrity to retire.

| Requirement | Implementation and remaining work |
| --- | --- |
| Generational entry | 30 actors, 60 actresses and 25 directors at opening, with staged entries on 20-, 10- and 25-year cycles. Roster size changes with independent debuts and retirements. The hand-authored future roster remains finite. |
| Career stages | Performer stages use age, popularity and recent player and rival film results. Older active performers remain eligible for lead, mature and supporting work. Directors have independent retirement timing and stage thresholds. |
| Supporting pay and comebacks | Standard support or antagonist quotes start at 26% or 32% of the career lead rate. Role importance, recent form and rival offers can affect quotes. Exceptional veteran or rival demand can raise fees. Second leads use a separate rate. Mature and senior lead estimates respond to current demand. Acting skill remains independent of quoted fee. Itemized contract settlement uses the accepted lead quote. |
| Retirement and records | Retirement dates vary by performer or director and depend on age, skill and a stable individually seeded timeline. Eligible retirees can return in short special-appearance windows. Saved credits retain their IDs. Older saves read their current seed as the initial stable roster seed until resaved. Broader event-driven retirement and director progression remain open. |
| Player and rival studios | Live rival releases use the same active roster and special-appearance eligibility, with established seeded pre-career credits preserved. Rival supporting roles persist in filmography. Verify Android save reload and actual gameplay. |
| Artwork | Four new offline portraits add mature and senior looks for Aadi and Sahiti. Their profiles and galleries change with age. Roster-wide age variants and the full 805-image target remain open. |
- The Market archive opens past performers' and directors' profiles and filmographies after they leave the active market.
- All 201 JVM tests passed at `bea9cf2`. The accelerated check covers 120 years and three seeds, with exact opening counts, overlapping cohorts, at least two studio-eligible actors and two actresses and an eligible director at each yearly checkpoint, senior performers and retired cameos, and stable careers when the film RNG changes. Unit tests also cover lead, supporting and comeback rates and rival credit eligibility. The Android instrumentation sources compiled. On-device save reload and a full century of movie production have not been verified.
- The Market archive UI compiled at `c2662b8`. The four added WebP images decoded successfully offline. Supporting rates currently use the career-adjusted lead quote as their reference. The exact previously paid lead contract is not used as the benchmark.

## Lead-fee history and long-career casting supply

- `72711f6` records actual principal lead fees in player and rival credits. Player releases apply individual agreement discounts before storing the fee. Ordinary supporting quotes use the latest recoverable paid lead fee and are capped at one-third of it. Unambiguous older invoice lines can supply the fee. Missing data falls back to the current quote. Second leads and exceptional veteran rates retain their separate rules.
- `aadadea` adds 160 distinct, stable reserve identities. The market targets eight ungated actors, twelve ungated actresses and six ungated directors. Recruitment responds to shortages in the eligible pool and replays deterministically from the career seed. Opening roster totals are unchanged, and the recruit timing is independent of mandatory cohort entry dates. Reserve identities extend past the old final scheduled cohort, but the reserve catalog remains finite. On-demand identity generation, vacancy tracking for individual bookings, and verified supply after the tested century remain open.
- `7066fcf` adds six distinct offline headshots, bringing opening portrait coverage to 35 of 115. Complete portfolios, galleries, and age-specific artwork across the active and reserve rosters remain open.
- `71d34f9` adds an accelerated funded-production test and checks that the Android save test covers paid lead fees. The first test run exposed an incomplete test fixture that omitted the required crisis response. The replacement exercises production incidents, release selection and modeled rights.
- The final source passed 203 JVM tests and compiled Android instrumentation. Roster checks maintained the eight, twelve and six ungated minimums at yearly checkpoints over 120 years across three seeds. A separate one-seed test funded and settled 13 films with incidents, modeled OTT deals and cash reconciliation. It skips intervening time, recurring studio costs and live exhibition settlement. End-to-end Android gameplay, financial sustainability across strategies and on-device save compatibility remain open.

## Story marketplace integration (2026-12-12)

- Based on QA 454f98f. Rebuild the offline resource with Python 3.12 and tools/build_story_resource.py, passing data/stories/cinema_empire_stories.json from the story archive 7b36751. The generator enforces the source SHA-256.
- 500 legacy stories and 1,000 imports use independent offer rotations. Existing IDs, rights postings and contract prices remain intact. Three shared premise pairs use distinct synopses. Stage schedules, critical crafts, location needs, optional cast slots and seeded incidents feed native gameplay.
- Offline testDebugUnitTest passed 255 tests. mergeDebugJavaResource included the 392,606-byte catalog. For the economic sweep, set CE_STORY_AUDIT to an unused absolute CSV path outside the repository and rerun ImportedStoryTest with --rerun-tasks.
- Across 3,000 first offers, 1,902 released and 21.24% of releases profited. No strict ₹50L bid qualified in 582 attempts. Of 600 ten-film starts, 33 completed. The harness stops on rejected proposals, not just insolvency.
- Pending: test Android upgrades and archived player saves, confirm casting assumptions, model conditional savings only against verified paid invoices, and calibrate low-budget quotes. Unnamed roles are planning counts. Negative incident prices never create automatic credits.

## Issue #41 — Follow-up interaction audit and physical QA package

Reviewed selector and return navigation, game setup and practice, Auction manual/surprise bidding through studio and result reveal, Trivia round/review/replay, Codewords setup/captain/board/replay, LAN host/client and TV views, and Empire career setup, production stages, profiles/market, assets, financing, premiere, and library. The [manual test checklist](docs/ISSUE-41-MANUAL-TESTING.md) maps those surfaces and their release gates to reproducible cases and expected results.

| Priority | Finding | Change or remaining evidence |
| --- | --- | --- |
| High | Auction's existing reveal and victory animations followed system motion only, and the reduced-motion winner still had to wait through a countdown. | Shared motion preference now applies to Auction, and reduced-motion results appear immediately. Confetti and sparks use fewer animated elements. Confirm on low-end Android. |
| Medium | A TV quiz answer reveal used the successful-answer cue for every viewer. | Neutral reveal cue on TV, with personal correct/incorrect feedback on the answering device. The Codewords TV reveal also honors the shared reduced-motion preference. |
| Medium | Auction LAN lacked a lightweight cue on a newly confirmed bid. | Confirmed bids use shared feedback. The first snapshot of a new connection does not announce the current bid as new. |
| Medium | Solo Trivia compared scores across different industries and difficulty pools. Hard rounds did not prioritize their distinctive formats. | Best scores are tracked per setting and the aggregate historical best is retained. Hard prioritizes multi-clue, comparison and other challenge formats when available. Playtesting and editorial verification are required for difficulty and fact accuracy claims. |
| Medium | Empire's displayed earliest release used fixed remaining stage lengths. | Forecast uses the remaining stage durations for the selected production. |
| Release gate | Exact 1.2.0 APK and LoveStory save, physical LAN/QR, D-pad, screen readers, sound and voluntary playtesting. | Pending physical checks. Automated checks cover modeled careers, loopback and browser paths, and compile Android instrumentation. |

### Initial test build 403c3a6

- Assembled the debug APK and Android instrumentation APK from the pushed source. The app is `com.cinematycoonbid.game` version 1.2.1, code 13, with both phone and Leanback launcher entries. The debug APK SHA-256 is `ee58772cbca5d380f21c8fd212f92911b096d00ba0b3f9fc2f9146cf099411cf`.
- Passed 227 Gradle unit tests and 29 Node tests. Offline Chromium exercised phone and TV viewport layouts, keyboard focus, Auction practice and instant reduced-motion winner reveal, all 21 solo Trivia configurations, scoped records, Codewords victory and replay, and scripted LAN Trivia and Codewords. Static checks covered links and script syntax across all 12 bundled HTML pages.
- All 69 packaged Empire WebP images decoded. Gradle enforced the 5,000,000-byte limit against 1,911,206 bytes.
- Android instrumentation compiled and was packaged. The emulator initially refused to start for disk space. After cleanup the software guest launched, then stayed offline past the boot deadline. This checkpoint has no completed on-device instrumentation result.
- Retain the physical and editorial gates in the checklist. No Play track or release was updated.

Debug lint found two errors in the deprecated legacy Back override. The follow-up switches to the lifecycle-aware AndroidX back dispatcher while preserving the existing pause, confirmation and return flow.

### Verified test build 1279e09

- Built the debug and instrumentation APKs from the pushed source. Both signatures and SHA-256 checksums verified. Android lint completed with 0 errors, 67 warnings and 6 hints after the AndroidX Back callback migration.
- All 227 JVM tests passed. The 29 Node tests and the responsive browser checks passed on the same web assets. Browser coverage included all 21 solo Trivia configurations, Auction practice and winner reveal, Codewords clue and replay flows, and scripted LAN interactions.
- Android instrumentation packaged successfully. The software emulator remained offline after launch, so the on-device runner did not execute. The 26-case manual checklist records the phone, TV, QR, career-save and transaction checks that still need devices.

### Story marketplace integration (2026-12-12)

- Based on QA 454f98f. Rebuild the offline resource with Python 3.12 and tools/build_story_resource.py, passing data/stories/cinema_empire_stories.json from the story archive 7b36751. The generator enforces the source SHA-256.
- 500 legacy stories and 1,000 imports use independent offer rotations. Existing IDs, rights postings and contract prices remain intact. Three shared premise pairs use distinct synopses. Stage schedules, critical crafts, location needs, optional cast slots and seeded incidents feed native gameplay.
- Offline testDebugUnitTest passed 255 tests. mergeDebugJavaResource included the 392,606-byte catalog. For the economic sweep, set CE_STORY_AUDIT to an unused absolute CSV path outside the repository and rerun ImportedStoryTest with --rerun-tasks.
- Across 3,000 first offers, 1,902 released and 21.24% of releases profited. No strict ₹50L bid qualified in 582 attempts. Of 600 ten-film starts, 33 completed. The harness stops on rejected proposals, not just insolvency.
- Pending: test Android upgrades and archived player saves, confirm casting assumptions, model conditional savings only against verified paid invoices, and calibrate low-budget quotes. Unnamed roles are planning counts. Negative incident prices never create automatic credits.

## Issue #41 Closed Testing preparation

- Pushed the release checkpoint on `issue-41-empire-finances`. The bundle metadata records `dc75174`. It keeps `com.cinematycoonbid.game` and proposes 1.2.1 code 13 over the owner's reported Alpha 1.2.0 code 12. The separate `.qa` APK can coexist with Play without sharing its files. The release bundle is unsigned for the owner to sign locally with the registered upload key after confirming the highest uploaded code.
- Validated 229 JVM tests, 31 Node tests, phone and TV browser layouts, and a live embedded-server QR and reconnect loopback. The 10,000-film matrix and 1-, 5-, 10- and 25-year checkpoints passed. Bundletool, archive integrity, native alignment and the 1,911,206-byte Empire picture budget passed. Release lint reported zero errors and 39 warnings. Debug lint reported zero errors and 48 warnings, down from 67. All 35 hosted API 35 device cases have a passing result across two runs of identical app source. The bundle run passed the edge-to-edge shell, legacy-save finance and full premiere checks. The corrected casting picker test passed in isolation.
- See the [validation report](docs/ISSUE-41-CLOSED-TESTING-RESULTS.md), [local signing instructions](docs/ISSUE-41-CLOSED-TESTING.md), and [Android and Fire TV checklist](docs/ISSUE-41-MANUAL-TESTING.md). The original Play-signed LoveStory upgrade and physical-device checks are open. No Play upload or publication occurred.

### Physical QA release hold · Production budget and sourcing

- The reported ₹467L remaining estimate and ₹18L paid rights reconcile to ₹485L expected total, or ₹265L above the ₹220L target. The original career's journal and individual quotes were unavailable. The reported amounts are covered by a deterministic reconciliation fixture.
- Draft and active budget panels separate the target, estimated total, paid rights, remaining commitments, and studio cash available. The graphic separates cast and rehearsals, core operations, crew, release, event costs, reserve, and paid rights. The fixed core line and priced bookings are separate model entries. No blanket discount or extra cash was applied.
- Auto-plan fills open jobs within both the movie target and cash limits. Optimize previews lower-cost replacements for open stages and preserves completed bookings. Department swaps replace affected fee and supplier entries. In-house conflicts block stage completion until resolved. Vendors no longer earn the in-house specialist training credit.
- Crew planning identifies missing jobs and cash, availability, and eligibility restrictions. The popup keeps navigation and confirmation visible while the quote content scrolls. An explicit revised target can be approved while planning and during itemized pre-production.
- The next Closed Testing release remains on hold pending the updated build's verification and physical retest. The earlier unsigned candidate is superseded for release consideration.
- QA checkpoint `6dffe22` built as the side-by-side debug package `com.cinematycoonbid.game.qa`. All 232 JVM tests passed, including the reconciliation fixture, the 10,000-film matrix and career-length checks. All 36 hosted Android 15 tests passed, including pinned confirmation on a long quote preview and the complete first film through premiere. The APK archive, signing certificate and checksum verified. The original reported save and physical screen sizes remain for retesting. [Hosted Android run](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/47659878832)

### Cinema Empire gameplay transformation QA

- Closed Testing remains on hold. The [implementation and accounting audit](docs/ISSUE-41-EMPIRE-TRANSFORMATION.md) records the reconciled Last Receipt figures, verified duplicate-charge fix, new gameplay, existing systems, and remaining gates.
- This checkpoint adds budget forecasting and original targets, guided preparation, story-aware crew and incident dialogue, six live story offers per genre, richer profiles, department pricing, a rental desk, and recorded box-office results. Latest physical-save, beginner and TV checks remain open.
- QA app source `732d1da` passed 247 JVM tests, 31 Node tests, and all 36 hosted Android 15 device tests. The 10,000-film matrix and all four career horizons passed. Debug lint reported 0 errors and 49 warnings. Bundled Empire images total 1,911,206 bytes. The side-by-side APK and three emulator screenshots are available for QA. The latest build has no signed Play AAB. [Hosted Android run](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/47666248898)

### Phone rotation, guest rejoin and How to Play

- The web-game and Empire screens now keep running through rotation and dark-mode changes. Before this, either one rebuilt the screen, which stopped a hosted party and cleared an Empire film draft.
- A guest who closes the tab or scans the QR again can rejoin the same seat with the same name in the same browser. Join errors show the real reason.
- How to Play covers all four games, home Wi-Fi, road trip, TV and troubleshooting. The auction's old TV help and setup button label are corrected.
- Party auction results use cast cost and production only, not star ratings. This is unchanged and noted in How to Play.
- Physical phone, hotspot and TV checks remain open.
