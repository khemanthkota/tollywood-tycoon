# Local content packs — v1

On the home screen, open **Theme → Content packs → Import pack** and choose a JSON file. `themes/diwali/diwali-example.json` is a theme-only example. Imported content is kept locally. After full validation, theme uploads add a saved theme or replace the matching theme ID, profile uploads update only supplied fields for existing IDs, and artwork uploads update only supplied artwork IDs. Reset individual categories or remove all imported content without affecting saves.

## Format

- `formatVersion`: integer 1; `id`: unique lowercase ASCII ID; `name`: display label.
- Optional `theme`: `label`, `gradient` (2–4 hex #RRGGBB colors), optional `stageColor` for Empire stage lighting, optional `heroImage` (base64 PNG/JPEG/WebP, up to 2048×2048).
- Optional `profiles`: list of up to 200 existing profile IDs and optional `biography` (max 1200 characters), `portrait` (base64 PNG/JPEG/WebP, up to 1024×1024).
- Existing profile IDs are `talent:NEWCOMER`, `talent:ESTABLISHED`, etc., from `CelebrityRoster.kt`; directors use `director:DEBUT` etc. Match existing enum ID exactly. Names, fees, skill, roles, and saves are not changed.
- Optional `artwork`: up to 200 entries with an existing artwork ID and base64 image; see [artwork guide](artwork/README.md).
- A pack must contain a theme, at least one profile update or at least one artwork update. Maximum combined JSON file size 5 MiB; each decoded image ≤768 KiB. Plain JSON only, no executable scripts, external URLs, archive entries or engine fields.
- Example profile entry: `{"id":"talent:NEWCOMER","biography":"Updated fictional profile biography"}`. For images, encode bytes as standard base64 without a data URI prefix. Use authorized images only.

## Scope
Version 1 changes the native game-selection background/hero and selected Empire stage lighting, profile presentation, production stage backgrounds and district/equipment previews. It does NOT add new playable actors, modify fees/skills, change web game themes, share content over LAN, update trivia/story banks, or provide publisher signing. These require separate future steps. The original executable engine and stored identities remain untouched. Save up to 12 local themes (subject to the shared 5 MiB limit). Import activates the theme; tap any saved theme or a built-in theme to switch without reimporting. Delete individual themes or remove all saved themes. Existing single-theme files migrate on the next content update. Try the [Christmas winter color example](themes/christmas/christmas-example.json); add your own snowy hero image if desired.

## Local storage protection

The imported copy is encrypted using a key owned by AndroidKeyStore; older stored plaintext packs are migrated automatically when valid. Your source JSON remains portable and is not encrypted or modified by the app. Keep the original JSON in a safe location for re-import if the installation key is lost. See [release protection](../docs/RELEASE_PROTECTION.md).

3D model source files use the [model staging and preflight guide](models/README.md). Eligible models can optionally appear in the bounded CPU scene; imported models are never passed directly to the native renderer.

## Independent authoring folders

Keep theme-only examples under `themes/`, portrait/biography updates under `profiles/`, two-dimensional artwork under `artwork/`, and GLB files under `models/buildings/`, `models/film-sets/`, or `models/cameras/`. Import only the file you want to update; current runtime storage combines JSON categories into one atomic encrypted private store, while model categories use separate encrypted files. Importing one section does not reset the other sections or alter a career. Christmas, Diwali and [Sankranti](themes/sankranti/sankranti-example.json) color-only examples are included. Repo tests validate the example JSON against the app's actual parser and current identity allowlists. New gameplay identities and game-specific web/TV skins are outside this format.
