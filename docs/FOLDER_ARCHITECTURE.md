# Cinema Tycoon folder architecture (phase 33)

## How the project is separated

| Location | Responsibility |
| --- | --- |
| `engines/auction`, `engines/codewords`, `engines/trivia` | Independent multiplayer rules |
| `engines/empire-finance`, `empire-production`, `empire-assets` | Budgets, scheduling, equipment and facilities |
| `engines/empire-distribution`, `empire-talent`, `empire-crafts` | Releases, cast, staff and contracts |
| `engines/empire-story`, `empire-sourcing`, `empire-market` | Story catalogue/events, supplier quotes and marketing |
| `engines/empire-studio`, `empire-film` | Studio progression and film economics |
| `app/src/main/java/.../empire/` | Android presentation, orchestration, Save state and persistence adapters |
| `app/src/main/artwork/` | Built-in images organized by category; preserves Android resource IDs |
| `app/src/main/assets/scripts/` and `styles/` | Browser/TV scripts and styles |
| `app/src/main/assets/models/studio/` | Built-in studio 3D models |
| `content-packs/` | Portable authoring inputs and examples; excluded from production APK |

At this checkpoint: 14 independent JVM modules (11 Empire and 3 multiplayer), 80 engine Kotlin source files, 46 engine test files, 80 catalogued artwork/model assets, 13 declared artwork roots, 24 scripts and 25 styles. The repository audit found no cycles, missing module registrations/testing tasks or unregistered built-in artwork. Six artwork roots are reserved for future dedicated content: film-set designs, cameras, equipment, audio, animations and theaters. They contain documentation, not a newly generated asset library. Main Android screen orchestration remains in the app intentionally.

## Updating content without rebuilding engine code

- Existing themes, portraits, biographies and supported building/equipment/stage artwork: use native Theme → Content packs. Up to 12 saved themes, 5 MiB combined imported JSON, existing IDs only; Christmas, Diwali and Sankranti examples are under `content-packs/themes/`.
- Player photos: open a person's Profile in Cinema Empire and choose a picture. One encrypted file per character in no-backup storage, 512 px maximum; not part of packs, careers or LAN play.
- Imported GLB: Theme → 3D model library; separate building/film-set/camera categories with constrained preview and optional CPU scene use. See the model guide for limits.
- Newly playable cast identities, pricing, skills, buildings with new game behavior, browser/TV theme integration, and new executable scripts are not supported by the presentation-only importer. They require validated development changes. Adding built-in artwork requires rebuilding the APK.
- Existing career saves use the version-1 schema. The codec and Android store now live in the app persistence folder.

## Protection and validation

Imported local JSON and model copies are AES-256-GCM encrypted with an installation key in AndroidKeyStore. Portable original files, bundled datasets and packaged HTML/JS/CSS are **not** encrypted by this feature. Career saves have a separate optional encryption and recovery flow. Release R8 obfuscation and build exclusions protect against accidental packaging of authoring assets; neither guarantees secrecy. Do not delete original packs or the installation key. A career-save encryption backend and explicit QA migration hook now exist. Portable password-encrypted backup/export and separate-slot restore are implemented for validation. Normal local saves remain unchanged by default. The career menu offers optional per-slot local protection, gated by authenticated readback of a current portable backup; Phase 31 passed all three hosted workflows.

Hotspot QA runs `tools/check_project_layout.py` in addition to artwork, Empire, multiplayer, browser and Gradle checks; protected release QA checks optimized APK boundaries, and emulator QA exercises device saves and encryption. No changes in this audit modify gameplay or user data.

## Phase 32 content independence gate

The runtime content allowlists now have one presentation-side source, derived from stable engine IDs. Repository examples are parsed using that exact allowlist and importer in JVM QA. The architecture gate rejects Android and content-presentation imports from all JVM engine sources. An Android regression test uses isolated content/model directories and a disposable career: installs themes, existing actor/actress/director presentation, building/equipment/stage imagery, and building/film-set/camera models; then removes selected sections, verifies the other categories and compares the saved career JSON, cash journal and talent economics before and after. The PNG in this test is a generated tiny fixture, not new game artwork. JSON sections intentionally share a single atomic encrypted local file rather than risk partial per-section updates; 3D previews use separate category-bound encrypted files. Phase 32 passed its device test and all hosted workflows.

See [content pack authoring](../content-packs/README.md); the Sankranti sample is a color-only theme. The six reserved artwork roots remain reserved, not populated with new visual/audio content. New game mechanics, cast IDs and web/TV skins still require development changes. Executable packaged assets cannot be guaranteed secret; owner-approved release or merge and physical device testing remain separate gates.

## Final regression checkpoint (phase 33)

Phase 32 passed the architecture, multiplayer, all JVM test tasks, protected release and 65 Android device checks. The [QA APK artifact](https://github.com/khemanthkota/tollywood-tycoon/actions/runs/50918690124) was independently downloaded and its archive hash and APK CRC verified. The final workflow additionally verifies signature using Android SDK apksigner, the side-by-side QA application ID, debug build status, complete source runtime file set and SHA-256 sidecar before upload. This new gate is pending hosted validation; no signed Play release has been produced. This completes the planned separation implementation, not physical compatibility or future game features.
