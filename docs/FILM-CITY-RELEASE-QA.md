# Cinema Empire — Film City release verification

Run against the exact commit and SHA-named APK being considered for release. A passing hosted emulator run does not substitute for physical-phone checks. Record device, Android version, app version, commit SHA, result and any screenshots. Do not publish or merge into main until the owner approves and the repository's wider pre-integration and release gates are closed.

## Hosted checks

- [ ] All three GitHub workflows pass on the candidate commit: Hotspot Party QA, Protected release QA, Cinema Empire device tests.
- [ ] Artwork inventory stays within 5 MB; no missing assets or broken offline room loads.
- [ ] All 29 crafts have unique room mappings; owning a facility enables direct map entry, while unbuilt plots retain management.
- [ ] Daylight, golden hour and night apply in the renderer and carry between map and rooms.
- [ ] Animated districts and applicable equipment load and respect reduced motion.
- [ ] Overview, low-angle and close-up controls, zoom, rotation and reset work.
- [ ] Hide/Show controls removes/restores the overlay without losing the loaded scene or blocking Close.

## Physical phone validation

Test a compact phone, the owner's primary Android phone, and a lower-performance device when available; include portrait, landscape and larger font settings.

| Case | Expected |
|---|---|
| Start on Studio and explore Film City | Map and 3D viewer load offline; no crash or misrouted tap. |
| Open owned and unowned facilities | Owned plot enters correct room; an unbuilt plot opens management. |
| Navigate all four districts | Every craft is findable by name; back/close returns correctly. |
| Compact and landscape viewport | Separate camera and management regions; scroll reaches every control; Close stays visible. |
| Hide/Show controls | Clear view with Close and Show available; restoration retains room and lighting. |
| Drag, pinch and tap | Smooth responses; a pinch does not enter another room. |
| Camera preset, orbit and reduced motion | Preset reload reveals completed scene, button rotation eases without overshoot; reduced motion snaps immediately. |
| Still scene render pacing | Static/reduced-motion scene settles at up to 30 render attempts/s; camera input restores the selected cap. Verify on a physical phone, not solely by callback logs. |
| Material preview | Compare plain and opt-in baked surface-detail captures of the same district. Roof/wall colors must remain visible in daylight; baked detail is not release-ready until the dark-surface defect is visually verified absent. |
| Lighting and shadows | Distinct three presets; night equipment readable; no persistent load errors. |
| Animation and motion setting | Crew/equipment move without jitter; reduced motion freezes movement. |
| Repeated entry and return | No crash, stuck clock, incorrect facility, or growing memory trend after 20 cycles. |
| Production and saves | Ownership/finances unchanged by inspection; game clock and existing save remain correct; resume after app restart. |

Record FPS/frame consistency, process PSS and any thermal slowdown in an initial and 10-minute session; compare against the prior stable build. Evaluate scenery, character stylization, legibility and touch accuracy against the owner's approved layout. Realistic textured/rigged art and physical-phone performance are not certified by procedural-model tests.

## Wider release gates

- [ ] Complete and verify requirements 68–71 and 72–79 in DEVELOPMENT_STATUS.md (cinematic UI/help/art/posters, resource/action planning).
- [ ] Retest first film, multiple productions, casting, OTT, economy, save migration and closed-testing regressions.
- [ ] Review physical TV/LAN/QR and legacy game paths for shared-app release.
- [ ] Confirm owner approval for the exact candidate, signing, track and publication. No release assumed from passing CI alone.
